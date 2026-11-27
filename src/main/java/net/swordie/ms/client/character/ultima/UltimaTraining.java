package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

/**
 * The Operation Ultima Training Report (window 1796; UI.wz UIWindowEvent3.img/2606UltimaSkill): the 17 trainable skills,
 * the two Training Card purchases and the Defence Mission claims.
 *
 * <p>Records, read from the window's own labels and conditions: 506005 sp1/sp2 (the Combat and Special Training Card
 * counts, labels point1/point2) and keys 0..16 (each skill's level, qrex in levelUp/skill&lt;n&gt; and showBy), 600532 m0
 * (the Defence Mission kill counter: label:mCnt's questProgress questID, and the claim button's qrex), 600531 wCnt (the
 * completions claimed this week: the claim button shows while wCnt is below the completed count), 600534 point (the
 * Alliance Credits the claim pays) and 600533 sparePass1/sparePass2 (only the buy buttons' showBy enable condition).
 *
 * <p>The claim's own bookkeeping is the 2026-11-26 capture (12:55:35.687): {@code 600531} gains {@code getSpDate=261126}
 * (yyMMdd of the claim) and {@code wTotalCnt}, and the claim writes {@code totalSp1}/{@code totalSp2} on both
 * {@code 506005} and {@code 600533} beside sp1/sp2. The 60-completion event cap is {@code wTotalCnt}; GMS's
 * {@code 600531} record has no {@code wTotal} key.
 *
 * <p>Quest.wz 600532 "[Event Skill] Defeat Enemies Near Your Level" asks for 10,000 kills, which is the week's cap.
 * Skill names and per-level values are resources/data/ultima-training-272.tsv, from each button's helpBox.
 */
public final class UltimaTraining {

    private static final Logger log = LogManager.getLogger(UltimaTraining.class);

    public static final int WINDOW = UltimaEvent.TRAINING;

    /** 1796's buttons (UI.wz 2606UltimaSkill). */
    private static final int BUTTON_CLAIM = 1002;             // button:attend, one Defence Mission completion
    private static final int BUTTON_RESET = 1003;             // button:reset
    private static final int BUTTON_BUY_COMBAT = 1004;        // button:buySp1, "1 Combat Training Card"
    private static final int BUTTON_BUY_SPECIAL = 1005;       // button:buySp2, "1 Special Training Card"
    /** levelUp/skill0..skill16 carry ids 6800..6816. */
    private static final int FIRST_SKILL_BUTTON = 6800;
    private static final int LAST_SKILL_BUTTON = 6816;

    static final int CARD_RECORD = 506005;     // sp1, sp2, totalSp1/2 and the skill levels 0..16
    static final int DEFENCE_RECORD = 600531;  // wCnt, wTotalCnt and getSpDate (wPass belongs to 1794)
    static final int KILL_RECORD = 600532;     // m0, the Defence Mission kills this week
    static final int CREDIT_RECORD = 600534;   // point, the Alliance Credits
    static final int SPARE_RECORD = 600533;    // sparePass1/2 and totalSp1/2

    private static final String KEY_START = "start";
    private static final String KEY_BUY_COUNT = "buySpCnt";
    private static final String KEY_COMBAT_CARDS = "sp1";
    private static final String KEY_SPECIAL_CARDS = "sp2";
    private static final String KEY_COMBAT_TOTAL = "totalSp1";
    private static final String KEY_SPECIAL_TOTAL = "totalSp2";
    private static final String KEY_CLAIMED = "wCnt";
    private static final String KEY_EVENT_CLAIMS = "wTotalCnt";
    private static final String KEY_CLAIM_DATE = "getSpDate";
    private static final String KEY_RESET_DATE = "resetDate";
    private static final String KEY_KILLS = "m0";
    private static final String KEY_CREDITS = "point";
    private static final String KEY_SPARE_COMBAT = "sparePass1";
    private static final String KEY_SPARE_SPECIAL = "sparePass2";

    /** levelUp buttons hide at 6 (skill/data/maxSkillLevel), so 6 is the cap. */
    static final int MAX_LEVEL = 6;
    /** Item 4037494/4037495: "defeating 2,000 enemies near your level" is one completion, 5 cards each. */
    static final int KILLS_PER_COMPLETION = 2000;
    static final int COMPLETIONS_PER_WEEK = 5;
    static final int KILLS_PER_WEEK = COMPLETIONS_PER_WEEK * KILLS_PER_COMPLETION;
    /** 5 a week over the event's 12 weeks is 60. */
    static final int COMPLETIONS_PER_EVENT = 60;
    /** The neighbours' near-level rule (ChallengerPass, ItemBurningPlus). */
    private static final int NEAR_LEVEL = 20;
    /** 1794's Defence Mission reward itemslots: 4310481 x800, 4037494 x5, 4037495 x5. */
    static final int CREDITS_PER_COMPLETION = 800;
    static final int CARDS_PER_COMPLETION = 5;
    /** button:buySp1/2 helpBox: "You can spend 1,000 Maple Points to purchase 1 ... Training Card." */
    static final int CARD_COST = 1000;

    private static final DateTimeFormatter WEEK = DateTimeFormatter.ofPattern("yy/MM/dd");

    /** One trainable skill: its levelUp button is 6800 + slot and its 506005 key is the slot. */
    record Skill(boolean special, int slot, String name, List<String> levels) {

        String cardKey() {
            return special ? KEY_SPECIAL_CARDS : KEY_COMBAT_CARDS;
        }

        String cardName() {
            return (special ? "Special" : "Combat") + " Training Card";
        }
    }

    private static final Supplier<List<Skill>> SKILLS = DataTable.cached("ultima-training-272", t -> t.rows()
            .stream().map(r -> new Skill("special".equalsIgnoreCase(r.str("kind").trim()), r.i("slot"),
                    r.str("name").trim(),
                    List.of(r.str("lv1").trim(), r.str("lv2").trim(), r.str("lv3").trim(), r.str("lv4").trim(),
                            r.str("lv5").trim(), r.str("lv6").trim()))).toList());

    private UltimaTraining() {
    }

    static List<Skill> skills() {
        return SKILLS.get();
    }

    static Skill skill(int slot) {
        return skills().stream().filter(s -> s.slot() == slot).findFirst().orElse(null);
    }

    /** A click in the Training Report: claim, reset, buy a card, or train one skill. */
    public static void onButton(Char chr, int ui, int button) {
        if (ui != WINDOW) {
            return;
        }
        if (!eligible(chr)) {
            chr.chatMessage("The Operation Ultima Training Report is not available to you.");
            return;
        }
        ensure(chr);
        resetWeek(chr);
        switch (button) {
            case BUTTON_CLAIM -> claim(chr);
            case BUTTON_RESET -> reset(chr);
            case BUTTON_BUY_COMBAT -> buyCard(chr, false);
            case BUTTON_BUY_SPECIAL -> buyCard(chr, true);
            default -> {
                if (button >= FIRST_SKILL_BUTTON && button <= LAST_SKILL_BUTTON) {
                    train(chr, button - FIRST_SKILL_BUTTON);
                }
            }
        }
    }

    /**
     * A near-level kill credited to one character fills the Defence Mission counter, 10,000 a week (Quest.wz 600532's
     * own count). Every 2,000 is one completion; the claim button pays it out.
     */
    public static void onMobKilled(Mob mob) {
        if (mob == null || mob.getField() == null) {
            return;
        }
        List<Char> credited = SwordieCoinRewards.creditedInField(mob);
        if (credited.size() != 1) {
            return;
        }
        Char chr = credited.get(0);
        if (!eligible(chr) || Math.abs(chr.getLevel() - mob.getLevel()) > NEAR_LEVEL) {
            return;
        }
        resetWeek(chr);
        int kills = kills(chr);
        if (kills >= KILLS_PER_WEEK) {
            return;
        }
        setKills(chr, kills + 1);
    }

    /**
     * Credits kills the Defence Pass buys (1794's skillPass): one missed completion, 2,000 kills, never past the
     * week's 10,000. The pass itself is charged by {@link UltimaReport#useDefencePass(Char)}.
     */
    static void addKills(Char chr, int amount) {
        resetWeek(chr);
        setKills(chr, Math.min(KILLS_PER_WEEK, kills(chr) + Math.max(0, amount)));
    }

    /**
     * Creates the records a fresh character lacks and re-sends them, as the neighbours do on login and on a channel
     * change. The report's own open path (scripts/npc/ultima_skill_checkUI.py) only sends the window, so the record
     * sync belongs wherever the event syncs its other windows.
     */
    public static void sync(Char chr) {
        if (chr == null || chr.getQuestManager() == null || chr.getScriptManager() == null || !UltimaEvent.started(chr)) {
            return;
        }
        ensure(chr);
        resetWeek(chr);
        mirrorKills(chr, kills(chr));
        resend(chr, CARD_RECORD);
        resend(chr, DEFENCE_RECORD);
        resend(chr, CREDIT_RECORD);
        resend(chr, SPARE_RECORD);
        ensureSkills(chr);
    }

    /**
     * The 17 rows are event skills; the client applies them from the skill list, using the level the event table
     * (Etc.wz liveEventSkill/24's {@code lv/questEx}) reads from 506005. The ids are the table's own, not 80003441+slot:
     * row 10 is Sacred Power 80003458 and row 11 is Sol Erda 80003451, so an offset grant owned the wrong skills.
     */
    private static final int[] SKILL_IDS = {
            80003441, 80003442, 80003443, 80003444, 80003445, 80003446, 80003447, 80003448,
            80003449, 80003450, 80003458, 80003451, 80003452, 80003454, 80003455, 80003456, 80003457
    };
    /** The table's baseSkill (Skill.wz 800041.img), max level 1 and no stats. */
    private static final int BASE_SKILL = 80004164;

    private static void ensureSkills(Char chr) {
        // the base skill is the event's anchor (liveEventSkill/24's baseSkill); the rows are the skills the client
        // draws and applies, so they have to exist. Their levels are left at 1: the record is what the window shows,
        // and keeping the skill itself out of step is what tells the two apart.
        grantSkill(chr, BASE_SKILL, 1);
        for (Skill s : skills()) {
            int slot = s.slot();
            if (slot >= 0 && slot < SKILL_IDS.length) {
                grantSkill(chr, SKILL_IDS[slot], 1);
            }
        }
    }

    /**
     * Takes the event skills out of the character data a channel change carries. The client applies them from there
     * on top of the event table, which doubled every bonus (5% showed as 10% after a channel change). The sync that
     * runs after SET_FIELD grants them again, and in that state the rows draw and only the table applies the levels.
     */
    public static void stripEventSkills(Char chr) {
        if (chr == null || chr.getQuestManager() == null || !UltimaEvent.started(chr)) {
            return;
        }
        for (int skillId : SKILL_IDS) {
            chr.removeSkill(skillId);
        }
        chr.removeSkill(BASE_SKILL);
    }

    private static void grantSkill(Char chr, int skillId, int level) {
        net.swordie.ms.client.character.skills.Skill owned = chr.getSkill(skillId);
        if (owned != null) {
            return; // the level is read from the record; the record is what changes
        }
        net.swordie.ms.client.character.skills.Skill skill =
                net.swordie.ms.loaders.SkillData.getSkillDeepCopyById(skillId);
        if (skill == null) {
            log.warn("Ultima Training: skill {} is not in the skill data", skillId);
            return;
        }
        skill.setCurrentLevel(level);
        skill.setMasterLevel(MAX_LEVEL);
        chr.addSkill(skill, true);
        log.debug("Ultima Training: granted event skill {} at level {} to {}", skillId, level, chr.getName());
    }

    /** @return the skills' card counts as the window's point1/point2 labels read them */
    static int cards(Char chr, boolean special) {
        return intValue(chr, CARD_RECORD, special ? KEY_SPECIAL_CARDS : KEY_COMBAT_CARDS);
    }

    /** @return a skill's level, 0 when it was never trained */
    static int level(Char chr, int slot) {
        return Math.min(MAX_LEVEL, Math.max(0, intValue(chr, CARD_RECORD, String.valueOf(slot))));
    }

    /** @return the Defence Mission kills this week, as the window's label:mCnt reads them */
    static int kills(Char chr) {
        return intValue(chr, KILL_RECORD, KEY_KILLS);
    }

    /** @return the completions the kills have earned this week, at most five */
    static int earned(Char chr) {
        int kills = kills(chr);
        return Math.min(COMPLETIONS_PER_WEEK, kills / KILLS_PER_COMPLETION);
    }

    /** @return the completions already claimed this week */
    static int claimed(Char chr) {
        return intValue(chr, DEFENCE_RECORD, KEY_CLAIMED);
    }

    /**
     * The 1002 click: one completed but unclaimed Defence Mission pays 800 Alliance Credits and 5 cards of each kind.
     * The claim markers are written first, so a grant that fails does not leave the completion claimable twice.
     */
    static void claim(Char chr) {
        int earned = earned(chr);
        int claimed = claimed(chr);
        if (claimed >= earned) {
            chr.chatMessage("No Defence Mission completion is ready to claim.");
            return;
        }
        int total = intValue(chr, DEFENCE_RECORD, KEY_EVENT_CLAIMS);
        if (total >= COMPLETIONS_PER_EVENT) {
            chr.chatMessage(String.format("You have claimed all %d Operation Ultima Defence Mission completions.",
                    COMPLETIONS_PER_EVENT));
            return;
        }
        set(chr, DEFENCE_RECORD, KEY_CLAIMED, String.valueOf(claimed + 1));
        set(chr, DEFENCE_RECORD, KEY_EVENT_CLAIMS, String.valueOf(total + 1));
        // the capture's 600531 write carries getSpDate=261126, the yyMMdd of the claim
        set(chr, DEFENCE_RECORD, KEY_CLAIM_DATE, ResetClock.today("yyMMdd"));
        set(chr, CREDIT_RECORD, KEY_CREDITS,
                String.valueOf(intValue(chr, CREDIT_RECORD, KEY_CREDITS) + CREDITS_PER_COMPLETION));
        addCards(chr, CARDS_PER_COMPLETION, CARDS_PER_COMPLETION);
        // the capture writes totalSp1/totalSp2 on 506005 and on 600533 beside sp1/sp2: the cumulative cards of each kind
        int combatTotal = intValue(chr, CARD_RECORD, KEY_COMBAT_TOTAL) + CARDS_PER_COMPLETION;
        int specialTotal = intValue(chr, CARD_RECORD, KEY_SPECIAL_TOTAL) + CARDS_PER_COMPLETION;
        set(chr, CARD_RECORD, KEY_COMBAT_TOTAL, String.valueOf(combatTotal));
        set(chr, CARD_RECORD, KEY_SPECIAL_TOTAL, String.valueOf(specialTotal));
        set(chr, SPARE_RECORD, KEY_COMBAT_TOTAL, String.valueOf(combatTotal));
        set(chr, SPARE_RECORD, KEY_SPECIAL_TOTAL, String.valueOf(specialTotal));
        chr.chatMessage(String.format(
                "Defence Mission completion %d/%d claimed: %d Alliance Credits and %d Combat + %d Special Training Cards.",
                claimed + 1, COMPLETIONS_PER_WEEK, CREDITS_PER_COMPLETION, CARDS_PER_COMPLETION,
                CARDS_PER_COMPLETION));
    }

    /**
     * The 1004/1005 click: one card for 1,000 Maple Points. The charge is the marker, taken before the card is added,
     * so a failed write can never hand out a free card.
     */
    static void buyCard(Char chr, boolean special) {
        String kind = special ? "Special" : "Combat";
        if (chr.getAccount() == null) {
            chr.chatMessage("Try again.");
            return;
        }
        int have = chr.getNX();
        if (have < CARD_COST) {
            chr.chatMessage(String.format("A %s Training Card costs %,d Maple Points. You have %,d.",
                    kind, CARD_COST, have));
            return;
        }
        chr.deductNX(CARD_COST);
        addCards(chr, special ? 0 : 1, special ? 1 : 0);
        chr.chatMessage(String.format("Bought 1 %s Training Card for %,d Maple Points.", kind, CARD_COST));
    }

    /**
     * A 6800..6816 click: one level of that skill for one card of its kind. The spent card is the marker, written
     * before the level, so a level can never be granted without paying for it.
     */
    /** The confirmation GMS asks before a training (capture 2026-11-26 12:56:06.272), or null if none is possible. */
    public static String trainingPrompt(Char chr, int slot) {
        Skill skill = skill(slot);
        if (skill == null) {
            return null;
        }
        int level = level(chr, slot);
        if (level >= MAX_LEVEL) {
            return null;
        }
        String card = skill.cardName();
        int cards = cards(chr, skill.special());
        if (cards < 1) {
            return null;
        }
        return String.format("#eTraining Field: #b%s (Lv. %d -> Lv. %d)\r\n\r\n"
                        + "#kStats After Training: #r%s\r\n#k#n\r\n"
                        + "Are you sure you want to use #e#b%s x1#n#k\r\n"
                        + "to enhance #b#e%s#k#n\r\nto #r#eLv.%d#n#k ?#n",
                skill.name(), level, level + 1, skill.levels().get(level), card, skill.name(), level + 1);
    }

    /** A Train click's script entry: the level-up proper (record, toast, chat). */
    public static void trainFromDialog(Char chr, int slot) {
        train(chr, slot);
    }

    static void train(Char chr, int slot) {        Skill skill = skill(slot);
        if (skill == null) {
            return;
        }
        int level = level(chr, slot);
        if (level >= MAX_LEVEL) {
            chr.chatMessage(String.format("%s is already at its maximum level (%d).", skill.name(), MAX_LEVEL));
            return;
        }
        int cards = cards(chr, skill.special());
        if (cards <= 0) {
            chr.chatMessage(String.format("You need a %s to train %s.", skill.cardName(), skill.name()));
            return;
        }
        set(chr, CARD_RECORD, skill.cardKey(), String.valueOf(cards - 1));
        set(chr, CARD_RECORD, String.valueOf(slot), String.valueOf(level + 1));
        // GMS answers a training with this toast (0x0110 SCRIPT_PROGRESS_MESSAGE, capture 2026-11-26 12:56:10.787)
        chr.write(net.swordie.ms.connection.packet.UserPacket.scriptProgressMessage(
                String.format("%s is now Lv. %d.", skill.name(), level + 1)));
        chr.chatMessage(String.format("%s: level %d/%d. %d %s left.",
                skill.name(), level + 1, MAX_LEVEL, cards - 1, skill.cardName()));
    }

    /** The 1003 click: every skill back to 0, and the cards spent on them returned. */
    static void reset(Char chr) {
        int combat = 0;
        int special = 0;
        for (Skill skill : skills()) {
            int level = level(chr, skill.slot());
            if (level == 0) {
                continue;
            }
            if (skill.special()) {
                special += level;
            } else {
                combat += level;
            }
            set(chr, CARD_RECORD, String.valueOf(skill.slot()), "0");
        }
        if (combat + special == 0) {
            chr.chatMessage("No Training Report skills have been trained yet.");
            return;
        }
        addCards(chr, combat, special);
        chr.chatMessage(String.format("Reset all %d Training Report skills to level 0; returned %d Combat and %d "
                + "Special Training Cards.", skills().size(), combat, special));
    }

    /** Creates the records a fresh character lacks; a record that already exists is left as it is. */
    private static void ensure(Char chr) {
        if (chr.getQuestManager().getQuestById(KILL_RECORD) == null) {
            chr.getScriptManager().startQuestNoCheck(KILL_RECORD);
        }
        // the capture's own record shape: start=1, buySpCnt, the two totals and a level for all 17 skills. Without
        // start and the level keys the client never draws the Train buttons on a fresh character.
        if (isEmpty(key(chr, CARD_RECORD, KEY_START))) {
            set(chr, CARD_RECORD, KEY_START, "1");
        }
        if (isEmpty(key(chr, CARD_RECORD, KEY_BUY_COUNT))) {
            set(chr, CARD_RECORD, KEY_BUY_COUNT, "0");
        }
        if (isEmpty(key(chr, CARD_RECORD, KEY_COMBAT_TOTAL))) {
            set(chr, CARD_RECORD, KEY_COMBAT_TOTAL, "0");
        }
        if (isEmpty(key(chr, CARD_RECORD, KEY_SPECIAL_TOTAL))) {
            set(chr, CARD_RECORD, KEY_SPECIAL_TOTAL, "0");
        }
        for (Skill skill : skills()) {
            if (isEmpty(key(chr, CARD_RECORD, String.valueOf(skill.slot())))) {
                set(chr, CARD_RECORD, String.valueOf(skill.slot()), "0");
            }
        }
        if (isEmpty(key(chr, CARD_RECORD, KEY_COMBAT_CARDS))) {
            set(chr, CARD_RECORD, KEY_COMBAT_CARDS, "0");
        }
        if (isEmpty(key(chr, CARD_RECORD, KEY_SPECIAL_CARDS))) {
            set(chr, CARD_RECORD, KEY_SPECIAL_CARDS, "0");
        }
        if (isEmpty(key(chr, DEFENCE_RECORD, KEY_CLAIMED))) {
            set(chr, DEFENCE_RECORD, KEY_CLAIMED, "0");
        }
        // the buy buttons only draw enabled while a "spare pass" of their kind is left; nothing else in the client
        // or this server writes that record, so it starts at one and the purchases themselves stay open
        if (isEmpty(key(chr, SPARE_RECORD, KEY_SPARE_COMBAT))) {
            set(chr, SPARE_RECORD, KEY_SPARE_COMBAT, "1");
        }
        if (isEmpty(key(chr, SPARE_RECORD, KEY_SPARE_SPECIAL))) {
            set(chr, SPARE_RECORD, KEY_SPARE_SPECIAL, "1");
        }
    }

    /** Wednesday 00:00 in the server's reset clock, as ChallengerPass and ItemBurningPlus reset. */
    private static void resetWeek(Char chr) {
        String week = weekKey();
        if (week.equals(key(chr, DEFENCE_RECORD, KEY_RESET_DATE))) {
            return;
        }
        set(chr, DEFENCE_RECORD, KEY_RESET_DATE, week);
        set(chr, DEFENCE_RECORD, KEY_CLAIMED, "0");
        setKills(chr, 0);
    }

    private static String weekKey() {
        return ResetClock.weekStart(DayOfWeek.WEDNESDAY).format(WEEK);
    }

    private static void addCards(Char chr, int combat, int special) {
        if (combat > 0) {
            set(chr, CARD_RECORD, KEY_COMBAT_CARDS, String.valueOf(cards(chr, false) + combat));
        }
        if (special > 0) {
            set(chr, CARD_RECORD, KEY_SPECIAL_CARDS, String.valueOf(cards(chr, true) + special));
        }
    }

    /**
     * Writes the kill counter. 600532 is a real Quest with a mob requirement, so its ex m0 feeds the window's qrex
     * conditions while the requirement count feeds label:mCnt's questProgress; both get the same number.
     */
    private static void setKills(Char chr, int kills) {
        set(chr, KILL_RECORD, KEY_KILLS, String.valueOf(kills));
        mirrorKills(chr, kills);
    }

    private static void mirrorKills(Char chr, int kills) {
        Quest quest = chr.getQuestManager().getQuestById(KILL_RECORD);
        if (quest == null) {
            return;
        }
        List<QuestProgressMobRequirement> requirements = quest.getMobReqs();
        if (requirements.isEmpty()) {
            return;
        }
        requirements.get(0).setCurrentCount(kills);
        chr.write(WvsContext.message(MessagePacket.questRecordMessage(quest)));
    }

    private static boolean eligible(Char chr) {
        return chr != null && chr.getQuestManager() != null && chr.getScriptManager() != null
                && UltimaEvent.started(chr) && chr.getLevel() >= UltimaEvent.MIN_LEVEL && UltimaEvent.inPeriod();
    }

    private static String key(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private static int intValue(Char chr, int record, String key) {
        String value = key(chr, record, key);
        try {
            return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static void set(Char chr, int record, String key, String value) {
        // the window's Train buttons and rows are qrex leaves, which read the quest-ex message; GMS writes these
        // records as 0x0D (quest record ex), so one write goes out per change and the client re-evaluates them
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            chr.getScriptManager().setQRValue(record, key, value);
            quest = chr.getQuestManager().getQuestById(record);
        } else {
            quest.setProperty(key, value);
        }
        sendEx(chr, quest);
    }

    /** Sends the record the way GMS does after a Train press or a claim: the quest-ex message. */
    private static void sendEx(Char chr, Quest quest) {
        if (quest != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            if (quest.getQRKey() == CARD_RECORD) {
                log.debug("Ultima Training: 506005 -> {} : {}", chr.getName(), quest.getQRValue());
            }
        }
    }

    /**
     * Re-sends the window's records. GMS writes 506005 and 600531 after 1796 opens (capture 12:55:35.687, four seconds
     * after OPEN_UI), so the client re-evaluates every qrex condition with the data it just asked for.
     */
    public static void refresh(Char chr) {
        resend(chr, CARD_RECORD);
        resend(chr, DEFENCE_RECORD);
        resend(chr, KILL_RECORD);
        resend(chr, CREDIT_RECORD);
        resend(chr, SPARE_RECORD);
    }

    private static void resend(Char chr, int record) {
        Quest quest = chr.getQuestManager().getQuestById(record);
        if (quest == null) {
            return;
        }
        String value = quest.getQRValue();
        if (value != null && !value.isEmpty()) {
            sendEx(chr, quest);
        }
    }

    private static boolean isEmpty(String value) {
        return value == null || value.isEmpty();
    }
}
