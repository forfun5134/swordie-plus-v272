package net.swordie.ms.handlers.item;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.enums.FieldOption;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

/** Replay native v271 cash-use bodies through the real handler and gated Client.write. */
public class HyperTeleportRockRequestTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final byte[] seed = {(byte)0xBC, 0x51, 0x42, (byte)0xF2};
    private final Map<Integer, ItemInfo> previous = new HashMap<>();
    private EmbeddedChannel channel;
    private Client client;
    private Char chr;
    private Field destination;
    private World testWorld;
    private List<World> previousWorlds;
    private boolean added;
    private int transferredField, transferredChannel;
    private static final int SOURCE = 100000000, TARGET = 240000000;

    private Field field(int id) {
        var info = new FieldInfo(id); info.setTown(true);
        var field = new Field(id) { @Override public FieldInfo getInfo() { return info; } };
        field.setChannelField(true);
        return field;
    }
    @Before public void setup() {
        var template = WorldTestUtil.player(WorldType.Reboot);
        testWorld = template.getWorld();
        destination = field(TARGET);
        chr = new Char() {
            @Override public World getWorld() { return testWorld; }
            @Override public Field getOrCreateFieldByCurrentInstanceType(int id) {
                assertEquals("Decoded destination must match the captured request", TARGET, id);
                return destination;
            }
            // Keep destination validation real; isolate the unrelated full field initialization stream.
            @Override public void warp(Field field) { setField(field); }
            @Override public void changeChannelAndWarp(int channelId,int fieldId) {
                transferredChannel=channelId;transferredField=fieldId;
            }
        };
        chr.setAvatarData(template.getAvatarData()); chr.setAccount(template.getAccount());
        chr.setQuestManager(new QuestManager(chr)); chr.setId(101);
        chr.getAvatarData().getCharacterStat().setHp(100);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setField(field(SOURCE));
        channel = new EmbeddedChannel(new PacketEncoder());
        client = new Client(channel, seed.clone(), new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr); chr.setClient(client); client.setFieldTestGate(true);
        added = !FieldData.getWorldMapFields().contains(TARGET);
        if (added) FieldData.getWorldMapFields().add(TARGET);
        for (int id : List.of(5040004, 5040015)) {
            var info = new ItemInfo(); info.setItemId(id); info.setCash(true); info.setInvType(InvType.CASH);
            previous.put(id, ItemData.items.put(id, info));
        }
    }
    @After public void cleanup() {
        if (previousWorlds != null) {
            var worlds = net.swordie.ms.Server.getInstance().getWorlds();
            worlds.clear(); worlds.addAll(previousWorlds);
        }
        if (channel != null) channel.finishAndReleaseAll();
        if (added) FieldData.getWorldMapFields().remove(Integer.valueOf(TARGET));
        previous.forEach((id, info) -> { if (info == null) ItemData.items.remove(id); else ItemData.items.put(id, info); });
    }
    private Item rock(int id) {
        var item = new Item(id, 1, -1, FileTime.MAX_TIME(), InvType.CASH, true, Item.Type.ITEM);
        item.setQuantity(1); chr.getCashInventory().setItems(new ArrayList<>(List.of(item)));
        return item;
    }
    private void request(String body) {
        ItemHandler.handleUserConsumeCashItemUseRequest(client, new InPacket(HexFormat.of().parseHex(body.replace(" ", ""))));
    }
    private List<Integer> headers() {
        var result = new ArrayList<Integer>();
        ByteBuf frame;
        while ((frame = channel.readOutbound()) != null) {
            try {
                frame.skipBytes(4); byte[] plain = new byte[frame.readableBytes()]; frame.readBytes(plain);
                MapleCrypto.encInit(seed[0], plain, true); MapleCrypto.getNewIv(seed);
                result.add(new InPacket(plain).decodeShort() & 0xffff);
            } finally { frame.release(); }
        }
        return result;
    }
    @Test public void openingOrCancellingPermanentRockDoesNotReadAMissingDestination() {
        rock(5040004);
        request("00 00 00 00 31 BF 42 04 01 00 84 E7 4C 00 00");
        assertEquals(SOURCE, chr.getFieldID());
        assertTrue("Client input must be unlocked through the QA gate", headers().contains((int) OutHeader.EXCL_REQUEST.getValue()));
    }
    @Test public void sevenDayRockUiAndWorldMapRequestsMoveWithoutConsumingTheRock() {
        var item = rock(5040015);
        item.setDateExpire(FileTime.fromEpochMillis(System.currentTimeMillis() + 86_400_000));
        long expiry = item.getDateExpire().toMillis();
        for (String mode : List.of("00", "01")) {
            chr.setField(field(SOURCE));
            request("00 00 00 00 67 01 43 04 01 00 8F E7 4C 00 " + mode + " 00 00 1C 4E 0E 00 00 FF FF FF FF C7 09 B6 0B");
            assertEquals(TARGET, chr.getFieldID());
            assertEquals(1, item.getQuantity()); assertEquals(expiry, item.getDateExpire().toMillis());
            assertSame(item, chr.getCashInventory().getItemBySlot(1));
        }
    }
    @Test public void permanentRockUsesTheSameDestinationLayout() {
        var item = rock(5040004);
        request("00 00 00 00 67 01 43 04 01 00 84 E7 4C 00 01 00 00 1C 4E 0E 00 00 FF FF FF FF C7 09 B6 0B");
        assertEquals(TARGET, chr.getFieldID()); assertEquals(1, item.getQuantity());
    }
    @Test public void truncatedTargetIsRejectedAndUnlocksInput() {
        rock(5040004);
        request("00 00 00 00 67 01 43 04 01 00 84 E7 4C 00 01 00 00");
        assertEquals(SOURCE, chr.getFieldID());
        assertTrue(headers().contains((int) OutHeader.EXCL_REQUEST.getValue()));
    }
    @Test public void expiredRockCannotMoveEvenBeforeTheExpirySweep() {
        rock(5040004).setDateExpire(FileTime.fromEpochMillis(1));
        request("00 00 00 00 67 01 43 04 01 00 84 E7 4C 00 01 00 00 1C 4E 0E 00 00 FF FF FF FF C7 09 B6 0B");
        assertEquals(SOURCE, chr.getFieldID());
        assertTrue(headers().contains((int) OutHeader.EXCL_REQUEST.getValue()));
    }
    @Test public void restrictedDestinationReportsFailureThroughTheQaGate() {
        rock(5040004); destination.getInfo().setLvLimit(250);
        request("00 00 00 00 67 01 43 04 01 00 84 E7 4C 00 01 00 00 1C 4E 0E 00 00 FF FF FF FF C7 09 B6 0B");
        assertEquals(SOURCE, chr.getFieldID());
        assertTrue("A rejection must be visible, not just a silent unlock", headers().contains((int) OutHeader.CHAT_MSG.getValue()));
    }
    @Test public void unknownTargetKindCannotReportSuccessfulTravelToItemConsumers() {
        assertFalse(ItemHandlerModule.teleportRockTo(client, new InPacket(new byte[]{2}), chr));
        assertEquals(SOURCE, chr.getFieldID());
    }

    private void onlineFriend() {
        onlineFriend(new Char() { @Override public int getChannel() { return 1; } });
    }
    private void onlineFriend(Char friend) {
        var worlds = net.swordie.ms.Server.getInstance().getWorlds();
        previousWorlds = new ArrayList<>(worlds);
        worlds.clear(); worlds.add(testWorld);
        var gameChannel = new Channel(testWorld, 1);
        testWorld.getChannels().add(gameChannel);
        client.setChannelInstance(gameChannel); client.setChannel(1);
        friend.setAvatarData(new AvatarData());
        friend.getAvatarData().setCharacterStat(new CharacterStat(true));
        friend.getAvatarData().getCharacterStat().setName("Friend"); friend.setId(102);
        friend.setUser(new User("friend"));
        friend.setField(destination); friend.setPosition(new Position(40, 10));
        gameChannel.addChar(friend);
        rock(5040004);
    }
    private void requestFriend() {
        request("00 00 00 00 67 01 43 04 01 00 84 E7 4C 00 00 01 06 00 46 72 69 65 6E 64");
    }
    @Test public void namedTargetCannotBypassHeroicQuestRequirement() {
        onlineFriend(); destination.getInfo().setQrLimit(37620);
        requestFriend();
        assertEquals("A friend's location must not bypass the destination quest", SOURCE, chr.getFieldID());
        assertTrue(headers().contains((int) OutHeader.CHAT_MSG.getValue()));
    }
    @Test public void namedTargetRespectsHeroicTeleportItemLimitsAtBothEnds() {
        onlineFriend();
        destination.getInfo().setFieldLimit(FieldOption.TeleportItemLimit.getVal());
        requestFriend(); assertEquals(SOURCE, chr.getFieldID());
        destination.getInfo().setFieldLimit(0);
        chr.getField().getInfo().setFieldLimit(FieldOption.TeleportItemLimit.getVal());
        requestFriend(); assertEquals(SOURCE, chr.getFieldID());
    }
    @Test public void namedTargetInAnOrdinaryTownStillWorks() {
        onlineFriend(); requestFriend(); assertEquals(TARGET, chr.getFieldID());
    }
    @Test public void namedTargetPreservesInteractiveQuestPolicy() {
        testWorld = WorldTestUtil.player(WorldType.Normal).getWorld();
        onlineFriend(); destination.getInfo().setQrLimit(37620);
        requestFriend(); assertEquals(TARGET, chr.getFieldID());
    }
    @Test public void crossChannelTravelUsesTheValidatedDestinationSnapshot() {
        onlineFriend(new Char() {
            int channelsRead;
            @Override public int getChannel() { return ++channelsRead==1?2:3; }
            @Override public int getFieldID() { return 999999999; }
        });
        requestFriend();
        assertEquals("The warp must use the field that passed validation",TARGET,transferredField);
        assertEquals("Use the same channel snapshot",2,transferredChannel);
    }
    @Test public void namedTargetKeepsInteractiveLevelDenialDialogue() {
        testWorld=WorldTestUtil.player(WorldType.Normal).getWorld();
        onlineFriend();destination.getInfo().setLvLimit(250);
        requestFriend();assertEquals(SOURCE,chr.getFieldID());
        assertTrue(headers().contains((int)OutHeader.BROADCAST_MSG.getValue()));
    }
}
