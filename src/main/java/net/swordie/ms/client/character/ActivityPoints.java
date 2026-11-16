package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/** The record of quest-ex 101635: the highest total (at a level-up, the Combat Power), the latest total and when it was last updated. */
public final class ActivityPoints {

    private static final Logger log = LogManager.getLogger(ActivityPoints.class);
    public static final int RECORD = 101635;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    public static final String MAX_KEY = "MaxAP";
    private static final String RECENT_KEY = "RecentAP";
    private static final String DATE_KEY = "Date";

    private ActivityPoints() {
    }

    public static String value(long max, long recent, String date) {
        return MAX_KEY + "=" + max + ";" + RECENT_KEY + "=" + recent + ";" + DATE_KEY + "=" + date;
    }

    /**
     * A level gained: GMS v272 keeps the highest Combat Power here and sends the record only when the new level's
     * Combat Power is above it. A new minute is sent first with the old totals; a record never written is built up key
     * by key, as the first login writes it.
     */
    public static void onLevelUp(Char chr) {
        long cp;
        try {
            cp = CombatPower.compute(chr);
        } catch (Exception e) {
            log.error("Could not work out the Combat Power of " + chr.getName() + " at Lv. " + chr.getLevel(), e);
            return;
        }
        update(chr, cp, DATE.format(ZonedDateTime.now(ZoneOffset.UTC)));
    }

    static void update(Char chr, long cp, String date) {
        String record = chr.getQuestManager().getHiddenRecord(RECORD);
        String last = value(cp, cp, date);
        if (record == null || record.isEmpty()) {
            send(chr, DATE_KEY + "=" + date);
            send(chr, MAX_KEY + "=" + cp + ";" + DATE_KEY + "=" + date);
        } else {
            long max = read(chr, MAX_KEY);
            if (cp <= max) {
                return;
            }
            long recent = read(chr, RECENT_KEY);
            if (!date.equals(readText(record, DATE_KEY))) {
                send(chr, value(max, recent, date));
            }
            send(chr, value(cp, recent, date));
        }
        send(chr, last);
        chr.getQuestManager().setHiddenRecord(RECORD, last);
    }

    private static String readText(String record, String key) {
        for (String part : record.split(";")) {
            if (part.startsWith(key + "=")) {
                return part.substring(key.length() + 1);
            }
        }
        return null;
    }

    public static long read(Char chr, String key) {
        String record = chr.getQuestManager().getHiddenRecord(RECORD);
        String text = record == null ? null : readText(record, key);
        return text == null ? 0 : Long.parseLong(text);
    }

    /** Adds points: the client is sent the record as it was, then with the new highest total, then with the new latest total. */
    public static void award(Char chr, int points) {
        long max = read(chr, MAX_KEY);
        long recent = read(chr, RECENT_KEY);
        String date = DATE.format(ZonedDateTime.now(ZoneOffset.UTC));
        long total = max + points;
        send(chr, value(max, recent, date));
        send(chr, value(total, recent, date));
        String last = value(total, total, date);
        send(chr, last);
        chr.getQuestManager().setHiddenRecord(RECORD, last);
    }

    private static void send(Char chr, String value) {
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(RECORD, value)));
    }
}
