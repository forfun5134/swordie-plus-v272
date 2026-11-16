package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class PaladinCloseCombatTest {
    @Test
    public void closeCombatRollsTheStunPerEnemyAndSlowsEveryEnemyHit() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(Paladin.CLOSE_COMBAT);
        when(skill.getCurrentLevel()).thenReturn(9);
        when(chr.getSkill(Paladin.CLOSE_COMBAT)).thenReturn(skill);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(prop, "35+5*x", time, "1+u(x/4)", x, "-20", y, "6"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = Paladin.CLOSE_COMBAT;
        attack.slv = 9;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mobId = 7;
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class); var debuffs = mockStatic(DebuffUtil.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Paladin.CLOSE_COMBAT)).thenReturn(info);
            new Paladin(chr).handleAttack(client, attack);
            debuffs.verify(() -> DebuffUtil.applyDebuffOnMobs(eq(chr), eq(MobStat.Stun),
                    argThat(o -> o.nOption == 1 && o.tOption == 4), anyCollection(),
                    argThat(di -> di.ignoreBoss && di.proc == 80)));
            debuffs.verify(() -> DebuffUtil.applyDebuffOnMobs(eq(chr), eq(MobStat.Speed),
                    argThat(o -> o.nOption == -20 && o.tOption == 6), anyCollection()));
        }
    }
}
