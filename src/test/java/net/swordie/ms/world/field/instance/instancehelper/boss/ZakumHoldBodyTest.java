package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.skill.MobSkill;
import org.junit.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Mob.wz 8800022 (Easy), 8800002 (Normal) and 8800102 (Chaos) all list Summon 201 level 162 (Fury's Flame 8800117,
 * MobSkill 201/162 interval 60) as skill/1, so every difficulty's body keeps it while the arms are up.
 */
public class ZakumHoldBodyTest {

    private static MobSkill skill(int id, int level) {
        MobSkill ms = new MobSkill();
        ms.setSkillID(id);
        ms.setLevel(level);
        return ms;
    }

    @Test
    public void everyBodyKeepsFurysFlame() {
        MobSkill fire = skill(ZakumInstanceHelper.FURY_FLAME_SUMMON, ZakumInstanceHelper.FURY_FLAME_SUMMON_LEVEL);
        MobSkill teleport = skill(170, 1);
        for (int body : new int[]{8800022, 8800002, 8800102}) {
            Mob mob = Mockito.mock(Mob.class);
            when(mob.getTemplateId()).thenReturn(body);
            when(mob.getSkills()).thenReturn(List.of(fire, teleport));
            when(mob.getSkillByMobSkillInfo(ZakumInstanceHelper.FURY_FLAME_SUMMON,
                    ZakumInstanceHelper.FURY_FLAME_SUMMON_LEVEL)).thenReturn(fire);
            ZakumInstanceHelper.holdBody(mob);
            verify(mob).setBlockAttack(true);
            verify(mob).addBlockedSkill(teleport);
            verify(mob).removeBlockedSkill(fire);
        }
    }
}
