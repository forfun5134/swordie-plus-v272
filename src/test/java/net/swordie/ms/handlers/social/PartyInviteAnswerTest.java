package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** v271 answers a party invite with type 49, a code (0 shown, 4 declined, 5 accepted) and the inviting leader's id. */
public class PartyInviteAnswerTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int LEADER = 7;
    private static final int INVITED = 4;

    private static void connect(Char chr, List<Packet> sent) {
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union()); // the joined members' HP bars read the total stats
        chr.setOnline(true);
    }

    private static InPacket answer(int code, int leaderId) {
        return new InPacket(ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN)
                .put((byte) 49).putInt(code).putInt(leaderId).array());
    }

    private Party partyInviting(Char leader, Char invited) {
        Party party = Party.createNewParty(true, false, "QA", leader.getWorld());
        party.addPartyMember(leader);
        party.addPendingInvite(invited.getId());
        return party;
    }

    @Test
    public void acceptingJoinsTheInvitingLeadersParty() {
        Char leader = WorldTestUtil.player(WorldType.Normal);
        leader.setId(LEADER);
        Char invited = WorldTestUtil.player(leader.getWorld());
        invited.setId(INVITED);
        List<Packet> toLeader = new ArrayList<>();
        List<Packet> toInvited = new ArrayList<>();
        connect(leader, toLeader);
        connect(invited, toInvited);
        Party party = partyInviting(leader, invited);
        toLeader.clear();

        PartyHandler.handlePartyResult(invited.getClient(), answer(0, LEADER));
        assertNull(invited.getParty());
        PartyHandler.handlePartyResult(invited.getClient(), answer(5, LEADER));

        assertSame(party, invited.getParty());
        assertNotNull(party.getPartyMemberByID(INVITED));
        var join = new InPacket(WvsContext.partyResult(PartyResult.joinParty(party, invited.getName())).getData());
        join.decodeShort();
        byte joinType = join.decodeByte();
        assertEquals(1, notices(toLeader, joinType));
        assertEquals(1, notices(toInvited, joinType));
    }

    private static long notices(List<Packet> sent, byte type) {
        return sent.stream().map(p -> new InPacket(p.getData()))
                .filter(in -> in.decodeShort() == OutHeader.PARTY_RESULT.getValue() && in.decodeByte() == type)
                .count();
    }

    @Test
    public void decliningUsesUpTheInvite() {
        Char leader = WorldTestUtil.player(WorldType.Normal);
        leader.setId(LEADER);
        Char invited = WorldTestUtil.player(leader.getWorld());
        invited.setId(INVITED);
        connect(leader, new ArrayList<>());
        connect(invited, new ArrayList<>());
        Party party = partyInviting(leader, invited);

        PartyHandler.handlePartyResult(invited.getClient(), answer(4, LEADER));
        PartyHandler.handlePartyResult(invited.getClient(), answer(5, LEADER));

        assertNull(invited.getParty());
        assertFalse(party.consumeInvite(INVITED));
    }
}
