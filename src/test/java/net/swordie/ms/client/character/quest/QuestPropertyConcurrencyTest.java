package net.swordie.ms.client.character.quest;

import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;

/**
 * Two scripts of one character can read the same record at once (a field script and an NPC script on the script
 * pool, enter_993000801 and npc_9001089 for the Nihal trade record 15324); the first read parses the stored value
 * into the key map, and two unguarded parses left a map whose key list outgrew its size.
 */
public class QuestPropertyConcurrencyTest {

    private static final int NIHAL_GOLD_QR = 15324;
    private static final String RUN_RECORD =
            "from=100000000;count=50;cWeight=0;mWeight=10;run=1;oasis=0;end=1763550000000;k7=0;k8=0;k9=0";
    private static final int KEYS = 10;
    private static final int THREADS = 8;
    private static final int ROUNDS = 400;

    private static Quest stored(String value) {
        Quest quest = new Quest(NIHAL_GOLD_QR, QuestStatus.Started);
        quest.setQrValue(value);
        return quest;
    }

    @Test
    public void concurrentFirstReadsOfAStoredRecordKeepItWhole() throws Exception {
        Quest single = stored(RUN_RECORD);
        single.getProperty("run");
        String parsed = single.getQRValue();
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            for (int round = 0; round < ROUNDS; round++) {
                Quest quest = stored(RUN_RECORD);
                CyclicBarrier start = new CyclicBarrier(THREADS);
                List<Future<String>> reads = new ArrayList<>();
                for (int t = 0; t < THREADS; t++) {
                    String key = t % 2 == 0 ? "run" : "count";
                    reads.add(pool.submit(() -> {
                        start.await();
                        return quest.getProperty(key);
                    }));
                }
                for (int t = 0; t < THREADS; t++) {
                    assertEquals(t % 2 == 0 ? "1" : "50", reads.get(t).get(10, TimeUnit.SECONDS));
                }
                assertEquals(KEYS, quest.getProperties().size());
                assertEquals(parsed, quest.getQRValue());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    public void shortOrEmptyRecordsReadAsFresh() {
        for (String value : new String[]{"", "run", "run=", "count=;run", ";;", "run=1=2"}) {
            Quest quest = stored(value);
            assertNull(value, quest.getProperty("run"));
            assertNull(value, quest.getProperty("count"));
        }
        assertEquals("50", stored("count=50").getProperty("count"));
        assertNull(stored("count=50").getProperty("run"));
    }

    /**
     * A reader walks the keys (OzTowerModule.getTimeByChr, TitleActivation.entryValue) while another script adds and
     * removes keys of the same record: the walk gets a whole copy and the record stays in step with the key map.
     */
    @Test
    public void walkingTheKeysWhileAnotherThreadWritesThem() throws Exception {
        Quest quest = stored("slot1=0;slot2=0");
        quest.convertQRValueToProperties();
        CyclicBarrier start = new CyclicBarrier(2);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<?> writer = pool.submit(() -> {
                start.await();
                for (int i = 0; i < ROUNDS * 10; i++) {
                    String key = "slot" + (3 + i % 20);
                    quest.setProperty(key, i);
                    if (i % 3 == 0) {
                        quest.removeProperty(key);
                    }
                }
                return null;
            });
            Future<?> reader = pool.submit(() -> {
                start.await();
                for (int i = 0; i < ROUNDS * 10; i++) {
                    int seen = 0;
                    for (Map.Entry<String, String> e : quest.getProperties().entrySet()) {
                        if (e.getKey().startsWith("slot") && e.getValue() != null) {
                            seen++;
                        }
                    }
                    if (seen < 2) {
                        throw new AssertionError("walk saw " + seen + " keys");
                    }
                }
                return null;
            });
            writer.get(30, TimeUnit.SECONDS);
            reader.get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
        Map<String, String> keys = quest.getProperties();
        assertEquals(QuestRecordOrder.keysOf(quest.getQRValue()).size(), keys.size());
        assertThrows(UnsupportedOperationException.class, () -> keys.put("slot1", "1"));
    }
}
