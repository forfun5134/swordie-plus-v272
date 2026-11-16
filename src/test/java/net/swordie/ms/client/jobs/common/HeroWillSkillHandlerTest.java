package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.archer.Marksman;
import net.swordie.ms.loaders.SkillData;
import org.junit.Test;

import static org.mockito.Mockito.*;

public class HeroWillSkillHandlerTest {
    @Test
    public void heroesWillGrantsThreeSecondsButPainKillerUsesItsOwnBuff() {
        int heroesWill = 1121011;
        Char chr = mock(Char.class);
        Skill skill = mock(Skill.class);
        TemporaryStatManager stats = mock(TemporaryStatManager.class);
        when(chr.getSkill(heroesWill)).thenReturn(skill);
        when(chr.getSkill(Marksman.PAIN_KILLER)).thenReturn(skill);
        HeroWillSkillHandler handler = new HeroWillSkillHandler(chr);
        SkillInfo info = new SkillInfo();
        info.setInfoType(35);
        try (var data = mockStatic(SkillData.class)) {
            data.when(() -> SkillData.getSkillInfoById(heroesWill)).thenReturn(info);
            data.when(() -> SkillData.getSkillInfoById(Marksman.PAIN_KILLER)).thenReturn(info);
            handler.handleSkill(chr, stats, heroesWill, 1, null, null);
            handler.handleSkill(chr, stats, Marksman.PAIN_KILLER, 1, null, null);
        }
        verify(chr).startWillImmunity(3);
        verify(stats).removeAllDebuffs();
    }
}
