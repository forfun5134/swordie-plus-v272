package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.FieldOption;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A toggle cast again at login goes the way its key press does, minus the cost and the cast effect. */
public class ToggleRestoreCastTest {
    private static final int TOWN = 100000000;
    private static final int SILHOUETTE_MIRAGE = 400031053;
    private static final int HEXA_SILHOUETTE_MIRAGE = 500061016;
    private static final int LEVEL = 7;
    private static final int HASTY_AURA = 32001016;

    private Char chr;
    private Job job;
    private TemporaryStatManager tsm;
    private Field field;
    private FieldInfo info;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        job = mock(Job.class);
        tsm = mock(TemporaryStatManager.class);
        field = mock(Field.class);
        info = mock(FieldInfo.class);
        when(field.getId()).thenReturn(TOWN);
        when(field.getInfo()).thenReturn(info);
        when(chr.getField()).thenReturn(field);
        when(chr.getJobHandler()).thenReturn(job);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
    }

    @Test
    public void aFieldThatForbidsSkillsCastsNothing() {
        when(info.getFieldLimit()).thenReturn(FieldOption.SkillLimit.getVal());

        assertFalse(SkillHandler.castToggleAtLogin(chr, SILHOUETTE_MIRAGE, LEVEL, 1));
        verify(job, never()).handleSkill(any(), any(), anyInt(), anyInt(), any(), any());
    }

    @Test
    public void aHexaBoostRunsAsItsBaseSkillWithTheBaseLevelAndNoCostOrEffect() {
        when(chr.hasSkill(SILHOUETTE_MIRAGE)).thenReturn(true);
        when(chr.getSkillLevel(SILHOUETTE_MIRAGE)).thenReturn(LEVEL);

        assertTrue(SkillHandler.castToggleAtLogin(chr, HEXA_SILHOUETTE_MIRAGE, 1, 1));

        verify(job).handleSkill(eq(chr), eq(tsm), eq(SILHOUETTE_MIRAGE), eq(LEVEL), any(), any());
        verify(chr, never()).payForSkill(anyInt(), anyInt(), any(), any(), any());
        verify(field, never()).broadcastPacket(any(OutPacket.class), any(Char.class));
    }

    @Test
    public void aPartySkillReachesThePartyAsAKeyPressDoes() {
        int skillId = HASTY_AURA;
        Char member = mock(Char.class);
        TemporaryStatManager memberStats = mock(TemporaryStatManager.class);
        when(member.getTemporaryStatManager()).thenReturn(memberStats);
        when(member.getPosition()).thenReturn(new Position(0, 0));
        Party party = mock(Party.class);
        PartyMember self = mock(PartyMember.class);
        PartyMember other = mock(PartyMember.class);
        when(self.getChr()).thenReturn(chr);
        when(other.getChr()).thenReturn(member);
        when(party.getOnlineMembers()).thenReturn(List.of(self, other));
        when(chr.getParty()).thenReturn(party);
        when(chr.isInSameField(any(Char.class))).thenReturn(true);
        when(chr.getPosition()).thenReturn(new Position(0, 0));
        Rect range = new Rect(-100, -100, 100, 100);
        when(chr.getRectAround(range)).thenReturn(range);
        SkillInfo si = new SkillInfo();
        si.setMassSpell(true);
        si.addRect(range);
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(skillId)).thenReturn(si);
            assertTrue(SkillHandler.castToggleAtLogin(chr, skillId, 1, 1));
        }

        verify(job).handleSkill(eq(chr), eq(tsm), eq(skillId), eq(1), any(), any());
        verify(job).handleSkill(eq(chr), eq(memberStats), eq(skillId), eq(1), any(), any());
    }
}
