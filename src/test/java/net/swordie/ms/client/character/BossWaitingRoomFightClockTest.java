package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.InstanceWarpIn;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelperFactory;
import net.swordie.ms.world.field.instance.instancehelper.boss.GuardianAngelSlimeInstanceHelper;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * A party going from a boss waiting room into the fight gets one fight CLOCK, after SET_FIELD, and nothing on the
 * waiting room before it. GMS v272, 19 moves in 13 rooms: 272 End Bosses 18:36:10.455 (410031500 -> 410020000,
 * 02 B0040000), 4.txt 17:35:44.805 (Von Bon Chaos 105201000 -> 105200510, 02 58020000), Quanah World Bosses
 * 22:24:57.731 (Damien 350160500 -> 350160260, type 17 over 1200 s).
 */
public class BossWaitingRoomFightClockTest {

    private static final String ROOM_CLOCK = "3C03 02 58020000";
    private static final String WEEKLY_FIGHT_CLOCK = "3C03 02 B0040000";
    private static final String SET_FIELD = "1603";
    private static final int ROOM = 410031500;
    private static final int FIGHT = 410020000;
    private static final int ROOM_SECONDS = 600;
    private static final int FIGHT_SECONDS = BossCooldown.Limit.WEEKLY_FIGHT_SECONDS;
    private static final int ELAPSED_TIMER_TYPE = 17;

    private Instance instance;

    @After
    public void stopTimer() {
        if (instance != null) {
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    @Test
    public void theFightClockComesOnceAfterSetField() {
        Char chr = member(1);
        instanceOf(BossCooldown.FirstAdversary, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, FIGHT_SECONDS, false, 0,
                () -> InstanceWarpIn.warpIn(instance, chr, ROOM));
        Mockito.clearInvocations(chr);
        instance.moveToFight(ROOM, FIGHT, FIGHT_SECONDS);
        instance.update();
        List<OutPacket> sent = sent(chr);
        assertEquals(2, sent.size());
        assertBytes(SET_FIELD, sent.get(0));
        assertBytes(WEEKLY_FIGHT_CLOCK, sent.get(1));
        assertEquals(FIGHT, chr.getFieldID());
    }

    @Test
    public void theInstanceRunsOnTheFightClock() {
        Char chr = member(1);
        instanceOf(BossCooldown.FirstAdversary, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, FIGHT_SECONDS, false, 0,
                () -> InstanceWarpIn.warpIn(instance, chr, ROOM));
        instance.moveToFight(ROOM, FIGHT, FIGHT_SECONDS);
        long left = instance.getRemainingTime();
        assertTrue("left " + left, left > (FIGHT_SECONDS - 5) * 1000L && left <= FIGHT_SECONDS * 1000L);
    }

    @Test
    public void vonBonChaosGetsItsOwnFightClock() {
        Char chr = inRoom(1);
        instanceOf(BossCooldown.VonBonHard, chr);
        instance.moveToFight(ROOM, FIGHT, ROOM_SECONDS);
        List<OutPacket> sent = sent(chr);
        assertEquals(2, sent.size());
        assertBytes(SET_FIELD, sent.get(0));
        assertBytes(ROOM_CLOCK, sent.get(1));
    }

    @Test
    public void damienGetsTheElapsedTimerOnce() {
        Char chr = inRoom(1);
        instanceOf(BossCooldown.Damien, chr);
        instance.setInstanceHelper(new InstanceHelper() {
            @Override
            public boolean usesElapsedClock() {
                return true;
            }
        });
        instance.moveToFight(ROOM, FIGHT, 30 * 60);
        List<OutPacket> sent = sent(chr);
        assertEquals(2, sent.size());
        assertBytes(SET_FIELD, sent.get(0));
        ByteBuffer body = ByteBuffer.wrap(sent.get(1).getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(OutHeader.CLOCK.getValue(), body.getShort());
        assertEquals(ELAPSED_TIMER_TYPE, body.get());
        assertEquals(0, body.getInt());
        int elapsed = body.getInt();
        int start = body.getInt();
        int end = body.getInt();
        assertTrue("elapsed " + elapsed, elapsed >= 0 && elapsed < 1000);
        assertEquals(FIGHT_SECONDS * 1000, end - start);
    }

    @Test
    public void aMemberOutsideTheRoomIsNotWarpedAndGetsTheNewClock() {
        Char waiting = inRoom(1);
        Char elsewhere = member(2);
        instanceOf(BossCooldown.FirstAdversary, waiting, elsewhere);
        instance.moveToFight(ROOM, FIGHT, FIGHT_SECONDS);
        assertEquals(2, sent(waiting).size());
        List<OutPacket> sent = sent(elsewhere);
        assertEquals(1, sent.size());
        assertBytes(WEEKLY_FIGHT_CLOCK, sent.get(0));
        Mockito.verify(elsewhere, Mockito.never()).warp(Mockito.anyInt());
    }

    @Test
    public void guardianAngelSlimeGoesToItsIntroWithOneClockAfterSetField() {
        Char chr = member(1);
        Mockito.when(chr.getFieldID()).thenReturn(GuardianAngelSlimeInstanceHelper.WAITING_ROOM);
        instanceOf(BossCooldown.GuardianAngelSlime, chr);
        instance.setEnterFieldId(GuardianAngelSlimeInstanceHelper.WAITING_ROOM);
        var slime = (GuardianAngelSlimeInstanceHelper) InstanceHelperFactory.getHelperByInstance(instance);
        Mockito.doAnswer(inv -> {
            Mockito.when(chr.getFieldID()).thenReturn(inv.getArgument(0));
            chr.write(new OutPacket(OutHeader.SET_FIELD));
            chr.sendInstanceClock(instance);
            return null;
        }).when(chr).warp(slime.introFieldId());
        slime.enterIntro();
        List<OutPacket> sent = sent(chr);
        assertEquals(2, sent.size());
        assertBytes(SET_FIELD, sent.get(0));
        assertBytes(WEEKLY_FIGHT_CLOCK, sent.get(1));
    }

    private void instanceOf(BossCooldown cooldown, Char... members) {
        instance = new Instance(members[0]);
        instance.setEnterFieldId(ROOM);
        instance.addProperty(Instance.ENTRY_CLOCK_KEY, ROOM_SECONDS);
        for (Char member : members) {
            instance.getChars().add(member);
        }
        instance.markBossRun(cooldown.getLimit());
    }

    private Char inRoom(int id) {
        Char chr = member(id);
        Mockito.when(chr.getInstance()).thenAnswer(inv -> instance);
        Mockito.when(chr.getFieldID()).thenReturn(ROOM);
        return chr;
    }

    /** A member whose warp sends SET_FIELD and then the instance clock, as Char.warp does on entering a map. */
    private Char member(int id) {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(Mockito.mock(Account.class));
        Mockito.when(chr.getId()).thenReturn(id);
        AtomicInteger field = new AtomicInteger();
        Mockito.when(chr.getInstance()).thenAnswer(inv -> field.get() != 0 ? instance : null);
        Mockito.when(chr.getFieldID()).thenAnswer(inv -> field.get());
        Mockito.doCallRealMethod().when(chr).sendInstanceClock(Mockito.any());
        Mockito.doAnswer(inv -> {
            field.set(ROOM);
            chr.write(new OutPacket(OutHeader.SET_FIELD));
            return null;
        }).when(chr).warp(ROOM, 0);
        Mockito.doAnswer(inv -> {
            field.set(inv.getArgument(0));
            Mockito.when(chr.getFieldID()).thenAnswer(i -> field.get());
            chr.write(new OutPacket(OutHeader.SET_FIELD));
            chr.sendInstanceClock(instance);
            return null;
        }).when(chr).warp(FIGHT);
        return chr;
    }

    private static List<OutPacket> sent(Char chr) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }
}
