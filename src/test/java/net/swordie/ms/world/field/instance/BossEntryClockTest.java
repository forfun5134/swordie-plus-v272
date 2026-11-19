package net.swordie.ms.world.field.instance;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.handlers.executors.EventManager;
import org.junit.After;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * A boss entry sends one fight clock, after the warp, at the fight's length. GMS v272: a weekly fight map gets one
 * CLOCK 1200 (4.txt 17:33:17.818 Castle Crimson Chaos 105200710, 272 End Bosses 18:36:10.455 410020000), a daily boss
 * keeps its own (2026-11-11 2356 Channel 1 00:28:46.186 Hilla's Tower 262031300, CLOCK 1800).
 */
public class BossEntryClockTest {

    private static final String WEEKLY_FIGHT_CLOCK = "3C03 02 B0040000";
    private static final String DAILY_FIGHT_CLOCK = "3C03 02 08070000";
    private static final int SCRIPT_CLOCK = 30 * 60;

    private Instance instance;

    @After
    public void stopTimer() {
        if (instance != null) {
            EventManager.stopTimer(instance.getWarpOutTimer());
        }
    }

    @Test
    public void weeklyEntrySetsTheLimitBeforeTheClockAndSendsOneClock() {
        Char chr = entering();
        instance.markBossRun(BossCooldown.Kalos.getLimit());
        instance.setTimeout(SCRIPT_CLOCK);
        assertOneClock(chr, WEEKLY_FIGHT_CLOCK);
    }

    @Test
    public void dailyEntrySendsOneClockInEitherOrder() {
        Char chr = entering();
        instance.markBossRun(BossCooldown.Hilla.getLimit());
        instance.setTimeout(SCRIPT_CLOCK);
        assertOneClock(chr, DAILY_FIGHT_CLOCK);
        stopTimer();

        chr = entering();
        instance.setTimeout(SCRIPT_CLOCK);
        instance.markBossRun(BossCooldown.Hilla.getLimit());
        assertOneClock(chr, DAILY_FIGHT_CLOCK);
    }

    @Test
    public void weeklyEntryAtTheFightLengthSendsOneClockInEitherOrder() {
        int fight = BossCooldown.Limit.WEEKLY_FIGHT_SECONDS;
        Char chr = entering();
        instance.markBossRun(BossCooldown.Kalos.getLimit());
        instance.setTimeout(fight);
        assertOneClock(chr, WEEKLY_FIGHT_CLOCK);
        stopTimer();

        chr = entering();
        instance.setTimeout(fight);
        instance.markBossRun(BossCooldown.Kalos.getLimit());
        assertOneClock(chr, WEEKLY_FIGHT_CLOCK);
    }

    private Char entering() {
        Account account = Mockito.mock(Account.class);
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getAccount()).thenReturn(account);
        instance = new Instance(chr);
        instance.getChars().add(chr);
        return chr;
    }

    private static void assertOneClock(Char chr, String gms) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        Mockito.verify(chr, Mockito.atLeast(0)).write(sent.capture());
        List<OutPacket> packets = sent.getAllValues();
        assertEquals(1, packets.size());
        assertBytes(gms, packets.get(0));
    }
}
