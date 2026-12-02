package net.swordie.ms.handlers.life.modules;

import net.swordie.ms.client.character.BroadcastMsg;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipAttribute;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemRestrictions;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.client.trunk.TrunkDlg;
import net.swordie.ms.client.trunk.TrunkType;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.world.HeroicRules;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

public class NpcHandlerModule {
    private static final int MAX_BULK_ENTRIES = 1000;
    /** The inventories Store All walks, in the client's order (inventory types 1 to 4). */
    private static final List<InvType> STORE_ALL_INVENTORIES =
            List.of(InvType.EQUIP, InvType.CONSUME, InvType.INSTALL, InvType.ETC);

    public static void handleTrunkPutItem(InPacket inPacket, Char chr, Trunk trunk) {
        short slot = inPacket.decodeShort();
        int itemId = inPacket.decodeInt();
        int quantity = inPacket.decodeInt(); // v271: 4 bytes

        InvType invType = ItemConstants.getInvTypeByItemID(itemId);
        Item item = chr.getInventoryByType(invType).getItemBySlot(slot);
        if (item != null && !HeroicRules.allowsOrdinaryStorage(HeroicRules.type(chr), item)) {
            refuseUntradable(chr);
            return;
        }
        if (item == null || quantity <= 0 || item.getQuantity() < quantity || item.getItemId() != itemId) {
            chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_PutUnknown)));
            return;
        }
        TrunkType failure = storeItem(chr, trunk, item, quantity);
        chr.write(FieldPacket.trunkDlg(failure == null
                ? TrunkDlg.update(TrunkType.TrunkRes_PutSuccess, trunk)
                : TrunkDlg.message(failure)));
    }

    /**
     * A Heroic world keeps the item out of storage the way the client keeps an untradable one: its own notice (string
     * 0x1007). The dialog is let go with a result that shows nothing (0x1446ff280 has no text for it).
     */
    static void refuseUntradable(Char chr) {
        chr.write(WvsContext.broadcastMsg(BroadcastMsg.popUpMessage(UNTRADABLE)));
        chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_Quiet)));
        chr.dispose();
    }

    static final String UNTRADABLE = "The item you selected is untradable.";

    private static TrunkType storeItem(Char chr, Trunk trunk, Item item, int quantity) {
        int itemId = item.getItemId();
        if (ItemRestrictions.refuses(item, ItemRestrictions.Operation.STORE)) {
            return TrunkType.TrunkRes_PutUnknown;
        }
        if (ItemConstants.isEquip(itemId) && item.getQuantity() != 1) {
            // an equip is never a stack: storing part of one would copy it (stats, stars, potentials)
            return TrunkType.TrunkRes_PutUnknown;
        }
        if (trunk.isFullItems()) {
            return TrunkType.TrunkRes_PutNoSpace;
        }

        var itemInfo = ItemData.getItemInfoByID(itemId);
        int slotMax = itemInfo == null ? 1 : itemInfo.getSlotMax();
        var toOverrideItem = trunk.getItemByItemID(itemId, false, item.getDateExpire());
        var overrideQuant = toOverrideItem == null ? 0 : toOverrideItem.getQuantity();

        if (quantity + overrideQuant > slotMax) {
            quantity = slotMax - overrideQuant;
        }
        if (ItemConstants.isRechargable(itemId)) {
            quantity = item.getQuantity();
        }
        if (quantity <= 0 && !ItemConstants.isRechargable(itemId)) {
            // the stack in storage is already full
            return TrunkType.TrunkRes_PutNoSpace;
        }

        if (!trunk.addItem(item, quantity)) {
            return TrunkType.TrunkRes_PutUnknown;
        }
        chr.consumeItem(item, quantity, false);
        return null;
    }

    /** Store All: inventory items of kinds already stored, minus those the client lists (refused at 0x14428a170). */
    public static void handleTrunkStoreAll(InPacket inPacket, Char chr, Trunk trunk) {
        int count = inPacket.decodeInt();
        Set<Item> declined = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < count && i < MAX_BULK_ENTRIES; i++) {
            int invTypeNum = inPacket.decodeInt();
            int slot = inPacket.decodeInt();
            InvType invType = InvType.getInvTypeByVal((byte) invTypeNum);
            if (invType != null && STORE_ALL_INVENTORIES.contains(invType)) {
                Item item = chr.getInventoryByType(invType).getItemBySlot((short) slot);
                if (item != null) {
                    declined.add(item);
                }
            }
        }
        int stored = 0;
        for (InvType invType : STORE_ALL_INVENTORIES) {
            for (Item item : chr.getInventoryByType(invType).getItemsNotInBag()) {
                if (declined.contains(item) || !HeroicRules.allowsOrdinaryStorage(HeroicRules.type(chr), item)
                        || trunk.getItemByItemID(item.getItemId(), true, item.getDateExpire()) == null) {
                    continue;
                }
                if (storeItem(chr, trunk, item, item.getQuantity()) == null) {
                    stored++;
                }
            }
        }
        chr.write(FieldPacket.trunkDlg(TrunkDlg.storeAll(stored, trunk)));
    }

    /** Take All: every stored item that fits, minus those the client lists (refused at 0x144289fe0). */
    public static void handleTrunkTakeAll(InPacket inPacket, Char chr, Trunk trunk) {
        int count = inPacket.decodeInt();
        Set<Item> declined = Collections.newSetFromMap(new IdentityHashMap<>());
        for (int i = 0; i < count && i < MAX_BULK_ENTRIES; i++) {
            int invTypeNum = inPacket.decodeInt();
            int pos = inPacket.decodeInt();
            Item trunkItem = trunk.getItemByInvIdAndPos((byte) invTypeNum, (short) pos);
            if (trunkItem != null) {
                declined.add(trunkItem);
            }
        }
        int taken = 0;
        for (Item trunkItem : new ArrayList<>(trunk.getItems())) {
            if (!declined.contains(trunkItem) && HeroicRules.allowsOrdinaryStorage(HeroicRules.type(chr), trunkItem)
                    && takeItem(chr, trunk, trunkItem, trunkItem.getQuantity())) {
                taken++;
            }
        }
        chr.write(FieldPacket.trunkDlg(TrunkDlg.takeAll(taken, trunk)));
    }

    private static boolean takeItem(Char chr, Trunk trunk, Item trunkItem, int quantity) {
        if (ItemConstants.isEquip(trunkItem.getItemId())) {
            quantity = 1;
        }
        if (ItemConstants.isRechargable(trunkItem.getItemId())) {
            quantity = trunkItem.getQuantity();
        }
        if (!chr.canHold(trunkItem.getItemId(), quantity) || !trunk.removeItem(trunkItem, quantity)) {
            return false;
        }
        var copy = trunkItem.deepCopy();
        if (ItemConstants.isEquip(trunkItem.getItemId())) {
            ((Equip) copy).removeAttribute(EquipAttribute.UntradableAfterTransaction);
        } else {
            copy.setQuantity(quantity);
        }
        chr.addItemToInventory(copy.getInvType(), copy, false, true);
        return true;
    }

    public static void handleTrunkGetItem(InPacket inPacket, Char chr, Trunk trunk) {
        byte invTypeNum = inPacket.decodeByte();
        short pos = inPacket.decodeByte();
        int quantity = inPacket.decodeInt(); // v271: 4 bytes

        if (pos >= 0 && pos < trunk.getItems().size()) {
            var trunkItem = trunk.getItemByInvIdAndPos(invTypeNum, pos);
            if (trunkItem == null || quantity <= 0) {
                // a quantity of 0 used to copy equips (nothing removed from storage, a copy added to the inventory)
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetUnknown)));
                return;
            }
            if (!HeroicRules.allowsOrdinaryStorage(HeroicRules.type(chr), trunkItem)) {
                refuseUntradable(chr);
                return;
            }
            if (ItemConstants.isEquip(trunkItem.getItemId())) {
                quantity = 1;
            }

            if (trunkItem.getQuantity() < quantity) {
                chr.getOffenseManager().addOffense("Tried getting more items than they had from trunk",
                        trunkItem.getQuantity(), quantity);
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetUnknown)));
                return;
            }

            if (takeItem(chr, trunk, trunkItem, quantity)) {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.update(TrunkType.TrunkRes_GetSuccess, trunk)));
            } else {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetUnknown)));
            }
        } else {
            chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetUnknown)));
        }
    }

    public static void handleTrunkGetMoney(InPacket inPacket, Char chr, Trunk trunk) {
        long reqMoney = inPacket.decodeLong();
        if (reqMoney == 0 || reqMoney == Long.MIN_VALUE) {
            chr.dispose(); // MIN_VALUE can't be negated: it used to corrupt the storage's mesos
            return;
        }
        boolean put = reqMoney < 0;
        long curMoney = chr.getMoney();
        if (put) {
            reqMoney = -reqMoney;
            if (reqMoney > curMoney) {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_PutNoMoney)));
                return;
            }

            if (!trunk.canAddMoney(reqMoney)) {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_PutMoneyExceedLimit)));
                return;
            }

            chr.deductMoney(reqMoney, ProgressionLog.Sink.TRANSFER);
            trunk.addMoney(reqMoney);
            chr.write(FieldPacket.trunkDlg(TrunkDlg.update(TrunkType.TrunkRes_MoneySuccess, trunk)));
        } else {
            if (reqMoney > trunk.getMoney()) {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetNoMoney)));
                return;
            }

            if (!chr.canAddMoney(reqMoney)) {
                chr.write(FieldPacket.trunkDlg(TrunkDlg.message(TrunkType.TrunkRes_GetMoneyExceedLimit)));
                return;
            }

            trunk.addMoney(-reqMoney);
            chr.addMoney(reqMoney);
            chr.write(FieldPacket.trunkDlg(TrunkDlg.update(TrunkType.TrunkRes_MoneySuccess, trunk)));
        }
    }
}
