package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.jobs.legend.Aran;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.UserLocal.stackOverTimeSkillTickResult;

/** Combo Ability's tick result (Out 595) against gms-1121-friend-classes Aran.txt, at the log's request times. */
public class StackTickClockTest {

    private static final int ARAN_TICK_MS = 500;

    @Test
    public void firstTickMatchesGms() {
        // 21:55:45.995 request, 21:55:46.047 answer
        StackTickClock clock = new StackTickClock(ARAN_TICK_MS);
        int x = clock.next(78_945_995L);
        assertBytes("5302 00 01 01000000 F3F54101 00000000 FFFFFFFF",
                stackOverTimeSkillTickResult(Aran.COMBO_ABILITY, x));
    }

    @Test
    public void lateTickMatchesGms() {
        // the 21:55:57.994 tick was answered -4, so it stands at 57.990; the 21:55:58.506 request is 16 ms late
        StackTickClock clock = new StackTickClock(ARAN_TICK_MS);
        clock.next(78_957_990L);
        int x = clock.next(78_958_506L);
        assertBytes("5302 00 01 01000000 F3F54101 F0FFFFFF FFFFFFFF",
                stackOverTimeSkillTickResult(Aran.COMBO_ABILITY, x));
    }

    @Test
    public void followsGmsThroughARun() {
        // 21:57:07.505 .. 21:57:09.004 in the log: -15, -24, -7, -14, each counted from the tick the last answer set
        StackTickClock clock = new StackTickClock(ARAN_TICK_MS);
        clock.next(79_026_990L);
        Assert.assertEquals(-15, clock.next(79_027_505L));
        Assert.assertEquals(-24, clock.next(79_028_014L));
        Assert.assertEquals(-7, clock.next(79_028_497L));
        Assert.assertEquals(-14, clock.next(79_029_004L));
    }

    @Test
    public void earlyRequestAndLongPauseGetZero() {
        StackTickClock clock = new StackTickClock(ARAN_TICK_MS);
        clock.next(1_000L);
        Assert.assertEquals(0, clock.next(1_480L));
        Assert.assertEquals(0, clock.next(1_480L + StackTickClock.RESET_INTERVALS * ARAN_TICK_MS + 1));
    }

    @Test
    public void oldWriterStillSendsZero() {
        assertBytes("5302 00 01 01000000 F3F54101 00000000 FFFFFFFF", stackOverTimeSkillTickResult(Aran.COMBO_ABILITY));
    }
}
