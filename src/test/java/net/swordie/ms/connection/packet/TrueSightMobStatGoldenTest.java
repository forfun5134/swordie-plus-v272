package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.jobs.cygnus.DawnWarrior;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * True Sight's mark as GMS sends it in one MOB_STAT_SET (Dawn Warrior Skills.txt 14:01:55.347, True Sight level 10):
 * IndiePdr and IndieMdr -10, IndieAddFinalDamSkill 5, each 60 s, and the TrueSight stat with all its fields 0. The
 * TrueSight mask bit is moved from 271.5's 111 to v272's 112 (V271MobStat); the Indie clocks, the delay and the
 * damage-calc index are blanked.
 */
public class TrueSightMobStatGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int TAIL_CHARS = 6;
    private static final int INDIE_CLOCK_CHARS = 8;
    private static final int MOB_OID = 0x008F1B53;
    private static final int INDIE_KEY = 0x0BEC9151;
    private static final int DEFENSE_DOWN = -10;
    private static final int FINAL_DAMAGE_TAKEN = 5;
    private static final int DURATION_MS = 60000;

    private static String blank(String hex) {
        String skill = String.format("%08X", Integer.reverseBytes(DawnWarrior.TRUE_SIGHT));
        String clocks = hex.replaceAll(skill + "([0-9A-F]{8})([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}",
                skill + "$1$2XXXXXXXX");
        return clocks.substring(0, clocks.length() - TAIL_CHARS);
    }

    private static Option indie(int value) {
        Option o = new Option(value, DawnWarrior.TRUE_SIGHT, DURATION_MS);
        o.setInMillis(true);
        o.tStart = INDIE_KEY;
        return o;
    }

    @Test
    public void trueSightMarkMatchesGms() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(MOB_OID);
        mts.addStatOptions(MobStat.IndiePdr, indie(DEFENSE_DOWN));
        mts.addStatOptions(MobStat.IndieMdr, indie(DEFENSE_DOWN));
        mts.addStatOptions(MobStat.TrueSight, indie(1));
        mts.addStatOptions(MobStat.IndieAddFinalDamSkill, indie(FINAL_DAMAGE_TAKEN));
        String indieEntry = "010000006F8AA900%s5191EC0B0000000060EA00000000000000000000";
        String expected = "531B8F00" + "000000E0" + "00000000" + "00000000" + "00800000" + "00000000"
                + String.format(indieEntry, "F6FFFFFF")
                + String.format(indieEntry, "F6FFFFFF")
                + String.format(indieEntry, "05000000")
                + "0".repeat(80)
                + "000002";
        String actual = PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "").substring(OPCODE_CHARS);
        assertEquals(blank(expected), blank(actual));
    }
}
