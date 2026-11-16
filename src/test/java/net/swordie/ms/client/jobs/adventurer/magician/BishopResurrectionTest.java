package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.time;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.NotDamaged;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

public class BishopResurrectionTest {
    @Test
    public void theRevivedMemberIsInvincibleAndTheBishopIsNot() {
        Char caster = mock(Char.class);
        Char revived = mock(Char.class);
        TemporaryStatManager casterStats = mock(TemporaryStatManager.class);
        TemporaryStatManager revivedStats = mock(TemporaryStatManager.class);
        Field field = mock(Field.class);
        PartyMember member = mock(PartyMember.class);
        int skillId = Bishop.RESURRECTION;
        Skill skill = mock(Skill.class);
        when(skill.getCurrentLevel()).thenReturn(10);
        when(caster.getSkill(skillId)).thenReturn(skill);
        when(caster.getId()).thenReturn(1);
        when(caster.getField()).thenReturn(field);
        when(caster.getParty()).thenReturn(mock(Party.class));
        when(caster.getPosition()).thenReturn(new Position(0, 0));
        when(caster.isLeft()).thenReturn(true);
        when(caster.getTemporaryStatManager()).thenReturn(casterStats);
        when(caster.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        when(casterStats.getChr()).thenReturn(caster);
        when(revived.getId()).thenReturn(2);
        when(revived.getHP()).thenReturn(0);
        when(revived.getField()).thenReturn(field);
        when(revived.getTemporaryStatManager()).thenReturn(revivedStats);
        when(member.getChr()).thenReturn(revived);
        when(field.getPartyMembersInRect(eq(caster), any(Rect.class))).thenReturn(List.of(member));
        SkillInfo info = new SkillInfo();
        info.addRect(new Rect(-400, -350, 400, 250));
        info.setSkillStatInfo(Map.of(time, "3+d(x/2)"));
        Bishop bishop = new Bishop(caster);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(info);
            bishop.handleSkill(caster, casterStats, skillId, 10, null, null);
        }
        verify(revived).heal(anyInt(), eq(false), eq(true));
        verify(revivedStats).putCharacterStatValue(eq(NotDamaged), argThat(o -> o.tOption == 8 && o.rOption == skillId));
        verify(revivedStats).sendSetStatPacket();
        verify(casterStats, never()).putCharacterStatValue(eq(NotDamaged), any());
    }
}
