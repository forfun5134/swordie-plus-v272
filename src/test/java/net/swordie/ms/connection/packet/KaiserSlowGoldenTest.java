package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Stone Dragon's and Wing Beat's slow as GMS sends it: one IndieSlow entry with the slow as a positive value, the
 * server time it was applied, and subTime plus the hit's delay (Kaiser Skills.txt 14:19:16.385, 14:17:55.477). The
 * entry's elapsed time and the two counters at the end are blanked.
 */
public class KaiserSlowGoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final int COUNTER_CHARS = 4;
    private static final int INDIE_CLOCK_CHARS = 8;

    private static String blank(String hex, int skillId) {
        String skill = String.format("%08X", Integer.reverseBytes(skillId));
        String clocks = hex.replaceAll(skill + "([0-9A-F]{8})([0-9A-F]{8})[0-9A-F]{" + INDIE_CLOCK_CHARS + "}",
                skill + "$1$2XXXXXXXX");
        return clocks.substring(0, clocks.length() - COUNTER_CHARS) + "XXXX";
    }

    private static String statSet(int mobOid, int skillId, int slow, int durationMs, int appliedAt, short delay) {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(mobOid);
        Option o = new Option(slow, skillId, durationMs);
        o.setInMillis(true);
        o.tStart = appliedAt;
        mts.addStatOptions(MobStat.IndieSlow, o);
        return PacketBytes.hex(MobPool.statSet(mob, delay)).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void stoneDragonSlowMatchesGms() {
        String gms = "EED78F00000000100000000000000000000000000000000001000000DA7AA403"
                + "1E000000EF73FC0B00000000100E0000000000000000000058020201";
        String ours = statSet(0x008FD7EE, Kaiser.STONE_DRAGON, 30, 3600, 0x0BFC73EF, (short) 600);
        assertEquals(blank(gms, Kaiser.STONE_DRAGON), blank(ours, Kaiser.STONE_DRAGON));
    }

    @Test
    public void aNewSlowReplacesOnlyItsOwnSkillsEntry() {
        MobTemporaryStat mts = new MobTemporaryStat(mock(Mob.class));
        Option stoneDragon = new Option(30, Kaiser.STONE_DRAGON, 3600);
        stoneDragon.setInMillis(true);
        Option other = new Option(20, Kaiser.STONE_DRAGON + 1, 3600);
        other.setInMillis(true);
        mts.addStatOptions(MobStat.IndieSlow, stoneDragon);
        mts.addStatOptions(MobStat.IndieSlow, other);
        mts.removeIndieOptionsBySkill(MobStat.IndieSlow, Kaiser.STONE_DRAGON);
        assertEquals(List.of(other), mts.getIndieStatVals().get(MobStat.IndieSlow));
    }

    @Test
    public void anExpiredSlowIsResetAsGmsDoes() {
        Mob mob = mock(Mob.class);
        Field field = mock(Field.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(0x008FD7EE);
        when(mob.getField()).thenReturn(field);
        Option o = new Option(30, Kaiser.STONE_DRAGON, 3600);
        o.setInMillis(true);
        mts.addStatOptions(MobStat.IndieSlow, o);
        o.tStartLong -= 4000;
        mts.getMobStatEndTimes().put(MobStat.IndieSlow, o.tStartLong + 3600);
        mts.update();
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field).broadcastPacket(sent.capture());
        String ours = PacketBytes.hex(sent.getValue()).replace(" ", "").substring(OPCODE_CHARS);
        String gms = "EED78F00000000100000000000000000000000000000000003" + "00000000" + "02";
        assertEquals(blankResetCounters(gms), blankResetCounters(ours));
        assertFalse(mts.getIndieStatVals().containsKey(MobStat.IndieSlow));
    }

    @Test
    public void aShorterSlowEndsAtItsOwnTimeUnderALongerOne() {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        when(mob.getTemporaryStat()).thenReturn(mts);
        Option shorter = new Option(30, Kaiser.STONE_DRAGON, 3600);
        shorter.setInMillis(true);
        Option longer = new Option(40, Kaiser.WING_BEAT, 5000);
        longer.setInMillis(true);
        long before = System.currentTimeMillis();
        mts.addStatOptions(MobStat.IndieSlow, shorter);
        mts.addStatOptions(MobStat.IndieSlow, longer);
        long end = mts.getMobStatEndTimes().get(MobStat.IndieSlow);
        assertTrue(end >= before + 3600 && end < before + 5000);
    }

    private static String blankResetCounters(String hex) {
        int calcIndex = hex.length() - 12;
        return hex.substring(0, calcIndex) + "XX" + hex.substring(calcIndex + 2, hex.length() - 2) + "XX";
    }

    @Test
    public void wingBeatSlowMatchesGms() {
        String gms = "F4D78F000000001000000000000000000000000000000000010000003C7BA403"
                + "4B000000E237FB0B00000000CE130000000000000000000046000201";
        String ours = statSet(0x008FD7F4, Kaiser.WING_BEAT, 75, 5070, 0x0BFB37E2, (short) 70);
        assertEquals(blank(gms, Kaiser.WING_BEAT), blank(ours, Kaiser.WING_BEAT));
    }
}
