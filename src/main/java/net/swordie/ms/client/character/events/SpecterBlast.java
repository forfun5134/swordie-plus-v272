package net.swordie.ms.client.character.events;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.events.AccountRecords.Outcome;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.party.PartyResult;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.connection.packet.BattlesimPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.instancehelper.events.SpecterBlastInstanceHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Specter Blast (Operation Ultima, v272): a 1-2 player minigame as Gaon or Keira.
 * <p>
 * Verified (client data): the maps and their rooms (Map.wz), the bosses, the champion EXP table
 * (MinigameClient.img/specterBlast/ExpDataTable), the champions' skills (Skill 80004242-80004264) and the reward
 * items. From the patch notes: Lv. 260+, a clear is Omega Specter's death, the EXP reward once a week per account
 * (Thursday reset) when leaving Escape, clears 2 / 4 give Gaon's Spear / Keiraroid, a clear in 390 s the medal.
 * <p>
 * Inferred (the server's own until GMS shows otherwise): EXP per kill (the mob's own EXP), the skill unlock levels, the
 * time limit.
 * <p>
 * The run itself is upstream's private instance ({@code SpecterBlastInstanceHelper}: the rooms, the run record 600557,
 * the 390-second medal); this class adds the champions, their levels, the client's bar and Dungeon Map, and the
 * weekly rewards. The client packets (bar, Dungeon Map) are sent only while specterBlast.enabled is on, until a
 * live test confirms them.
 */
public final class SpecterBlast {

    private static final Logger log = LogManager.getLogger(SpecterBlast.class);

    public static final String SETTING = "specterBlast.enabled";
    /** GMS's own Character Select window (ops 2641/2645/2646, In 1792/1799) instead of the NPC's menu. */
    public static final String SETTING_SELECT_WINDOW = "specterBlast.selectWindow";
    public static final int SELECT_SECONDS = 30;
    public static final int MIN_LEVEL = 260;

    // maps (Map.wz)
    public static final int LOBBY = 993301700;      // Where the Mind Blooms: NPC 9063971
    public static final int ENTRANCE = 993301100;   // Character Select room
    public static final int DESOLATION = 993301200; // start room, Alpha
    public static final int STIRRING = 993301300;   // branch
    public static final int STABILITY = 993301400;  // branch, Lambda
    public static final int FEROCITY = 993301500;   // joining room, Iota
    public static final int DESPAIR = 993301600;    // BOSS room, Omega
    public static final int ESCAPE = 993301701;     // the reward on leaving (NPC 9063972)
    public static final int[] ROOMS = {DESOLATION, STIRRING, STABILITY, FEROCITY, DESPAIR};

    public static final int ALPHA = 9834783, IOTA = 9834784, LAMBDA = 9834785, OMEGA = 9834786;

    /** The champions' last level (Etc/MinigameClient.img/specterBlast/ExpDataTable has a row for each one below it). */
    public static final int MAX_LEVEL = 20;
    /**
     * The champion's Stat row at a level: Etc/RPDungeonStat.img (SpecterBlastData), which matches every HP / MP point
     * GMS shows (Gaon 350 / 3,975 / 4,150 at Lv. 1 / 18 / 19; Keira 280 / 320 at Lv. 1 up to
     * 3,270 / 4,080 at Lv. 20).
     */
    static int[] stats(Champion c, int level) {
        int[][] rows = SpecterBlastData.stats(c);
        int lv = Math.max(1, Math.min(rows.length, level));
        return rows.length == 0 ? new int[SpecterBlastData.STAT_NAMES.length] : rows[lv - 1];
    }

    /**
     * The champion's GMS stat block at a level (GMS's Out 700, SpecterBlastTable): maxHp, maxHpR, maxMp, atk,
     * atkR, atkSpd, def, hpRecovery, mpRecovery, cri, criDamR, moveSpd, jump, stance, fs, mastery, reduceCoolTime,
     * atkMinRange, atkMaxRange, maxExp; null without the table file.
     */
    static int[] gmsRow(Champion c, int level) {
        Map<Integer, int[]> rows = SpecterBlastTable.stats().get(lookOf(c));
        return rows == null ? null : rows.get(Math.max(1, Math.min(MAX_LEVEL, level)));
    }

    static int maxHp(Champion c, int level) {
        int[] row = gmsRow(c, level);
        return row != null ? row[0] : stats(c, level)[SpecterBlastData.MAX_HP];
    }

    /**
     * The WZ maxMp. GMS shows Gaon's gauge as NF 0/100 (he starts each run at 0 and his Ctrl attack gains
     * 10 per use; the C skill Tide Rider moves to W when C is the jump key, a client message); his WZ row still has
     * maxMp (250 at Lv. 1), which is what the client's RP slot reads.
     */
    static int maxMp(Champion c, int level) {
        int[] row = gmsRow(c, level);
        return row != null ? row[2] : stats(c, level)[SpecterBlastData.MAX_MP];
    }

    static int def(Champion c, int level) {
        int[] row = gmsRow(c, level);
        return row != null ? row[6] : stats(c, level)[SpecterBlastData.DEF];
    }

    /** A room mob's hit on a champion (Inferred, no GMS number yet): the mob's WZ PADamage less the champion's def %. */
    static int mobHitDamage(int mobPad, int def) {
        return Math.max(1, mobPad * (100 - Math.max(0, Math.min(100, def))) / 100);
    }

    /** The client reported a room mob's touch or attack on its champion (In RP_DUNGEON_MOB_HIT); it took no HP itself. */
    public static void onMobHit(Char chr, Mob mob) {
        Champion c = roomChampionOf(chr);
        if (c == null || chr.isDead() || chr.getHP() <= 0) {
            return;
        }
        chr.damage(mobHitDamage(mob.getPad(), def(c, level(chr))), true);
    }

    public enum Champion {
        // UI/UITemporarySkillBar.img/TemporarySkillBar/122 and /123, in the bar's order (keys Gaon: Ctrl C Z Q Shift
        // B X, Keira: Ctrl C X Z Q W Shift, the GMS defaults); unlock levels Inferred
        GAON("Gaon", 4, 122, new int[]{80004247, 80004246, 80004251, 80004253, 80004254, 80004252, 80004249}),
        KEIRA("Keira", 2, 123, new int[]{80004258, 80004257, 80004259, 80004260, 80004261, 80004262, 80004263});

        public final String title;
        /** RP JOB_INDEX (RP slot 1): RPDungeonStat.img/(80003484 + this) is the champion's row */
        final int jobIndex;
        /** the champion's temporary skill bar (UITemporarySkillBar.img/TemporarySkillBar/n) */
        final int skillBar;
        final int[] skills;

        Champion(String title, int jobIndex, int skillBar, int[] skills) {
            this.title = title;
            this.jobIndex = jobIndex;
            this.skillBar = skillBar;
            this.skills = skills;
        }
    }

    /**
     * Level at which each of the 7 slots opens. GMS: 2 open at Lv. 1, 3 at Lv. 5 (the third opens in
     * Lv. 2-5), 5 at Lv. 7, 6 at Lv. 10, all 7 at Lv. 13 (the seventh between Lv. 11 and 13; 13 taken).
     */
    static final int[] UNLOCK = {1, 1, 3, 7, 7, 10, 13};

    // rewards (Use strings)
    public static final int GAON_SPEAR_COUPON = 2832464, KEIRAROID_COUPON = 2832465, TURTLE_MEDAL_COUPON = 2832466;
    public static final int MEDAL_SECONDS = 390;
    /** v272 notes: "The weekly EXP limit resets every Wednesday at 12:00 AM UTC." */
    public static final DayOfWeek WEEK_START = DayOfWeek.WEDNESDAY;
    /** Server-only account record: week, weekly EXP taken, clears counted, cumulative and medal rewards taken. */
    static final int RECORD = 89999912;
    static final int[] RECORDS = {RECORD};
    /**
     * Weekly EXP, in thousandths of the character's level EXP. GMS's reward: Lv. 269 6.457% ->
     * 66.654%, so 60.197% of the level at 269; other levels are Inferred to get the same share.
     */
    static final int WEEKLY_EXP_PERMILLE = 602;

    /** A run: its players and their champions, the shared EXP, the rooms cleared, the start time. */
    public static final class Run {
        final Map<Integer, Champion> players = new ConcurrentHashMap<>();
        /** each player's champion as the client numbers it (op 2646's third int) */
        final Map<Integer, Integer> clientIds = new ConcurrentHashMap<>();
        long exp;
        final List<Integer> cleared = new ArrayList<>();
        final long started = System.currentTimeMillis();
        long clearedAt;

        public synchronized int level() {
            return levelFor(exp);
        }
    }

    /** charId -> the run they are in */
    private static final Map<Integer, Run> RUNS = new ConcurrentHashMap<>();

    private SpecterBlast() {
    }

    public static boolean enabled() {
        return ServerSettings.getBoolean(SETTING, true);
    }

    // ------------------------------------------------------------------------------------------ pure rules

    /** EXP from this level to the next; without a row (no table, the last level) none can be gained. */
    static int expToNext(int level) {
        int[] table = SpecterBlastData.expTable();
        return level >= 1 && level <= table.length ? table[level - 1] : Integer.MAX_VALUE;
    }

    static int levelFor(long exp) {
        int level = 1;
        long left = exp;
        while (level < MAX_LEVEL && left >= expToNext(level)) {
            left -= expToNext(level);
            level++;
        }
        return level;
    }

    /** EXP into the current level, and the bar's ratio (0..1). */
    static long expInLevel(long exp) {
        long left = exp;
        for (int level = 1; level < MAX_LEVEL; level++) {
            if (left < expToNext(level)) {
                return left;
            }
            left -= expToNext(level);
        }
        return 0;
    }

    static double ratio(long exp) {
        int level = levelFor(exp);
        return level >= MAX_LEVEL ? 0 : (double) expInLevel(exp) / expToNext(level); // Lv. 20 shows 0 [0.00%]
    }

    /** The champion's skills open at this level. */
    static int[] skillsAt(Champion c, int level) {
        int n = 0;
        for (int u : UNLOCK) {
            if (level >= u) {
                n++;
            }
        }
        int[] out = new int[n];
        System.arraycopy(c.skills, 0, out, 0, n);
        return out;
    }

    /** The next room's map from a room and a portal's number (the Dungeon Map's graph). */
    static int nextRoom(int fieldId, int portal) {
        return switch (fieldId) {
            case DESOLATION -> portal == 2 ? STABILITY : STIRRING;
            case STIRRING, STABILITY -> FEROCITY;
            case FEROCITY -> DESPAIR;
            default -> 0;
        };
    }

    static boolean isRoom(int fieldId) {
        for (int r : ROOMS) {
            if (r == fieldId) {
                return true;
            }
        }
        return false;
    }

    static boolean isBoss(int templateId) {
        return templateId == ALPHA || templateId == IOTA || templateId == LAMBDA || templateId == OMEGA;
    }

    // ------------------------------------------------------------------------------------------ packets

    /** Field op 2716's sub-types (layout Verified, meaning Inferred). */
    enum PartyType {
        /** a party member and their champion */
        ADD(0),
        /** a member's level, EXP into the level and the bar's ratio (the main UI's EXP bar) */
        EXP(2);

        final int val;

        PartyType(int val) {
            this.val = val;
        }
    }

    /** One field op 2716 record. */
    record PartyUpdate(PartyType type, int charId, Champion champion, long exp) {
        void encode(OutPacket out) {
            out.encodeInt(type.val);
            out.encodeInt(charId);
            switch (type) {
                case ADD -> {
                    out.encodeString(champion.title);
                    out.encodeInt(champion.ordinal());
                }
                case EXP -> {
                    out.encodeInt(levelFor(exp));
                    out.encodeInt((int) expInLevel(exp));
                    out.encodeDouble(ratio(exp));
                }
            }
        }
    }

    static OutPacket blastParty(PartyUpdate update) {
        OutPacket out = new OutPacket(OutHeader.BLAST_PARTY);
        update.encode(out);
        return out;
    }

    static OutPacket partyAdd(int charId, Champion c) {
        return blastParty(new PartyUpdate(PartyType.ADD, charId, c, 0));
    }

    static OutPacket partyExp(int charId, long exp) {
        return blastParty(new PartyUpdate(PartyType.EXP, charId, null, exp));
    }

    /** Field op 2642: the Dungeon Map's rooms (an int, then a count and the room map ids; layout Verified). */
    static OutPacket mapRooms(int current) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_MAP_ROOMS);
        out.encodeInt(current);
        out.encodeInt(ROOMS.length + 1); // GMS: the Entrance first, then the five rooms
        out.encodeInt(ENTRANCE);
        for (int r : ROOMS) {
            out.encodeInt(r);
        }
        return out;
    }

    /**
     * Op 2643: the Dungeon UI for the room (GMS, sent on entering each room: byte 0, the room, the
     * character, int 1, int 0). Without it the Dungeon UI stayed hidden.
     */
    static OutPacket dungeonWindow(int room, int charId) {
        return dungeonWindow(false, room, charId);
    }

    /** Op 2643's two ints after the character, 1 and 0 on GMS (Unknown). */
    static final int WINDOW_VALUE = 1, WINDOW_TAIL = 0;

    /** done: GMS sends the record again with the first byte 1 as the player leaves the room (its node's COMPLETE). */
    static OutPacket dungeonWindow(boolean done, int room, int charId) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_WINDOW);
        out.encodeByte(done);
        out.encodeInt(room);
        out.encodeInt(charId);
        out.encodeInt(WINDOW_VALUE);
        out.encodeInt(WINDOW_TAIL);
        return out;
    }

    /** Field op 2644: the rooms cleared so far (COMPLETE on the Dungeon Map, Inferred). */
    static OutPacket mapCleared(List<Integer> cleared) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_MAP_CLEARED);
        out.encodeInt(cleared.size());
        for (int r : cleared) {
            out.encodeInt(r);
        }
        return out;
    }

    /** Sends the run's members and EXP to a player who just entered a room. */
    public static void showBar(Char chr) {
        Run run = runOf(chr);
        if (run == null || !enabled()) {
            return;
        }
        long exp;
        List<Integer> cleared;
        synchronized (run) {
            exp = run.exp;
            cleared = new ArrayList<>(run.cleared);
        }
        chr.write(mapRooms(chr.getFieldID()));
        chr.write(dungeonWindow(chr.getFieldID(), chr.getId()));
        for (Map.Entry<Integer, Champion> e : run.players.entrySet()) {
            chr.write(partyAdd(e.getKey(), e.getValue()));
            chr.write(partyExp(e.getKey(), exp));
        }
    }

    // ------------------------------------------------------------------------------------------ runs

    /** v272 notes' requirement: "Completed the 'A Divine Power' quest" (Cernium, 1484). */
    public static final int A_DIVINE_POWER = 1484;

    public static boolean canEnter(Char chr) {
        return entryProblem(chr) == null;
    }

    /** Why the character can't join (the notes' requirements), or null. */
    public static String entryProblem(Char c) {
        if (c.getLevel() < MIN_LEVEL) {
            return c.getName() + " needs to be Lv. " + MIN_LEVEL + " or higher.";
        }
        if (c.getQuestManager() != null && !c.getQuestManager().hasQuestCompleted(A_DIVINE_POWER)) {
            return c.getName() + " needs to complete the 'A Divine Power' quest first.";
        }
        return null;
    }

    /** NPC 9063971: the party (1-2) picks; a duplicate champion is refused. */
    public static String start(List<Char> party, List<Champion> picks) {
        if (party.isEmpty() || party.size() > 2 || party.size() != picks.size()) {
            return "Specter Blast takes 1 or 2 players.";
        }
        if (picks.size() == 2 && picks.get(0) == picks.get(1)) {
            return "Gaon and Keira can each be picked once.";
        }
        Run run = new Run();
        for (int i = 0; i < party.size(); i++) {
            Char c = party.get(i);
            String problem = entryProblem(c);
            if (problem != null) {
                return problem;
            }
            run.players.put(c.getId(), picks.get(i));
        }
        for (Char c : party) {
            RUNS.put(c.getId(), run);
        }
        return null;
    }

    public static Run runOf(Char chr) {
        return RUNS.get(chr.getId());
    }

    public static Champion championOf(Char chr) {
        Run run = runOf(chr);
        return run == null ? null : run.players.get(chr.getId());
    }

    /** The champion only while the character stands in a room: a run left without Leave must not follow it out. */
    static Champion roomChampionOf(Char chr) {
        return isRoom(chr.getFieldID()) ? championOf(chr) : null;
    }

    /** The client's RP looks (the GaonRP / KeiraRP look classes test the RP slot for these, 0x1407b82d0 / 0x1407b85f0). */
    public static final int GAON_LOOK = 80004244, KEIRA_LOOK = 80004245;
    /** The Specter room class builds the look item as RP slot 1 + this (0x142cbd3d0). */
    static final int LOOK_BASE = 80003484;

    public static int lookOf(Champion c) {
        return c == Champion.KEIRA ? KEIRA_LOOK : GAON_LOOK;
    }

    /**
     * Draws the character as its champion: CharacterTemporaryStat RPEventStat (v272 index 978).
     * <p>
     * Client (Verified): the decoders put n in 0x7dc0, r in 0x7dcc and t in 0x7dd8, then a 24-int tail in
     * 0x7de4.. (V271LocalStats). The RP slot getter 0x141326a50 maps slot 0 -> 0x7dcc (r), slot 1 -> 0x7dc0 (n),
     * slot 2 -> 0x7de4 (the tail's first int), slot 3.. -> the rest of the tail; t is the stat's time, no slot.
     * The slots are named by the client's own RP debug dump 0x1446d4bd0 (Verified): 0 JOB_CODE, 1 JOB_INDEX, 2 LEVEL,
     * 3 EXP, 4 MAX_HP, 5 maxHpR, 6 MAX_MP, 7 atk, 8 atkR, 9 ATK_SPD, 10 DEF, 11 HP_RECOVERY, 12 MP_RECOVERY, 13 CRI,
     * 14 CRI_DAMR, 15 MOVE_SPD, 16 JUMP, 17 STANCE, 18 FS, 19 MASTERY, 20 REDUCE_COOLTIME, 21 ATK_MIN_RANGE,
     * 22 ATK_MAX_RANGE. The GaonRP / KeiraRP classes test JOB_CODE against 80004244 / 80004245 (0x1407b82d0); the
     * room's look refresh 0x142cbd3d0 reads RPDungeonStat 80003484 + JOB_INDEX at LEVEL, so JOB_INDEX is Gaon 4 /
     * Keira 2 (rows 80003488 / 80003486, whose HP / MP are GMS's). Slots 4-22 are the WZ Stat row;
     * fs, mastery, reduceCoolTime and the attack ranges are not in the WZ row (0). The tail's last 3 ints are Unknown.
     * An earlier version sent JOB_INDEX 760 and an empty tail (MAX_HP 0, MOVE_SPD 0 ...), and the client closed in
     * the first room.
     */
    public static void applyLook(Char chr) {
        applyLook(chr, championOf(chr));
    }

    /** !specterlook 0 turns the look off server-wide (a safety switch while it is new), 1 back on. */
    static volatile boolean lookOn = true;

    /** @return the line for the GM */
    public static String setLookMode(int mode) {
        lookOn = mode != 0;
        return lookOn ? "Specter look on: n = job index, r = job code, tail = level, EXP and the WZ stats. Enter a room."
                : "Specter look off: champions keep their own look.";
    }

    /** RPEventStat's time: the whole run (GMS: 30 minutes, Inferred from the run clock). */
    static final int LOOK_MS = 30 * 60 * 1000;

    static Option lookOption(Champion c, int level) {
        return lookOption(c, level, 0);
    }

    /** RP slots 2.. (RPEventStat's tail, V271LocalStats): LEVEL, EXP, then the 19 stats of {@link #encodeRpStats}. */
    static int[] rpTail(Champion c, int level, long expInLevel) {
        int lv = Math.max(1, Math.min(MAX_LEVEL, level));
        int[] st = stats(c, lv);
        int[] tail = new int[TemporaryStatManager.RP_TAIL_INTS];
        tail[0] = lv;
        tail[1] = (int) Math.max(0, Math.min(Integer.MAX_VALUE, expInLevel));
        int[] row = gmsRow(c, lv);
        if (row == null) {
            row = rpStatRow(st);
        }
        // GMS: the tail leaves out maxHpR and atkR: LEVEL, EXP, maxHp, maxMp, atk, atkSpd, def,
        // hpRecovery, mpRecovery, cri, criDamR, moveSpd, jump, stance, fs, mastery, reduceCoolTime, the two ranges
        int at = 2;
        for (int i = 0; i < 19; i++) {
            if (i != 1 && i != 4) {
                tail[at++] = row[i];
            }
        }
        return tail;
    }

    static Option lookOption(Champion c, int level, long expInLevel) {
        Option o = new Option(c.jobIndex, lookOf(c), LOOK_MS);
        o.setInMillis(true);
        o.xOption = Math.max(1, level);
        o.dOption = rpTail(c, level, expInLevel);
        return o;
    }

    static void applyLook(Char chr, Champion c) {
        applyLook(chr, c, false);
    }

    /** Only RPEventStat again: the EXP in the tail (GMS sends this after each kill). */
    static void refreshTail(Char chr, Champion c, long exp) {
        if (c == null || !lookOn) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!tsm.hasStat(CharacterTemporaryStat.RPEventStat)) {
            return;
        }
        tsm.putCharacterStatValue(CharacterTemporaryStat.RPEventStat, lookOption(c, levelFor(exp), expInLevel(exp)), true);
        tsm.sendSetStatPacket();
    }

    // ---- the champion's temporary skill bar (op 2421) and its cooldowns (op 2422) ----------------------------------

    /**
     * Gaon's bar as GMS sends it at the pick (op 2421, specter-blast-bars.tsv): bar 122, record 600555, these 13
     * skills in this order, each with its cooltime (ms) and the level it shows from. Lv. 1 and 3 are GMS's (the
     * bar shows 80004242, then records open 80004246 / 80004247 / 80004248, and 80004243 at Lv. 3); the later levels are
     * Inferred.
     */
    static final int GAON_BAR_RECORD = 600555;
    /** GMS: Gaon's Ctrl attack gains 10 NF per use (MP 10, 20, 30 ... after each cast) */
    static final int GAON_NF_SKILL = 80004247, GAON_NF_GAIN = 10;
    /** a guard against repeated reports of one cast: GMS's Ctrl casts came at least ~0.5 s apart */
    static final long NF_GAIN_MIN_MS = 300;
    private static final Map<Integer, Long> LAST_NF_GAIN = new ConcurrentHashMap<>();

    /**
     * Keira's bar as GMS sends it at the pick (specter-blast-bars.tsv): bar 123, record 600555, 8 skills with their
     * cooltimes; 80004264 shows from the start, the records open 80004257 / 80004258 at Lv. 1. The later levels follow
     * the Lv. 1-20 unlock order GMS shows (Inferred).
     */

    static int[][] barOf(Champion c) {
        return SpecterBlastData.bar(c);
    }

    /** The champion's bar: the Battlesim bar's layout (count 0, the cooltime at the record's +26). */
    static OutPacket championBar(Champion c, int level) {
        List<BattlesimPacket.BarSkill> skills = new ArrayList<>();
        for (int[] row : barOf(c)) {
            skills.add(new BattlesimPacket.BarSkill(row[0], level >= row[2] ? BattlesimPacket.SHOWN : 0, 0, row[1],
                    false));
        }
        return BattlesimPacket.skillBar(c.skillBar, GAON_BAR_RECORD, skills); // GMS: 600555 for both bars
    }

    /**
     * A champion skill was cast (its attack): GMS answers with the skill's cooltime (op 2422, ~40 ms later) and, for
     * Gaon's Ctrl, 10 NF. Not on in 1809 type 4: the client sends that for a bar skill again and again (each answer
     * restarted the cooltime, so the bar never stopped refreshing).
     */
    public static void onChampionSkill(Char chr, int skillId) {
        Champion c = championOf(chr);
        if (c == null) {
            return;
        }
        // only skills with a cooltime get an answer: answering 0 ms made the client report every open skill again and
        // again (the bar flickering)
        for (int[] row : barOf(c)) {
            if (row[0] == skillId && row[1] > 0) {
                chr.write(FieldPacket.bossFieldSkillCooltime(skillId, row[1], true));
                break;
            }
        }
        if (c == Champion.GAON && skillId == GAON_NF_SKILL) {
            long now = System.currentTimeMillis();
            Long last = LAST_NF_GAIN.put(chr.getId(), now);
            if (last == null || now - last >= NF_GAIN_MIN_MS) {
                chr.healMP(GAON_NF_GAIN, skillId);
            }
        }
    }

    /** Whether the skill is on the bar of the champion the character plays. */
    public static boolean isChampionSkill(Char chr, int skillId) {
        Champion c = skillId == 0 ? null : roomChampionOf(chr);
        if (c == null) {
            return false;
        }
        for (int[] row : barOf(c)) {
            if (row[0] == skillId) {
                return true;
            }
        }
        return false;
    }

    /** A room portal was taken: the room's node turns COMPLETE (GMS op 2643, first byte 1, before the warp). */
    public static void leaveRoom(Char chr) {
        if (runOf(chr) != null && isRoom(chr.getFieldID())) {
            chr.write(dungeonWindow(true, chr.getFieldID(), chr.getId()));
        }
    }

    /** Op 2639: the level-up effect over a member (GMS: char id, new level). */
    static OutPacket memberEffect(int charId, int level) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_MEMBER_EFFECT);
        out.encodeInt(charId);
        out.encodeInt(level);
        return out;
    }

    static void applyLook(Char chr, Champion c, boolean levelUp) {
        if (c == null || !lookOn) {
            return;
        }
        sendLookTable(chr);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Run run = runOf(chr);
        long exp;
        if (run == null) {
            exp = 0;
        } else {
            synchronized (run) {
                exp = run.exp;
            }
        }
        tsm.putCharacterStatValue(CharacterTemporaryStat.RPEventStat, lookOption(c, levelFor(exp), expInLevel(exp)), true);
        tsm.sendSetStatPacket();
        championHpMp(chr, c, levelFor(exp), levelUp);
        // the champion's skills: the client only casts what its temporary skill bar holds ("Cannot be used at the
        // moment" otherwise); the bar's WZ entry gives each skill its key
        chr.write(championBar(c, levelFor(exp)));
    }

    // ---- Out 700: the RP champion table the look builder reads -------------------------------------------------

    /** The look ints of a look row (0x1410963c0): 6 x 11. */
    static final int LOOK_SLOTS = 66;

    /**
     * One stat block (client 0x1410911d0): 19 ints in the order of the client's name table 0x1479d1fd0, then maxExp.
     */
    /** maxExp of the last level */
    static final int NO_MAX_EXP = 0;

    static void encodeRpStats(OutPacket out, Champion c, int level) {
        for (int v : rpStatRow(stats(c, level))) {
            out.encodeInt(v);
        }
        out.encodeInt(level < MAX_LEVEL ? expToNext(level) : NO_MAX_EXP);
    }

    /**
     * The 19 stats in the client's order (name table 0x1479d1fd0, the same as RP slots 4-22): maxHp, maxHpR, maxMp,
     * atk, atkR, atkSpd, def, hpRecovery, mpRecovery, cri, criDamR, moveSpd, jump, stance, fs, mastery,
     * reduceCoolTime, atkMinRange, atkMaxRange. The WZ row has no maxHpR / atkR / fs / mastery / reduceCoolTime /
     * ranges (0).
     */
    static int[] rpStatRow(int[] st) {
        return new int[]{st[SpecterBlastData.MAX_HP], 0, st[SpecterBlastData.MAX_MP], st[SpecterBlastData.ATK], 0,
                st[SpecterBlastData.ATK_SPD], st[SpecterBlastData.DEF], st[SpecterBlastData.HP_RECOVERY],
                st[SpecterBlastData.MP_RECOVERY], st[SpecterBlastData.CRI], st[SpecterBlastData.CRI_DAM_R],
                st[SpecterBlastData.MOVE_SPD], st[SpecterBlastData.JUMP], st[SpecterBlastData.STANCE], 0, 0, 0, 0, 0};
    }

    /**
     * Avatar body part (1-based, the order the builder copies 0x141091440: cap, faceAcc, eyeAcc, earAcc, clothes,
     * pants, shoes, gloves, cape, shield, weapon) of a WZ avatar item, by its item category; 0 if none.
     */
    static int bodyPart(int itemId) {
        int part = ItemConstants.getBodyPartFromItem(itemId, ItemConstants.getGenderFromId(itemId));
        return part > 0 && part <= BodyPart.Weapon.getVal() ? part : 0;
    }

    /** The 66 look ints of an avatar row: the 11 base parts from WZ (0 = take the part off), the rest -1 (keep). */
    static int[] lookSlots(int[] avatarRow) {
        int[] slots = new int[LOOK_SLOTS];
        Arrays.fill(slots, -1);
        for (int i = 0; i < 11; i++) {
            slots[i] = 0;
        }
        for (int i = 1; i < avatarRow.length; i++) {
            int part = bodyPart(avatarRow[i]);
            if (part > 0) {
                slots[part - 1] = avatarRow[i];
            }
        }
        return slots;
    }

    /**
     * Out 700 (main dispatcher case 0x2bc -> 0x141094b40 -> 0x1410958e0): replaces the client's RP champion table
     * (map 0x1494baf60, lookup 0x141094b70). Verified layout (decoders in brackets):
     * <pre>
     * int count; count x {
     *   int lookId; str name                                     [0x141091af0]  name replaces the job name in chat
     *   int n; n x { int level; stats }                          [0x141096170]  +0xd8 stats by level (RPStatByLevel)
     *   int n; n x { int; int }                                  [0x141095ea0]  +0xe8 (Unknown)
     *   long (& 0xfffffff); long (& 0xfffffff)                                  +0xf8 / +0xfc flags (stat window rows)
     *   int n; n x { int skillId; int }                                         +0x100 the champion's skills
     *                                                                           (0x141094cf0 -> user +0x58c0)
     *   int n; n x { int level; int g; g x { byte gender;        [0x1410963c0]  +0x110 looks: the builder 0x141095330
     *     int face; int hair; int; 66 ints } }                                  takes the last level <= RP slot 2 and
     *                                                                           the gender; -1 keeps the own value
     *   stats; stats                                                            +0x120 / +0x170
     *   long (& 0x7ffff)                                                        +0x1c0 feature bits (0x141095560)
     *   int n; n ints                                            [0x14066ebb0]  +0x1c8 (empty: client defaults)
     * }
     * int n; n x { int; int n1 {int; int; str}; int n2 {int; int}; int }  [0x141096650]  (empty)
     * </pre>
     * The client builds the look under two keys, so each champion goes in twice: the own look refresh 0x145858280
     * asks for JOB_CODE (80004244 / 80004245), the room's look refresh 0x142cbd3d0 for 80003484 + JOB_INDEX
     * (80003488 / 80003486). Without the champion's entry the builder fails and the client answers In 1083 type 7 (the crash after the look).
     * Stats and costumes come from the client's Etc/RPDungeonStat.img rows 80003488 (Gaon) / 80003486 (Keira); the
     * body-part order of the 66 look ints is Inferred from the builder's copy (0x141091440).
     */
    public static OutPacket lookTable() {
        byte[] table = SpecterBlastTable.body();
        if (table != null && table.length > 0) {
            OutPacket gms = new OutPacket(OutHeader.UNK_PLAYABLE_BOSS_700);
            gms.encodeArr(table);
            return gms;
        }
        OutPacket out = new OutPacket(OutHeader.UNK_PLAYABLE_BOSS_700);
        Champion[] all = Champion.values();
        out.encodeInt(all.length * 2);
        for (int entry = 0; entry < all.length * 2; entry++) {
            Champion c = all[entry / 2];
            out.encodeInt(entry % 2 == 0 ? lookOf(c) : LOOK_BASE + c.jobIndex);
            out.encodeString(c.title);
            out.encodeInt(MAX_LEVEL);
            for (int lv = 1; lv <= MAX_LEVEL; lv++) {
                out.encodeInt(lv);
                encodeRpStats(out, c, lv);
            }
            out.encodeInt(LOOK_TABLE_EMPTY);   // +0xe8
            out.encodeLong(LOOK_TABLE_EMPTY);  // +0xf8
            out.encodeLong(LOOK_TABLE_EMPTY);  // +0xfc
            out.encodeInt(c.skills.length);
            for (int skill : c.skills) {
                out.encodeInt(skill);
                out.encodeInt(LOOK_TABLE_SKILL_LEVEL);
            }
            int[][] avatars = SpecterBlastData.avatars(c);
            out.encodeInt(avatars.length); // RPDungeonStat Avatar rows, by the level each starts at
            for (int[] row : avatars) {
                out.encodeInt(row[0]);
                out.encodeInt(LOOK_GENDERS);   // both genders (the WZ male and female rows match)
                int[] slots = lookSlots(row);
                for (int gender = 0; gender < LOOK_GENDERS; gender++) {
                    out.encodeByte(gender);
                    out.encodeInt(LOOK_KEEP); // face
                    out.encodeInt(LOOK_KEEP); // hair
                    out.encodeInt(LOOK_KEEP);
                    for (int v : slots) {
                        out.encodeInt(v);
                    }
                }
            }
            encodeRpStats(out, c, 1);
            encodeRpStats(out, c, MAX_LEVEL);
            out.encodeLong(LOOK_TABLE_EMPTY);  // +0x1c0
            out.encodeInt(LOOK_TABLE_EMPTY);   // +0x1c8
        }
        encodeContents(out);
        return out;
    }

    /**
     * Out 700's trailer (0x141096650): int n; n x { int contents type; int n1 x { int; int; str }; int n2 x { int level;
     * int maxExp }; int }. The champion HUD looks its EXP bar's maximum up here (0x141094ca0 -> 0x141096cd0) under its
     * bar's drawStatusInfo/RPEventSystemContentsType, 5 for bars 122 / 123; without it the bar read "1 [100.00%]".
     * n1 maps the Character Select's champion (1 Gaon, 2 Keira) to the JOB_CODE (0x141094bd0, Inferred).
     */
    static final int RP_CONTENTS_SPECTER = 5;
    /** one contents type (Specter Blast's), and the int that closes it */
    static final int RP_CONTENTS_COUNT = 1, RP_CONTENTS_END = 0;
    /** the hand-built table's empty fields, skill level, genders and "keep the own value" */
    static final int LOOK_TABLE_EMPTY = 0, LOOK_TABLE_SKILL_LEVEL = 1, LOOK_GENDERS = 2, LOOK_KEEP = -1;

    static void encodeContents(OutPacket out) {
        out.encodeInt(RP_CONTENTS_COUNT);
        out.encodeInt(RP_CONTENTS_SPECTER);
        Champion[] all = Champion.values();
        out.encodeInt(all.length);
        for (Champion c : all) {
            out.encodeInt(clientId(c));
            out.encodeInt(lookOf(c));
            out.encodeString(c.title);
        }
        out.encodeInt(MAX_LEVEL - 1);
        for (int lv = 1; lv < MAX_LEVEL; lv++) {
            out.encodeInt(lv);
            out.encodeInt(expToNext(lv));
        }
        out.encodeInt(RP_CONTENTS_END);
    }

    /** Clients that have the table this session (it is the same for every account). */
    private static final Set<Client> TABLE_SENT = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    static void sendLookTable(Char chr) {
        Client c = chr.getClient();
        if (c != null && TABLE_SENT.add(c)) {
            chr.write(lookTable());
        }
    }

    /** Back to the character's own look (leaving the rooms). */
    public static void removeLook(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm != null && tsm.hasStat(CharacterTemporaryStat.RPEventStat)) {
            tsm.removeStat(CharacterTemporaryStat.RPEventStat, false);
            chr.write(FieldPacket.setTemporarySkillSet(0));
        }
        int[] own = OWN_HP_MP.remove(chr.getId());
        if (own != null) {
            chr.setStatAndSendPacket(Stat.hp, own[0]);
            chr.setStatAndSendPacket(Stat.mp, own[1]);
        }
    }

    /** The HP a heal may reach: the champion's maximum while the character plays one (else {@code own}). */
    public static int capHp(Char chr, int own) {
        Champion c = OWN_HP_MP.containsKey(chr.getId()) ? roomChampionOf(chr) : null;
        return c == null ? own : maxHp(c, level(chr));
    }

    /** The MP (Gaon's NF) a recovery may reach while the character plays a champion (else {@code own}). */
    public static int capMp(Char chr, int own) {
        Champion c = OWN_HP_MP.containsKey(chr.getId()) ? roomChampionOf(chr) : null;
        return c == null ? own : maxMp(c, level(chr));
    }

    /** charId -> the character's own HP / MP, kept while it plays a champion */
    private static final Map<Integer, int[]> OWN_HP_MP = new ConcurrentHashMap<>();

    /**
     * The champion's HP / MP gauges divide the character's own HP / MP by RP MAX_HP / MAX_MP (client HUD 0x145266b10:
     * user stat +0x5b / slot 4, +0x73 / slot 6), so while it plays a champion the character's HP / MP are the
     * champion's: full HP at the start (Gaon's NF at 0, Keira's MP full; GMS), kept between rooms, capped
     * at the new maximum on level up. Its own HP / MP come back when it leaves the rooms.
     */
    static void championHpMp(Char chr, Champion c, int level, boolean levelUp) {
        int maxHp = maxHp(c, level);
        int maxMp = maxMp(c, level);
        if (OWN_HP_MP.putIfAbsent(chr.getId(), new int[]{chr.getHP(), chr.getMP()}) == null) {
            chr.setStatAndSendPacket(Stat.hp, maxHp);
            chr.setStatAndSendPacket(Stat.mp, c == Champion.KEIRA ? maxMp : 0);
            return;
        }
        if (levelUp || chr.getHP() > maxHp) {
            chr.setStatAndSendPacket(Stat.hp, maxHp); // GMS: a level up fills HP to the new maximum
        }
        if (chr.getMP() > maxMp) {
            chr.setStatAndSendPacket(Stat.mp, maxMp);
        }
    }

    public static int[] skillsNow(Char chr) {
        Run run = runOf(chr);
        Champion c = championOf(chr);
        return c == null ? new int[0] : skillsAt(c, run.level());
    }

    public static int level(Char chr) {
        Run run = runOf(chr);
        return run == null ? 0 : run.level();
    }

    public static String barText(Char chr) {
        Run run = runOf(chr);
        Champion c = championOf(chr);
        if (run == null || c == null) {
            return "";
        }
        long exp;
        synchronized (run) {
            exp = run.exp;
        }
        return String.format("Lv. %d %s  EXP %d (%.2f%%)", levelFor(exp), c.title, expInLevel(exp), ratio(exp) * 100);
    }

    /** Mob death in a room: shared EXP for the run, a level-up message, the room's clear, Omega's clear. */
    public static void onMobKilled(Mob mob) {
        try {
            Field field = mob.getField();
            if (field == null || !isRoom(field.getId())) {
                return;
            }
            Char killer = mob.getMostDamageChar();
            Run run = killer == null ? null : runOf(killer);
            if (run == null) {
                return;
            }
            long gain = Math.max(1, mob.getForcedMobStat().getExp());
            int before;
            int after;
            synchronized (run) {
                before = levelFor(run.exp);
                run.exp += gain;
                after = levelFor(run.exp);
            }
            for (int id : run.players.keySet()) {
                Char c = field.getCharByID(id);
                if (c == null) {
                    c = findAnywhere(id, field);
                }
                if (c == null) {
                    continue;
                }
                long now;
                synchronized (run) {
                    now = run.exp;
                }
                for (int member : run.players.keySet()) {
                    c.write(partyExp(member, now));
                }
                if (after == before) {
                    refreshTail(c, championOf(c), now); // GMS re-sends RPEventStat on every kill (slot 3 = EXP)
                }
                if (after > before) {
                    applyLook(c, championOf(c), true); // LEVEL, the stat row and the bar
                    c.write(memberEffect(c.getId(), after));
                    c.chatScriptMessage("[Specter Blast] " + championOf(c).title + " reached Lv. " + after + "!"
                            + (skillsAt(championOf(c), after).length > skillsAt(championOf(c), before).length
                            ? " A new skill is ready." : ""));
                }
            }
            if (isBoss(mob.getTemplateId())) {
                synchronized (run) {
                    if (!run.cleared.contains(field.getId())) {
                        run.cleared.add(field.getId());
                    }
                }
                List<Integer> now;
                synchronized (run) {
                    now = new ArrayList<>(run.cleared);
                }
                for (int id : run.players.keySet()) {
                    Char c = field.getCharByID(id);
                    if (c == null) {
                        c = findAnywhere(id, field);
                    }
                    // GMS sends no cleared list on a kill (op 2644 only once, empty, in the Entrance); the Dungeon Map's
                    // COMPLETE comes from op 2643 with 1 as the player leaves the room (leaveRoom)
                }
                if (mob.getTemplateId() == OMEGA) {
                    clear(run, field);
                } else {
                    field.getChars().forEach(c -> c.chatScriptMessage("[Specter Blast] Room COMPLETE. The way ahead is open."));
                }
            }
        } catch (RuntimeException e) {
            log.error("Specter Blast kill", e);
        }
    }

    private static Char findAnywhere(int charId, Field near) {
        return near.getChannelInstance() == null ? null : near.getChannelInstance().getChars().get(charId);
    }

    /**
     * Whether a room's forward ways are open. KMS's guide (namu.wiki "Specter Blast", the same event): "it is fine to
     * skip Specter Alpha, Specter Lambda, and Specter Iota" since the goal is Omega, so no room waits for its Specter
     * (they used to). Rooms are still for levelling: the guide advises Lv. 20 before Omega.
     */
    public static boolean roomOpen(Char chr) {
        return runOf(chr) != null;
    }

    static void clear(Run run, Field field) {
        synchronized (run) {
            if (run.clearedAt != 0) {
                return;
            }
            run.clearedAt = System.currentTimeMillis();
        }
        long seconds = (run.clearedAt - run.started) / 1000;
        for (int id : run.players.keySet()) {
            Char c = field.getCharByID(id);
            if (c == null) {
                c = findAnywhere(id, field);
            }
            if (c != null) {
                // the instance (SpecterBlastInstanceHelper) records the time and takes the party to Escape
                c.chatScriptMessage("[Specter Blast] Omega Specter is down! Talk to Reality in Escape for your reward.");
            }
        }
    }

    /** Seconds the run took, or -1 when it wasn't cleared. */
    public static long clearSeconds(Char chr) {
        Run run = runOf(chr);
        return run == null || run.clearedAt == 0 ? -1 : (run.clearedAt - run.started) / 1000;
    }

    /** Characters that pressed Leave before the clear, for Escape's message (GMS). */
    private static final Set<Integer> LEFT_UNCLEARED = ConcurrentHashMap.newKeySet();

    /** Leaving (Escape, a death out, a log-out): the run ends for this character. */
    public static void leave(Char chr) {
        Run run = RUNS.remove(chr.getId());
        if (run != null && run.clearedAt == 0) {
            LEFT_UNCLEARED.add(chr.getId());
        }
    }

    /** True once after Leave before the clear: Escape says "Failed to enter the mind" and sends the player back. */
    public static boolean takeLeftUncleared(Char chr) {
        return LEFT_UNCLEARED.remove(chr.getId());
    }

    // ------------------------------------------------------------------------------------------ Character Select

    /** A party in the Entrance, picking: charId -> pick (null until picked), and who pressed Select. */
    static final class Selecting {
        final Map<Integer, Champion> picks = new ConcurrentHashMap<>();
        /** the value the client's card sent (In 1792), echoed in op 2646 */
        final Map<Integer, Integer> raw = new ConcurrentHashMap<>();
        final Map<Integer, Boolean> ready = new ConcurrentHashMap<>();
        volatile boolean done;
        World world;
        /** when the select timer starts: after the Entrance's loading wait (GMS) */
        final long started = System.currentTimeMillis() + LOADING_MS;
    }

    private static final Map<Integer, Selecting> SELECTING = new ConcurrentHashMap<>();

    public static boolean selectWindow() {
        return ServerSettings.getBoolean(SETTING_SELECT_WINDOW, true);
    }

    public static boolean isSelecting(Char chr) {
        Selecting sel = SELECTING.get(chr.getId());
        return sel != null && !sel.done;
    }

    /** Quick Start's waiting players: character id -> when they asked (v272 notes: "matched with another player"). */
    private static final Map<Integer, Long> QUICK_QUEUE = new ConcurrentHashMap<>();
    /** How long a Quick Start request waits for a partner (house: GMS's own wait is Unknown). */
    static final long QUICK_WAIT_MS = 10 * 60 * 1000L;

    /**
     * Quick Start (v272 notes: "available while not in a party. You will be matched with another player who has
     * applied."): pairs the character with a player waiting in the same lobby, in a party made for the run (ended
     * with its instance, like a solo boss party), and returns that partner; or puts the character in the queue and
     * returns null. A character asking again while waiting leaves the queue (then {@link #isQueued} is false).
     */
    public static Char quickMatch(Char chr) {
        long now = System.currentTimeMillis();
        if (QUICK_QUEUE.remove(chr.getId()) != null) {
            return null; // asked again: cancelled
        }
        Field field = chr.getField();
        Char partner = null;
        for (Map.Entry<Integer, Long> e : new ArrayList<>(QUICK_QUEUE.entrySet())) {
            Char c = field == null ? null : field.getCharByID(e.getKey());
            if (now - e.getValue() > QUICK_WAIT_MS || c == null || c.getParty() != null) {
                if (c == null || now - e.getValue() > QUICK_WAIT_MS) {
                    QUICK_QUEUE.remove(e.getKey());
                }
                continue;
            }
            if (QUICK_QUEUE.remove(e.getKey()) != null) {
                partner = c;
                break;
            }
        }
        if (partner == null) {
            QUICK_QUEUE.put(chr.getId(), now);
            return null;
        }
        Party party = Party.createNewParty(false, false, "Specter Blast", chr.getClient().getWorld());
        party.addPartyMember(chr);
        party.addPartyMember(partner);
        party.setBossSolo(true);
        party.broadcast(WvsContext.partyResult(PartyResult.createNewParty(party)));
        return partner;
    }

    /**
     * The champions' key bindings (client In 710, bar 122/123 or 0 in a room): GMS keeps them in QuestEx 600555 as
     * "skill=key;..." for both champions (sent in the login character data) and names that
     * record in the bar packet.
     */
    public static boolean saveKeys(Char chr, int bar, Map<String, Integer> slots) {
        boolean ours = bar == Champion.GAON.skillBar || bar == Champion.KEIRA.skillBar
                || (bar == 0 && championOf(chr) != null);
        if (!ours) {
            return false;
        }
        Quest q = chr.getQuestManager().getOrCreateExRecord(GAON_BAR_RECORD);
        q.convertQRValueToProperties();
        for (Map.Entry<String, Integer> e : slots.entrySet()) {
            if (isBarSkill(e.getKey())) {
                q.setProperty(e.getKey(), e.getValue());
            }
        }
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        return true;
    }

    private static boolean isBarSkill(String key) {
        for (Champion c : Champion.values()) {
            for (int[] row : barOf(c)) {
                if (String.valueOf(row[0]).equals(key)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Seconds a downed champion waits before getting up (GMS: Out 2406 int 10, the respawn 10 s later). */
    static final int RESPAWN_SECONDS = 10;
    /** Out 1105 as GMS sent it on the champion's death, after the character id (its fields are Unknown). */
    static final byte[] DEATH_1105_TAIL = {(byte) 0xFA, (byte) 0xD4, 0x1C, 0x00, 0x2C, 0x00, 0x00, 0x00,
            -1, -1, -1, -1, -1, -1, -1, -1, 0x01};

    public static boolean revivesInPlace(Char chr) {
        return roomChampionOf(chr) != null;
    }

    /**
     * A champion went down (GMS, Specter Blast room): HP 0, Out 1105, USER_RESPAWN (id, 1) and
     * Out 2406 (10, the countdown); no revive window and no death penalty. 10 s later USER_RESPAWN (id, 0) and the
     * champion's HP back to full, in the same place.
     */
    public static void onChampionDeath(Char chr) {
        OutPacket p1105 = new OutPacket(OutHeader.UNK_DEATH_1105);
        p1105.encodeInt(chr.getId());
        p1105.encodeArr(DEATH_1105_TAIL);
        chr.write(p1105);
        chr.write(respawn(chr, true));
        OutPacket countdown = new OutPacket(OutHeader.UNK_RESPAWN_COUNTDOWN_2406);
        countdown.encodeInt(RESPAWN_SECONDS);
        chr.write(countdown);
        Field field = chr.getField();
        EventManager.addEvent(() -> {
            Champion c = championOf(chr);
            if (c == null || chr.getField() != field || chr.getHP() > 0) {
                return;
            }
            chr.write(respawn(chr, false));
            chr.setStatAndSendPacket(Stat.hp, maxHp(c, level(chr)));
        }, RESPAWN_SECONDS * 1000L);
    }

    static OutPacket respawn(Char chr, boolean down) {
        OutPacket out = new OutPacket(OutHeader.USER_RESPAWN);
        out.encodeInt(chr.getId());
        out.encodeInt(down ? 1 : 0);
        return out;
    }

    /** Party Play without a party: GMS offers one and makes it. */
    public static void formParty(Char chr) {
        if (chr.getParty() != null) {
            return;
        }
        Party party = Party.createNewParty(false, false, "Specter Blast", chr.getClient().getWorld());
        party.addPartyMember(chr);
        party.broadcast(WvsContext.partyResult(PartyResult.createNewParty(party)));
    }

    /** Champions picked in Quick Start's window while waiting for a partner: character id -> champion. */
    private static final Map<Integer, Champion> QUICK_PICKS = new ConcurrentHashMap<>();

    public static boolean isQueued(Char chr) {
        return QUICK_QUEUE.containsKey(chr.getId());
    }

    /** Leaving the lobby or logging out drops a Quick Start request. */
    public static void leaveQueue(Char chr) {
        QUICK_QUEUE.remove(chr.getId());
    }

    /**
     * NPC 9063971 with the select window on: the party is about to enter the instance's Entrance, where it picks
     * (the NPC script warps it in).
     */
    public static void prepareSelect(List<Char> party) {
        Selecting sel = new Selecting();
        sel.world = party.isEmpty() ? null : party.get(0).getWorld();
        for (Char c : party) {
            sel.ready.put(c.getId(), false);
            SELECTING.put(c.getId(), sel);
            Champion pre = QUICK_PICKS.remove(c.getId());
            if (pre != null) {
                sel.picks.put(c.getId(), pre); // picked in Quick Start's window, before the match
            }
        }
        EventManager.addEvent(() -> finishSelect(sel, null), LOADING_MS + (SELECT_SECONDS + 2) * 1000L);
    }

    /** Op 2655's sub-types (client 0x142cbc5c0, Specter Blast Entrance only: fieldType 482). */
    static final int SELECT_OPEN = 0, SELECT_OTHER_PICK = 1, SELECT_REFUSED = 2;
    /** Sub 0's mode that opens Specter Blast's own Character Select (window 1805) in party mode. */
    static final int SELECT_MODE_SPECTER = 5;
    /** The champions as window 1805 numbers them (0x141b5da40: 1 -> button 2001 Gaon, 2 -> 2002 Keira, 3 random). */
    static final int CLIENT_GAON = 1, CLIENT_KEIRA = 2, CLIENT_RANDOM = 3;

    /** Op 2309's state that readies the Character Select (Verified, the Entrance's 0x142cbc520 reads state 3). */
    static final int RP_STATE_SELECT = 3;

    /**
     * Op 2309 state 3: window 1805 waits on "Loading. Please wait." with its cards locked until this comes, then runs
     * its timer gauge for the ms given (0x141b5d4c0 / 0x141b5d4f0, Verified). The long's meaning is Unknown (0 sent).
     */
    /**
     * The Entrance as GMS v272 runs it : op 2309 sub 1 with
     * the field, op 2309 state 1 (5000 ms) and op 2655 sub 0 mode 5 on entering; 5.6 s later op 2642 MAP_CLEARED
     * (empty) and op 2309 state 3 (30000 ms), which starts the select timer.
     */
    static final int RP_STATE_LOADING = 1, LOADING_STATE_MS = 5000;
    static final long LOADING_MS = 5600L;
    /** Op 2309 sub 1 as GMS sent it for one player (fields Unknown; a party's may differ). */
    static final String RP_SUB1_SOLO = "010000000700000001000000010000000000000001000000FFFFFFFFFFFFFFFF00000000000000000000000000000000";

    static int selectMsLeft(Selecting sel) {
        long left = SELECT_SECONDS * 1000L - (System.currentTimeMillis() - sel.started);
        return (int) Math.max(1000L, Math.min(SELECT_SECONDS * 1000L, left));
    }

    static OutPacket selectReady(int ms) {
        return rpState(RP_STATE_SELECT, deadline(ms), ms);
    }

    /**
     * Op 2309: int sub-type, then for sub 0 int state, long (Unknown), int ms (Verified: the RP field's
     * vtable +0x5a0 is 0x142cc3bf0, which reads the sub-type (0x142cc3e20) and calls +0x5a8 for 0 (the Entrance's
     * 0x142cbc520) or +0x5b0 for 1 (0x142cc3c90). Without the sub-type the state 3 was read as sub 3 and dropped.
     */
    static final int RP_SUB_STATE = 0;
    /** Op 2309 state 4, sent with the move into the first room (GMS: 3000 ms). */
    static final int RP_STATE_START = 4, START_MS = 3000;

    /**
     * Op 2309's long: when the state's time runs out, as a UTC FILETIME (GMS: now + ms + about 1 s for
     * states 1, 3 and 4).
     */
    static long deadline(int ms) {
        return (System.currentTimeMillis() + ms + 1000L + 11644473600000L) * 10000L;
    }

    /** Op 2309's body: sub 0, a state with its deadline and time; or sub 1, the field record GMS sends solo. */
    record RpState(boolean fieldRecord, int state, long deadline, int ms) {
        void encode(OutPacket out) {
            if (fieldRecord) {
                out.encodeArr(HexFormat.of().parseHex(RP_SUB1_SOLO));
                return;
            }
            out.encodeInt(RP_SUB_STATE);
            out.encodeInt(state);
            out.encodeLong(deadline);
            out.encodeInt(ms);
        }
    }

    static OutPacket rpDungeonState(RpState s) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_STATE);
        s.encode(out);
        return out;
    }

    public static OutPacket rpState(int state, long unknown, int ms) {
        return rpDungeonState(new RpState(false, state, unknown, ms));
    }

    static OutPacket selectPacket(int sub, int... ints) {
        OutPacket out = new OutPacket(OutHeader.SPECTER_CHARACTER_SELECT);
        out.encodeInt(sub);
        for (int i : ints) {
            out.encodeInt(i);
        }
        return out;
    }

    /**
     * enter_993301100: opens Specter Blast's Character Select (Verified: the Entrance's OnPacket 0x142cbc4e0 handles
     * op 2655 only; sub 0 mode 5 opens window 1805 with its 30-second party timer). Op 2641 is the older Blast
     * fields' window and the Entrance ignores it.
     */
    public static void openSelect(Char chr) {
        Selecting sel = SELECTING.get(chr.getId());
        if (sel == null) {
            return;
        }
        // the select window draws each champion's skills from the RP table (GMS sends it at login, Out 700)
        sendLookTable(chr);
        chr.write(rpDungeonState(new RpState(true, 0, 0, 0)));
        chr.write(rpState(RP_STATE_LOADING, deadline(LOADING_STATE_MS), LOADING_STATE_MS));
        chr.write(selectPacket(SELECT_OPEN, SELECT_MODE_SPECTER));
        // 0x142cbc520 only readies window 1805 once the UI manager holds it (0x141b5d610 finds it by id 0x70d);
        // GMS sends state 3 after its 5.6 s wait, when the window is up
        long wait = Math.max(0L, sel.started - System.currentTimeMillis());
        EventManager.addEvent(() -> {
            if (!sel.done && SELECTING.get(chr.getId()) == sel && chr.getField() != null
                    && chr.getField().getCharByID(chr.getId()) != null) {
                chr.write(mapCleared(new ArrayList<>()));
                chr.write(selectReady(selectMsLeft(sel)));
            }
        }, wait);
        for (Map.Entry<Integer, Integer> e : sel.raw.entrySet()) {
            if (e.getKey() != chr.getId()) {
                chr.write(selectPacket(SELECT_OTHER_PICK, e.getKey(), e.getValue()));
            }
        }
    }

    /** The champion window 1805 sent (In 1792 / 1799): 1 Gaon, 2 Keira; 3 (random) and anything else: null. */
    static Champion fromClient(int value) {
        return value == CLIENT_GAON ? Champion.GAON : value == CLIENT_KEIRA ? Champion.KEIRA : null;
    }

    /** The value window 1805 uses for a champion. */
    static int clientId(Champion c) {
        return c == Champion.GAON ? CLIENT_GAON : CLIENT_KEIRA;
    }

    /**
     * In 1792 (window 1805's Select in party mode, 0x141b5d900: 4 champion) or 1799 (random matching, 0x141b5d990):
     * the player's pick, and they are ready. Random (3) takes the champion the partner doesn't hold. A champion the
     * partner already holds is refused (op 2655 sub 2 clears the pick on the client). The others see it (sub 1).
     */
    public static void pick(Char chr, int value) {
        Selecting sel = SELECTING.get(chr.getId());
        if (sel == null && isQueued(chr)) {
            // GMS: Quick Start opens window 1805 in the lobby (OPEN_UI 1805); its pick waits for
            // the match and is the champion asked for at the Entrance (random: none)
            Champion c = fromClient(value);
            if (c != null) {
                QUICK_PICKS.put(chr.getId(), c);
            } else {
                QUICK_PICKS.remove(chr.getId());
            }
            return;
        }
        if (sel == null || sel.done) {
            return;
        }
        Champion c = fromClient(value);
        List<Champion> taken = new ArrayList<>();
        for (Map.Entry<Integer, Champion> e : sel.picks.entrySet()) {
            if (e.getKey() != chr.getId()) {
                taken.add(e.getValue());
            }
        }
        if (c == null) {
            c = randomFree(taken);
        } else if (taken.contains(c)) {
            chr.write(selectPacket(SELECT_REFUSED, value));
            return;
        }
        int shown = clientId(c);
        sel.picks.put(chr.getId(), c);
        // GMS sends the champion's bar at the pick, in the Entrance (the select window shows its skills from it)
        chr.write(championBar(c, 1));
        // The look goes on when the first room loads (SpecterBlastInstanceHelper.onWarp), not here: set in the Entrance
        // with the select window open, the client closed ~2 s into Desolation; set in a room
        // it holds (!specterlook 1).
        sel.raw.put(chr.getId(), shown);
        sel.ready.put(chr.getId(), true);
        for (int id : sel.ready.keySet()) {
            Char m = id == chr.getId() || chr.getField() == null ? null : chr.getField().getCharByID(id);
            if (m != null) {
                m.write(selectPacket(SELECT_OTHER_PICK, chr.getId(), shown));
            }
        }
        if (!sel.ready.containsValue(false)) {
            finishSelect(sel, chr.getField());
        }
    }

    /**
     * Op 2646 (client 0x142d26e50): character id, state (0 picked, 3 ready; 0x144f85660), champion. It also gives
     * that player the champion's look (0x142d26100 rebuilds the avatar from the champion), so it is sent again in
     * every room (Inferred: the look is per field).
     */
    static OutPacket pickPacket(int charId, int state, int champion) {
        OutPacket out = new OutPacket(OutHeader.RP_DUNGEON_SELECT_PICK);
        out.encodeInt(charId);
        out.encodeInt(state);
        out.encodeInt(champion);
        return out;
    }

    /** In 1799 (random matching's Select): the champion after the window's own value. */
    public static void confirm(Char chr, int value) {
        pick(chr, value);
    }

    /** Everyone ready, or the 30 seconds are up: missing picks are random (no duplicates), then the run starts. */
    static void finishSelect(Selecting sel, Field near) {
        synchronized (sel) {
            if (sel.done) {
                return;
            }
            sel.done = true;
        }
        List<Char> players = new ArrayList<>();
        List<Champion> picks = new ArrayList<>();
        for (int id : sel.ready.keySet()) {
            SELECTING.remove(id);
            Char c = findOnline(id, near, sel.world);
            if (c == null || c.getFieldID() != ENTRANCE) {
                continue;
            }
            players.add(c);
        }
        for (Char c : players) {
            Champion p = sel.picks.get(c.getId());
            if (p == null || picks.contains(p)) {
                p = randomFree(picks);
            }
            picks.add(p);
        }
        if (players.isEmpty()) {
            return;
        }
        String err = start(players, picks);
        if (err == null) {
            for (int i = 0; i < players.size(); i++) {
                Integer raw = sel.raw.get(players.get(i).getId());
                Run run = runOf(players.get(i));
                if (run != null && raw != null && fromClient(raw) == picks.get(i)) {
                    run.clientIds.put(players.get(i).getId(), raw);
                }
            }
        }
        for (int i = 0; i < players.size(); i++) {
            Char c = players.get(i);
            if (err != null) {
                c.chatScriptMessage("[Specter Blast] " + err);
                c.warp(LOBBY);
            } else {
                c.chatScriptMessage("[Specter Blast] You are " + picks.get(i).title + ".");
                c.write(rpState(RP_STATE_START, deadline(START_MS), START_MS));
                c.warp(DESOLATION);
            }
        }
    }

    static Champion randomFree(List<Champion> taken) {
        List<Champion> free = new ArrayList<>();
        for (Champion c : Champion.values()) {
            if (!taken.contains(c)) {
                free.add(c);
            }
        }
        return free.isEmpty() ? Champion.GAON : free.get(ThreadLocalRandom.current().nextInt(free.size()));
    }

    private static Char findOnline(int charId, Field near, World world) {
        if (near != null) {
            Char c = near.getCharByID(charId);
            if (c != null) {
                return c;
            }
        }
        return world == null ? null : world.getCharByID(charId);
    }

    // ------------------------------------------------------------------------------------------ rewards

    /** NPC 9063972 in Escape: the weekly EXP, the cumulative coupons, the medal. Returns the lines to show. */
    public static List<String> reward(Char chr) {
        List<String> lines = new ArrayList<>();
        long seconds = clearSeconds(chr);
        leave(chr);
        if (seconds < 0) {
            return lines; // no clear (or the reward was already taken): Reality only offers the way back
        }
        Account account = chr.getAccount();
        int accountId = account == null ? 0 : account.getId();
        String week = ResetClock.weekStart(WEEK_START).toString();
        Outcome<int[]> done = AccountRecords.change(accountId, RECORDS, r -> {
            Map<String, String> m = r.get(RECORD);
            int[] give = decide(m, week, seconds);
            return give[0] == 1 || give[1] != 0 ? Outcome.write(give) : Outcome.keep(give);
        });
        if (done == null) {
            lines.add("The reward couldn't be given right now. Please try again.");
            return lines;
        }
        int[] give = done.value();
        if (give[0] == 1) {
            long exp = weeklyExp(chr.getLevel());
            chr.addExactExp(exp, true);
            lines.add("Weekly reward: " + String.format("%,d", exp) + " EXP.");
        } else {
            lines.add("This week's EXP was already taken on this account.");
        }
        if (give[2] > 0) {
            syncEventList(chr, give[2]);
            if (give[2] == 2 || give[2] == 4) {
                lines.add("Cumulative EXP Rewards: " + give[2] + ". Claim your reward from the Event List's Specter Blast entry.");
            }
        }
        if (seconds <= MEDAL_SECONDS) {
            lines.add("Cleared in " + seconds + " seconds: claim the medal from the Event List's Specter Blast entry.");
        }
        return lines;
    }

    /**
     * {weekly EXP now (1/0), unused (0), the account's EXP reward count after this one or 0}, updating the record. Clears count only
     * with the week's EXP (GMS: "when you acquire experience a cumulative number of times").
     */
    static int[] decide(Map<String, String> m, String week, long seconds) {
        int[] give = new int[3];
        if (!week.equals(m.get("week"))) {
            m.put("week", week);
            m.put("exp", "0");
        }
        if (!"1".equals(m.get("exp"))) {
            m.put("exp", "1");
            give[0] = 1;
            int clears = AccountRecords.intOf(m, "clears") + 1;
            m.put("clears", String.valueOf(clears));
            give[2] = clears;
        }
        // v272 notes: the 2 / 4 cumulative rewards are claimed from the Event List (claimCumulative), not here
        return give; // the 390-second medal is the instance's record (600557 bestCt), claimed from the Event List
    }

    /**
     * The entry dialog's lines (GMS: "EXP Rewards Claimed This Week: 0/1", "Cumulative EXP Rewards Claimed: 0",
     * "Personal Best: No record"): {this week's EXP taken 0/1, cumulative claims, best clear seconds or -1}.
     */
    public static int[] lobbyInfo(Char chr) {
        Account account = chr.getAccount();
        int[] info = {0, 0, -1};
        if (account != null) {
            Map<Integer, Map<String, String>> all = AccountRecords.load(account.getId(), RECORDS);
            Map<String, String> m = all == null ? null : all.get(RECORD);
            if (m != null) {
                String week = ResetClock.weekStart(WEEK_START).toString();
                info[0] = week.equals(m.get("week")) && "1".equals(m.get("exp")) ? 1 : 0;
                info[1] = AccountRecords.intOf(m, "clears");
            }
        }
        if (chr.getQuestManager() != null) {
            int best = SpecterBlastInstanceHelper.intValue(chr, SpecterBlastInstanceHelper.BEST_TIME);
            info[2] = best > 0 ? best : -1;
        }
        return info;
    }

    /** The Event List's Specter Blast rewards (record 600557: r1 / r2 / r3 claimed, ecnt = EXP rewards received). */
    public static final int CLAIM_SPEAR = 1, CLAIM_KEIRAROID = 2, CLAIM_MEDAL = 3;

    /** The client's Event List alert reads 600557 ecnt (EXP rewards received, >= 2 / >= 4) and bestCt. */
    public static void syncEventList(Char chr, int clears) {
        if (chr.getQuestManager() != null) {
            SpecterBlastInstanceHelper.putValue(chr, SpecterBlastInstanceHelper.ENTRIES, clears);
        }
    }

    /** The account's EXP reward count, written to the character's record for the Event List. */
    public static int syncEventList(Char chr) {
        int clears = lobbyInfo(chr)[1];
        syncEventList(chr, clears);
        return clears;
    }

    /**
     * v272 notes: Cumulative EXP Rewards (2: Gaon's Spear Coupon, 4: Keiraroid Coupon) and the Clear Record Reward
     * (within 390 seconds: Like a Turtle in Water Medal Coupon) are claimed from the Event List, once per account.
     *
     * @return null when given, else why not
     */
    public static String claim(Char chr, int which) {
        Account account = chr.getAccount();
        if (account == null) {
            return "The reward couldn't be given right now.";
        }
        int coupon = which == CLAIM_SPEAR ? GAON_SPEAR_COUPON : which == CLAIM_KEIRAROID ? KEIRAROID_COUPON
                : which == CLAIM_MEDAL ? TURTLE_MEDAL_COUPON : 0;
        String flag = which == CLAIM_SPEAR ? "spear" : which == CLAIM_KEIRAROID ? "roid" : "medal";
        int need = which == CLAIM_SPEAR ? 2 : which == CLAIM_KEIRAROID ? 4 : 0;
        if (coupon == 0) {
            return "There is no such reward.";
        }
        if (which == CLAIM_MEDAL) {
            int best = SpecterBlastInstanceHelper.intValue(chr, SpecterBlastInstanceHelper.BEST_TIME);
            if (best <= 0 || best > MEDAL_SECONDS) {
                return "Clear Specter Blast within " + MEDAL_SECONDS + " seconds first.";
            }
        }
        if (!chr.canHold(coupon, 1)) {
            return "Make room in your Use inventory first.";
        }
        Outcome<String> done = AccountRecords.change(account.getId(), RECORDS, r -> {
            Map<String, String> m = r.get(RECORD);
            if ("1".equals(m.get(flag))) {
                return Outcome.keep("This account already claimed that reward.");
            }
            if (AccountRecords.intOf(m, "clears") < need) {
                return Outcome.keep("Receive the EXP reward " + need + " times first.");
            }
            m.put(flag, "1");
            return Outcome.write(null);
        });
        if (done == null) {
            return "The reward couldn't be given right now.";
        }
        if (done.value() != null) {
            return done.value();
        }
        EventGifts.give(chr, coupon, 1, "Specter Blast rewards");
        SpecterBlastInstanceHelper.putValue(chr, "r" + which, 1);
        return null;
    }

    /** Whether this account claimed that reward already (for the Event List menu). */
    public static boolean claimed(Char chr, int which) {
        Account account = chr.getAccount();
        if (account == null) {
            return true;
        }
        Map<Integer, Map<String, String>> all = AccountRecords.load(account.getId(), RECORDS);
        Map<String, String> m = all == null ? null : all.get(RECORD);
        String flag = which == CLAIM_SPEAR ? "spear" : which == CLAIM_KEIRAROID ? "roid" : "medal";
        return m != null && "1".equals(m.get(flag));
    }

    static long weeklyExp(int level) {
        long need = level > 0 && level < GameConstants.charExp.length ? GameConstants.charExp[level] : 0;
        return need * WEEKLY_EXP_PERMILLE / 1000;
    }
}
