package net.swordie.ms.world.field.instance.instancehelper.pq;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.party.Party;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The party quests' shared entry check, as each quest asked it. */
public class PartyQuestEntryTest {

    private static final int LEADER = 1;

    private static Char leader(Party party, int level) {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(LEADER);
        when(chr.getParty()).thenReturn(party);
        when(chr.getLevel()).thenReturn((short) level);
        when(chr.getName()).thenReturn("Lead");
        return chr;
    }

    @Test
    public void noPartyAndNotTheLeaderAreRefused() {
        assertEquals("Please make a party first (you can go alone in a party of 1).",
                PartyQuestRecords.entryBlocker(leader(null, 50), 1, 6, 10, "pq", 10));
        Party party = mock(Party.class);
        when(party.getPartyLeaderID()).thenReturn(LEADER + 1);
        assertEquals("Please have your party leader talk to me.",
                PartyQuestRecords.entryBlocker(leader(party, 50), 1, 6, 10, "pq", 10));
    }

    @Test
    public void tooFewOrTooLowAreRefused() {
        Party party = mock(Party.class);
        when(party.getPartyLeaderID()).thenReturn(LEADER);
        Char lead = leader(party, 5);
        when(party.getPartyMembersInField(lead)).thenReturn(List.of(lead));
        assertEquals("You need 2 to 6 party members here.", PartyQuestRecords.entryBlocker(lead, 2, 6, 10, "pq", 10));
        assertEquals("Lead must be at least level 10 to enter.",
                PartyQuestRecords.entryBlocker(lead, 1, 6, 10, "pq", 10));
    }
}
