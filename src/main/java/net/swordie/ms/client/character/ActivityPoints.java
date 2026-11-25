package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;

/** The record of quest-ex 101635: the Combat Power (MaxAP the highest, RecentAP the latest, and when it was last updated). */
public final class ActivityPoints {

    private static final Logger log = LogManager.getLogger(ActivityPoints.class);
    public static final int RECORD = 101635;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    public static final String MAX_KEY = "MaxAP";
    private static final String RECENT_KEY = "RecentAP";
    private static final String DATE_KEY = "Date";
    /** Server-only record (QuestManager.HIDDEN_RECORD_FIRST..LAST, never sent to the client) for the boss-entry points. */
    public static final int POINTS_RECORD = 89999914;
    private static final String POINTS_KEY = "Points";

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

    /**
     * Adds boss-entry points to our own server-only record. GMS has no record for them (101635 is the Combat Power; its
     * every write in the v272 logs is a level-up or login report), so nothing is sent and 101635 stays as GMS writes it.
     */
    public static void award(Char chr, int points) {
        chr.getQuestManager().setHiddenRecord(POINTS_RECORD, POINTS_KEY + "=" + (points(chr) + points));
    }

    /** The boss-entry points earned so far (the server-only record, never 101635). */
    public static long points(Char chr) {
        String record = chr.getQuestManager().getHiddenRecord(POINTS_RECORD);
        String text = record == null ? null : readText(record, POINTS_KEY);
        return text == null ? 0 : Long.parseLong(text);
    }

    private static void send(Char chr, String value) {
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(RECORD, value)));
    }
}
