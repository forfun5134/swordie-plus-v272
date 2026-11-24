package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.packet.field.PapulatusFieldPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.mob.boss.papulatus.PapulatusClock;
import net.swordie.ms.life.mob.skill.MobSkillID;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Papulatus's seal time packets as GMS v272 Chaos sends them (2016 Channel 1: the clock 8500021 is oid 0x00407ACB; the
 * seal time opens at 20:31:34.256 with the hands at 11:57 and pieces 3,1,3,2,2,1, and the first seal at 20:31:48 is
 * piece 5). The logs number opcodes one below the tree: PAPULATUS_CLOCK log 0x0855 = 2134, op 919 log 0x0396.
 */
public class PapulatusSealTimeGoldenTest {

    private static final int CLOCK_OID = 0x00407ACB;
    private static final int[] PIECE_TYPES = {3, 1, 3, 2, 2, 1};
    private static final int OPCODE_CHARS = 4;
    private static final String AFTER_IMAGE_MASK = "00".repeat(14) + "40" + "00".repeat(5);

    @Test
    public void clockOpensAsGms() {
        assertBytes("5608 00 3C000000 0B000000 39000000 06000000"
                        + " 03000000 00 01000000 00 03000000 00 02000000 00 02000000 00 01000000 00",
                PapulatusFieldPacket.papulatusClock(PapulatusClock.start(60, 11, 57, PIECE_TYPES, new boolean[6])));
    }

    @Test
    public void sealedPieceAsGms() {
        boolean[] sealed = new boolean[6];
        sealed[5] = true;
        assertBytes("5608 02 06000000 03000000 00 01000000 00 03000000 00 02000000 00 02000000 00 01000000 01",
                PapulatusFieldPacket.papulatusClock(PapulatusClock.pieces(PIECE_TYPES, sealed)));
    }

    @Test
    public void handsMoveAsGms() {
        // 20:32:04.291 (+30 minutes) and 20:32:08.584 (+4 hours)
        assertBytes("5608 01 00000000 1E000000", PapulatusFieldPacket.papulatusClock(PapulatusClock.move(0, 30)));
        assertBytes("5608 01 04000000 00000000", PapulatusFieldPacket.papulatusClock(PapulatusClock.move(4, 0)));
    }

    @Test
    public void clockClosesAsGms() {
        assertBytes("5608 03", PapulatusFieldPacket.papulatusClock(PapulatusClock.off()));
    }

    @Test
    public void tickTockDrawnIntoTheClockAsGms() {
        assertBytes("9703 1A000000 88B24000", PapulatusFieldPacket.mobAbsorbed(0x1A, 0x0040B288));
    }

    private static Mob clock(MobTemporaryStat[] holder) {
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = new MobTemporaryStat(mob);
        holder[0] = mts;
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(mob.getObjectId()).thenReturn(CLOCK_OID);
        when(mob.getCalcDamageIndex()).thenReturn((byte) 3);
        return mob;
    }

    private static Option missionStat() {
        Option o = new Option();
        o.nOption = 1;
        o.rOption = MobSkillID.PapulatusSkill.getVal() | (7 << 16);
        o.slv = 7;
        return o;
    }

    @Test
    public void clockStatAsGms() {
        MobTemporaryStat[] mts = new MobTemporaryStat[1];
        Mob mob = clock(mts);
        mts[0].addStatOptions(MobStat.AfterImage, missionStat());
        String actual = PacketBytes.hex(MobPool.statSet(mob, (short) 0)).replace(" ", "").substring(OPCODE_CHARS);
        assertEquals("CB7A4000" + AFTER_IMAGE_MASK + "01000000F1000700" + "00".repeat(12) + "03", actual);
    }

    @Test
    public void clockStatResetAsGms() {
        MobTemporaryStat[] mts = new MobTemporaryStat[1];
        Mob mob = clock(mts);
        mts[0].getRemovedStatVals().put(MobStat.AfterImage, missionStat());
        String actual = PacketBytes.hex(MobPool.statReset(mob, null)).replace(" ", "").substring(OPCODE_CHARS);
        assertEquals("CB7A4000" + AFTER_IMAGE_MASK + "03", actual);
    }

    @Test
    public void clockFreezesAsGms() {
        MobTemporaryStat[] mts = new MobTemporaryStat[1];
        Mob mob = clock(mts);
        String actual = PacketBytes.hex(MobPool.freezeEffect(mob)).replace(" ", "").substring(OPCODE_CHARS);
        assertEquals("CB7A400000000000", actual);
    }
}
