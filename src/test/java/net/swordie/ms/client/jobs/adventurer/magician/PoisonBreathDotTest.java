package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static org.mockito.Mockito.*;

public class PoisonBreathDotTest {
    @Test
    public void everyHitEnemyGetsTheDotThoughTheDataHasNoProp() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(FirePoison.POISON_BREATH);
        when(skill.getCurrentLevel()).thenReturn(10);
        when(chr.getSkill(FirePoison.POISON_BREATH)).thenReturn(skill);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(damage, "130+5*x", dot, "30+3*x", dotInterval, "1", dotTime, "5+d(x/2)"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = FirePoison.POISON_BREATH;
        attack.slv = 10;
        MobTemporaryStat first = mock(MobTemporaryStat.class);
        MobTemporaryStat second = mock(MobTemporaryStat.class);
        for (MobTemporaryStat mts : new MobTemporaryStat[]{first, second}) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.mob = mock(Mob.class);
            mai.damages = new long[]{1};
            when(mai.mob.getTemporaryStat()).thenReturn(mts);
            attack.mobAttackInfo.add(mai);
        }
        FirePoison job = new FirePoison(chr);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(FirePoison.POISON_BREATH)).thenReturn(info);
            job.handleAttack(client, attack);
        }
        verify(first).createAndAddBurnedInfo(chr, FirePoison.POISON_BREATH, 10);
        verify(second).createAndAddBurnedInfo(chr, FirePoison.POISON_BREATH, 10);
    }
}
