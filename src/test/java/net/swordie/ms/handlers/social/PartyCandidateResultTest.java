package net.swordie.ms.handlers.social;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.util.Set;

import static org.junit.Assert.*;

/** Party search's list, read as the v271 client reads it (0x14230D080); a misread closes the searcher's client. */
public class PartyCandidateResultTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    @Test
    public void theListReadsAsTheClientReadsIt() {
        Char leader = WorldTestUtil.player(WorldType.Normal);
        leader.setId(7);
        Party party = Party.createNewParty(true, false, "QA party", leader.getWorld());
        party.addPartyMember(leader);

        var in = new InPacket(WvsContext.partyCandidateResult(Set.of(party)).getData());
        assertEquals(OutHeader.PARTY_CANDIDATE_RESULT.getValue(), in.decodeShort());
        assertEquals(1, in.decodeByte());
        assertEquals(party.getId(), in.decodeInt());
        assertEquals(leader.getName(), in.decodeString());
        in.decodeInt(); // average level
        assertEquals(1, in.decodeByte());
        assertEquals("QA party", in.decodeString());
        in.decodeLong();
        in.decodeByte(); // one more byte the client keeps with the party
        assertEquals(1, in.decodeByte()); // members
        assertEquals(7, in.decodeInt());
        assertEquals(leader.getName(), in.decodeString());
        in.decodeShort();
        in.decodeShort();
        in.decodeInt();
        in.decodeByte();
        in.decodeByte();
        in.decodeLong();
        assertEquals(0, in.getUnreadAmount());
    }
}
