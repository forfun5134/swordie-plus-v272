package net.swordie.ms.handlers.social;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.blacklist.BlackListEntry;
import net.swordie.ms.client.blacklist.BlackListRequest;
import net.swordie.ms.client.blacklist.BlackListResult;
import net.swordie.ms.client.blacklist.BlackListTabType;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.connection.packet.WvsContext;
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
import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.*;

/**
 * v271's blacklist sender (0x1459F5650): tab, request (0 note, 2 add, 4 remove), name, then alias and note or a guild id.
 * The guild tab's add and remove replies carry the name then the id; its list carries the id then the name.
 */
public class BlackListRequestTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int TARGET_ID = 4;
    private static final String TARGET = "Target";
    private static final String ALIAS = "Pest";
    private static final int GUILD_ID = 31;
    private static final String GUILD = "Rivals";
    private static final int OWN_GUILD_ID = 32;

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
        chr.getWorld().getGuilds().put(GUILD_ID, guild(GUILD_ID, GUILD));
        chr.getWorld().getGuilds().put(OWN_GUILD_ID, guild(OWN_GUILD_ID, "Home"));
        chr.setGuildId(OWN_GUILD_ID);
    }

    private static Guild guild(int id, String name) {
        Guild guild = new Guild(true);
        guild.setId(id);
        guild.setName(name);
        return guild;
    }

    private static InPacket guildRequest(BlackListRequest request, String name, int guildId) {
        OutPacket out = new OutPacket();
        out.encodeByte(BlackListTabType.Guild.ordinal());
        out.encodeByte(request.getVal());
        out.encodeString(name);
        out.encodeInt(guildId);
        return new InPacket(out.getData());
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
        return reply(BlackListTabType.Individual);
    }

    private InPacket reply(BlackListTabType tab) {
        for (int i = sent.size() - 1; i >= 0; i--) {
            InPacket in = new InPacket(sent.get(i).getData());
            if (in.decodeShort() == OutHeader.BLACK_LIST.getValue()) {
                assertEquals(tab.ordinal(), in.decodeByte());
                return in;
            }
        }
        fail("no BLACK_LIST reply was sent");
        return null;
    }

    @Test
    public void ownCharacterNoticeIsTypeTwelveWithNoBody() {
        // 272.3 0x145f6b970 case 12: "You may not enter yourself in the Blacklist", nothing more read
        var entry = new BlackListEntry(BlackListTabType.Individual.ordinal(), TARGET, ALIAS, TARGET_ID, 0);
        InPacket in = new InPacket(WvsContext.blackList(BlackListTabType.Individual, BlackListResult.CannotAddSelf,
                entry, null).getData());
        assertEquals(OutHeader.BLACK_LIST.getValue(), in.decodeShort());
        assertEquals(BlackListTabType.Individual.ordinal(), in.decodeByte());
        assertEquals(12, in.decodeByte());
        assertEquals(0, in.getUnreadAmount());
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

    @Test
    public void addingAGuildSavesItAndRepliesWithItsNameAndId() {
        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListInsertRequest, GUILD, GUILD_ID));

        InPacket in = reply(BlackListTabType.Guild);
        assertEquals(BlackListResult.BlackListInsertRequestDone.getVal(), in.decodeByte());
        assertEquals(GUILD, in.decodeString());
        assertEquals(GUILD_ID, in.decodeInt());
        var saved = chr.getAccount().getBlackListEntries();
        assertEquals(1, saved.size());
        assertTrue(saved.get(0).isGuildBlackListEntry());
        assertEquals(GUILD_ID, saved.get(0).getGuildId());
        assertEquals(GUILD, saved.get(0).getTargetName());
    }

    @Test
    public void anUnknownOwnOrListedGuildIsRefused() {
        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListInsertRequest, "Nobody", 999));
        assertEquals(BlackListResult.FailedRequest.getVal(), reply(BlackListTabType.Guild).decodeByte());

        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListInsertRequest, "Home", OWN_GUILD_ID));
        assertEquals(BlackListResult.FailedRequest.getVal(), reply(BlackListTabType.Guild).decodeByte());

        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListInsertRequest, GUILD, GUILD_ID));
        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListInsertRequest, GUILD, GUILD_ID));
        assertEquals(BlackListResult.FailedRequest.getVal(), reply(BlackListTabType.Guild).decodeByte());
        assertEquals(1, chr.getAccount().getBlackListEntries().size());
    }

    @Test
    public void removingAGuildFindsItById() {
        chr.getAccount().addBlackListEntry(new BlackListEntry(BlackListTabType.Guild.ordinal(), GUILD, "", 0, GUILD_ID));

        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListDeleteRequest, GUILD, GUILD_ID));

        InPacket in = reply(BlackListTabType.Guild);
        assertEquals(BlackListResult.BlackListDeleteRequestDone.getVal(), in.decodeByte());
        assertEquals(GUILD, in.decodeString());
        assertEquals(GUILD_ID, in.decodeInt());
        assertTrue(chr.getAccount().getBlackListEntries().isEmpty());
    }

    @Test
    public void removingAnUnlistedGuildSaysItIsNotRegistered() {
        BlackListHandler.blackList(chr, guildRequest(BlackListRequest.BlackListDeleteRequest, GUILD, GUILD_ID));

        assertEquals(BlackListResult.CharacterNotInList.getVal(), reply(BlackListTabType.Guild).decodeByte());
    }

    @Test
    public void aGuildNamedLikeAListedCharacterIsNotRemovedFromTheIndividualTab() {
        chr.getAccount().addBlackListEntry(new BlackListEntry(BlackListTabType.Guild.ordinal(), GUILD, "", 0, GUILD_ID));

        BlackListHandler.blackList(chr, individual(BlackListRequest.BlackListDeleteRequest, GUILD, GUILD, ""));

        assertEquals(BlackListResult.CharacterNotInList.getVal(), reply().decodeByte());
        assertEquals(1, chr.getAccount().getBlackListEntries().size());
    }

    @Test
    public void theGuildListSendsEachIdThenName() {
        var entries = List.of(new BlackListEntry(BlackListTabType.Guild.ordinal(), GUILD, "", 0, GUILD_ID));

        InPacket in = new InPacket(WvsContext.blackList(BlackListTabType.Guild, BlackListResult.EncodeBlackListView,
                null, entries).getData());

        assertEquals(OutHeader.BLACK_LIST.getValue(), in.decodeShort());
        assertEquals(BlackListTabType.Guild.ordinal(), in.decodeByte());
        assertEquals(BlackListResult.EncodeBlackListView.getVal(), in.decodeByte());
        assertEquals(1, in.decodeShort());
        assertEquals(GUILD_ID, in.decodeInt());
        assertEquals(GUILD, in.decodeString());
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void anEmptyGuildListIsJustACountAsOnGms() {
        byte[] data = WvsContext.blackList(BlackListTabType.Guild, BlackListResult.EncodeBlackListView, null,
                List.of()).getData();

        assertArrayEquals(new byte[]{1, 6, 0, 0}, Arrays.copyOfRange(data, 2, data.length));
    }
}
