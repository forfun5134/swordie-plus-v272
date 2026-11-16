package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class ElquinesFreezeTest {
    @Test
    public void elquinesFreezesForItsSubTime() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(field);
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(IceLightning.ELQUINES);
        when(skill.getCurrentLevel()).thenReturn(30);
        when(chr.getSkill(IceLightning.ELQUINES)).thenReturn(skill);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(damage, "67+2*x", subTime, "8", s, "-15", v, "-75"));
        Mob mob = mock(Mob.class);
        MobTemporaryStat mts = mock(MobTemporaryStat.class);
        when(mob.getTemporaryStat()).thenReturn(mts);
        when(field.getLifeByObjectID(9)).thenReturn((Life) mob);
        AttackInfo attack = new AttackInfo();
        attack.skillId = IceLightning.ELQUINES;
        attack.slv = 30;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = 9;
        mai.mob = mob;
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(IceLightning.ELQUINES)).thenReturn(info);
            new IceLightning(chr).handleAttack(client, attack);
        }
        verify(mts).addStatOptionsAndBroadcast(eq(chr), eq(MobStat.Freeze), argThat(o -> o.tOption == 8));
    }
}
