package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.FileTime;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** The quest records GMS sends around a title change: the title window's state (19019) and the Quick Menu date (1955). */
public final class TitleActivation {

    public static final int TITLE_WINDOW_RECORD = 19019;
    /**
     * 272: the title preset record, "0=&lt;title&gt;;mig=1" (preset 0 holds the worn title; mig=1 marks the titles moved
     * here). At field entry the client wears the preset's title (0x145fec360), so without it a title comes off. The id
     * is also an old Quest.wz event quest, so the record is kept as not started.
     */
    public static final int PRESET_RECORD = 103039;
    private static final String WORN_PRESET = "0=";
    private static final String MIGRATED = "mig=1";
    private static final DateTimeFormatter ENTRY_DATE = DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final DateTimeFormatter EXPIRY_DATE = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss:SSS");
    private static final String NO_DATE = "0";

    private TitleActivation() {
    }

    /** The four title window records sent before the items when the title is changed in the middle of a map. */
    static void sendRecords(Char chr, int nickItem, Item item) {
        for (String value : windowStates(nickItem, item)) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(TITLE_WINDOW_RECORD, value)));
        }
    }

    static List<String> windowStates(int nickItem, Item item) {
        List<String> states = new ArrayList<>();
        if (nickItem == 0 || item == null) {
            states.add("id=0");
            states.add("date=0;id=0");
            states.add("date=0;id=0;slotpos=0");
            states.add("date=0;id=0;expired=1;slotpos=0");
            return states;
        }
        String date = expiryDate(item);
        String id = ";id=" + nickItem;
        states.add("date=0" + id + ";expired=1;slotpos=0");
        states.add("date=" + date + id + ";expired=1;slotpos=0");
        states.add("date=" + date + id + ";expired=1;slotpos=" + item.getBagIndex());
        states.add("date=" + date + id + ";expired=0;slotpos=" + item.getBagIndex());
        return states;
    }

    static String expiryDate(Item item) {
        if (!item.hasExpireDate()) {
            return NO_DATE;
        }
        return item.getDateExpire().toWireDateTime().format(EXPIRY_DATE);
    }

    /** GMS sends "mig=1" alone to a character without a title; "0=0" for a title taken off is inferred. */
    static String presetValue(int nickItem, boolean hadTitle) {
        return nickItem == 0 && !hadTitle ? MIGRATED : WORN_PRESET + nickItem + ";" + MIGRATED;
    }

    /** The preset record set to the worn title, sent only when it changes (after a wear). */
    public static void syncPreset(Char chr) {
        updatePreset(chr, false);
    }

    /** The preset record set to the worn title and sent as it is: GMS sends it at every login, before SET_FIELD. */
    public static void sendPreset(Char chr) {
        updatePreset(chr, true);
    }

    private static void updatePreset(Char chr, boolean always) {
        Quest record = chr.getQuestManager().getQuests()
                .computeIfAbsent(PRESET_RECORD, id -> new Quest(id, QuestStatus.NotStarted));
        String current = record.exMessageValue();
        String value = presetValue(chr.getNickItem(), current.startsWith(WORN_PRESET));
        if (!always && value.equals(current)) {
            return;
        }
        if (record.keepsExBesideRecord()) {
            record.setQrValueEx(value);
        } else {
            record.setQrValue(value);
        }
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    /** The server's clock as the Quick Menu record carries it, with the menu's own slots after it when the character has them. */
    static void sendEntryDate(Char chr) {
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(QuickMenuLayout.RECORD, entryValue(chr, LocalDateTime.now(ZoneOffset.UTC)))));
    }

    static String entryValue(Char chr, LocalDateTime now) {
        StringBuilder value = new StringBuilder("date=").append(now.format(ENTRY_DATE));
        Quest menu = chr.getQuestManager().getQuestById(QuickMenuLayout.RECORD);
        if (menu != null) {
            menu.convertQRValueToProperties();
            for (Map.Entry<String, String> slot : menu.getProperties().entrySet()) {
                if (!slot.getKey().equals("date")) {
                    value.append(';').append(slot.getKey()).append('=').append(slot.getValue());
                }
            }
        }
        return value.toString();
    }
}
