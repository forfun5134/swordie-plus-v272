package net.swordie.ms.client.jobs.adventurer.magician;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.client.character.skills.SkillStat.x;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.BlessEnsenble;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

public class BishopBlessedEnsembleTest {
    @Test
    public void aBuffInAFullPartyGivesNoPartyCountFinalDamage() {
        Char chr = mock(Char.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        Party party = mock(Party.class);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(chr.getField()).thenReturn(mock(Field.class));
        when(chr.getSpecialNode()).thenReturn(mock(SpecialNode.class));
        when(tsm.getChr()).thenReturn(chr);
        when(chr.getParty()).thenReturn(party);
        when(party.getPartyMembersInField(chr)).thenReturn(List.of(chr, mock(Char.class), mock(Char.class)));
        Skill ensemble = mock(Skill.class);
        when(ensemble.getSkillId()).thenReturn(Bishop.BLESSED_HARMONY);
        when(ensemble.getCurrentLevel()).thenReturn(1);
        when(chr.hasSkill(Bishop.BLESSED_HARMONY)).thenReturn(true);
        when(chr.getSkill(Bishop.BLESSED_HARMONY)).thenReturn(ensemble);
        SkillInfo harmony = new SkillInfo();
        harmony.setSkillStatInfo(Map.of(x, "10"));
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(Bishop.BLESSED_HARMONY)).thenReturn(harmony);
            new Bishop(chr).handleSkill(chr, tsm, Bishop.DISPEL, 1, null, null);
        }
        verify(tsm, never()).putCharacterStatValue(eq(BlessEnsenble), any());
    }
}
