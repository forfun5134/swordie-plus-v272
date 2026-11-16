package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.connection.db.IdAssigner;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** The two bytes of an item that depend on where it is shown: the byte after the bag and, for a title, the worn mark. */
public class ItemMarkGoldenTest {

    private static final int TITLE = 3700703;
    private static final long TITLE_EXPIRY_INTS = 0x62A4060001DDB5A9L;
    private static final String TITLE_BUNDLE = "02 DF773800 00 0006A462A9B5DD01 FFFFFFFF 01 01000000 00000000000000000000000000 0000";

    @Before
    public void assignIds() {
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @After
    public void clearIds() {
        Item.setIdAssigner(null);
    }

    private static Char wearer(int wornTitle) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setInstallInventory(new Inventory(InvType.INSTALL, 128));
        chr.setQuestManager(new QuestManager(chr));
        chr.setNickItem(wornTitle);
        return chr;
    }

    private static Item title(Char chr) {
        Item item = new Item(TITLE, 1, -1, new FileTime(TITLE_EXPIRY_INTS, true), InvType.INSTALL, false, Item.Type.ITEM);
        item.setQuantity(1);
        chr.getInstallInventory().addItem(item);
        return item;
    }

    /** 2026-11-07 2015 Channel 1.txt 20:15:16.631: the worn title sent again, its last byte 1. */
    @Test
    public void theWornTitleIsMarked() {
        Char chr = wearer(TITLE);
        assertBytes("9600 00 00 02000000 00 03 03 0100 00 03 0100 " + TITLE_BUNDLE + " 01 00000000",
                WvsContext.inventoryRefresh((short) 1, title(chr)));
    }

    /** 2026-11-07 2015 Channel 1.txt 20:15:16.631: the same title sent before it is worn, its last byte 0. */
    @Test
    public void aTitleNotWornIsNotMarked() {
        Char chr = wearer(0);
        assertBytes("9600 00 00 02000000 00 03 03 0100 00 03 0100 " + TITLE_BUNDLE + " 00 00000000",
                WvsContext.inventoryRefresh((short) 1, title(chr)));
    }

    @Test
    public void characterDataAndCashShopPacketsSendZeroAfterTheBag() {
        Char chr = wearer(0);
        Item item = title(chr);
        for (OutHeader header : new OutHeader[]{OutHeader.SET_FIELD, OutHeader.CHARACTER_INFO, OutHeader.SET_CASH_SHOP,
                OutHeader.CASH_SHOP_CASH_ITEM_RESULT}) {
            OutPacket outPacket = new OutPacket(header);
            item.encode(outPacket);
            assertEquals(header.name(), "00", hex(outPacket).replace(" ", "").substring(40, 42));
        }
        OutPacket added = new OutPacket(OutHeader.INVENTORY_OPERATION);
        item.encode(added);
        assertEquals("01", hex(added).replace(" ", "").substring(40, 42));
    }
}
