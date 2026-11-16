package net.swordie.ms.client.jobs.adventurer.pirate;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class CorsairAggressiveStanceTest {
    @Test
    public void everyLandedAttackGivesOrRefreshesTheDamageBuff() {
        Client client = mock(Client.class);
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.hasSkill(Corsair.PIRATE_REVENGE_SAIR)).thenReturn(true);
        when(chr.getSkillLevel(Corsair.PIRATE_REVENGE_SAIR)).thenReturn(10);
        SkillInfo stance = new SkillInfo();
        stance.setSkillStatInfo(Map.of(indieDamR, "5+x", time, "10", ignoreMobDamR, "5+x"));
        AttackInfo attack = new AttackInfo();
        attack.skillId = 1;
        MobAttackInfo mai = new MobAttackInfo();
        mai.damages = new long[]{1};
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Corsair.PIRATE_REVENGE_SAIR)).thenReturn(stance);
            Corsair job = new Corsair(chr);
            job.handleAttack(client, attack);
            job.handleAttack(client, attack);
            job.handleAttack(client, new AttackInfo());
        }
        verify(tsm, times(2)).putCharacterStatValue(eq(IndieDamR),
                argThat(o -> o.nOption == 15 && o.tOption == 10 && o.rOption == Corsair.PIRATE_REVENGE_SAIR));
    }
}
