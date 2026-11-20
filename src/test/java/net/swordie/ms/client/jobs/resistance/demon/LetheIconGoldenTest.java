package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Util;
import org.junit.Assume;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieBuffIcon;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Lethe's buff icon order, Fidelity's Edict cooldown reset and Sally's toggle against the GMS v272 logs. */
public class LetheIconGoldenTest {

    private static final int FULL_BUFF_TIME_R = 100;
    private static final int FIDELITY_LEVEL = 20;
    private static final int FIDELITY_PROP = 15;
    private static final int CASTS = 4000;
    private static final int PROP_SLACK = 2;
    private static final long SEED = 272;
    private static final int SALLY_MP_CON = 70;
    private static final int ICON_MS = 20000;
    private static final int FEL_TEMPEST_SEC = 20;

    /** 2026-11-11 2356 Channel 1.txt 24:27:43.961, Dominus: Fel Tempest under Chains of Command. */
    private static final String FEL_TEMPEST_SET = "A5000000000000000100000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "0000003000000004000000D388730B01"
            + "000000F6511C0400000000204E000000"
            + "00000000000000000000000000000098"
            + "61730B01000000914D1C046504000020"
            + "88000000000000000000000000000000"
            + "000000883A730B01000000914D1C0465"
            + "0400008C840000000000000000000000"
            + "00000000000000B3D6D717050000007B"
            + "4F1C047B020000307500000000000000"
            + "00000004000000B0D6D7170D000000B1"
            + "D6D71705000000B2D6D7170C000000B7"
            + "D6D71706000000000000000000000001"
            + "010100000000000DFFFFFFFF";

    /** 2026-11-11 1928 Channel 1.txt 19:45:50.748, Beckon: Dread Knight with the Vargr out. */
    private static final String DREAD_KNIGHT_SET = "A5000000000000000100000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000001"
            + "00000030000000020000009861730B01"
            + "00000024DF190300000000204E000000"
            + "00000000000000000000000000000088"
            + "3A730B01000000FDDE19032700000020"
            + "4E000000000000000000000000000000"
            + "00000000000000000101000000000004"
            + "FFFFFFFF";

    /** 2026-11-11 2356 Channel 1.txt 23:56:17.284, Edict: Dread Advance reset by Fidelity. */
    private static final String DREAD_ADVANCE_RESET = "880501000000AC88730B0000000000000000";

    private static String hex(OutPacket packet) {
        StringBuilder sb = new StringBuilder();
        for (byte b : packet.getData()) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static List<Integer> idOrder(String hex, int... ids) {
        return IntStream.of(ids).boxed()
                .sorted(Comparator.comparingInt(id -> hex.indexOf(String.format("%08X", Integer.reverseBytes(id)))))
                .toList();
    }

    private static TemporaryStatManager tsm() {
        Char chr = mock(Char.class);
        when(chr.getTotalStat(BaseStat.buffTimeR)).thenReturn(FULL_BUFF_TIME_R);
        return new TemporaryStatManager(chr);
    }

    private static Option icon(int skillId, int ms) {
        Option icon = new Option(1, skillId, ms);
        icon.setInMillis(true);
        return icon;
    }

    @Test
    public void felTempestsIconIsListedFirst() {
        int[] ids = {Lethe.DOMINUS_FEL_TEMPEST, Lethe.BECKON_DREAD_KNIGHT, Lethe.BECKON_VARGR, Lethe.CHAINS_OF_COMMAND};
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(IndieBuffIcon, icon(Lethe.BECKON_VARGR, ICON_MS), true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon(Lethe.BECKON_DREAD_KNIGHT, ICON_MS), true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon(Lethe.CHAINS_OF_COMMAND, ICON_MS), true);
        tsm.putCharacterStatValue(IndieBuffIcon, new Option(1, Lethe.DOMINUS_FEL_TEMPEST, FEL_TEMPEST_SEC), false);
        assertEquals(idOrder(FEL_TEMPEST_SET, ids), idOrder(hex(WvsContext.temporaryStatSet(tsm)), ids));
        assertEquals(List.of(Lethe.DOMINUS_FEL_TEMPEST, Lethe.BECKON_DREAD_KNIGHT, Lethe.BECKON_VARGR,
                Lethe.CHAINS_OF_COMMAND), idOrder(FEL_TEMPEST_SET, ids));
    }

    @Test
    public void theDreadKnightsIconComesBeforeTheVargrs() {
        int[] ids = {Lethe.BECKON_DREAD_KNIGHT, Lethe.BECKON_VARGR};
        TemporaryStatManager tsm = tsm();
        tsm.putCharacterStatValue(IndieBuffIcon, icon(Lethe.BECKON_VARGR, ICON_MS), true);
        tsm.putCharacterStatValue(IndieBuffIcon, icon(Lethe.BECKON_DREAD_KNIGHT, ICON_MS), true);
        assertEquals(List.of(Lethe.BECKON_DREAD_KNIGHT, Lethe.BECKON_VARGR), idOrder(DREAD_KNIGHT_SET, ids));
        assertEquals(idOrder(DREAD_KNIGHT_SET, ids), idOrder(hex(WvsContext.temporaryStatSet(tsm)), ids));
    }

    @Test
    public void aResetEdictShowsNoCooldown() {
        assertEquals(DREAD_ADVANCE_RESET, hex(UserLocal.skillCooltimeSetM(Lethe.EDICT_DREAD_ADVANCE, 0)));
    }

    @Test
    public void fidelityResetsEdictsAtItsChance() {
        Util.random.setSeed(SEED);
        int resets = 0;
        for (int i = 0; i < CASTS; i++) {
            if (Lethe.fidelityResets(Lethe.EDICT_DREAD_ADVANCE, FIDELITY_PROP)) {
                resets++;
            }
            assertFalse(Lethe.fidelityResets(Lethe.EDICT_FEL_STORM, FIDELITY_PROP));
            assertFalse(Lethe.fidelityResets(Lethe.EDICT_RAMPAGE, 0));
        }
        int percent = resets * 100 / CASTS;
        assertTrue("reset " + percent + "%", Math.abs(percent - FIDELITY_PROP) <= PROP_SLACK);
    }

    @Test
    public void fidelitysChanceComesFromItsData() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
        assertEquals(FIDELITY_PROP, SkillData.getSkillInfoById(Lethe.FIDELITY).getValue(SkillStat.prop, FIDELITY_LEVEL));
    }

    @Test
    public void sallyOffCostsNoMp() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        Lethe lethe = new Lethe(chr);
        assertNotEquals(0, lethe.alterMpCon(SALLY_MP_CON, Lethe.SALLY, 1, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest));
        tsm.putCharacterStatValue(CharacterTemporaryStat.DemonMageScatter, new Option(1, Lethe.SALLY, 0), true);
        assertEquals(0, lethe.alterMpCon(SALLY_MP_CON, Lethe.SALLY, 1, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest));
    }
}
