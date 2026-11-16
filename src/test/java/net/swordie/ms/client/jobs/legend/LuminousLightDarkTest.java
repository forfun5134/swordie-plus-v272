package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.Larkness;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.StackBuff;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Luminous's Light/Dark mode as GMS 271.5 sends it. The first light magic that hits opens Sunfire with n=2
 * (Luminous Skills.txt 14:32:10.685, Luminous Crossroads of Destiny.txt 16:11:55.123), an Equilibrium magic hit opens
 * nothing (Death Scythe, Luminous Skills.txt 14:31:55.069), the mode then holds through every light and dark hit (218
 * in Sunfire or Eclipse, no gauge since v.267) and turns to Eclipse with n=2 when Equilibrium ends (14:34:47.598). A hit
 * sends the mode, then Dark Crescendo, then the Self Recovery effect (41 of 41 hits with both procs). In Equilibrium a
 * hit of a skill on Equilibrium Liberation's skillList cuts Baptism of Light and Darkness's cooldown by its w seconds
 * (Skill.wz v272 27101009 skillList, 400021071 w 2; String.wz text, v.237 / v.263), Aether Conduit not per hit.
 */
public class LuminousLightDarkTest {

    private static final short LUMINOUS_4TH = 2712;
    private static final int MOB = 1;
    private static final int DARK_HITS = 50;
    private static final int EQUILIBRIUM_SEC = 30;
    private static final int BAPTISM_CUT_MS = 2000;

    private Char chr;
    private Luminous luminous;
    private TemporaryStatManager tsm;

    @Before
    public void aLuminousWithCrescendoAndSelfRecovery() {
        GameDataAssume.skills();
        chr = mock(Char.class);
        when(chr.getJob()).thenReturn(LUMINOUS_4TH);
        Set<Integer> known = Set.of(Luminous.DARK_CRESCENDO, Luminous.LUNAR_TIDE, Luminous.EQUILIBRIUM,
                Luminous.BAPTISM_OF_LIGHT_AND_DARKNESS);
        when(chr.hasSkill(anyInt())).thenAnswer(call -> known.contains((Integer) call.getArgument(0)));
        when(chr.getSkill(anyInt())).thenAnswer(call -> {
            Skill skill = mock(Skill.class);
            when(skill.getSkillId()).thenReturn(call.getArgument(0));
            when(skill.getCurrentLevel()).thenReturn(1);
            return skill;
        });
        when(chr.getSkillLevel(anyInt())).thenReturn(1);
        when(chr.getSkillStatValue(any(SkillStat.class), anyInt())).thenAnswer(call ->
                SkillData.getSkillInfoById(call.getArgument(1)).getValue(call.getArgument(0), 1));
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        luminous = new Luminous(chr);
        when(chr.getJobHandler()).thenReturn(luminous);
    }

    private List<Integer> hit(int skillId) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        MobAttackInfo mob = new MobAttackInfo();
        mob.mobId = MOB;
        attack.mobAttackInfo = new ArrayList<>(List.of(mob));
        clearInvocations(chr);
        try (MockedStatic<Util> util = mockStatic(Util.class, CALLS_REAL_METHODS)) {
            util.when(() -> Util.succeedProp(anyInt())).thenReturn(true);
            luminous.hitProcs(attack);
        }
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        List<Integer> procs = headers(OutHeader.TEMPORARY_STAT_SET, OutHeader.EFFECT);
        return sent.getAllValues().stream().map(OutPacket::getHeader).filter(procs::contains).toList();
    }

    private static List<Integer> headers(OutHeader... headers) {
        return Stream.of(headers).map(h -> (int) h.getValue()).toList();
    }

    private void assertMode(int reason) {
        Option mode = tsm.getOption(Larkness);
        Assert.assertEquals(2, mode.nOption);
        Assert.assertEquals(reason, mode.rOption);
    }

    @Test
    public void theFirstLightHitOpensSunfireThenCrescendoThenSelfRecovery() {
        List<Integer> sent = hit(Luminous.FLASH_SHOWER);
        assertMode(Luminous.SUNFIRE);
        Assert.assertTrue(tsm.hasStat(StackBuff));
        Assert.assertEquals(headers(OutHeader.TEMPORARY_STAT_SET, OutHeader.TEMPORARY_STAT_SET, OutHeader.EFFECT), sent);
    }

    @Test
    public void anEquilibriumMagicHitOpensNoMode() {
        List<Integer> sent = hit(Luminous.DEATH_SCYTHE);
        Assert.assertFalse(tsm.hasStat(Larkness));
        Assert.assertEquals(headers(OutHeader.TEMPORARY_STAT_SET, OutHeader.EFFECT), sent);
    }

    @Test
    public void darkHitsInSunfireKeepSunfire() {
        hit(Luminous.FLASH_SHOWER);
        for (int i = 0; i < DARK_HITS; i++) {
            hit(Luminous.APOCALYPSE);
        }
        assertMode(Luminous.SUNFIRE);
    }

    @Test
    public void equilibriumEndingAfterSunfireGoesToEclipse() {
        hit(Luminous.FLASH_SHOWER);
        luminous.getOutOfEquilibrium();
        assertMode(Luminous.ECLIPSE);
    }

    private void inEquilibrium() {
        tsm.putCharacterStatValue(Larkness, new Option(2, Luminous.EQUILIBRIUM2, EQUILIBRIUM_SEC));
    }

    @Test
    public void anEquilibriumSkillHitInEquilibriumCutsBaptism() {
        inEquilibrium();
        hit(Luminous.DEATH_SCYTHE);
        verify(chr).reduceSkillCoolTime(Luminous.BAPTISM_OF_LIGHT_AND_DARKNESS, BAPTISM_CUT_MS);
    }

    @Test
    public void noCutOutsideEquilibriumOrForAetherConduitOrLightMagic() {
        assertNoCut(Luminous.DEATH_SCYTHE);
        inEquilibrium();
        assertNoCut(Luminous.AETHER_CONDUIT_EQ);
        assertNoCut(Luminous.FLASH_SHOWER);
    }

    private void assertNoCut(int skillId) {
        hit(skillId);
        verify(chr, never()).reduceSkillCoolTime(anyInt(), anyInt());
    }
}
