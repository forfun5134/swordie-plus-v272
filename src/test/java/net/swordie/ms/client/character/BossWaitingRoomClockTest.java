package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.InstanceWarpIn;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * A boss window entry into a waiting room sends GMS v272's clock sequence: CLOCK 600 before SET_FIELD, then the fight
 * clock and CLOCK 600 after it, and the room's clock once more shortly after. GMS: 272 End Bosses 18:36:06.526
 * (410031500, then 600 at 18:36:06.977), Erel Light 18:53:13.477 (350069600), 4.txt 17:35:41.157 (105201000, fight 600),
 * Quanah World Bosses 22:24:53.335 (350160500: the fight clock slot and the resend are CLOCK type 17 over 600 s).
 */
public class BossWaitingRoomClockTest {

    private static final String ROOM_CLOCK = "3C03 02 58020000";
    private static final String WEEKLY_FIGHT_CLOCK = "3C03 02 B0040000";
    private static final String SET_FIELD = "1603";
    private static final int ROOM = 410031500;
    private static final int FIGHT = 410020000;
    private static final int ROOM_SECONDS = 600;
    private static final int ELAPSED_TIMER_TYPE = 17;
    private static final int ROOM_MS = ROOM_SECONDS * 1000;

    private Instance instance;

    @After
    public void stopTimer() {
        if (instance != null) {
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    @Test
    public void practiceEntrySendsTheRoomClockAroundTheWarpAndAgain() {
        Char chr = member(1);
        instanceOf(BossCooldown.FirstAdversary, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS, false, 0, warp(chr));
        instance.update();
        instance.update();
        List<OutPacket> sent = sent(chr);
        assertEquals(5, sent.size());
        assertBytes(ROOM_CLOCK, sent.get(0));
        assertBytes(SET_FIELD, sent.get(1));
        assertBytes(WEEKLY_FIGHT_CLOCK, sent.get(2));
        assertBytes(ROOM_CLOCK, sent.get(3));
        assertBytes(ROOM_CLOCK, sent.get(4));
    }

    @Test
    public void theInstanceRunsOnTheRoomClock() {
        Char chr = member(1);
        instanceOf(BossCooldown.FirstAdversary, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS, false, 0, warp(chr));
        long left = instance.getRemainingTime();
        assertTrue("left " + left, left > ROOM_MS - 5000 && left <= ROOM_MS);
    }

    @Test
    public void weeklyRoomShowsTheFightClockCutToTheWeeklyLength() {
        int lotusRoom = 350069600;
        Char chr = member(1);
        instanceOf(BossCooldown.Lotus, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, ScriptManagerImpl.waitingRoomFightClock(lotusRoom, false),
                false, 0, warp(chr));
        List<OutPacket> sent = sent(chr);
        assertEquals(4, sent.size());
        assertBytes(ROOM_CLOCK, sent.get(0));
        assertBytes(SET_FIELD, sent.get(1));
        assertBytes(WEEKLY_FIGHT_CLOCK, sent.get(2));
        assertBytes(ROOM_CLOCK, sent.get(3));
    }

    @Test
    public void vonBonChaosShowsItsOwnFightClock() {
        Char chr = member(1);
        instanceOf(BossCooldown.VonBonHard, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, ROOM_SECONDS, false, 0, warp(chr));
        instance.update();
        List<OutPacket> sent = sent(chr);
        assertEquals(5, sent.size());
        for (int i : new int[]{0, 2, 3, 4}) {
            assertBytes(ROOM_CLOCK, sent.get(i));
        }
        assertBytes(SET_FIELD, sent.get(1));
    }

    @Test
    public void damienShowsTheRoomClockAsTheElapsedTimer() {
        int damienRoom = 350160500;
        assertTrue(ScriptManagerImpl.waitingRoomShowsElapsedClock(damienRoom));
        assertFalse(ScriptManagerImpl.waitingRoomShowsElapsedClock(350069600));
        Char chr = member(1);
        instanceOf(BossCooldown.Damien, chr);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, ScriptManagerImpl.waitingRoomFightClock(damienRoom, false),
                true, 0, warp(chr));
        instance.update();
        List<OutPacket> sent = sent(chr);
        assertEquals(5, sent.size());
        assertBytes(ROOM_CLOCK, sent.get(0));
        assertBytes(SET_FIELD, sent.get(1));
        assertElapsedRoomClock(sent.get(2));
        assertBytes(ROOM_CLOCK, sent.get(3));
        assertElapsedRoomClock(sent.get(4));
    }

    @Test
    public void onlyWarpedMembersGetTheRoomClocks() {
        Char warped = member(1);
        Char leftBehind = member(2);
        instanceOf(BossCooldown.FirstAdversary, warped);
        BossUiEntry.enterWaitingRoom(warped, ROOM_SECONDS, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS, false, 0,
                warp(warped));
        instance.update();
        assertEquals(5, sent(warped).size());
        assertEquals(0, sent(leftBehind).size());
    }

    @Test
    public void theResendSkipsLateJoinersAndMembersWhoLeftTheRoom() {
        Char inRoom = member(1);
        Char movedOn = member(2);
        instanceOf(BossCooldown.FirstAdversary, inRoom, movedOn);
        BossUiEntry.enterWaitingRoom(inRoom, ROOM_SECONDS, BossCooldown.Limit.WEEKLY_FIGHT_SECONDS, false, 0, () -> {
            InstanceWarpIn.warpIn(instance, inRoom, ROOM);
            InstanceWarpIn.warpIn(instance, movedOn, ROOM);
        });
        Char lateJoiner = member(3);
        Mockito.when(lateJoiner.getFieldID()).thenReturn(ROOM);
        instance.getChars().add(lateJoiner);
        Mockito.when(movedOn.getFieldID()).thenReturn(FIGHT);
        instance.update();
        assertEquals(5, sent(inRoom).size());
        assertEquals(4, sent(movedOn).size());
        assertEquals(0, sent(lateJoiner).size());
    }

    @Test
    public void aFailedWarpSendsNoClock() {
        Char chr = member(1);
        BossUiEntry.enterWaitingRoom(chr, ROOM_SECONDS, ROOM_SECONDS, false, 0, () -> {
        });
        assertEquals(0, sent(chr).size());
    }

    @Test
    public void onlyRowsWithAGmsWindowEntryLogUseTheRoomClocks() {
        Map<String, String> logged = new HashMap<>();
        Map<String, Integer> clocks = new HashMap<>();
        for (var r : DataTable.read("boss-ui-entries").rows()) {
            String key = r.i("boss") + "/" + r.i("difficulty");
            clocks.put(key, r.i("clock"));
            if (!r.str("room_clocks").trim().isEmpty()) {
                logged.put(key, r.str("room_clocks").trim());
            }
        }
        assertEquals(14, logged.size());
        assertFalse(logged.containsKey("24/1"));
        assertFalse(logged.containsKey("26/1"));
        assertFalse(logged.containsKey("27/1"));
        assertFalse(logged.containsKey("25/2"));
        assertFalse(logged.containsKey("4/3"));
        assertFalse(logged.containsKey("6/3"));
        assertEquals(Integer.valueOf(1200), clocks.get("4/3"));
        assertEquals(Integer.valueOf(1200), clocks.get("6/3"));
    }

    private static void assertElapsedRoomClock(OutPacket packet) {
        ByteBuffer body = ByteBuffer.wrap(packet.getData()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(OutHeader.CLOCK.getValue(), body.getShort());
        assertEquals(ELAPSED_TIMER_TYPE, body.get());
        assertEquals(0, body.getInt());
        int elapsed = body.getInt();
        int start = body.getInt();
        int end = body.getInt();
        assertTrue("elapsed " + elapsed, elapsed >= 0 && elapsed < ROOM_MS);
        assertEquals(ROOM_MS, end - start);
    }

    private Runnable warp(Char chr) {
        return () -> InstanceWarpIn.warpIn(instance, chr, ROOM);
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

    private Char member(int id) {
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(Mockito.mock(Account.class));
        Mockito.when(chr.getId()).thenReturn(id);
        AtomicBoolean warped = new AtomicBoolean();
        Mockito.when(chr.getInstance()).thenAnswer(inv -> warped.get() ? instance : null);
        Mockito.when(chr.getFieldID()).thenAnswer(inv -> warped.get() ? ROOM : 0);
        Mockito.doAnswer(inv -> {
            warped.set(true);
            chr.write(new OutPacket(OutHeader.SET_FIELD));
            return null;
        }).when(chr).warp(ROOM, 0);
        return chr;
    }

    private static List<OutPacket> sent(Char chr) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        return sent.getAllValues();
    }
}
