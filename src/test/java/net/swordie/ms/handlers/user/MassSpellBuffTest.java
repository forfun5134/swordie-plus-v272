package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.z;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.HolyMagicShell;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class MassSpellBuffTest {
    @Test
    public void magicShellHealsEachRecipientUsingTheirMaxHp() {
        Client client = mock(Client.class);
        Char caster = mock(Char.class);
        Char recipient = mock(Char.class);
        TemporaryStatManager casterStats = mock(TemporaryStatManager.class);
        TemporaryStatManager recipientStats = mock(TemporaryStatManager.class);
        Party party = mock(Party.class);
        PartyMember casterMember = mock(PartyMember.class);
        PartyMember recipientMember = mock(PartyMember.class);
        int skillId = Bishop.HOLY_MAGIC_SHELL;
        Skill skill = mock(Skill.class);
        when(skill.getCurrentLevel()).thenReturn(1);
        when(caster.getSkill(skillId)).thenReturn(skill);
        when(client.getChr()).thenReturn(caster);
        when(caster.getField()).thenReturn(mock(Field.class));
        when(caster.getParty()).thenReturn(party);
        when(caster.getTemporaryStatManager()).thenReturn(casterStats);
        SpecialNode node = mock(SpecialNode.class);
        when(caster.getSpecialNode()).thenReturn(node);
        when(recipient.getTemporaryStatManager()).thenReturn(recipientStats);
        when(casterStats.getChr()).thenReturn(caster);
        when(recipientStats.getChr()).thenReturn(recipient);
        when(caster.getMaxHP()).thenReturn(1000);
        when(recipient.getMaxHP()).thenReturn(2000);
        when(casterMember.getChr()).thenReturn(caster);
        when(recipientMember.getChr()).thenReturn(recipient);
        when(party.getOnlineMembers()).thenReturn(List.of(casterMember, recipientMember));
        when(caster.isInSameField(any(Char.class))).thenReturn(true);
        when(caster.getPosition()).thenReturn(new Position(0, 0));
        when(recipient.getPosition()).thenReturn(new Position(0, 0));
        when(caster.payForSkill(eq(skillId), eq(1), any(), any(), eq(SkillUseSource.SkillUseRequest)))
                .thenReturn(true);
        Rect range = new Rect(-100, -100, 100, 100);
        when(caster.getRectAround(range)).thenReturn(range);
        Bishop bishop = new Bishop(caster);
        when(caster.getJobHandler()).thenReturn(bishop);
        SkillInfo info = new SkillInfo();
        info.setMassSpell(true);
        info.addRect(range);
        info.setSkillStatInfo(Map.of(z, "50"));
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(info);
            SkillHandler.useSkill(client, caster, null, skillId, 1, new SkillUseInfo());
        }
        verify(caster).heal(500);
        verify(recipient).heal(1000);
        verify(node).onSkillUse(caster);
        verify(casterStats).putCharacterStatValue(eq(HolyMagicShell), any());
        verify(recipientStats).putCharacterStatValue(eq(HolyMagicShell), any());
    }
}
