package net.swordie.ms.client.character.damage;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.SkillData;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.damage;
import static net.swordie.ms.client.character.skills.SkillStat.damPlus;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.*;

public class SkillDamagePointsTest {
    @Test
    public void linkedPassiveAddsPointsAtItsOwnLevel() {
        int attackId = 3121020;
        int passiveId = 3120046;
        Char chr = mock(Char.class);
        when(chr.hasSkill(passiveId)).thenReturn(true);
        when(chr.getSkillLevel(passiveId)).thenReturn(2);
        SkillInfo attackInfo = new SkillInfo();
        attackInfo.setSkillStatInfo(Map.of(damage, "300"));
        attackInfo.addPsdSkillsOrigin(passiveId);
        SkillInfo passive = new SkillInfo();
        passive.setSkillStatInfo(Map.of(damPlus, "10*x"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = attackId;
        attack.slv = 1;
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(attackId)).thenReturn(attackInfo);
            skills.when(() -> SkillData.getSkillInfoById(passiveId)).thenReturn(passive);
            assertEquals(320, new DamageCalc(chr, 0, 0, 0).getTotalSkillDamage(attack));
        }
    }
}
