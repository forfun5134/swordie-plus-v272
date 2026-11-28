package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.union.UnionRaid;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Dame Appropriation's "Enter the Legion Raid": as on GMS v272 every character of the account's Legion can go in,
 * also one that never did the Legion introduction (16013) itself.
 */
public class DameAppropriationRaidEntryTest {

    private static final int ENTER_RAID = 1;

    private static Char character(int legionLevel, int eligible) {
        Union union = mock(Union.class);
        when(union.getUnionLevel()).thenReturn(legionLevel);
        List<Char> members = new ArrayList<>();
        for (int i = 0; i < eligible; i++) {
            members.add(mock(Char.class));
        }
        when(union.getEligibleUnionChars()).thenReturn(members);
        Char chr = mock(Char.class);
        when(chr.getQuestManager()).thenReturn(mock(QuestManager.class));
        when(chr.getUnion()).thenReturn(union);
        when(chr.getUnionRaid()).thenReturn(mock(UnionRaid.class));
        return chr;
    }

    private static ScriptManagerImpl run(Char chr) {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        when(sm.sendNext(anyString())).thenReturn(ENTER_RAID);
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.execfile("scripts/npc/9010106.py");
        }
        return sm;
    }

    @Test
    public void aCharacterWithoutItsOwnIntroductionEntersTheRaid() {
        Char chr = character(600, 3);
        ScriptManagerImpl sm = run(chr);
        verify(sm, never()).sendSayOkay(anyString());
        verify(chr.getUnionRaid()).enter(chr);
    }

    @Test
    public void withoutALegionDameSaysComeBackLater() {
        Char chr = character(400, 3);
        ScriptManagerImpl sm = run(chr);
        verify(sm).sendSayOkay(anyString());
        verify(chr.getUnionRaid(), never()).enter(chr);
    }
}
