package net.swordie.ms.client.character;

import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.ReviveType;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A death on GMS v272 (Quanah Lethe.txt 18:05:51.114 USER_HIT, 18:05:51.150 STAT_CHANGED hp=0 then OPEN_UI_DEAD;
 * 272 End Bosses.txt 18:36:30.546 and Erel Light.txt 18:56:47.863 the same): one HP 0, right before the revive
 * window, and no HP above 0 after it until the revive.
 */
public class DeathHpGoldenTest {

    private static final String GMS_HP_ZERO = "A4 00 00 00 2D 00 04 00 00 00 00 00 00 00 00 00 00 00 00";
    private static final String GMS_OPEN_UI_DEAD = "42 05 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00";
    /** Byte 2 of STAT_CHANGED: GMS counts it up during a session (0x2D here), the writer sends 1. */
    private static final int STAT_COUNT_BYTE = 4;
    private static final int MAX_HP = 5000;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private final AtomicInteger deaths = new AtomicInteger();

    private Char character(int hp) {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public int getMaxHP() {
                return MAX_HP;
            }

            @Override
            public void die() {
                deaths.incrementAndGet();
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setStat(Stat.mhp, MAX_HP);
        chr.setStat(Stat.hp, hp);
        return chr;
    }

    private static String withoutCountByte(String hex) {
        String[] b = hex.trim().split(" ");
        b[STAT_COUNT_BYTE] = "..";
        return String.join(" ", b);
    }

    @Test
    public void theKillingHitLeavesHpZeroToTheDeath() {
        Char chr = character(4263);
        Assert.assertTrue(chr.takeHitDamage(4644));
        Assert.assertEquals(0, chr.getHP());
        Assert.assertTrue("HP 0 goes out with the death, right before OPEN_UI_DEAD", sent.isEmpty());
    }

    @Test
    public void aHitThatLeavesHpSendsIt() {
        Char chr = character(5000);
        Assert.assertFalse(chr.takeHitDamage(737));
        Assert.assertEquals(1, sent.size());
        Assert.assertEquals(OutHeader.STAT_CHANGED.getValue(), sent.get(0).getHeader());
        Assert.assertEquals(4263, chr.getHP());
    }

    @Test
    public void aHitOnTheDeadIsNoSecondDeath() {
        Char chr = character(0);
        Assert.assertFalse(chr.takeHitDamage(100));
        Assert.assertEquals(0, chr.getHP());
    }

    @Test
    public void deathPacketsMatchGms() {
        Assert.assertEquals(withoutCountByte(GMS_HP_ZERO),
                withoutCountByte(PacketBytes.hex(WvsContext.statChanged(Map.of(Stat.hp, 0), 0))));
        Assert.assertEquals(GMS_OPEN_UI_DEAD,
                PacketBytes.hex(UserLocal.openUIOnDead(true, false, false, false, false, ReviveType.NORMAL)));
    }

    @Test
    public void aHealDoesNotRaiseTheDead() {
        Char chr = character(300);
        chr.takeHitDamage(300);
        sent.clear();
        chr.heal(1000);
        Assert.assertEquals(0, chr.getHP());
        Assert.assertTrue(sent.isEmpty());
    }

    @Test
    public void aHealBesideTheKillingHitNeverLeavesTheDeadWithHp() throws Exception {
        for (int round = 0; round < 2000; round++) {
            Char chr = character(1000);
            CountDownLatch start = new CountDownLatch(1);
            boolean[] killed = new boolean[1];
            Thread hit = new Thread(() -> {
                await(start);
                killed[0] = chr.takeHitDamage(MAX_HP);
            });
            Thread heal = new Thread(() -> {
                await(start);
                chr.heal(50);
            });
            hit.start();
            heal.start();
            start.countDown();
            hit.join();
            heal.join();
            Assert.assertTrue(killed[0]);
            Assert.assertEquals("round " + round, 0, chr.getHP());
        }
    }

    @Test
    public void aLethalHpCostBesideTheKillingHitIsOneDeath() throws Exception {
        for (int round = 0; round < 2000; round++) {
            Char chr = character(1000);
            deaths.set(0);
            CountDownLatch start = new CountDownLatch(1);
            Thread hit = new Thread(() -> {
                await(start);
                if (chr.takeHitDamage(MAX_HP)) {
                    chr.die();
                }
            });
            Thread cost = new Thread(() -> {
                await(start);
                chr.heal(-MAX_HP, false, false);
            });
            hit.start();
            cost.start();
            start.countDown();
            hit.join();
            cost.join();
            Assert.assertEquals("round " + round, 0, chr.getHP());
            Assert.assertEquals("round " + round, 1, deaths.get());
        }
    }

    private static void await(CountDownLatch latch) {
        try {
            latch.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
