package net.swordie.ms.handlers.item;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.BagItemModule;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mockStatic;

/**
 * A bag open as the 272 client sends it (0x145f36c10: 4 tick, 2 slot, 4 item, 1 tab) opens the bag and unlocks. The
 * golden cases are GMS v272's replies, by time.
 */
public class BagItemUseRequestTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private static final int CHAIR_BAG = 3080023;
    private static final short SLOT = 5;
    private static final int TITLE_BAG = 3080018;
    private static final int SOUL_BAG = 2650012;
    private static final int TITLE = 3700752;
    private static final int CHAIR = 3010000;
    private static final int BAG_SLOTS = 24;
    /** GMS's STAT_CHANGED unlock, with byte 3 (GMS's running stat change counter, 06 there) as we send it. */
    private static final String UNLOCK = hex("A4 00 01 00 01 00 00 00 00 00 00 00 00 00 00");
    private final byte[] seed = {(byte) 0xBC, 0x51, 0x42, (byte) 0xF2};
    private EmbeddedChannel channel;
    private Client client;
    private Char chr;

    @Before public void setup() {
        var template = WorldTestUtil.player(WorldType.Reboot);
        chr = new Char();
        chr.setAvatarData(template.getAvatarData());
        chr.setAccount(template.getAccount());
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(101);
        channel = new EmbeddedChannel(new PacketEncoder());
        client = new Client(channel, seed.clone(), new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setChr(chr);
        chr.setClient(client);
        client.setFieldTestGate(true);
    }

    @After public void cleanup() {
        if (channel != null) {
            channel.finishAndReleaseAll();
        }
    }

    private Item chairBag() {
        var bag = new Item(CHAIR_BAG, SLOT, -1, FileTime.MAX_TIME(), InvType.INSTALL, false, Item.Type.ITEM);
        bag.setQuantity(1);
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bag)));
        return bag;
    }

    private void request(String body) {
        ItemHandler.handleUserBagItemUseRequest(chr, new InPacket(HexFormat.of().parseHex(body.replace(" ", ""))));
    }

    private List<Integer> headers() {
        var result = new ArrayList<Integer>();
        for (String packet : packets()) {
            result.add(Integer.parseInt(packet.substring(2, 4) + packet.substring(0, 2), 16));
        }
        return result;
    }

    private List<String> packets() {
        var result = new ArrayList<String>();
        ByteBuf frame;
        while ((frame = channel.readOutbound()) != null) {
            try {
                frame.skipBytes(4);
                byte[] plain = new byte[frame.readableBytes()];
                frame.readBytes(plain);
                MapleCrypto.encInit(seed[0], plain, true);
                MapleCrypto.getNewIv(seed);
                result.add(HexFormat.of().withUpperCase().formatHex(plain));
            } finally {
                frame.release();
            }
        }
        return result;
    }

    private static String hex(String spaced) {
        return spaced.replace(" ", "");
    }

    private static Item bundle(int itemId, int slot, InvType invType, int bagItemIndex) {
        var item = new Item(itemId, slot, -1, FileTime.MAX_TIME(), invType, false, Item.Type.ITEM);
        item.setQuantity(1);
        item.setBagItemIndex(bagItemIndex);
        return item;
    }

    private static int op(OutHeader header) {
        return header.getValue() & 0xffff;
    }

    @Test public void firstOpenGivesTheBagAnIndexOpensItAndUnlocks() {
        var bag = chairBag();
        request("00 00 00 00 05 00 57 FF 2E 00 03");
        assertEquals(0, bag.getBagItemIndex());
        var sent = headers();
        assertTrue(sent.toString(), sent.contains(op(OutHeader.BAG_ITEM_USE_RESULT)));
        assertEquals(sent.toString(), op(OutHeader.STAT_CHANGED), (int) sent.get(sent.size() - 1));
    }

    @Test public void reopenOpensItAndUnlocks() {
        chairBag().setBagItemIndex(0);
        request("00 00 00 00 05 00 57 FF 2E 00 03");
        var sent = headers();
        assertTrue(sent.toString(), sent.contains(op(OutHeader.BAG_ITEM_USE_RESULT)));
        assertEquals(sent.toString(), op(OutHeader.STAT_CHANGED), (int) sent.get(sent.size() - 1));
    }

    /**
     * 12:17:58.048, Setup bag 3080018 at slot 8: QuestEx 7420 "0=8", the bag removed and added again in one operation
     * (excl 0) now with its bag index and flag, the result with the first-open byte first, then the unlock. The 13
     * owner bytes of the item are zeros here: GMS sends the bytes its buffer held (00 00 00 00 56 27 00 00 00 00 00 00
     * 17, the same as when the bag was added at 12:17:02.147).
     */
    @Test public void setupBagFirstOpenMatchesGms() {
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bundle(TITLE_BAG, 8, InvType.INSTALL, -1))));
        request("98 D6 14 01 08 00 52 FF 2E 00 03");
        assertEquals(List.of(
                hex("B5 00 0D FC 1C 00 00 03 00 30 3D 38"),
                hex("96 00 00 00 02 00 00 00 00 03 03 08 00 00 03 08 00 02 52 FF 2E 00 00 00 80 05 BB 46 E6 17 02 00 00 00 00"
                        + " 01 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 0C 00 00 00 00 00 00"),
                hex("22 05 00 00 00 00 52 FF 2E 00 01 00"),
                UNLOCK), packets());
        assertEquals("0=8", chr.getQuestManager().getQuestById(BagItemModule.SETUP_BAG_SLOT_RECORD).getQRValue());
    }

    /** 12:18:04.881, a Use bag (2650012, slot 61) opened as the third Use bag: no 7420, bag index 2. */
    @Test public void useBagFirstOpenMatchesGms() {
        chr.getConsumeInventory().setItems(new ArrayList<>(List.of(bundle(SOUL_BAG, 55, InvType.CONSUME, 0),
                bundle(SOUL_BAG, 56, InvType.CONSUME, 1), bundle(SOUL_BAG, 61, InvType.CONSUME, -1))));
        request("50 F1 14 01 3D 00 9C 6F 28 00 02");
        assertEquals(List.of(
                hex("96 00 00 00 02 00 00 00 00 03 02 3D 00 00 02 3D 00 02 9C 6F 28 00 00 00 80 05 BB 46 E6 17 02 02 00 00 00"
                        + " 01 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 0C 00 00 00 00 00 00"),
                hex("22 05 02 00 00 00 9C 6F 28 00 01 00"),
                UNLOCK), packets());
    }

    /** 12:18:20.707, the Setup bag opened again from slot 7: the result with both bytes 0, then the unlock. */
    @Test public void reopenMatchesGms() {
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bundle(TITLE_BAG, 7, InvType.INSTALL, 0))));
        request("12 2F 15 01 07 00 52 FF 2E 00 03");
        assertEquals(List.of(hex("22 05 00 00 00 00 52 FF 2E 00 00 00"), UNLOCK), packets());
    }

    /**
     * 12:18:19.593, the title at Setup slot 7 dropped on the bag at 8: QuestEx 7420 "0=7" for the bag's new slot, then
     * the move, then USER_COMMON_ID_PAIR. GMS sends the title's 19019 record before them.
     */
    @Test public void movedSetupBagSendsItsSlotBeforeTheMove() {
        chr.setId(0x00C821E6);
        var bag = bundle(TITLE_BAG, 8, InvType.INSTALL, 0);
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bundle(TITLE, 7, InvType.INSTALL, -1), bag)));
        InventoryHandler.moveSlot(chr, InvType.INSTALL, (short) 7, (short) 8, 1);
        var sent = packets();
        assertEquals(sent.toString(), hex("B5 00 0D FC 1C 00 00 03 00 30 3D 37"), sent.get(0));
        assertEquals(sent.toString(), hex("96 00 01 00 01 00 00 00 00 02 03 07 00 08 00"), sent.get(1));
        assertEquals(sent.toString(), hex("2E 04 E6 21 C8 00 00 00 00 00 00 00 00 00"), sent.get(2));
        assertEquals(sent.toString(), 3, sent.size());
        assertEquals(7, bag.getBagIndex());
        assertEquals("0=7", chr.getQuestManager().getQuestById(BagItemModule.SETUP_BAG_SLOT_RECORD).getQRValue());
    }

    /** 12:18:26.593, Setup slot 3 pushed into the bag's second slot (10102): the operation alone answers it. */
    @Test public void pushIntoBagMatchesGms() {
        var chair = bundle(CHAIR, 3, InvType.INSTALL, -1);
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(bundle(TITLE_BAG, 8, InvType.INSTALL, 0),
                bundle(CHAIR, 10101, InvType.INSTALL, 0), chair)));
        var info = new ItemInfo();
        info.setItemId(TITLE_BAG);
        info.putSpecStat(SpecStat.slotCount, BAG_SLOTS);
        try (var items = mockStatic(ItemData.class)) {
            items.when(() -> ItemData.getItemInfoByID(TITLE_BAG)).thenReturn(info);
            InventoryHandler.handleUserPopOrPushBagItemToInven(chr,
                    new InPacket(HexFormat.of().parseHex(hex("0A 46 15 01 00 00 00 00 03 76 27 00 00 03 00"))));
        }
        assertEquals(List.of(hex("96 00 01 00 01 00 00 00 00 07 03 03 00 76 27 00 00")), packets());
        assertEquals(10102, chair.getBagIndex());
    }

    /** A push the server refuses (no bag at that index) has no inventory operation to unlock the client, so it unlocks. */
    @Test public void refusedPushStillUnlocks() {
        var chair = bundle(CHAIR, 3, InvType.INSTALL, -1);
        chr.getInstallInventory().setItems(new ArrayList<>(List.of(chair)));
        InventoryHandler.handleUserPopOrPushBagItemToInven(chr,
                new InPacket(HexFormat.of().parseHex(hex("0A 46 15 01 00 00 00 00 03 76 27 00 00 03 00"))));
        assertEquals(List.of(op(OutHeader.EXCL_REQUEST)), headers());
        assertEquals(3, chair.getBagIndex());
    }
}
