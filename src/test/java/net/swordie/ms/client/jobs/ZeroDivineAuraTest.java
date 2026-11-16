package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271RemoteStats;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.BaseStat;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.DivineForce;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Divine Aura's stat against GMS: the Zero's own set (271.5) and the block others read in its enter packet (v272). */
public class ZeroDivineAuraTest {

    private static final int CHAR_ID = 1000001;
    private static final int SLV = 1;
    private static final String ZEROS = "00000000000000000000000000000000";
    private static final String DIVINE_FORCE_SET = "A500" + ZEROS + ZEROS + ZEROS + ZEROS + ZEROS + ZEROS
            + "00000000000000000000000001000000" + ZEROS + ZEROS + ZEROS
            + "010007E2F50500000000000000000000000000000000000000000041420F000100000000000000000101000000000001FFFFFFFF";
    private static final String ENTER_BLOCK = "0000000000402d06e005180000000000000000000000000000ff0100000000000000000000000000000000000000000000000400"
            + "0000000000004000000000000000000000000000000000000000000000002c040000100402000000000040000000000000110000"
            + "04000000010000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000ffffffff000000000000000000010007e2f5050000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "0000000000000000000000000000000000000900000000000000000000000000000001";

    private static final String AFTER_SPEED = "41420f00" + "01000000" + "00000000";

    private static Char zero(int divineAuraLevel) {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getId()).thenReturn(CHAR_ID);
        when(chr.getSkillLevel(Zero.DIVINE_AURA)).thenReturn(divineAuraLevel);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        return chr;
    }

    private static String hex(OutPacket packet) {
        return PacketBytes.hex(packet).replace(" ", "");
    }

    @Test
    public void ownSetMatchesGms() {
        Char chr = zero(SLV);
        Zero.giveDivineAura(chr);
        assertEquals(DIVINE_FORCE_SET, hex(WvsContext.temporaryStatSet(chr.getTemporaryStatManager())));
    }

    @Test
    public void othersSeeItAsGmsV272Sends() {
        Char chr = zero(SLV);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Zero.giveDivineAura(chr);
        OutPacket out = new OutPacket((short) 0);
        V271RemoteStats.encodeEnter(out, tsm, tsm.getCurrentStats());
        String body = hex(out).substring(4).toLowerCase();
        assertEquals(ENTER_BLOCK, body.substring(0, ENTER_BLOCK.length()));
        assertEquals(AFTER_SPEED, body.substring(body.length() - AFTER_SPEED.length()));
    }

    @Test
    public void comesOnceWithTheSkill() {
        Char chr = zero(SLV);
        Zero.giveDivineAura(chr);
        Zero.giveDivineAura(chr);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = tsm.getOption(DivineForce);
        assertEquals(SLV, o.nOption);
        assertEquals(Zero.DIVINE_AURA, o.rOption);
        assertEquals(0, o.tOption);
        assertEquals(CHAR_ID, o.xOption);
        assertEquals(1, tsm.getCurrentStats().get(DivineForce).size());
    }

    @Test
    public void staysThroughDeath() {
        Char chr = zero(SLV);
        Zero.giveDivineAura(chr);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.removeAllStats();
        assertTrue(tsm.hasStat(DivineForce));
        assertEquals(CHAR_ID, tsm.getOption(DivineForce).xOption);
    }

    @Test
    public void noSkillNoAura() {
        Char chr = zero(0);
        Zero.giveDivineAura(chr);
        assertFalse(chr.getTemporaryStatManager().hasStat(DivineForce));
    }

    @Test
    public void passiveGivesTheSkillWzValues() {
        SkillInfo si = new SkillInfo();
        si.setSkillId(Zero.DIVINE_AURA);
        si.setMaxLevel(SLV);
        si.setPsd(true);
        Map<SkillStat, String> wz = si.getSkillStatInfo();
        wz.put(SkillStat.indiePad, "20");
        wz.put(SkillStat.indieMad, "20");
        wz.put(SkillStat.indiePdd, "500");
        wz.put(SkillStat.indieMdd, "500");
        wz.put(SkillStat.indieTerR, "10");
        wz.put(SkillStat.indieAsrR, "10");
        wz.put(SkillStat.indieSpeed, "20");
        wz.put(SkillStat.indieJump, "10");
        wz.put(SkillStat.padX, "20");
        wz.put(SkillStat.madX, "20");
        wz.put(SkillStat.pddX, "500");
        wz.put(SkillStat.terR, "10");
        wz.put(SkillStat.asrR, "10");
        wz.put(SkillStat.psdSpeed, "20");
        wz.put(SkillStat.psdJump, "10");
        Map<BaseStat, Integer> stats = si.getBaseStatValues(mock(Char.class), SLV);
        assertEquals(Integer.valueOf(20), stats.get(BaseStat.pad));
        assertEquals(Integer.valueOf(20), stats.get(BaseStat.mad));
        assertEquals(Integer.valueOf(500), stats.get(BaseStat.pdd));
        assertEquals(Integer.valueOf(500), stats.get(BaseStat.mdd));
        assertEquals(Integer.valueOf(10), stats.get(BaseStat.ter));
        assertEquals(Integer.valueOf(10), stats.get(BaseStat.asr));
        assertEquals(Integer.valueOf(20), stats.get(BaseStat.speed));
        assertEquals(Integer.valueOf(10), stats.get(BaseStat.jump));
        assertTrue(si.isPsd());
    }
}
