package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.RandomPortalPool;
import net.swordie.ms.life.RandomPortal;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.Util;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * House rule (2026-11-28): 65514 [The Asura Crisis] Hidden Mana Shrines, a daily, asks the player to enter three
 * Hidden Mana Shrines through portals that open at random in hunting zones (Check 1: record 501082 CaveToday >= 3).
 * Nothing opened those portals. Here a kill in a hunting map near the player's level can open one, for that player
 * only (a random portal of type Event, scripts/portal/random_portal_event.py). Inside is Ayame's Oda ambush
 * (PL_Sengoku3_CaveEnter), and clearing it counts one shrine for the day and goes back to the map it was entered from.
 * The quest is autoComplete, so RevivedStoryQuests hands it in at the third.
 */
public final class AsuraManaShrines {

    public static final int QUEST = 65514;
    public static final int RECORD = 501082;
    public static final String COUNT_KEY = "CaveToday", DATE_KEY = "date", FROM_KEY = "from";
    public static final int DAILY_SHRINES = 3;
    static final int MIN_LEVEL = 101; // the quest's lvmin
    static final int LEVEL_RANGE = 20; // the map's average mob level within this of the player's
    static final int CHANCE = 100; // out of 10,000 per kill (1%)
    static final long COOLDOWN_MS = 60_000;
    static final int LIFETIME_MS = 3 * 60_000;

    /** when this login last opened a portal */
    private static final Map<Char, Long> lastOpened = Collections.synchronizedMap(new WeakHashMap<>());

    private AsuraManaShrines() {
    }

    /** Whether a kill may open a shrine portal (before the chance roll). */
    static boolean mayOpen(boolean questOn, int caveToday, boolean huntingField, int mobLevel, int chrLevel,
                           boolean portalHere, long lastOpenedMs, long nowMs) {
        return questOn && caveToday < DAILY_SHRINES && huntingField && !portalHere
                && mobLevel >= chrLevel - LEVEL_RANGE
                && mobLevel <= chrLevel + LEVEL_RANGE && chrLevel >= MIN_LEVEL
                && nowMs - lastOpenedMs >= COOLDOWN_MS;
    }

    /** Today's shrine count from the record (key=value;...), 0 when the record is from another day. */
    static int countToday(String record, String today) {
        if (record == null || record.isEmpty() || !today.equals(key(record, DATE_KEY))) {
            return 0;
        }
        try {
            return Integer.parseInt(key(record, COUNT_KEY));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static String key(String record, String key) {
        for (String prop : record.split(";")) {
            int idx = prop.indexOf('=');
            if (idx > 0 && prop.substring(0, idx).equals(key)) {
                return prop.substring(idx + 1);
            }
        }
        return null;
    }

    private static String record(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(RECORD);
        return q == null ? null : q.getQRValue();
    }

    public static int countToday(Char chr) {
        return countToday(record(chr), ResetClock.todayYYMMDD());
    }

    /** Mob kill: maybe open a shrine portal for this player. */
    public static void onMobKill(Char chr) {
        try {
            var field = chr.getField();
            QuestManager qm = chr.getQuestManager();
            if (field == null || qm == null || !qm.hasQuestInProgress(QUEST)) {
                return;
            }
            boolean hunting = field.isChannelField() && !field.getInfo().isTown() && field.getMobGens().size() > 0;
            boolean portalHere = field.getLifes().values().stream()
                    .anyMatch(l -> l instanceof RandomPortal rp && rp.getCharID() == chr.getId());
            if (!mayOpen(true, countToday(chr), hunting, field.getInfo().getAverageMobLevel(), chr.getLevel(),
                    portalHere, lastOpened.getOrDefault(chr, 0L), System.currentTimeMillis())
                    || !Util.succeedProp(CHANCE, 10_000)) {
                return;
            }
            open(chr);
        } catch (Exception e) {
            org.apache.logging.log4j.LogManager.getLogger(AsuraManaShrines.class)
                    .error("AsuraManaShrines: kill of char " + chr.getId(), e);
        }
    }

    /** Opens a shrine portal by the player now (also !manashrine). */
    public static boolean open(Char chr) {
        var field = chr.getField();
        Position pos = field.getRandomPosOnWalkableFoothold(50, false);
        if (pos == null) {
            return false;
        }
        lastOpened.put(chr, System.currentTimeMillis());
        RandomPortal portal = new RandomPortal(RandomPortal.Type.Event, pos, chr.getId());
        field.addLifeForTime(portal, LIFETIME_MS);
        chr.write(RandomPortalPool.created(portal));
        chr.chatMessage("A Hidden Mana Shrine has appeared nearby! It will close in 3 minutes.");
        return true;
    }

    /**
     * The daily starts (again): its count starts from 0, or yesterday's CaveToday=3 would meet today's hand-in at once
     * (the Check compares CaveToday alone).
     */
    public static void onQuestStart(Char chr) {
        var sm = chr.getScriptManager();
        sm.setQuestEx(RECORD, DATE_KEY, ResetClock.todayYYMMDD());
        sm.setQuestEx(RECORD, COUNT_KEY, "0");
    }

    /** The portal script: where to come back to once the shrine is cleared. */
    public static void rememberEntry(Char chr) {
        chr.getScriptManager().setQuestEx(RECORD, FROM_KEY, String.valueOf(chr.getFieldID()));
    }

    /** The map the shrine portal was entered from (rememberEntry), or 0. */
    public static int entryMap(Char chr) {
        return entryMap(record(chr));
    }

    static int entryMap(String record) {
        try {
            String f = record == null || record.isEmpty() ? null : key(record, FROM_KEY);
            return f == null ? 0 : Integer.parseInt(f);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The shrine is cleared: one more for today. Returns the map to go back to. */
    public static int recordClear(Char chr) {
        var sm = chr.getScriptManager();
        String rec = record(chr);
        int from = entryMap(rec);
        sm.setQuestEx(RECORD, DATE_KEY, ResetClock.todayYYMMDD());
        sm.setQuestEx(RECORD, COUNT_KEY, String.valueOf(Math.min(DAILY_SHRINES, countToday(rec,
                ResetClock.todayYYMMDD()) + 1)));
        RevivedStoryQuests.check(chr); // the third hands the daily in
        return from;
    }
}
