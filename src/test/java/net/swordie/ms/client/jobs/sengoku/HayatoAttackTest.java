package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Hayato's Battou draw and Afterimage Slash as Hayato 4th job skills.txt shows them: a draw's slash sets Akatsuki
 * before it resets the draw stance (13:12:34.415, every draw of the 271.5 logs); Afterimage Slash keeps the position
 * its attack reports (13:26:41.220: 63 FC 88 00 = (-925, 136) -> 8977507) and the return slash registers its strike
 * there once (13:26:41.739).
 */
public class HayatoAttackTest {

    private static final int AKATSUKI_FINAL_DAMAGE = 50;
    private static final int AKATSUKI_IGNORE_DEFENSE = 20;
    private static final int AFTERIMAGE_SECONDS = 5;
    private static final Position AFTERIMAGE_PLACE = new Position(-925, 136);
    private static final int AFTERIMAGE_PACKED = 8977507;
    private static final int HEXA_FULL_MOONS_RAGE_AKATSUKI_MS = 15000;

    private final List<OutPacket> sent = new ArrayList<>();
    private Char chr;
    private Client client;
    private TemporaryStatManager tsm;
    private Hayato hayato;
    private Field offsets;
    private Object savedOffsets;

    @Before
    @SuppressWarnings("unchecked")
    public void aHayato() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = offsets.get(null);
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        SkillInfo akatsuki = define(Hayato.AKATSUKI_SAMURAI, testOffsets);
        akatsuki.getSkillStatInfo().put(SkillStat.indiePMdR, String.valueOf(AKATSUKI_FINAL_DAMAGE));
        akatsuki.getSkillStatInfo().put(SkillStat.indieIgnoreMobpdpR, String.valueOf(AKATSUKI_IGNORE_DEFENSE));
        define(Hayato.CROSSING_DRAW, testOffsets);
        define(Hayato.HEXA_FULL_MOONS_RAGE, testOffsets);
        define(Hayato.AFTERIMAGE_SLASH, testOffsets).getSkillStatInfo().put(SkillStat.time, String.valueOf(AFTERIMAGE_SECONDS));
        offsets.set(null, testOffsets);

        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getJob()).thenReturn((short) 4112);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getSkillLevel(anyInt())).thenReturn(1);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        when(chr.applyMpCon(anyInt(), anyInt(), any(), any(), any())).thenReturn(true);
        doAnswer(i -> sent.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        hayato = new Hayato(chr);
    }

    private static SkillInfo define(int id, Map<Integer, Integer> testOffsets) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(id);
        si.setRootId(id / 10000);
        si.setMaxLevel(1);
        SkillData.getSkillInfos().put(id, si);
        testOffsets.put(id, 0);
        return si;
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        SkillData.getSkillInfos().remove(Hayato.AKATSUKI_SAMURAI);
        SkillData.getSkillInfos().remove(Hayato.CROSSING_DRAW);
        SkillData.getSkillInfos().remove(Hayato.HEXA_FULL_MOONS_RAGE);
        SkillData.getSkillInfos().remove(Hayato.AFTERIMAGE_SLASH);
    }

    private static AttackInfo attack(int skillId, Position chrPos) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        ai.slv = 1;
        ai.chrPos = chrPos;
        return ai;
    }

    private List<Integer> headersSince(int from) {
        List<Integer> headers = new ArrayList<>();
        for (OutPacket p : sent.subList(from, sent.size())) {
            if (p.getHeader() != OutHeader.STAT_CHANGED.getValue()) {
                headers.add(p.getHeader());
            }
        }
        return headers;
    }

    @Test
    public void aDrawSlashSetsAkatsukiBeforeItResetsTheDrawStance() {
        hayato.handleSkillPrepareStart(chr, Hayato.CROSSING_DRAW, new SkillUseInfo());
        assertNotNull(tsm.getOptByCTSAndSkill(IndieBuffIcon, Hayato.CROSSING_DRAW));
        int from = sent.size();

        hayato.handleAttack(client, attack(Hayato.CROSSING_DRAW, AFTERIMAGE_PLACE));

        assertEquals(List.of((int) OutHeader.TEMPORARY_STAT_SET.getValue(), (int) OutHeader.TEMPORARY_STAT_RESET.getValue()),
                headersSince(from));
        assertNotNull(tsm.getOptByCTSAndSkill(IndiePMdR, Hayato.AKATSUKI_SAMURAI));
        assertNull(tsm.getOptByCTSAndSkill(IndieBuffIcon, Hayato.CROSSING_DRAW));
    }

    @Test
    public void theAfterimageStaysWhereTheAttackSaysTheDashStarted() {
        hayato.handleAttack(client, attack(Hayato.AFTERIMAGE_SLASH, AFTERIMAGE_PLACE));

        assertEquals(AFTERIMAGE_PACKED, tsm.getOptByCTSAndSkill(IndieCalcDamageStat, Hayato.AFTERIMAGE_SLASH).nOption);
        assertEquals(AFTERIMAGE_PACKED, tsm.getOptByCTSAndSkill(IndieLoopEffect, Hayato.AFTERIMAGE_SLASH).nOption);
    }

    @Test
    public void theReturnSlashRegistersItsStrikeOnceItself() {
        hayato.handleAttack(client, attack(Hayato.AFTERIMAGE_SLASH, AFTERIMAGE_PLACE));
        int from = sent.size();

        hayato.handleAttack(client, attack(Hayato.AFTERIMAGE_SLASH_RETURN, new Position(0, 0)));

        assertEquals(List.of((int) OutHeader.REGISTER_EXTRA_SKILL.getValue(), (int) OutHeader.TEMPORARY_STAT_RESET.getValue()),
                headersSince(from));
        assertTrue(hayato.registersExtraSkills(Hayato.AFTERIMAGE_SLASH_RETURN));
        assertTrue(hayato.registersExtraSkills(Hayato.HEXA_AFTERIMAGE_SLASH_RETURN));
        assertNull(tsm.getOptByCTSAndSkill(IndieCalcDamageStat, Hayato.AFTERIMAGE_SLASH));
    }

    @Test
    public void theHexaFullMoonsRageDrawsLikeTheSkillItReplaces() {
        hayato.handleSkillPrepareStart(chr, Hayato.HEXA_FULL_MOONS_RAGE, new SkillUseInfo());

        verify(chr).setSkillCooldown(Hayato.FULL_MOONS_RAGE, 1);
        assertNotNull(tsm.getOptByCTSAndSkill(IndieBuffIcon, Hayato.HEXA_FULL_MOONS_RAGE));
        assertNotNull(tsm.getOptByCTSAndSkill(IndieAntiMagicShell, Hayato.HEXA_FULL_MOONS_RAGE));
        assertEquals(BypassCooldownCheckType.BypassCheckAndCooldown, hayato.canBypassCooldownCheck(
                Hayato.HEXA_FULL_MOONS_RAGE, new AttackInfo(), new SkillUseInfo(), SkillUseSource.AttackUseRequest));
        int from = sent.size();

        hayato.handleAttack(client, attack(Hayato.HEXA_FULL_MOONS_RAGE, AFTERIMAGE_PLACE));

        assertEquals(List.of((int) OutHeader.TEMPORARY_STAT_SET.getValue(), (int) OutHeader.TEMPORARY_STAT_RESET.getValue()),
                headersSince(from));
        assertEquals(HEXA_FULL_MOONS_RAGE_AKATSUKI_MS, tsm.getOptByCTSAndSkill(IndiePMdR, Hayato.AKATSUKI_SAMURAI).tOption);
        assertNull(tsm.getOptByCTSAndSkill(IndieBuffIcon, Hayato.HEXA_FULL_MOONS_RAGE));
    }

    @Test
    public void hexaSkillsUseTheCooldownOfTheSkillTheyReplace() {
        assertEquals(Hayato.AFTERIMAGE_SLASH, SkillConstants.getCorrectCooltimeSkillID(Hayato.HEXA_AFTERIMAGE_SLASH));
        assertEquals(Hayato.CRESCENT_MOON_CUT, SkillConstants.getCorrectCooltimeSkillID(Hayato.HEXA_CRESCENT_MOON_CUT));
        assertEquals(Hayato.SILENT_ARC, SkillConstants.getCorrectCooltimeSkillID(Hayato.HEXA_SILENT_ARC));
        assertEquals(Hayato.DARK_MOON_CUT, SkillConstants.getCorrectCooltimeSkillID(Hayato.HEXA_DARK_MOON_CUT_2));
        assertEquals(Hayato.FULL_MOONS_RAGE, SkillConstants.getCorrectCooltimeSkillID(Hayato.HEXA_FULL_MOONS_RAGE_2));
    }
}
