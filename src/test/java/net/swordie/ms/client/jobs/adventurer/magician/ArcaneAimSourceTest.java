package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ArcaneAim;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class ArcaneAimSourceTest {
    @Test
    public void anIceLightningMagesArcaneAimStacksUnderItsOwnSkill() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        Skill aim = mock(Skill.class);
        when(aim.getSkillId()).thenReturn(IceLightning.ARCANE_AIM_IL);
        when(aim.getCurrentLevel()).thenReturn(30);
        when(chr.hasSkill(IceLightning.ARCANE_AIM_IL)).thenReturn(true);
        when(chr.getSkill(IceLightning.ARCANE_AIM_IL)).thenReturn(aim);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(Map.of(prop, "100", x, "2+d(x/5)", y, "5", ignoreMobpdpR, "5+u(x/2)", time, "5"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = 1;
        MobAttackInfo mai = new MobAttackInfo();
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(IceLightning.ARCANE_AIM_IL)).thenReturn(info);
            new Magician(chr).handleAttack(client, attack);
        }
        verify(tsm).putCharacterStatValue(eq(ArcaneAim), argThat(o -> o.rOption == IceLightning.ARCANE_AIM_IL && o.nOption == 1));
    }
}
