package net.swordie.ms.client.character;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.MonsterCollectionData;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * The login CharacterData carries the Monster Collection where GMS v272 does: the session records in F47 (the list the
 * collection record messages update) and only the last registration (18821) in F16. GMS v272 2026-11-11 1622 Channel 1,
 * login SET_FIELD: F47 holds 100900 "0=0200..." and F16 holds 18821 "lc=9:0:0:2;count=17".
 */
public class MonsterCollectionLoginRecordsTest {
    private static final int HERO = 112;
    private static final int MOB = 100100;
    private static final int REGION = 9, SESSION = 0, GROUP = 0, SLOT = 2;
    private static final int LAST_COLLECTED_RECORD = 18821;
    private static final String GMS_SESSION_RECORD = "0100" + "248A0100" + "3200"
            + "303D3032" + "30".repeat(46);

    @Rule public StandInDatabase database = new StandInDatabase();

    private Map<Integer, List<MonsterCollectionMobInfo>> slots;

    @Before
    public void collectionData() throws Exception {
        slots = monsterInfo();
        slots.put(MOB, List.of(new MonsterCollectionMobInfo(MOB, REGION, SESSION, GROUP, SLOT, SLOT, 0)));
    }

    @After
    public void restore() {
        slots.remove(MOB);
    }

    @SuppressWarnings("unchecked")
    private static Map<Integer, List<MonsterCollectionMobInfo>> monsterInfo() throws Exception {
        Field field = MonsterCollectionData.class.getDeclaredField("monsterInfo");
        field.setAccessible(true);
        return (Map<Integer, List<MonsterCollectionMobInfo>>) field.get(null);
    }

    private static Char collector() {
        Char chr = CharacterDataRecordsTest.player(HERO);
        MonsterCollection collection = new MonsterCollection();
        collection.setMobs(new HashSet<>(Set.of(MOB)));
        chr.getAccount().setMonsterCollection(collection);
        return chr;
    }

    @Test
    public void sessionRecordsGoInTheCollectionListAsGmsSendsThem() {
        OutPacket f47 = new OutPacket();
        CharEncoder.encodeCollectionRecords(collector(), f47);
        assertBytes(GMS_SESSION_RECORD, f47);
    }

    @Test
    public void questExKeepsOnlyTheLastRegistration() {
        Char chr = collector();
        assertEquals(Map.of(LAST_COLLECTED_RECORD, String.format("lc=%d:%d:%d:%d;count=1", REGION, SESSION, GROUP, SLOT)),
                chr.getAccount().getMonsterCollection().questExRecords(chr));
    }

    @Test
    public void mobsReplacedAfterARelogReadAreInTheNextLogin() {
        MonsterCollection collection = new MonsterCollection();
        collection.setMobs(new HashSet<>());
        assertEquals(Map.of(), collection.collectionRecords());
        collection.setMobs(new HashSet<>(Set.of(MOB)));
        assertEquals(1, collection.collectionRecords().size());
    }

    @Test
    public void noCollectionSendsAnEmptyList() {
        Char chr = CharacterDataRecordsTest.player(HERO);
        chr.getAccount().setMonsterCollection(new MonsterCollection());
        chr.getAccount().getMonsterCollection().setMobs(new HashSet<>());
        OutPacket f47 = new OutPacket();
        CharEncoder.encodeCollectionRecords(chr, f47);
        assertBytes("0000", f47);
    }
}
