package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.anticheat.OffenseManager;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.HologramSkills;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class MassSpellAttackTest {
    @Test
    public void partyEffectsDoNotReplayTheAttack() {
        Client client = mock(Client.class);
        Char caster = mock(Char.class);
        Char first = mock(Char.class);
        Char second = mock(Char.class);
        Char outside = mock(Char.class);
        Party party = mock(Party.class);
        Job job = mock(Job.class);
        Field field = mock(Field.class, RETURNS_DEEP_STUBS);
        when(client.getChr()).thenReturn(caster);
        when(caster.getJobHandler()).thenReturn(job);
        when(caster.getField()).thenReturn(field);
        when(caster.getParty()).thenReturn(party);
        when(caster.getOffenseManager()).thenReturn(mock(OffenseManager.class));
        when(caster.getHologramSkills()).thenReturn(mock(HologramSkills.class));
        when(party.getPartyMembersInField(caster)).thenReturn(List.of(caster, first, second, outside));

        Rect range = new Rect(-100, -100, 100, 100);
        for (Char member : List.of(caster, first, second)) {
            when(member.getPosition()).thenReturn(new Position(0, 0));
        }
        when(outside.getPosition()).thenReturn(new Position(200, 0));
        when(caster.getRectAround(range)).thenReturn(range);

        AttackInfo attack = new AttackInfo();
        attack.skillId = Bishop.ANGELIC_WRATH;
        attack.slv = 1;
        when(caster.payForSkill(attack.skillId, attack.slv, attack, attack.sui, SkillUseSource.AttackUseRequest))
                .thenReturn(true);
        SkillInfo info = new SkillInfo();
        info.setMassSpell(true);
        info.addRect(range);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(attack.skillId)).thenReturn(info);
            AttackHandler.attackAs(client, attack);
        }

        verify(job).handleAttack(client, attack);
        verify(job).afterAttackDamage(client, attack);
        verify(first).write(any(OutPacket.class));
        verify(second).write(any(OutPacket.class));
        verify(outside, never()).write(any(OutPacket.class));
        verify(field).broadcastPacket(any(), eq(first));
        verify(field).broadcastPacket(any(), eq(second));
    }
}
