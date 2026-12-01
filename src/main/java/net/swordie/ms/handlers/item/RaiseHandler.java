package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * "Raise" items (Item.wz/Etc/0422, info/uiData = UI/UIWindow2/raise/N): a quest item that is filled by dragging
 * other items onto its window, such as the Small Bottle of [Elodin] Thirst Quenching (37169), which takes Pure Water.
 * <p>
 * The amount put in is kept as the whole quest record of the raise item's quest (its infoNumber), which is what the
 * quest's end check (Check.img infoex, e.g. "9") and the window read. Each dragged item adds its own info/exp, up to
 * info/grade x info/exp of the raise item.
 * <p>
 * Raise items are the ones whose Item.wz info has consumeItem, grade and exp (ItemInfo.getConsumeItems, getGrade,
 * getInfoExp); what an item adds is its own info/exp. Items that take puzzle pieces (RAISE_ADD_PIECE) or fill from
 * hunting EXP have no consumeItem list and are left alone.
 */
public class RaiseHandler {

    private static final Logger log = LogManager.getLogger(RaiseHandler.class);
    // v272: raise item id (4), slot (2), item id (4), quest id (4)
    private static final int V272_INC_EXP_SIZE = 14;

    private record Raise(int itemId, int questId, int capacity, List<Integer> takes) {
    }

    /** the raise items the character holds, lowest id first */
    private static List<Raise> heldRaises(Char chr) {
        List<Raise> raises = new ArrayList<>();
        for (Item item : chr.getInventoryByType(InvType.ETC).getItems()) {
            ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
            if (ii == null || ii.getConsumeItems().isEmpty() || ii.getGrade() <= 0 || ii.getInfoExp() <= 0
                    || ii.getQuestIDs().isEmpty()
                    || raises.stream().anyMatch(r -> r.itemId() == item.getItemId())) {
                continue;
            }
            raises.add(new Raise(item.getItemId(), ii.getQuestIDs().iterator().next(),
                    ii.getGrade() * ii.getInfoExp(), ii.getConsumeItems()));
        }
        raises.sort(Comparator.comparingInt(Raise::itemId));
        return raises;
    }

    /** The record the raise item's quest keeps its fill in: the quest's infoNumber when it has one. */
    private static int recordId(int questId) {
        QuestInfo qi = QuestData.getQuestInfoById(questId);
        return qi != null && qi.getInfoNumber() > 0 ? qi.getInfoNumber() : questId;
    }

    /** Opening a raise item's window: GMS answers its quest's record, "0" before anything was put in. */
    @Handler(op = InHeader.RAISE_REFRESH)
    public static void handleRaiseRefresh(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 4) {
            return;
        }
        int raiseItemId = inPacket.decodeInt();
        Raise raise = heldRaises(chr).stream().filter(r -> r.itemId() == raiseItemId).findFirst().orElse(null);
        if (raise == null) {
            return;
        }
        QuestManager qm = chr.getQuestManager();
        Quest record = qm.getQuestById(recordId(raise.questId()));
        if (record == null) {
            return;
        }
        if (record.getQRValue() == null || record.getQRValue().isEmpty()) {
            record.setQrValue("0");
        }
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(record)));
    }

    @Handler(op = InHeader.RAISE_INC_EXP)
    public static void handleRaiseIncExp(Char chr, InPacket inPacket) {
        try {
            if (inPacket.getUnreadAmount() < V272_INC_EXP_SIZE) {
                log.warn("RAISE_INC_EXP from {}: {} bytes, expected {}", chr.getName(), inPacket.getUnreadAmount(),
                        V272_INC_EXP_SIZE);
                return;
            }
            int raiseItemId = inPacket.decodeInt();
            short slot = inPacket.decodeShort();
            int itemId = inPacket.decodeInt();
            inPacket.decodeInt(); // the raise item's quest
            fill(chr, heldRaises(chr), raiseItemId, slot, itemId);
        } finally {
            chr.dispose();
        }
    }

    /** One item dragged onto a raise item's window (raiseItemId 0 when the client didn't say which). */
    private static void fill(Char chr, List<Raise> raises, int raiseItemId, int slot, int itemId) {
        ItemInfo ingredientInfo = ItemData.getItemInfoByID(itemId);
        int exp = ingredientInfo == null ? 0 : ingredientInfo.getInfoExp();
        QuestManager qm = chr.getQuestManager();
        Raise raise = null;
        for (Raise r : raises) {
            if ((raiseItemId == 0 || r.itemId() == raiseItemId) && r.takes().contains(itemId)
                    && qm.hasQuestInProgress(r.questId())) {
                raise = r;
                break;
            }
        }
        if (raise == null || exp <= 0) {
            return;
        }
        int recordId = recordId(raise.questId());
        Quest record = qm.getQuestById(recordId);
        if (record == null) {
            record = QuestData.createQuestFromId(recordId);
            if (record == null) {
                return;
            }
            qm.addQuest(record);
        }
        int filled = 0;
        try {
            String qr = record.getQRValue();
            filled = qr == null || qr.isEmpty() ? 0 : Integer.parseInt(qr.trim());
        } catch (NumberFormatException e) {
            filled = 0;
        }
        if (filled >= raise.capacity()) {
            return;
        }
        Item ingredient = null;
        if (slot > 0) {
            Item atSlot = chr.getInventoryByType(InvType.ETC).getItemBySlot(slot);
            if (atSlot == null || atSlot.getItemId() != itemId) {
                atSlot = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(slot);
            }
            if (atSlot != null && atSlot.getItemId() == itemId) {
                ingredient = atSlot;
            }
        }
        if (ingredient == null) {
            ingredient = chr.getInventoryByType(ingredientInfo.getInvType()).getItemByItemID(itemId);
        }
        if (ingredient == null) {
            return;
        }
        chr.consumeItem(ingredient, 1);
        record.setQrValue(String.valueOf(Math.min(raise.capacity(), filled + exp)));
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(record)));
        if (recordId != raise.questId()) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
        }
    }
}
