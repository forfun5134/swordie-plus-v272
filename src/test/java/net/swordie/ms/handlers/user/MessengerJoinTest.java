package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.blacklist.BlackListEntry;
import net.swordie.ms.client.blacklist.BlackListTabType;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.packet.MessengerPacket;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/** v271 joins a Maple Chat room with type 0, an int (6 from the stock client), the room id and a byte (0x140B058F0). */
public class MessengerJoinTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int HOST = 7;
    private static final int GUEST = 4;
    private static final byte REQ_ENTER = 0;
    private static final byte REQ_INVITE = 3;
    private static final int CLIENT_SIX = 6;

    private Char host;
    private Char guest;
    private final List<Packet> hostSent = new ArrayList<>();
    private final List<Packet> guestSent = new ArrayList<>();

    @Before
    public void twoPlayersOnOneChannel() {
        World world = new World(WorldId.Bera, "test", 0, "", 100, 100, 0, 1, false, WorldType.Normal);
        host = connect(WorldTestUtil.player(world), HOST, "Host", hostSent);
        guest = connect(WorldTestUtil.player(world), GUEST, "Guest", guestSent);
        world.getChannels().get(0).addChar(host);
        world.getChannels().get(0).addChar(guest);
    }

    private static Char connect(Char chr, int id, String name, List<Packet> sent) {
        var client = new Client(null, new byte[4], new byte[4]) {
            @Override
            public void write(Packet packet) {
                sent.add(packet);
            }
        };
        chr.setId(id);
        chr.getAvatarData().getCharacterStat().setName(name);
        client.setChr(chr);
        chr.setClient(client);
        chr.setUser(new User());
        chr.getAccount().setBlackListEntries(new ArrayList<>());
        AvatarLook look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        chr.setOnline(true);
        return chr;
    }

    private static InPacket enter(int roomId) {
        OutPacket out = new OutPacket();
        out.encodeByte(REQ_ENTER);
        out.encodeInt(CLIENT_SIX);
        out.encodeInt(roomId);
        out.encodeByte(0);
        return new InPacket(out.getData());
    }

    private static InPacket invite(String name) {
        OutPacket out = new OutPacket();
        out.encodeByte(REQ_INVITE);
        out.encodeString(name);
        return new InPacket(out.getData());
    }

    private static InPacket lastMessengerPacket(List<Packet> sent, int type) {
        InPacket in = findMessengerPacket(sent, type);
        if (in == null) {
            fail("no UI_MESSENGER type " + type + " was sent");
        }
        return in;
    }

    private static InPacket findMessengerPacket(List<Packet> sent, int type) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            InPacket in = new InPacket(sent.get(i).getData());
            if (in.decodeShort() == OutHeader.UI_MESSENGER.getValue() && in.decodeByte() == type) {
                return in;
            }
        }
        return null;
    }

    private static int roomIdOf(InPacket invite) {
        invite.decodeInt();
        invite.decodeString();
        invite.decodeInt();
        invite.decodeByte();
        return invite.decodeInt();
    }

    @Test
    public void anInvitedPlayerJoinsTheHostsRoom() {
        MessengerHandler.handleMessenger(host, enter(0));
        assertEquals(0, lastMessengerPacket(hostSent, MessengerPacket.SELF_ENTER).decodeByte());
        MessengerHandler.handleMessenger(host, invite(guest.getName()));

        int roomId = roomIdOf(lastMessengerPacket(guestSent, MessengerPacket.INVITE));
        MessengerHandler.handleMessenger(guest, enter(roomId));

        assertEquals(1, lastMessengerPacket(guestSent, MessengerPacket.SELF_ENTER).decodeByte());
        InPacket hostSeesGuest = lastMessengerPacket(hostSent, MessengerPacket.ENTER);
        assertEquals(1, hostSeesGuest.decodeByte());
        assertEquals(GUEST, hostSeesGuest.decodeInt());
    }

    @Test
    public void aPlayerWhoBlacklistedTheHostGetsNoInvite() {
        guest.getAccount().addBlackListEntry(new BlackListEntry(BlackListTabType.Individual.ordinal(), host.getName(),
                host.getName(), HOST, 0));
        MessengerHandler.handleMessenger(host, enter(0));

        MessengerHandler.handleMessenger(host, invite(guest.getName()));

        assertNull(findMessengerPacket(guestSent, MessengerPacket.INVITE));
        InPacket declined = lastMessengerPacket(hostSent, MessengerPacket.DECLINE);
        assertEquals(guest.getName(), declined.decodeString());
        assertEquals(1, declined.decodeByte());
    }
}
