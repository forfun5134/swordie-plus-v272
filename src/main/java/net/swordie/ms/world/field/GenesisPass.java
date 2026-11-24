package net.swordie.ms.world.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Locale;

/**
 * The Genesis Pass (Cash 5681478, script cash_5681478): a character on the Genesis Weapon liberation applies it to
 * itself once. Applying it writes the pass records GMS v272 writes and takes the item (GMS log "Possibly Use Genesis
 * Pass 3" 20:23:40.363-.395). The pass perks (Traces of Darkness x3, Genesis parties of 6, the boss stat buff, the soul
 * box at the final awakening) read those records; none of them is run here yet.
 */
public final class GenesisPass {

    private static final Logger log = LogManager.getLogger();

    public static final int ITEM = 5681478;
    /** the Cash Shop commodity that sells the pass (GMS login table UNK_PASS_ITEM_245 names this SN) */
    public static final int PASS_SN = 130000120;
    /** [Genesis Weapon] After the Destined Battle, the quest the Event List entry 6/0 asks for */
    public static final int AFTER_DESTINED_BATTLE = 35651;
    /** the Genesis Pass window (the pass list's entry 0, UI.wz UIWindowEvent) */
    public static final int WINDOW = 1661;
    /** the Genesis Pass Plus window */
    public static final int PLUS_WINDOW = 1792;
    /** the client reads the pass from this record (UNK_PASS_ITEM_245 names it with the key passItem) */
    public static final int RECORD = 102403;
    /** [Genesis Pass Plus] record (Quest.wz 103115 Act setEx qrID 600521) */
    public static final int PLUS_RECORD = 600521;
    /** [Genesis Weapon] Traces of Von Leon the Lion King: the first liberation quest the pass asks for */
    public static final int TRACES_OF_VON_LEON = 35658;
    /** Quest.wz 35658 recommend/lvmin; the pass's refusal names Lv. 255+ */
    public static final int MIN_LEVEL = 255;
    private static final int PASS_INDEX = 0;
    private static final int PASS_RECORD_KEY = 15;
    private static final int USED = 1;
    private static final String KEY_ITEM = "passItem";
    private static final String KEY_USE = "passUse";
    private static final String KEY_CHARACTER = "CID";
    private static final String KEY_WORLD = "WID";
    private static final String KEY_CAN_START = "canStart";
    /** GMS 272.3 extended the pass period by a week (Item.wz 272 0568.img/05681478/info/endUseDate 202702092359) */
    private static final LocalDateTime PERIOD_END = LocalDateTime.of(2027, 2, 16, 23, 59);
    private static final DateTimeFormatter USE_TIME = DateTimeFormatter.ofPattern("yyMMddHHmm");
    private static final DateTimeFormatter PERIOD = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) h:mm a", Locale.US);
    /** GMS v272, 2026-11-22 21:58:14: buying the pass before the Genesis line is under way. */
    static final String PURCHASE_REFUSAL =
            "You can only purchase this after the character began the challenge awakens the Genesis Weapon.";

    private GenesisPass() {
    }

    /** Lv. 255+ with Traces of Von Leon in progress or done, as the refusal GMS shows says. */
    public static boolean canUse(Char chr) {
        QuestManager qm = chr.getQuestManager();
        return chr.getLevel() >= MIN_LEVEL
                && (qm.hasQuestInProgress(AFTER_DESTINED_BATTLE) || qm.hasQuestCompleted(AFTER_DESTINED_BATTLE)
                || qm.hasQuestInProgress(TRACES_OF_VON_LEON) || qm.hasQuestCompleted(TRACES_OF_VON_LEON));
    }

    /**
     * The Cash Shop's refusal for the pass commodity, as GMS sent it (2026-11-22 21:58:14, MESSAGE type 11,
     * 94 characters), or null when the account may buy it.
     */
    public static String cashShopRefusal(Char chr, int sn) {
        return sn == PASS_SN && !canUse(chr) ? PURCHASE_REFUSAL : null;
    }

    public static boolean applied(Char chr) {
        Quest record = chr.getQuestManager().getQuestById(RECORD);
        return record != null && record.getProperty(KEY_USE) != null;
    }

    /** The end of the pass period as the pass dialogs print it */
    public static String periodText() {
        return PERIOD.format(PERIOD_END);
    }

    public static String worldName(Char chr) {
        return chr.getWorld() == null ? "" : chr.getWorld().getName();
    }

    /** The Event List's Genesis Pass row (6/0, script genesisPass_openUI): the window, with its records current. */
    public static void open(Char chr) {
        sync(chr);
        chr.write(passWindow(PASS_INDEX));
    }

    /** The Event List's Genesis Pass Plus row (6/1, script genesisPassPlus2606_openUI): window 1792. */
    public static void openPlus(Char chr) {
        sync(chr);
        chr.write(FieldPacket.openUI(PLUS_WINDOW));
    }

    /**
     * Re-sends both pass records and the keyed record the client keeps in memory, as the windows read all three and
     * the client drops them on a new connection.
     */
    public static void sync(Char chr) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest record = qm.getQuestById(RECORD);
        if (record != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
        }
        Quest plus = qm.getQuestById(PLUS_RECORD);
        if (plus != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(plus)));
        }
        if (applied(chr)) {
            chr.write(WvsContext.message(MessagePacket.keyedRecordMessage(PASS_RECORD_KEY,
                    KEY_ITEM + "=" + ITEM)));
        }
    }

    /**
     * Applies the pass held by the character: the records, the item taken with its effect, the pass window and the
     * two chat lines, in GMS's order. False (nothing written) when the character no longer holds it.
     */
    public static boolean apply(Char chr, int itemId) {
        Item item = chr.getInventoryByType(InvType.CASH).getItemByItemID(itemId);
        if (item == null || item.getQuantity() < USED) {
            log.warn("Genesis Pass {} not held by {} when applied", itemId, chr.getName());
            return false;
        }
        var sm = chr.getScriptManager();
        String passItem = String.valueOf(itemId);
        sm.setQuestEx(RECORD, KEY_ITEM, passItem);
        sm.setQuestEx(RECORD, KEY_USE, ResetClock.now().format(USE_TIME));
        sm.setQuestEx(PLUS_RECORD, KEY_CHARACTER, String.valueOf(chr.getId()));
        sm.setQuestEx(PLUS_RECORD, KEY_WORLD, String.valueOf(chr.getWorld().getWorldId().getVal()));
        sm.setQuestEx(PLUS_RECORD, KEY_CAN_START, String.valueOf(USED));
        chr.write(WvsContext.message(MessagePacket.keyedRecordMessage(PASS_RECORD_KEY, KEY_ITEM + "=" + passItem)));
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.write(WvsContext.inventoryOperation(false, false, new ArrayList<>()));
        chr.consumeItem(item, USED, false);
        chr.write(UserPacket.effect(Effect.gainQuestItem(itemId, -USED)));
        chr.write(passWindow(PASS_INDEX));
        chr.write(WvsContext.message(MessagePacket.colorChatMessage(ChatType.GameDesc,
                usedUpLine(itemId, USED, item.getInvType()))));
        chr.write(WvsContext.message(MessagePacket.systemMessage(appliedLine())));
        return true;
    }

    public static OutPacket passWindow(int index) {
        OutPacket out = new OutPacket(OutHeader.PASS_WINDOW_244);
        out.encodeInt(index);
        return out;
    }

    static String usedUpLine(int itemId, int count, InvType inventory) {
        return String.format("You used up %d %s item. (%s)", count, StringData.getItemStringById(itemId), inventory);
    }

    static String appliedLine() {
        return "The Genesis Pass has been applied. Defeat the afterimages of the Commanders to collect Traces of "
                + "Darkness used to awaken the Genesis Weapon. Perks from the Genesis Pass last until " + periodText()
                + " .";
    }
}
