package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * An item the server has no use for answers with the client's own "This item cannot be used." and is kept; a stamp
 * is told apart by the window its Item.wz info opens, so every bonus potential stamp adds the bonus slot.
 */
public class UnusableItemMessageTest {

    private static final int UNKNOWN_CASH_ITEM = 5999998;
    private static final int BASIC_BONUS_STAMP = 2048200;
    private static final int BONUS_POTENTIAL_SCROLL = 2048305;
    private static final int GOLD_POTENTIAL_STAMP = 2049500;
    private static final int EQUIP_ID = 1302000;
    private static final short USE_SLOT = 1, EQUIP_SLOT = 1;

    @Rule public StandInDatabase db = new StandInDatabase();

    private final Map<Integer, ItemInfo> previous = new HashMap<>();
    private final List<String> messages = new ArrayList<>();
    private Char chr;
    private Client client;

    @Before
    public void setup() {
        chr = new Char() {
            @Override public void chatMessage(ChatType type, String msg) { messages.add(msg); }
            @Override public void chatMessage(String msg) { messages.add(msg); }
            @Override public void dispose() { }
            @Override public void write(OutPacket outPacket) { }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setId(101);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
    }

    @After
    public void cleanup() {
        previous.forEach((id, info) -> {
            if (info == null) {
                ItemData.items.remove(id);
            } else {
                ItemData.items.put(id, info);
            }
        });
    }

    private void register(int id, InvType invType, boolean cash, String path) {
        var info = new ItemInfo();
        info.setItemId(id);
        info.setCash(cash);
        info.setInvType(invType);
        info.setPath(path);
        previous.put(id, ItemData.items.put(id, info));
    }

    private static InPacket packet(int size, Consumer<ByteBuffer> body) {
        ByteBuffer buf = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
        body.accept(buf);
        return new InPacket(buf.array());
    }

    private Item stamp(int id) {
        var item = new Item(id, USE_SLOT, -1, FileTime.MAX_TIME(), InvType.CONSUME, false, Item.Type.ITEM);
        item.setQuantity(1);
        chr.getConsumeInventory().setItems(new ArrayList<>(List.of(item)));
        var equip = new Equip();
        equip.setItemId(EQUIP_ID);
        equip.setBagIndex(EQUIP_SLOT);
        chr.getEquipInventory().setItems(new ArrayList<>(List.of(equip)));
        return item;
    }

    private void useStampRequest(int id, boolean bonus) {
        stamp(id);
        InPacket in = packet(8, b -> b.putInt(0).putShort(USE_SLOT).putShort(EQUIP_SLOT));
        if (bonus) {
            ItemUpgradeHandler.handleUserAdditionalSlotExtendItemUseRequest(chr, in);
        } else {
            ItemUpgradeHandler.handleUserItemSlotExtendItemUseRequest(chr, in);
        }
    }

    @Test
    public void anUnknownCashItemGetsTheClientsOwnMessage() {
        register(UNKNOWN_CASH_ITEM, InvType.CASH, true, null);
        var item = new Item(UNKNOWN_CASH_ITEM, USE_SLOT, -1, FileTime.MAX_TIME(), InvType.CASH, true, Item.Type.ITEM);
        item.setQuantity(1);
        chr.getCashInventory().setItems(new ArrayList<>(List.of(item)));

        ItemHandler.handleUserConsumeCashItemUseRequest(client,
                packet(14, b -> b.putInt(0).putInt(0).putShort(USE_SLOT).putInt(UNKNOWN_CASH_ITEM)));

        Assert.assertEquals(List.of("This item cannot be used."), messages);
        Assert.assertEquals(1, item.getQuantity());
    }

    @Test
    public void aBonusPotentialStampOutsideTheOld20483xxRangeIsAStamp() {
        register(BASIC_BONUS_STAMP, InvType.CONSUME, false, "UI/UIWindow2.img/AdditionalPotentialStamp/Game1");
        Assert.assertTrue(ItemUpgradeHandler.isBonusPotentialStamp(ItemData.getItemInfoByID(BASIC_BONUS_STAMP)));
        register(GOLD_POTENTIAL_STAMP, InvType.CONSUME, false, "UI/UIWindow2.img/PotentialStamp");
        Assert.assertTrue(ItemUpgradeHandler.isPotentialStamp(ItemData.getItemInfoByID(GOLD_POTENTIAL_STAMP)));
        Assert.assertFalse(ItemUpgradeHandler.isBonusPotentialStamp(ItemData.getItemInfoByID(GOLD_POTENTIAL_STAMP)));
    }

    @Test
    public void aBonusPotentialScrollSentAsAStampIsRefusedAndKept() {
        register(BONUS_POTENTIAL_SCROLL, InvType.CONSUME, false, null);

        useStampRequest(BONUS_POTENTIAL_SCROLL, true);

        Assert.assertEquals(List.of("This item cannot be used."), messages);
        Assert.assertEquals(1, chr.getConsumeInventory().getItemBySlot(USE_SLOT).getQuantity());
    }

    @Test
    public void aBonusStampSentAsAPotentialStampIsRefusedAndKept() {
        register(BASIC_BONUS_STAMP, InvType.CONSUME, false, "UI/UIWindow2.img/AdditionalPotentialStamp/Game1");

        useStampRequest(BASIC_BONUS_STAMP, false);

        Assert.assertEquals(List.of("This item cannot be used."), messages);
        Assert.assertEquals(1, chr.getConsumeInventory().getItemBySlot(USE_SLOT).getQuantity());
    }
}
