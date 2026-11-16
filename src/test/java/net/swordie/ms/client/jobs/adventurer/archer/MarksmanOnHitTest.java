package net.swordie.ms.client.jobs.adventurer.archer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.MockedStatic;

import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.PowerTransferGauge;
import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class MarksmanOnHitTest {
    private Client client;
    private Char chr;
    private TemporaryStatManager tsm;
    private Marksman job;

    @Before
    public void setUp() {
        client = mock(Client.class);
        chr = mock(Char.class);
        tsm = mock(TemporaryStatManager.class);
        when(client.getChr()).thenReturn(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getMaxHP()).thenReturn(100_000);
        when(chr.getMaxMP()).thenReturn(10_000);
        for (int id : new int[]{Marksman.AGGRESSIVE_RESISTANCE, Marksman.MORTAL_BLOW_XBOW}) {
            Skill skill = mock(Skill.class);
            when(skill.getSkillId()).thenReturn(id);
            when(skill.getCurrentLevel()).thenReturn(10);
            when(chr.hasSkill(id)).thenReturn(true);
            when(chr.getSkill(id)).thenReturn(skill);
        }
        job = new Marksman(chr);
    }

    private MockedStatic<SkillData> skillData() {
        SkillInfo resistance = new SkillInfo();
        resistance.setSkillStatInfo(Map.of(x, "6*x", time, "8", y, "2*x", z, "5+6*x"));
        SkillInfo mortalBlow = new SkillInfo();
        mortalBlow.setSkillStatInfo(Map.of(x, "100", y, "2*x", z, "1"));
        MockedStatic<SkillData> skills = mockStatic(SkillData.class);
        skills.when(() -> SkillData.getSkillInfoById(Marksman.AGGRESSIVE_RESISTANCE)).thenReturn(resistance);
        skills.when(() -> SkillData.getSkillInfoById(Marksman.MORTAL_BLOW_XBOW)).thenReturn(mortalBlow);
        return skills;
    }

    private AttackInfo attack(long damage) {
        AttackInfo attack = new AttackInfo();
        attack.skillId = 1;
        if (damage > 0) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.damages = new long[]{damage};
            attack.mobAttackInfo.add(mai);
            attack.totalDamageDealt = damage;
        }
        return attack;
    }

    @Test
    public void aMissGivesNoBarrierAndNoMortalBlow() {
        try (var skills = skillData()) {
            job.handleAttack(client, attack(0));
        }
        verify(tsm, never()).putCharacterStatValue(eq(PowerTransferGauge), any());
        verify(chr, never()).heal(anyInt());
    }

    @Test
    public void everyHitReplacesTheBarrier() {
        try (var skills = skillData()) {
            job.handleAttack(client, attack(100_000));
            job.handleAttack(client, attack(50_000));
        }
        ArgumentCaptor<Option> barriers = ArgumentCaptor.forClass(Option.class);
        verify(tsm, times(2)).putCharacterStatValue(eq(PowerTransferGauge), barriers.capture());
        assertEquals(20_000, barriers.getAllValues().get(0).nOption);
        assertEquals(10_000, barriers.getAllValues().get(1).nOption);
        verify(chr, times(2)).heal(1000);
    }
}
