package net.swordie.ms.client.jobs.adventurer.magician;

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

public class BishopBahamutTest {
    @Test
    public void bahamutsAttackLeavesNoHolyWeaknessOnEnemies() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(Bishop.BAHAMUT);
        when(skill.getCurrentLevel()).thenReturn(30);
        when(chr.getSkill(Bishop.BAHAMUT)).thenReturn(skill);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(damage, "110+3*x", time, "200+80*d(x/4)"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = Bishop.BAHAMUT;
        MobAttackInfo mai = new MobAttackInfo();
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class); var debuffs = mockStatic(DebuffUtil.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Bishop.BAHAMUT)).thenReturn(info);
            new Bishop(chr).handleAttack(client, attack);
            debuffs.verify(() -> DebuffUtil.applyDebuffOnMobs(any(), eq(MobStat.BahamutLightElemAddDam), any(), anyCollection()),
                    never());
        }
    }
}
