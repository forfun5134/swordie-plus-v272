package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.packet.ContentPacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.ProgressMessageColourType;
import net.swordie.ms.enums.ProgressMessageFontType;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Legion Champions (v265). The client keeps the whole system in quest records (CWvsContext champion list builder
 * 0x140f4f7c0, slot count 0x140f4f6d0):
 * <ul>
 *     <li>504775 "[Legion] Champion's Path": start=1 unlocks the window, num = open slots (client default 2, at
 *     most 6).</li>
 *     <li>504782 + slot (0-5): cid = the champion's character id, rank = 0 (C) to 5 (SSS), -1 when empty, time,
 *     power (combat power).</li>
 *     <li>102198 on each character: isChampion=1 lets it take the rank trials (102241, 102187-102190), clear=1 once
 *     the trial boss is beaten.</li>
 * </ul>
 * Requests come on UNION_CHAMPION_REQUEST 1127: int type, byte slot, then type 0 (register, button 13 in
 * 0x1421db650): long, the current slot list (byte n, n x (byte has, [long])), int character id, int; type 1
 * (unregister, only by the champion itself: 0x1421de8f0, SID_UNION_CHAMPION_UNREGISTER_*); type 2 (rank up after
 * that rank's trial: 0x1421de7a0, checks 0x140f509d0).
 * The champions are kept per account in union_champions.
 */
public class ChampionModule {

    private static final Logger log = LogManager.getLogger();

    public static final int PATH_QUEST = QuestConstants.UNION_CHAMPION_PATH;
    public static final int SLOT_QUEST_BASE = 504782;
    public static final int TRIAL_RECORD = 102198;
    public static final int MAX_SLOTS = 6;
    public static final int BASE_SLOTS = 2;
    public static final int MAX_RANK = 5;
    /** Trial quest for the rank up from rank i to i + 1 (Etc/unionChampion.img advancement/i/questID). */
    public static final int[] TRIAL_QUESTS = {102241, 102187, 102188, 102189, 102190};

    private static final int REG_DUPLICATE = 1;
    private static final int NOT_THIS_CHAR = 7;
    private static final int RANK_MAX = 9;
    private static final int RES_COMMON = 99;
    /** GMS refuses a champion below Lv. 260 or before the 4th job advancement (Sir Hamselot's Say, {@link #TOO_LOW}). */
    public static final int MIN_LEVEL = 260;
    private static final int FOURTH_JOB_LEVEL = 4;
    /** Quest.wz 504775 Check/0 unionlevelMin: the Legion level of Legendary Legion I. */
    public static final int PATH_LEGION_LEVEL = 8000;
    public static final String REGISTER_SCRIPT = "union_champion_add";
    public static final String TOO_LOW_SCRIPT = "union_champion_too_low";
    public static final String TOO_LOW = "Only #bLv. 260+ characters that have completed the 4th Job Advancement#k can be"
            + " added as Champions.\r\nTry again after you level up more.";
    private static final int ADDED_FONT_SIZE = 20;
    private static final String ADDED_SYSTEM_MESSAGE = " has been added as Champion. Log in with this Champion to accept"
            + " the Champion Warm-up Match from Imperial Knight Sir Hamselot or challenge the Champion Raid: Draco Isle.";

    private static void result(Char chr, int type, int code) {
        chr.write(ContentPacket.championResult(type, code, 0, 0));
    }

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    public static final class Slot {
        public int charId;
        public int rank;
        public long regTime;
    }

    private static final Map<Integer, Slot[]> accounts = new ConcurrentHashMap<>();

    // ------------------------------------------------------------------------------------------------------ state

    public static Slot[] getSlots(Account acc) {
        return accounts.computeIfAbsent(acc.getId(), id -> {
            Slot[] slots = new Slot[MAX_SLOTS];
            for (Map<String, Object> row : DatabaseManager.queryRows("SELECT slot AS s, charid AS c, `rank` AS r, "
                    + "regtime AS t FROM union_champions WHERE accid = ?", id)) {
                int s = ((Number) row.get("s")).intValue();
                if (s < 0 || s >= MAX_SLOTS) {
                    continue;
                }
                Slot slot = new Slot();
                slot.charId = ((Number) row.get("c")).intValue();
                slot.rank = ((Number) row.get("r")).intValue();
                slot.regTime = ((Number) row.get("t")).longValue();
                slots[s] = slot;
            }
            return slots;
        });
    }

    /** Writes one slot (null = empty); false when the database refused, so the caller keeps the old slot. */
    private static boolean saveSlot(Account acc, int s, Slot slot) {
        try {
            if (slot == null) {
                DatabaseManager.executeQuery("DELETE FROM union_champions WHERE accid = ? AND slot = ?", acc.getId(), s);
            } else {
                DatabaseManager.executeQuery("INSERT INTO union_champions (accid, slot, charid, `rank`, regtime) VALUES "
                                + "(?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE charid = VALUES(charid), `rank` = VALUES(`rank`), "
                                + "regtime = VALUES(regtime)", acc.getId(), s, slot.charId, slot.rank, slot.regTime);
            }
            return true;
        } catch (DatabaseException e) {
            log.warn("Legion Champion slot " + s + " of account " + acc.getId() + " was not saved");
            return false;
        }
    }

    public static boolean isUnlocked(Char chr) {
        return chr.getQuestManager().hasQuestCompleted(PATH_QUEST) || isUnlocked(chr.getAccount());
    }

    private static boolean isUnlocked(Account acc) {
        return acc != null && acc.getCompletedAccountQuests() != null
                && acc.getCompletedAccountQuests().contains(PATH_QUEST);
    }

    /**
     * Champion's Path done before it was account-wide: a character that finished it, or any champion (registering
     * one needs the quest), records it for the account, and this character gets it like the account's other quests.
     */
    private static void shareUnlock(Char chr) {
        Account acc = chr.getAccount();
        if (!isUnlocked(acc) && (chr.getQuestManager().hasQuestCompleted(PATH_QUEST)
                || Arrays.stream(getSlots(acc)).anyMatch(s -> s != null))) {
            acc.addCompletedAccountQuest(PATH_QUEST);
        }
        if (isUnlocked(acc) && !chr.getQuestManager().hasQuestCompleted(PATH_QUEST)) {
            chr.getQuestManager().completeQuest(PATH_QUEST, false);
        }
    }

    public static int getOpenSlots(Account acc) {
        return openSlots(getSlots(acc), EtcData.getChampionSlotUnlockGrades());
    }

    /**
     * Etc.wz unionChampion.img info/slotUnlockChampionGrade holds a rank per slot: past the first two, slot i opens
     * once i champions have its rank (v272 adds slot 5 at rank S, the patch note's "four Champions Rank S+").
     * A slot that already holds a champion stays open: the 271.5 rule (one slot per rank A champion) filled slots
     * this rule keeps shut, and their champions could not be released or ranked up.
     */
    static int openSlots(Slot[] slots, List<Integer> unlockRanks) {
        int open = BASE_SLOTS;
        while (open < Math.min(MAX_SLOTS, unlockRanks.size())) {
            int rank = unlockRanks.get(open);
            long reached = Arrays.stream(slots).filter(s -> s != null && s.rank >= rank).count();
            if (reached < open) {
                break;
            }
            open++;
        }
        for (int s = slots.length - 1; s >= open; s--) {
            if (slots[s] != null) {
                return s + 1;
            }
        }
        return open;
    }

    /** The slot this character holds, or -1. */
    public static int getSlotOf(Char chr) {
        Slot[] slots = getSlots(chr.getAccount());
        for (int i = 0; i < slots.length; i++) {
            if (slots[i] != null && slots[i].charId == chr.getId()) {
                return i;
            }
        }
        return -1;
    }

    /** Champions at or above a rank (Champion Insignia levels). */
    public static int countAtRank(Account acc, int rank) {
        int n = 0;
        for (Slot s : getSlots(acc)) {
            if (s != null && s.rank >= rank) {
                n++;
            }
        }
        return n;
    }

    // ---------------------------------------------------------------------------------------------------- records

    /** Sends every champion record to this character (login, and after each change). */
    public static void sendRecords(Char chr) {
        if (chr == null || chr.getAccount() == null || !isUnlocked(chr)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        Account acc = chr.getAccount();
        sm.setQRValue(PATH_QUEST, "start", "1");
        sm.setQRValue(PATH_QUEST, "num", String.valueOf(getOpenSlots(acc)));
        Slot[] slots = getSlots(acc);
        for (int i = 0; i < MAX_SLOTS; i++) {
            Slot s = slots[i];
            int q = SLOT_QUEST_BASE + i;
            if (s == null) {
                sm.setQRValue(q, "cid", "0");
                sm.setQRValue(q, "rank", "-1");
            } else {
                Char c = acc.getCharById(s.charId);
                sm.setQRValue(q, "cid", String.valueOf(s.charId));
                sm.setQRValue(q, "rank", String.valueOf(s.rank));
                sm.setQRValue(q, "time", LocalDateTime.ofInstant(Instant.ofEpochMilli(s.regTime), FileTime.clientZone())
                        .format(TIME));
                sm.setQRValue(q, "power", String.valueOf(c == null ? 0 : c.getCombatPower()));
            }
        }
        int rank = championRank(slots, chr.getId());
        sm.setQRValue(TRIAL_RECORD, "isChampion", rank >= 0 ? "1" : "0");
        if (rank >= 0) {
            sm.setQRValue(TRIAL_RECORD, "rank", String.valueOf(rank));
        }
    }

    /**
     * The champion rank of this character (0 = C), or -1 when it holds no slot. 102198 rank carries it: the trials
     * past B check it (Quest.wz 102187 rank=1 ... 102190 rank=4), GMS sends rank=0 next to isChampion for a C.
     */
    static int championRank(Slot[] slots, int charId) {
        for (Slot s : slots) {
            if (s != null && s.charId == charId) {
                return s.rank;
            }
        }
        return -1;
    }

    // --------------------------------------------------------------------------------------------------- requests

    /** UNION_CHAMPION_REQUEST; the 272 client sends a release only from the champion itself (0x1410c7d80 code 7). */
    public static void handleRequest(Char chr, InPacket in) {
        int type = in.decodeInt();
        int slot = in.decodeByte();
        Account acc = chr.getAccount();
        if (acc == null || !isUnlocked(chr) || slot < 0 || slot >= getOpenSlots(acc)) {
            chr.chatMessage("You can't do that with the Legion Champions right now.");
            chr.dispose();
            return;
        }
        Slot[] slots = getSlots(acc);
        switch (type) {
            case 0 -> {
                in.decodeLong();
                int n = in.decodeByte();
                for (int i = 0; i < n && in.getUnreadAmount() > 0; i++) {
                    if (in.decodeByte() != 0) {
                        in.decodeLong();
                    }
                }
                int charId = in.getUnreadAmount() >= 4 ? in.decodeInt() : 0;
                if (in.getUnreadAmount() >= 4) {
                    in.decodeInt(); // the champion's job
                }
                if (askRegister(chr, slots, slot, charId)) {
                    return;
                }
            }
            case 1 -> unregister(chr, slots, slot);
            case 2 -> rankUp(chr, slots, slot);
            default -> log.debug("UNION_CHAMPION_REQUEST type " + type);
        }
        sendRecords(chr);
        chr.dispose();
    }

    /** Why the character can't take the slot (a UNION_CHAMPION_RESULT code), or 0. */
    private static int registerRefusal(Account acc, Slot[] slots, int slot, int charId) {
        if (acc.getCharById(charId) == null) {
            return RES_COMMON;
        }
        for (Slot s : slots) {
            if (s != null && s.charId == charId) {
                return REG_DUPLICATE;
            }
        }
        return slots[slot] != null ? RES_COMMON : 0;
    }

    /**
     * Sir Hamselot's hand-in of Champion's Path: the Legion is Legendary Legion I or higher and one character of the
     * world is Lv. 260+ (GMS refusal text in q504775e).
     */
    public static boolean pathQualified(Account acc) {
        if (acc == null || acc.getUnion() == null || acc.getCharacters() == null) {
            return false;
        }
        return acc.getUnion().getUnionLevel() >= PATH_LEGION_LEVEL
                && acc.getCharacters().stream().anyMatch(c -> c.getLevel() >= MIN_LEVEL);
    }

    public static boolean canBeChampion(Char c) {
        return c != null && c.getLevel() >= MIN_LEVEL && JobConstants.getJobLevel(c.getJob()) >= FOURTH_JOB_LEVEL;
    }

    /** The register button: Sir Hamselot refuses, or asks twice before the character is added; false = nothing started. */
    private static boolean askRegister(Char chr, Slot[] slots, int slot, int charId) {
        Account acc = chr.getAccount();
        int refusal = registerRefusal(acc, slots, slot, charId);
        if (refusal != 0) {
            result(chr, 0, refusal);
            return false;
        }
        Char target = acc.getCharById(charId);
        String script = canBeChampion(target) ? REGISTER_SCRIPT : TOO_LOW_SCRIPT;
        return chr.getScriptManager().startScript(ChampionRaid.HAMSELOT, 0, script, ScriptType.Npc,
                Map.of("slot", slot, "champion", target));
    }

    /** Sir Hamselot's last yes: the character becomes the slot's champion. */
    public static boolean confirmRegister(Char chr, int slot, int charId) {
        Account acc = chr.getAccount();
        if (acc == null || slot < 0 || slot >= getOpenSlots(acc)) {
            return false;
        }
        Slot[] slots = getSlots(acc);
        int refusal = registerRefusal(acc, slots, slot, charId);
        Char target = acc.getCharById(charId);
        if (refusal == 0 && !canBeChampion(target)) {
            refusal = RES_COMMON;
        }
        if (refusal != 0) {
            result(chr, 0, refusal);
            return false;
        }
        Slot s = new Slot();
        s.charId = charId;
        s.rank = 0;
        s.regTime = System.currentTimeMillis();
        if (!saveSlot(acc, slot, s)) {
            result(chr, 0, RES_COMMON);
            return false;
        }
        slots[slot] = s;
        sendRecords(chr);
        result(chr, 0, 0);
        String name = target.getName();
        chr.write(UserPacket.progressMessageFont(ProgressMessageFontType.Normal2, ADDED_FONT_SIZE,
                ProgressMessageColourType.Yellow, 0, name + " has been added as Champion."));
        chr.getScriptManager().systemMessage(name + ADDED_SYSTEM_MESSAGE);
        onChampionsChanged(chr);
        return true;
    }

    private static void unregister(Char chr, Slot[] slots, int slot) {
        Slot s = slots[slot];
        if (s == null || s.charId != chr.getId()) {
            result(chr, 1, s == null ? RES_COMMON : NOT_THIS_CHAR);
            return;
        }
        if (!saveSlot(chr.getAccount(), slot, null)) {
            result(chr, 1, RES_COMMON);
            return;
        }
        slots[slot] = null;
        result(chr, 1, 0);
        onChampionsChanged(chr);
    }

    private static void rankUp(Char chr, Slot[] slots, int slot) {
        Slot s = slots[slot];
        if (s == null || s.charId != chr.getId()) {
            result(chr, 2, s == null ? RES_COMMON : NOT_THIS_CHAR);
            return;
        }
        if (s.rank >= MAX_RANK) {
            result(chr, 2, RANK_MAX);
            return;
        }
        if (!chr.getQuestManager().hasQuestCompleted(TRIAL_QUESTS[s.rank])) {
            chr.chatMessage("Complete the Champion Trial for the next rank first.");
            result(chr, 2, RES_COMMON);
            return;
        }
        Slot next = new Slot();
        next.charId = s.charId;
        next.rank = s.rank + 1;
        next.regTime = s.regTime;
        if (!saveSlot(chr.getAccount(), slot, next)) {
            result(chr, 2, RES_COMMON);
            return;
        }
        slots[slot] = next;
        chr.write(ContentPacket.championResult(2, 0, s.rank, next.rank));
        chr.getScriptManager().setQRValue(TRIAL_RECORD, "clear", "0");
        chr.chatMessage(String.format("Your Champion rank rose to %s!", rankName(next.rank)));
        onChampionsChanged(chr);
    }

    public static String rankName(int rank) {
        return switch (rank) {
            case 0 -> "C";
            case 1 -> "B";
            case 2 -> "A";
            case 3 -> "S";
            case 4 -> "SS";
            case 5 -> "SSS";
            default -> "-";
        };
    }

    /** After a register, release or rank up: insignia stats of the account's online champions. */
    private static void onChampionsChanged(Char chr) {
        ChampionInsignia.refreshAccount(chr.getAccount());
    }

    // ------------------------------------------------------------------------------------------------------ hooks

    public static void onLogin(Char chr) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        try {
            shareUnlock(chr);
            sendRecords(chr);
            ChampionInsignia.refresh(chr);
            if (isUnlocked(chr)) {
                ChampionRaid.sendCoins(chr);
            }
        } catch (Exception e) {
            log.error("Could not send the Legion Champions of " + chr.getName(), e);
        }
    }
}
