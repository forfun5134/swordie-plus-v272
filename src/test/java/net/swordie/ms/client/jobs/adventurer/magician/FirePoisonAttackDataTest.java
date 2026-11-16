package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.life.mob.skill.BurnedInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class FirePoisonAttackDataTest {
    private Char chr;
    private Client client;

    private MobTemporaryStat attack(int skillId, Map<net.swordie.ms.client.character.skills.SkillStat, String> stats, int burns) {
        client = mock(Client.class);
        chr = mock(Char.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getId()).thenReturn(5);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getField()).thenReturn(mock(Field.class));
        Skill skill = mock(Skill.class);
        when(skill.getSkillId()).thenReturn(skillId);
        when(skill.getCurrentLevel()).thenReturn(30);
        when(chr.getSkill(skillId)).thenReturn(skill);
        SkillInfo info = new SkillInfo();
        info.setSkillStatInfo(stats);
        AttackInfo attack = new AttackInfo();
        attack.skillId = skillId;
        attack.slv = 30;
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mock(Mob.class);
        mai.damages = new long[]{1};
        MobTemporaryStat mts = mock(MobTemporaryStat.class);
        Set<BurnedInfo> owned = new HashSet<>();
        for (int i = 0; i < burns; i++) {
            owned.add(mock(BurnedInfo.class));
        }
        when(mts.getBurnsFromOwner(5)).thenReturn(owned);
        when(mai.mob.getTemporaryStat()).thenReturn(mts);
        attack.mobAttackInfo.add(mai);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(info);
            new FirePoison(chr).handleAttack(client, attack);
        }
        return mts;
    }

    @Test
    public void flameSweepBurnsWithoutStunning() {
        MobTemporaryStat mts = attack(FirePoison.PARALYZE, Map.of(damage, "140+2*x", dot, "120+4*x", dotTime, "5",
                dotInterval, "1", time, "5", prop, "100"), 0);
        verify(mts, never()).addStatOptionsAndBroadcast(any(), eq(MobStat.Stun), any());
        verify(mts).createAndAddBurnedInfo(eq(chr), eq(FirePoison.PARALYZE), eq(30), eq(1), anyInt());
    }

    @Test
    public void mistEruptionCutsItsCooldownAtFiveDots() {
        attack(FirePoison.MIST_ERUPTION, Map.of(damage, "95+x", s, "5", s2, "2000", cooltime, "10"), 5);
        verify(chr).reduceSkillCoolTime(FirePoison.MIST_ERUPTION, 2000);
    }

    @Test
    public void mistEruptionKeepsItsCooldownBelowFiveDots() {
        attack(FirePoison.MIST_ERUPTION, Map.of(damage, "95+x", s, "5", s2, "2000", cooltime, "10"), 4);
        verify(chr, never()).reduceSkillCoolTime(eq(FirePoison.MIST_ERUPTION), anyInt());
    }

    private static int anyInt() {
        return org.mockito.ArgumentMatchers.anyInt();
    }
}
