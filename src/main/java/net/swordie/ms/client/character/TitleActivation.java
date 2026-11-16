package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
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
