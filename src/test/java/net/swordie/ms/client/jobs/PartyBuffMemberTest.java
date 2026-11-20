package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.jobs.adventurer.archer.Pathfinder;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.client.jobs.jianghu.Lynn;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * A party skill runs the caster's job handler once per member in range, with that member's stats
 * (SkillHandler.applySkill): the member gets the buff, the caster pays and spawns once.
 */
public class PartyBuffMemberTest {

    private static final int CASTER_ID = 1;
    private static final int MEMBER_ID = 2;
    private static final int SLV = 30;

    private Char caster;
    private TemporaryStatManager casterTsm;
    private Char member;
    private TemporaryStatManager memberTsm;

    @Before
    public void aCasterAndAPartyMemberInRange() {
        caster = mock(Char.class);
        casterTsm = mock(TemporaryStatManager.class);
        when(caster.getId()).thenReturn(CASTER_ID);
        when(caster.getTemporaryStatManager()).thenReturn(casterTsm);
        when(caster.getField()).thenReturn(mock(Field.class));
        when(caster.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        when(casterTsm.getChr()).thenReturn(caster);

        member = mock(Char.class);
        memberTsm = mock(TemporaryStatManager.class);
        when(member.getId()).thenReturn(MEMBER_ID);
        when(member.getTemporaryStatManager()).thenReturn(memberTsm);
        when(memberTsm.getChr()).thenReturn(member);
    }

    private void learned(int skillId) {
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(skillId);
        when(skill.getCurrentLevel()).thenReturn(SLV);
        when(caster.getSkill(skillId)).thenReturn(skill);
        when(caster.hasSkill(skillId)).thenReturn(true);
        when(caster.getSkillLevel(skillId)).thenReturn(SLV);
    }

    private static MockedStatic<SkillData> skillData(int skillId, Map<net.swordie.ms.client.character.skills.SkillStat, String> stats) {
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(stats);
        MockedStatic<SkillData> skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(info);
        return skills;
    }

    private static Option auraOf(int ownerId, int skillId) {
        Option o = new Option(SLV, skillId, 0);
        o.xOption = ownerId;
        return o;
    }

    @Test
    public void obsidianBarrierShieldsTheMemberAndTheCasterPaysOnce() {
        learned(Pathfinder.OBSIDIAN_BARRIER_NONE);
        Pathfinder job = new Pathfinder(caster);
        try (var skills = skillData(Pathfinder.OBSIDIAN_BARRIER_NONE, Map.of(x, "20", time, "30"))) {
            job.handleSkill(caster, memberTsm, Pathfinder.OBSIDIAN_BARRIER_DELUGE, SLV, null, new SkillUseInfo());
            verify(memberTsm).putCharacterStatValue(eq(DamAbsorbShield), argThat(o -> o.nOption == 20));
            verify(caster, never()).setSkillCooldown(anyInt(), anyInt());

            job.handleSkill(caster, casterTsm, Pathfinder.OBSIDIAN_BARRIER_DELUGE, SLV, null, new SkillUseInfo());
        }
        verify(caster, times(1)).setSkillCooldown(Pathfinder.OBSIDIAN_BARRIER_NONE, SLV);
    }

    @Test
    public void natureProvidenceGoesToTheMemberItReaches() {
        try (var skills = skillData(Lynn.NATURE_PROVIDENCE, Map.of(indieIgnoreMobpdpR, "15", time, "180"))) {
            new Lynn(caster).handleSkill(caster, memberTsm, Lynn.NATURE_PROVIDENCE, SLV, null, new SkillUseInfo());
        }
        verify(memberTsm).putCharacterStatValue(eq(IndieIgnoreMobpdpR), argThat(o -> o.nOption == 15 && o.tOption == 180));
        verify(casterTsm, never()).putCharacterStatValue(eq(IndieIgnoreMobpdpR), any());
    }

    @Test
    public void castingAnAuraAgainTakesTheCastersAuraOffTheMember() {
        learned(BattleMage.BLUE_AURA);
        when(memberTsm.hasStat(BlueAura)).thenReturn(true);
        when(memberTsm.getOption(BlueAura)).thenReturn(auraOf(CASTER_ID, BattleMage.BLUE_AURA));
        try (var skills = skillData(BattleMage.BLUE_AURA, Map.of(indieAsrR, "10"))) {
            new BattleMage(caster).handleSkill(caster, memberTsm, BattleMage.BLUE_AURA, SLV, null, new SkillUseInfo());
        }
        verify(memberTsm).removeStatsBySkill(BattleMage.BLUE_AURA);
        verify(memberTsm, never()).putCharacterStatValue(eq(BlueAura), any());
    }

    @Test
    public void switchingAurasTakesTheOldAuraOffTheMember() {
        learned(BattleMage.BLUE_AURA);
        when(memberTsm.hasStatBySkillId(BattleMage.HASTY_AURA)).thenReturn(true);
        try (var skills = skillData(BattleMage.BLUE_AURA, Map.of(indieAsrR, "10"))) {
            new BattleMage(caster).handleSkill(caster, memberTsm, BattleMage.BLUE_AURA, SLV, null, new SkillUseInfo());
        }
        verify(memberTsm).removeStatsBySkill(BattleMage.HASTY_AURA);
        verify(memberTsm).putCharacterStatValue(eq(BlueAura), argThat(o -> o.xOption == CASTER_ID));
        verify(casterTsm, never()).removeStatsBySkill(anyInt());
    }

    @Test
    public void absoluteZeroAuraCastAgainTakesItOffTheMember() {
        learned(IceLightning.ABSOLUTE_ZERO_AURA);
        when(memberTsm.hasStat(IceAura)).thenReturn(true);
        when(memberTsm.getOption(IceAura)).thenReturn(auraOf(CASTER_ID, IceLightning.ABSOLUTE_ZERO_AURA));
        try (var skills = skillData(IceLightning.ABSOLUTE_ZERO_AURA, Map.of(z, "10"))) {
            new IceLightning(caster).handleSkill(caster, memberTsm, IceLightning.ABSOLUTE_ZERO_AURA, SLV, null,
                    new SkillUseInfo());
        }
        verify(memberTsm).removeStatsBySkill(IceLightning.ABSOLUTE_ZERO_AURA);
        verify(memberTsm, never()).putCharacterStatValue(eq(IceAura), any());
    }
}
