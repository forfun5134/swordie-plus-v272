package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.life.Summon;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Assume;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.when;

/** Lethe packets whose order GMS v272 fixes: Fidelity's reset notices, the per-vassal packets, Chains' damage entry and counts, Covenant, the silent icon refresh. */
public class LetheOrderGoldenTest {

    private static final int FULL_BUFF_TIME_R = 100;
    private static final long SEED = 272;

    /** 2026-11-11 2356 Channel 1.txt 23:56:17.284, Edict: Dread Advance reset by Fidelity: before and after COOLTIME_SET_MS 0. */
    private static final String RESET_STATUS_BAR = "860300000000AC88730B";
    private static final String RESET_NOTICE = "8B05AC88730B";

    /** 2026-11-11 2016 Channel 1.txt 20:17:25.560, Majeure: the nine SUMMONED_VASSAL_EMPOWER in the order GMS sent them. */
    private static final List<Integer> EMPOWER_ORDER = List.of(0x3798C, 0x3798D, 0x3798E, 0x3798F, 0x37990, 0x37991,
            0x379AE, 0x379DD, 0x379E0);
    private static final List<Integer> VASSAL_SKILLS = List.of(Lethe.BECKON_VARGR, Lethe.BECKON_VARGR_2,
            Lethe.BECKON_VARGR_3, Lethe.BECKON_DREAD_KNIGHT, Lethe.BECKON_DREAD_KNIGHT_II, Lethe.BECKON_DREAD_KNIGHT_II_2,
            Lethe.ASSIZE_2, Lethe.ASSIZE_3, Lethe.ASSIZE_4);

    /** 2026-11-11 1928 Channel 1.txt 20:05:29.272, Chains of Command cast with Tyneran Grit up (body). */
    private static final String CHAINS_SET = "000000040000010000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000400000000000000000000000000000"
            + "000000000000000000000000000000000100B3D6D7173075000000000000000000000000000000020000001A00000002"
            + "000000B3D6D7170400000047DB2B03000000003075000000000000000000000000000000000000D188730B0A0000003B"
            + "922B030C49000060EA0000000000000000000000000000000000003000000004000000D388730B0100000001A32B0346"
            + "380000204E0000000000000000000000000000000000009861730B01000000EAD32B035D070000534C00000000000000"
            + "0000000000000000000000883A730B01000000EAD32B035D070000074C000000000000000000000000000000000000B3"
            + "D6D7170500000047DB2B030000000030750000000000000000000004000000B0D6D71711000000B1D6D7170A000000B2"
            + "D6D7170C000000B7D6D7170600000000000000010000000000000001010100000000000BFFFFFFFF";
    private static final int CHAINS_DAM_R = 4;
    private static final int CHAINS_MS = 30000;
    private static final int GRIT_DAM_R = 10;
    private static final int GRIT_MS = 60000;

    /** 2026-11-11 2356 Channel 1.txt 24:05:39.326, Beckon: Vargr with no vassal out: Covenant's set right after the first icon (body). */
    private static final String COVENANT_SET = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000100000000000000000000000000000"
            + "000000000000000000000000000000000800802B530B0000000000000000000000000000000000000000000000000000"
            + "0101000000000003FFFFFFFF";
    private static final int VARGR_ICON_MS = 20000;
    private static final int COVENANT_LEVEL = 2;
    private static final int TAIL_CHARS = 10;
    private static final String TEMPORARY_STAT_SET = "A500";
    private static final String STAT_CHANGED = "A400";

    /** Quanah World Bosses.txt 22:03:09.266, Chains of Command cast by a Lethe with Eye of Eternity: the oath icon's counts. */
    private static final String OATH_COUNTS_WITH_EYE = "06000000B0D6D71711000000B1D6D7170A000000B2D6D7170C000000B7D6D71706000000"
            + "BCD8730B19000000BDD8730B30000000";
    /** 2026-11-11 1928 Channel 1.txt 20:05:29.272, the same cast without Eye of Eternity (the CHAINS_SET counts). */
    private static final String OATH_COUNTS = "04000000B0D6D71711000000B1D6D7170A000000B2D6D7170C000000B7D6D71706000000";

    private static String hex(OutPacket packet) {
        StringBuilder sb = new StringBuilder();
        for (byte b : packet.getData()) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static String entry(int skillId, int value) {
        return String.format("%08X%08X", Integer.reverseBytes(skillId), Integer.reverseBytes(value));
    }

    @Test
    public void fidelitysResetIsFramedByGmsNotices() {
        Char chr = mock(Char.class);
        new Lethe(chr).resetCooldown(Lethe.EDICT_DREAD_ADVANCE);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        InOrder order = inOrder(chr);
        order.verify(chr).write(sent.capture());
        order.verify(chr).addSkillCoolTime(Lethe.EDICT_DREAD_ADVANCE, 0);
        order.verify(chr).write(sent.capture());
        assertEquals(List.of(RESET_STATUS_BAR, RESET_NOTICE), sent.getAllValues().stream().map(LetheOrderGoldenTest::hex).toList());
    }

    @Test
    public void vassalsAreAddressedOldestFirst() {
        Char owner = mock(Char.class);
        Char other = mock(Char.class);
        List<Summon> summons = new ArrayList<>();
        for (int i = 0; i < EMPOWER_ORDER.size(); i++) {
            Summon vassal = new Summon(-1);
            vassal.setChr(owner);
            vassal.setSkillID(VASSAL_SKILLS.get(i));
            vassal.setObjectId(EMPOWER_ORDER.get(i));
            summons.add(vassal);
        }
        Summon notOurs = new Summon(-1);
        notOurs.setChr(other);
        notOurs.setSkillID(Lethe.BECKON_VARGR);
        notOurs.setObjectId(EMPOWER_ORDER.get(0) - 1);
        summons.add(notOurs);
        Collections.shuffle(summons, new Random(SEED));
        assertEquals(EMPOWER_ORDER, Lethe.vassalsOf(owner, summons).stream().map(Summon::getObjectId).toList());
    }

    @Test
    public void chainsDamageIsListedAsGmsListsIt() {
        Char chr = mock(Char.class);
        when(chr.getTotalStat(BaseStat.buffTimeR)).thenReturn(FULL_BUFF_TIME_R);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        Option grit = new Option(GRIT_DAM_R, Lethe.TYNERAN_GRIT, GRIT_MS);
        grit.setInMillis(true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, grit, true);
        Lethe.putChainsDamage(tsm, CHAINS_DAM_R, CHAINS_MS);
        String chains = entry(Lethe.CHAINS_OF_COMMAND, CHAINS_DAM_R);
        String gritEntry = entry(Lethe.TYNERAN_GRIT, GRIT_DAM_R);
        assertTrue(CHAINS_SET.indexOf(chains) < CHAINS_SET.indexOf(gritEntry));
        String ours = hex(WvsContext.temporaryStatSet(tsm));
        assertTrue(ours, ours.indexOf(chains) >= 0 && ours.indexOf(chains) < ours.indexOf(gritEntry));
    }

    @Test
    public void covenantFollowsTheFirstVassalsIcon() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getSkillLevel(Lethe.COVENANT)).thenReturn(COVENANT_LEVEL);
        when(chr.getTotalStat(BaseStat.buffTimeR)).thenReturn(FULL_BUFF_TIME_R);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Summon vargr = new Summon(-1);
        vargr.setChr(chr);
        vargr.setSkillID(Lethe.BECKON_VARGR);
        vargr.setSpawnTime(Util.getCurrentTimeLong());
        vargr.setSummonTermMs(VARGR_ICON_MS);
        when(field.getSummonByChrAndSkillId(chr, Lethe.BECKON_VARGR)).thenReturn(vargr);
        when(field.getSummons()).thenReturn(Set.of(vargr));
        new Lethe(chr).vassalIcon(tsm, Lethe.BECKON_VARGR, false);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        org.mockito.Mockito.verify(chr, atLeastOnce()).write(sent.capture());
        List<String> sets = sent.getAllValues().stream().map(LetheOrderGoldenTest::hex)
                .filter(h -> h.startsWith(TEMPORARY_STAT_SET)).toList();
        assertEquals(2, sets.size());
        String icon = sets.get(0);
        String covenant = sets.get(1);
        assertTrue(icon, icon.contains(entry(Lethe.BECKON_VARGR, 1)));
        String body = covenant.substring(4);
        assertEquals(COVENANT_SET.substring(0, COVENANT_SET.length() - TAIL_CHARS), body.substring(0, body.length() - TAIL_CHARS));
    }

    private static List<String> iconWrites(boolean refresh) {
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(chr.getField()).thenReturn(field);
        when(chr.getTotalStat(BaseStat.buffTimeR)).thenReturn(FULL_BUFF_TIME_R);
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Summon vargr = new Summon(-1);
        vargr.setChr(chr);
        vargr.setSkillID(Lethe.BECKON_VARGR);
        vargr.setSummonTermMs(VARGR_ICON_MS);
        when(field.getSummonByChrAndSkillId(chr, Lethe.BECKON_VARGR)).thenReturn(vargr);
        new Lethe(chr).vassalIcon(tsm, Lethe.BECKON_VARGR, refresh);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        org.mockito.Mockito.verify(chr, atLeastOnce()).write(sent.capture());
        return sent.getAllValues().stream().map(h -> hex(h).substring(0, TEMPORARY_STAT_SET.length())).toList();
    }

    @Test
    public void aSustainedVassalsIconIsRefreshedSilently() {
        assertEquals(List.of(TEMPORARY_STAT_SET, STAT_CHANGED), iconWrites(false));
        assertEquals(List.of(TEMPORARY_STAT_SET), iconWrites(true));
    }

    private static String counts(boolean eye) {
        StringBuilder sb = new StringBuilder(String.format("%08X", Integer.reverseBytes(Lethe.oathCounts(eye).size())));
        Lethe.oathCounts(eye).forEach((skill, count) -> sb.append(entry(skill, count)));
        return sb.toString();
    }

    @Test
    public void theOathCountsEyeOfEternityOnceLearned() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
        assertTrue(CHAINS_SET.contains(OATH_COUNTS));
        assertEquals(OATH_COUNTS, counts(false));
        assertEquals(OATH_COUNTS_WITH_EYE, counts(true));
    }
}
