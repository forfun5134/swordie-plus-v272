package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.blacklist.BlackListEntry;
import net.swordie.ms.client.blacklist.BlackListRequest;
import net.swordie.ms.client.blacklist.BlackListResult;
import net.swordie.ms.client.blacklist.BlackListTabType;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** v271's blacklist sender (0x1459F5650): tab, request (0 note, 2 add, 4 remove), name, then alias and note or a guild id. */
public class BlackListRequestTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int TARGET_ID = 4;
    private static final String TARGET = "Target";
    private static final String ALIAS = "Pest";

    private final List<Packet> sent = new ArrayList<>();
    private Char chr;

    @Before
    public void connect() {
        chr = WorldTestUtil.player(WorldType.Normal);
        chr.setId(7);
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setBlackListEntries(new ArrayList<>());
    }

    private void addTargetEntry() {
        chr.getAccount().addBlackListEntry(new BlackListEntry(BlackListTabType.Individual.ordinal(), TARGET, ALIAS,
                TARGET_ID, 0));
    }

    private static InPacket individual(BlackListRequest request, String name, String alias, String note) {
        OutPacket out = new OutPacket();
        out.encodeByte(BlackListTabType.Individual.ordinal());
        out.encodeByte(request.getVal());
        out.encodeString(name);
        out.encodeString(alias);
        out.encodeString(note);
        return new InPacket(out.getData());
    }

    private InPacket reply() {
        for (int i = sent.size() - 1; i >= 0; i--) {
            InPacket in = new InPacket(sent.get(i).getData());
            if (in.decodeShort() == OutHeader.BLACK_LIST.getValue()) {
                assertEquals(BlackListTabType.Individual.ordinal(), in.decodeByte());
                return in;
            }
        }
        fail("no BLACK_LIST reply was sent");
        return null;
    }

    @Test
    public void addingIsRequestTwo() {
        assertEquals(2, BlackListRequest.BlackListInsertRequest.getVal());

        BlackListHandler.blackList(chr, individual(BlackListRequest.BlackListInsertRequest, "Nobody", "", "a note"));

        assertEquals(BlackListResult.FailedRequest.getVal(), reply().decodeByte());
    }

    @Test
    public void removingIsRequestFourAndFindsTheEntryByTheAliasTheListShows() {
        assertEquals(4, BlackListRequest.BlackListDeleteRequest.getVal());
        addTargetEntry();

        BlackListHandler.blackList(chr, individual(BlackListRequest.BlackListDeleteRequest, ALIAS, ALIAS, ""));

        InPacket in = reply();
        assertEquals(BlackListResult.BlackListDeleteRequestDone.getVal(), in.decodeByte());
        assertEquals(TARGET, in.decodeString());
        assertEquals(ALIAS, in.decodeString());
        assertEquals(TARGET_ID, in.decodeInt());
        assertEquals("the int the client keys its list on", TARGET_ID, in.decodeInt());
        assertTrue(chr.getAccount().getBlackListEntries().isEmpty());
    }

    @Test
    public void editingANoteIsRefusedAndKeepsTheEntry() {
        assertEquals(0, BlackListRequest.BlackListUpdateRequest.getVal());
        addTargetEntry();

        BlackListHandler.blackList(chr, individual(BlackListRequest.BlackListUpdateRequest, TARGET, ALIAS, "a note"));

        assertEquals(BlackListResult.FailedRequest.getVal(), reply().decodeByte());
        assertEquals(1, chr.getAccount().getBlackListEntries().size());
    }
}
