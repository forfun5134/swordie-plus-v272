package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** What Mercedes' attacks put on enemies, as GMS sends it; the attack delay and the damage-calc index at the end are blanked. */
public class MercedesMobStatGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int DELAY_CHARS_FROM_END = 6;
    private static final int CALC_INDEX_CHARS = 2;
    private static final int UNICORN_SPIKE = 23111002;
    private static final int CASTER = 0xCCDC84;
    private static final int SPIKES_ROYALE = 23121002;
    private static final int INDIE_KEY = 0x5032F6C5;
    private static final int GMS_DURATION_MS = 60456;
    private static final int INDIE_CLOCK_CHARS = 8;

    private static String blankDelay(String hex) {
        int at = hex.length() - DELAY_CHARS_FROM_END;
        return hex.substring(0, at) + "XXXX" + "XX" + hex.substring(at + 4 + CALC_INDEX_CHARS);
    }

    private static String blankIndieClock(String hex) {
        String skill = String.format("%08X", Integer.reverseBytes(SPIKES_ROYALE));
        return hex.replaceAll(skill + "([0-9A-F]{8})([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}", skill + "$1$2XXXXXXXX");
    }

    private static String statSet(int mobOid, MobStat stat, Option option) {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(mobOid);
        mts.addStatOptions(stat, option);
        return blankDelay(PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "").substring(OPCODE_CHARS));
    }

    @Test
    public void unicornSpikeMarkMatchesGms() {
        Option o = new Option(30, UNICORN_SPIKE, 60);
        o.cOption = CASTER;
        String expected = "13DFC313000000000000020000000000"
                + "00000000000000001E0000005AA56001"
                + "780084DCCC000000000000000000E601"
                + "02";
        assertEquals(blankDelay(expected), statSet(0x13C3DF13, MobStat.AddDamParty, o));
    }

    @Test
    public void spikesRoyaleWeakeningMatchesGms() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(0x13C51DF0);
        Option pdr = new Option(-50, SPIKES_ROYALE, GMS_DURATION_MS);
        pdr.setInMillis(true);
        pdr.tStart = INDIE_KEY;
        Option mdr = pdr.deepCopy();
        mts.addStatOptions(MobStat.IndiePdr, pdr);
        mts.addStatOptions(MobStat.IndieMdr, mdr);
        String expected = "F01DC513000000C00000000000000000"

                + "0000000000000000010000006ACC6001"

                + "CEFFFFFFC5F632500000000028EC0000"

                + "0000000000000000010000006ACC6001"

                + "CEFFFFFFC5F632500000000028EC0000"

                + "0000000000000000C80102";
        String actual = PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "").substring(OPCODE_CHARS);
        assertEquals(blankIndieClock(blankDelay(expected)), blankIndieClock(blankDelay(actual)));
    }
}
