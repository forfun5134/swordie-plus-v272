package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.eventlist.EventList;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Operation Ultima (Event List tab 4, rows 0 to 99; UI.wz UIMake 1794..1797, 1806 and 1726). The story quest 103101 and its FOB
 * (450001005), and the windows the sub-entries open.
 *
 * <p>Windows: 1794 Ultima Report, 1795 Supply Report, 1796 Training Report, 1797 Ultima Archive, 1806 Etherion Relics
 * and 1726 Shadow Bounties. The sub-windows only open on top of 1794, so every open sends 1794 first.
 *
 * <p>Records the windows read: 600527 (EXP coupons), 600528/600529 (supply ladder claims), 600550 (Training Report),
 * 600552 (Etherion Relics), 103122 (relic level-reward toggle), 103113/103125 (Shadow Supplies) and 506229 (Shadow
 * Bounties). They are re-sent whole at login and on a channel change, as {@code ChallengerPass} does, because the
 * client drops them on the new connection.
 */
public final class UltimaEvent {

    public static final int REPORT = 1794;
    public static final int SUPPLY = 1795;
    public static final int TRAINING = 1796;
    public static final int ARCHIVE = 1797;
    public static final int RELICS = 1806;
    public static final int BOUNTIES = 1726;

    /** The forward operating base itself: the script's own name, pt_in_993299900, and String.wz "Forward Operating Base". */
    public static final int FOB_MAP = 993299900;
    public static final int STORY_QUEST = 103101;
    public static final int MIN_LEVEL = 101;

    static final int SUPPLY_COUPON_RECORD = 600527;
    static final int SUPPLY_CLAIM_RECORD = 600528;
    static final int SUPPLY_CLAIM_RECORD_2 = 600529;
    static final int ARCHIVE_RECORD = 600530;
    static final int TRAINING_RECORD = 600550;
    static final int RELIC_RECORD = 600552;
    static final int RELIC_TOGGLE_RECORD = 103122;
    static final int ATTEND_RECORD = 600546;

    private static final int[] RECORDS = {SUPPLY_COUPON_RECORD, SUPPLY_CLAIM_RECORD, SUPPLY_CLAIM_RECORD_2,
            ARCHIVE_RECORD, TRAINING_RECORD, RELIC_RECORD, RELIC_TOGGLE_RECORD, ATTEND_RECORD};

    private static final DateTimeFormatter EVENT_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");
    /** Event List tab 4, row 1 (Ultima Report): the entry whose period the sub-events share. */
    private static final int EVENT_CATEGORY = 4;
    private static final int EVENT_ID = 1;
    /** One entry's parsed period, kept by its raw start/end text so a changed entry is re-read. */
    private record Period(LocalDateTime start, LocalDateTime end) {
    }

    private static final Map<String, Period> PERIODS = new ConcurrentHashMap<>();

    private UltimaEvent() {
    }

    /** Opens a window; the scripts decide who may open it, not this. */
    public static void open(Char chr, int window) {
        if (window == REPORT) {
            // the report's own open is the check-in's other trigger beside the login sync; both are idempotent
            UltimaReport.checkIn(chr);
        }
        // only the three report sub-windows are UIMake children of 1794 (parentUINum), so only they need it up first.
        // Etherion (1806) and Shadow Bounties (1726) are standalone windows and open alone; Etherion's own children
        // (1807/1808/1817) are parented to 1806, not to the report.
        if (window == SUPPLY || window == TRAINING || window == ARCHIVE) {
            chr.write(FieldPacket.openUI(REPORT));
        }
        if (window == TRAINING) {
            UltimaTraining.onOpen(chr);
        }
        if (window == EtherionRelics.ACTIVATE || window == EtherionRelics.ENCHANT
                || window == EtherionRelics.LEVEL_REWARDS) {
            chr.write(FieldPacket.openUI(RELICS));
        }
        if (window == ARCHIVE) {
            // the row buttons are drawn from 600530 at open, so their states must be current before the window is sent
            UltimaArchive.refresh(chr);
        }
        chr.write(FieldPacket.openUI(window));
    }

    /** The Event List's report entry opens the Supply Report with it, as GMS does (q103101s opens 1794 and 1795). */
    public static void openReport(Char chr) {
        open(chr, REPORT);
        chr.write(FieldPacket.openUI(SUPPLY));
    }

    /** Re-sends the records the windows read, when they exist; a record the character never had is not created. */
    public static void sync(Char chr) {
        if (chr.getQuestManager() == null || chr.getScriptManager() == null) {
            return;
        }
        finishStoryIfStuck(chr);
        UltimaReport.checkIn(chr);
        for (int record : RECORDS) {
            resend(chr, record);
        }
        UltimaArchive.sync(chr);
        UltimaTraining.sync(chr);
        EtherionRelics.sync(chr);
        ShadowBounties.sync(chr);
        ShadowSupplies.sync(chr);
        // the tree the 1795/1797 reward slots read their icons from; GMS sends it once per channel entry
        OutPacket table = UltimaRewardTable.table();
        if (table != null) {
            chr.write(table);
        }
    }

    /**
     * The Event List hides the whole Operation Ultima group when 103101 is neither not-started (row 0) nor completed
     * (rows 1 to 5), so a half-finished story leaves no entry at all. A character that started it and stopped heals here.
     */
    private static void finishStoryIfStuck(Char chr) {
        Quest story = chr.getQuestManager().getQuestById(STORY_QUEST);
        if (story != null && story.getStatus() == QuestStatus.Started) {
            chr.getQuestManager().completeQuestSilently(STORY_QUEST);
        }
    }

    /** @return whether this character finished the Operation Ultima story quest, which shows the sub-entries */
    public static boolean started(Char chr) {
        return chr.getQuestManager() != null && chr.getQuestManager().hasQuestCompleted(STORY_QUEST);
    }

    /** The Event List entry's period in the server's time zone; closed without the entry. */
    public static boolean inPeriod() {
        return inPeriod(EVENT_CATEGORY, EVENT_ID);
    }

    /** The period of one Event List entry, as {@link #inPeriod()} reads row 1. */
    static boolean inPeriod(int category, int id) {
        Period period = period(category, id);
        if (period == null) {
            return false;
        }
        LocalDateTime now = ResetClock.now().toLocalDateTime();
        return (period.start() == null || !now.isBefore(period.start()))
                && (period.end() == null || now.isBefore(period.end()));
    }

    /** @return the period of an entry, or null when the entry does not exist */
    private static Period period(int category, int id) {
        EventList.Entry entry = EventList.find(category, id);
        if (entry == null) {
            return null;
        }
        String key = entry.start() + "|" + entry.end();
        return PERIODS.computeIfAbsent(key, k -> new Period(
                entry.start().isBlank() ? null : LocalDateTime.parse(entry.start(), EVENT_DATE),
                entry.end().isBlank() ? null : LocalDateTime.parse(entry.end(), EVENT_DATE).plusMinutes(1)));
    }

    /** @return the shared period's start in the reset zone, or null when the entry has none (or does not exist) */
    static LocalDateTime periodStart() {
        Period period = period(EVENT_CATEGORY, EVENT_ID);
        return period == null ? null : period.start();
    }

    /** Event List tab 4, row 99: the forward operating base the story quest's own warp also names (103101 rMap). */
    public static void warpToFob(Char chr) {
        if (chr.getFieldID() == FOB_MAP) {
            chr.chatMessage("You're already at the forward operating base.");
            return;
        }
        chr.warp(FOB_MAP);
    }

    private static void resend(Char chr, int record) {
        String value = chr.getScriptManager().getQRValue(record);
        if (value != null && !value.isEmpty()) {
            chr.getScriptManager().setQRValue(record, value, true);
        }
    }
}
