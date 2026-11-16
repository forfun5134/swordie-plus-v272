package net.swordie.ms.client.character.union;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * The Legion Raid's coin record (QR 18098) is written by the raid's entry and its field script at once, and by the
 * 5 s raid timer: a write from two threads used to break the record's key map, and the Dragon's Domain entry script
 * died on it ("key" is null in QuestRecordOrder, console 2026-11-15 10:24 and 11:02).
 */
public class UnionRaidCoinStateTest {

    private static final int THREADS = 8;
    private static final int WRITES = 2_000;

    @Test
    public void writesFromSeveralThreadsKeepTheRecordWhole() throws Exception {
        Union union = new Union();
        Char chr = new Char() {
            @Override
            public Union getUnion() {
                return union;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.UNION_RAID_COIN,
                new Quest(QuestConstants.UNION_RAID_COIN, QuestStatus.Started));
        chr.setId(107);
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        UnionRaid raid = new UnionRaid();
        raid.setUnclaimedCoins(42);

        AtomicReference<Throwable> failure = new AtomicReference<>();
        CountDownLatch go = new CountDownLatch(1);
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            Thread thread = new Thread(() -> {
                try {
                    go.await();
                    for (int i = 0; i < WRITES; i++) {
                        raid.sendCoinState(chr, false);
                    }
                } catch (Throwable e) {
                    failure.compareAndSet(null, e);
                }
            });
            threads.add(thread);
            thread.start();
        }
        go.countDown();
        for (Thread thread : threads) {
            thread.join();
        }

        assertNull(failure.get());
        var quest = chr.getQuestManager().getQuestById(QuestConstants.UNION_RAID_COIN);
        assertEquals(2, quest.getProperties().size());
        assertEquals("42", quest.getProperty("coin"));
    }
}
