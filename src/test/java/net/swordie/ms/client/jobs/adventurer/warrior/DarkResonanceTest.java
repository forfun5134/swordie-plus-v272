package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class DarkResonanceTest {
    private Char chr;
    private TemporaryStatManager tsm;
    private Field field;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        tsm = mock(TemporaryStatManager.class);
        field = mock(Field.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(field);
        when(chr.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        when(tsm.getChr()).thenReturn(chr);
        when(chr.getMaxHP()).thenReturn(50_000);
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(DarkKnight.DARK_RESONANCE);
        when(skill.getCurrentLevel()).thenReturn(30);
        when(chr.getSkill(DarkKnight.DARK_RESONANCE)).thenReturn(skill);
        when(chr.hasSkill(DarkKnight.DARK_RESONANCE)).thenReturn(true);
        when(chr.getSkillLevel(DarkKnight.DARK_RESONANCE)).thenReturn(30);
    }

    private MockedStatic<SkillData> skillData() {
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(x, "u(x/3)", y, "10+3*x", time, "15+d(x/2)", indieBDR, "u(x/3)+5",
                t, "0.35", v, "2+d(x/5)", cooltime, "70"));
        info.putSkillList(1, List.of(DarkKnight.GUNGNIR_DESCENT));
        MockedStatic<SkillData> skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(DarkKnight.DARK_RESONANCE)).thenReturn(info);
        skills.when(() -> SkillData.getSkillDeepCopyById(DarkKnight.DARK_RESONANCE)).thenReturn(mock(Skill.class));
        return skills;
    }

    @Test
    public void castsWithoutTheEvilEyeAndGivesItsFinalDamage() {
        try (var skills = skillData()) {
            new DarkKnight(chr).handleSkill(chr, tsm, DarkKnight.DARK_RESONANCE, 30, null, null);
        }
        verify(tsm).putCharacterStatValue(eq(IndiePMdR), argThat(o -> o.nOption == 8 && o.tOption == 30));
        verify(tsm).putCharacterStatValue(eq(IndieBDR), argThat(o -> o.nOption == 15));
        verify(tsm).putCharacterStatValue(eq(IndieIgnoreMobpdpR), argThat(o -> o.nOption == 10));
        verify(chr).heal(50_000);
        verify(field, never()).removeLife(anyInt());
    }

    @Test
    public void aListedDirectAttackThatHitsCutsTheCooldown() {
        when(chr.hasSkillOnCooldown(DarkKnight.DARK_RESONANCE)).thenReturn(true);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        AttackInfo listed = new AttackInfo();
        listed.skillId = DarkKnight.GUNGNIR_DESCENT;
        MobAttackInfo mai = new MobAttackInfo();
        mai.damages = new long[]{1};
        listed.mobAttackInfo.add(mai);
        AttackInfo other = new AttackInfo();
        other.skillId = DarkKnight.SPEAR_SWEEP + 1;
        other.mobAttackInfo.add(mai);
        try (var skills = skillData()) {
            DarkKnight job = new DarkKnight(chr);
            job.handleAttack(client, listed);
            job.handleAttack(client, other);
        }
        verify(chr, times(1)).reduceSkillCoolTime(DarkKnight.DARK_RESONANCE, 350);
    }
}
