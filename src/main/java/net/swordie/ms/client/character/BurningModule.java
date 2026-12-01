package net.swordie.ms.client.character;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import net.swordie.ms.Server;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.events.BurningEventEnrollment;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Enrollment;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.eventlist.RewardDisplaySender;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.NpcNoticePacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.AutoSave;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.util.PerfLog;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Contributed by Arixal (from GitLab).
 *
 * Burning characters, as GMS Hyper Burning MAX, Tera Burning and Burning Beyond. Up to
 * {@link #MAX_BURNING_PER_ACCOUNT} at once per account, first life only. The levels are the client's
 * ({@link BurningWindows}, Etc.wz EventCharacterBurning).
 * <ul>
 * <li>Hyper Burning MAX: each level up from 10 (Zero 100) gives 4 more levels, up to 260. Started on a new character
 * (up to {@link #NEW_CHAR_MAX_LEVEL}) or an existing one at 200-258, which burns from its current level.</li>
 * <li>Tera Burning: Challenger World characters only (setting tera_burning), 2 more levels per level up from 10 to 200,
 * up to 3 characters per account.</li>
 * <li>Burning Beyond: each level up from 260 gives 1 more, up to 280. A Hyper Burning MAX character goes on into it;
 * another character can start it at 260-278.</li>
 * </ul>
 * Started from the client's own Burning dialog (the character select Burning button; v271 enters the game right after
 * creating a character, without the dialog), @burning / @menu, or {@link #startBurning(Char, int)}. A rebirth ends it for
 * good; the player can end
 * it early ({@link #endBurning}), which also frees the account's slot. How many burns an account can start is limited by
 * {@link BurnAllowance}; a Burninator item is its own allowance.
 */
public class BurningModule {

    private static final Logger log = LogManager.getLogger(BurningModule.class);

    public static final int TYPE_NONE = 0;
    public static final int TYPE_HYPER_MAX = 1;
    public static final int TYPE_BEYOND = 2;
    public static final int TYPE_TERA = 3;
    /** Hyper Burning MAX of a Challenger World character (client type 100: from Lv. 11, its own window) */
    public static final int TYPE_HYPER_CHALLENGER = 4;
    /** for {@link #startBurning}: Burning Beyond from 260, Hyper Burning MAX below */
    public static final int TYPE_AUTO = -1;

    public static final int HYPER_MAX_LEVEL = 260;
    /** The v272 client stops offering the Quanah World Leap choice once the world select counts one such character. */
    static final int QUANAH_CHARACTERS_PER_ACCOUNT = 1;

    /** highest level that still counts as a new character (tutorials pass level 10) */
    public static final int NEW_CHAR_MAX_LEVEL = 30;
    public static final int NEW_ZERO_MAX_LEVEL = 110;

    // Etc.wz EventCharacterBurning LimitedJobHyper: Pink Bean, Yeti, and 12005/12100
    private static final Set<Integer> EXCLUDED_JOBS = Set.of(13000, 13100, 13500, 12005, 12100);

    /** Burninator items (Item.wz 0253 info/burning): item, min level, max level */
    private static final int[][] BURNINATORS = {
            {2534000, 10, 150}, {2534001, 10, 150}, {2534004, 10, 150}, // hardcode-ok
            {2534002, 10, 200}, {2534005, 10, 200}, {2534006, 10, 200}, // hardcode-ok
            {2534007, 11, 260}, {2534009, 10, 260}, {2534010, 10, 260}, // hardcode-ok
    };

    /** Hyper Burning MAX gift quests (Quest.wz, display only here): quest, level */
    private static final int[][] GIFT_QUESTS = {
            {101244, 200}, {101245, 210}, {101251, 215}, {101246, 220}, {101247, 225}, {101248, 230},
            {101249, 235}, {101261, 240}, {101262, 245}, {101250, 250}, {101526, 255}, {101527, 260},
    };
    private static final String GIFT_START_KEY = "start";
    private static final String GIFT_START_VALUE = "1";
    private static final String GIFT_READY = GIFT_START_KEY + "=" + GIFT_START_VALUE;

    /** @return a gift level's quest (UI.wz step questID), 0 when the table has none */
    static int giftQuest(int level) {
        for (int[] q : GIFT_QUESTS) {
            if (q[1] == level) {
                return q[0];
            }
        }
        return 0;
    }
    private static final String GIFT_NOTICE = "notice=1";
    private static final String GIFT_NOTICE_TITLE = "Hyper Burning MAX";
    private static final int GIFT_NOTICE_MS = 3000;
    private static final int GIFT_NOTICE_ID = 1;
    /** The burn's expiry by client type, which GMS writes for a Challenger World Hyper Burning MAX. */
    private static final int EXPIRY_RECORD = 102449;
    private static final DateTimeFormatter EXPIRY_TIME = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");
    /** [Hyper Burning MAX] Unlimited Growth: the event's season and the level its burn started at. */
    private static final int SEASON_RECORD = 101242;
    /** [Tera Blink] Worlds Beyond, the last stage of World Inside the Hat. */
    private static final int TERA_BLINK_RECORD = 102448;
    private static final String TERA_BLINK_NOT_DONE = "final=0";
    /** [Hyper Burning MAX] Check Hyper Burning MAX Progress: the level the burn started at. */
    private static final int PROGRESS_RECORD = 101423;
    private static final int GREETING_NPC = 9010000;
    private static final int GREETING_NOTICE_MS = 10000;
    private static final String START_EFFECT = "Effect/EventEffect2.img/HyperBurningMax/startEff";

    public static boolean isExcludedJob(int job) {
        return EXCLUDED_JOBS.contains(job) || JobConstants.isPinkBean(job) || JobConstants.isGmJob(job);
    }

    private static Window window(Kind kind) {
        return BurningWindows.of(kind);
    }

    private static int maxOf(Kind kind) {
        Window w = window(kind);
        return w == null ? 0 : w.maxLevel();
    }

    public static boolean isHyper(int type) {
        return type == TYPE_HYPER_MAX || type == TYPE_HYPER_CHALLENGER;
    }

    /** @return the Hyper Burning MAX event of a hyper burning type */
    static Kind hyperKind(int type) {
        return type == TYPE_HYPER_CHALLENGER ? Kind.HYPER_CHALLENGER : Kind.HYPER;
    }

    /** @return the level the character's burning ends at: Tera's end, otherwise Burning Beyond's */
    static int finalLevel(CharacterStat cs) {
        return maxOf(cs.getBurningType() == TYPE_TERA ? Kind.TERA : Kind.BEYOND);
    }

    private static boolean burnsBelowFinal(CharacterStat cs) {
        return cs.getBurningType() != TYPE_NONE && !cs.isBurningEnded() && cs.getLevel() < finalLevel(cs);
    }

    /** @return whether the character burns at its level (rebirth not checked: that ends it on the next level up) */
    public static boolean isBurningNow(CharacterStat cs) {
        return cs != null && burnsBelowFinal(cs) && !isExcludedJob(cs.getJob());
    }

    /**
     * Hyper Burning MAX turns into Burning Beyond once the character passes Lv. 260. The client's Beyond window
     * offers its gifts from the start record (102450 startlevel), so write it without changing the burning type: a
     * plain Hyper Burning MAX character keeps its HBM window for the gifts it has not claimed.
     */
    public static void prepareBeyondWindow(Char chr) {
        if (chr == null || chr.getAvatarData() == null) {
            return;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded() || chr.getLevel() < HYPER_MAX_LEVEL) {
            return;
        }
        syncBeyondWindow(chr);
    }

    /**
     * Writes the Beyond window's start record (102450): the event's start level, so a Hyper Burning MAX character that
     * reached 260 keeps its 261.. gifts claimable, and the once-move step the window opens on. Without {@code before}
     * the client opens on the START step and disables Receive/Claim All (UI.wz burningBeyond data.onceMoveKey).
     */
    public static void syncBeyondWindow(Char chr) {
        if (chr == null || chr.getAvatarData() == null) {
            return;
        }
        Window beyond = window(Kind.BEYOND);
        if (beyond == null || beyond.startRecord() == 0) {
            return;
        }
        setRecord(chr, beyond.startRecord(),
                startRecordValue(beyond, beyond.minLevel()) + ";before=" + beyondBefore(chr));
    }

    /** The window's once-move step: the character's level, kept inside the event's 260..280 range. */
    private static int beyondBefore(Char chr) {
        Window beyond = window(Kind.BEYOND);
        int min = beyond == null ? HYPER_MAX_LEVEL : beyond.minLevel();
        return Math.min(BurningRewards.BEYOND_LAST_LEVEL, Math.max(min, chr.getLevel()));
    }

    /** @return the event the character burns in at its level, or null */
    public static Kind activeKind(CharacterStat cs) {
        if (!isBurningNow(cs)) {
            return null;
        }
        if (cs.getBurningType() == TYPE_TERA) {
            return Kind.TERA;
        }
        int type = cs.getBurningType();
        return isHyper(type) && cs.getLevel() < maxOf(hyperKind(type)) ? hyperKind(type) : Kind.BEYOND;
    }

    /**
     * @return the event a run's burn is in at the character's level, or null: the run's track decides it (Hyper, or
     * Beyond), up to the run's own cap, whatever v272's windows say
     */
    static Kind runKind(CharacterStat cs, EventContext run) {
        if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded() || isExcludedJob(cs.getJob())
                || cs.getLevel() >= RunBurns.cap(run.profile(), run.track())) {
            return null;
        }
        return switch (run.track()) {
            case BEYOND -> Kind.BEYOND;
            case TERA_BURNING -> Kind.TERA;
            default -> hyperKind(cs.getBurningType());
        };
    }

    /** @return the event the character burns in at its level: a run's own when one holds its burn, else v272's */
    static Kind activeKind(CharacterStat cs, Optional<EventContext> run) {
        return run.isPresent() ? runKind(cs, run.get()) : activeKind(cs);
    }

    /** What the stat block shows for a run's burn: the run's levels and window. */
    public record RunDisplay(int from, int cap, int bonus, Instant start, Instant end) {
    }

    /** @return the account's burning character (active or done), or null */
    public static Char getAccountBurningChar(Account acc) {
        if (acc == null) {
            return null;
        }
        for (Char c : acc.getCharacters()) {
            if (c.getAvatarData() != null && c.getAvatarData().getCharacterStat().getBurningType() != TYPE_NONE) {
                return c;
            }
        }
        return null;
    }

    /** Burning characters an account may have at once (finished or reborn ones don't count). */
    public static final int MAX_BURNING_PER_ACCOUNT = 5;

    private static final String NOT_FOUND = "Character not found.";
    private static final String NOT_AVAILABLE = "Burning isn't available on this server right now.";
    private static final String COULD_NOT_CHECK = "Your account's burns couldn't be checked right now. Please try again.";

    /** @return the account's characters that are still burning, besides the one with id exceptId */
    public static List<Char> getActiveBurningChars(Account acc, int exceptId) {
        List<Char> res = new ArrayList<>();
        if (acc == null) {
            return res;
        }
        for (Char c : acc.getCharacters()) {
            if (c.getId() != exceptId && burnsAtOnce(c)) {
                res.add(c);
            }
        }
        return res;
    }

    /**
     * @return whether the character counts toward the account's Burning characters at once: its burn (a world
     * switch's or a run's) still adds levels; a finished or ended one (a run's at its cap, a rebirth's) doesn't
     */
    public static boolean burnsAtOnce(Char c) {
        return c.getAvatarData() != null && burnsBelowFinal(c.getAvatarData().getCharacterStat());
    }

    /** @return the number of the account's characters that ever took Tera Burning (its max_chars counts them all) */
    public static int teraCharacters(Account acc) {
        return charactersOfType(acc, TYPE_TERA);
    }

    /** @return the number of the account's Quanah World Leap characters (Challenger Hyper Burning MAX, client type 100) */
    public static int challengerHyperCharacters(Account acc) {
        return charactersOfType(acc, TYPE_HYPER_CHALLENGER);
    }

    private static int charactersOfType(Account acc, int type) {
        if (acc == null) {
            return 0;
        }
        return (int) acc.getCharacters().stream().filter(c -> c.getAvatarData() != null
                && c.getAvatarData().getCharacterStat().getBurningType() == type).count();
    }

    private static int firstLevel(CharacterStat cs, Window w) {
        int min = JobConstants.isZero(cs.getJob()) && w.zeroMinLevel() > 0 ? w.zeroMinLevel() : w.minLevel();
        return Math.max(min, cs.getBurningStartLevel());
    }

    /**
     * The event the stat block shows: a Quanah World Leap character keeps its Hyper Burning MAX block (client type 100)
     * past its level 260, as GMS v272 sends it; the World Transfer window offers Quanah only to such a character.
     */
    static Kind displayKind(CharacterStat cs) {
        Kind kind = activeKind(cs);
        return kind == Kind.BEYOND && cs.getBurningType() == TYPE_HYPER_CHALLENGER ? Kind.HYPER_CHALLENGER : kind;
    }

    /**
     * @return {min level, max level, extra levels, client type} for the stat block, or null when not burning
     */
    public static int[] getDisplay(CharacterStat cs) {
        Kind kind = displayKind(cs);
        Window w = kind == null ? null : window(kind);
        if (w == null) {
            return null;
        }
        RunDisplay run = cs.getBurningRunDisplay();
        if (run != null) {
            return new int[]{Math.max(run.from(), cs.getBurningStartLevel()), run.cap(), run.bonus(), w.clientType()};
        }
        return new int[]{firstLevel(cs, w), w.maxLevel(), w.extraLevels(), w.clientType()};
    }

    /** Ends a burning that a rebirth should have ended (characters reborn before burning was first life only). */
    private static boolean endIfReborn(Char chr, CharacterStat cs) {
        if (cs.getBurningType() != TYPE_NONE && !cs.isBurningEnded() && chr.getQuestManager() != null
                && RebirthModule.isReborn(chr)) {
            cs.setBurningEnded(true);
            return true;
        }
        return false;
    }

    /**
     * Extra levels for a level up, called once for every level gained.
     *
     * @param reached the level just reached (before the extra levels)
     */
    public static int getExtraLevels(Char chr, int reached) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (isRunBurn(chr)) {
            Optional<EventContext> run = runOfBurn(chr);
            if (run.isEmpty()) {
                syncRunBurn(chr);
                return 0;
            }
            return endIfReborn(chr, cs) ? 0 : RunBurns.extraLevels(cs, run.get().profile(), run.get().track(), reached);
        }
        if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded() || isExcludedJob(cs.getJob()) || endIfReborn(chr, cs)) {
            return 0;
        }
        return getExtraLevels(cs, reached);
    }

    /**
     * Detached planning ({@link ArcaneExperience}): a run's burn plays by its run's rules, as for ordinary EXP;
     * otherwise {@link #getExtraLevels(CharacterStat, int)}. Changes nothing on the character.
     *
     * @param detached the stats the plan levels, holding the character's burn
     */
    public static int getExtraLevels(Char chr, CharacterStat detached, int reached) {
        if (isRunBurn(chr)) {
            return runOfBurn(chr).map(run -> RunBurns.extraLevels(detached, run.profile(), run.track(), reached))
                    .orElse(0);
        }
        return getExtraLevels(detached, reached);
    }

    /** Pure counterpart used when planning an atomic activity reward on detached stats. */
    public static int getExtraLevels(CharacterStat cs, int reached) {
        if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded() || isExcludedJob(cs.getJob())) {
            return 0;
        }
        int prev = reached - 1;
        Window hyper = window(hyperKind(cs.getBurningType()));
        Kind kind;
        if (cs.getBurningType() == TYPE_TERA) {
            kind = Kind.TERA;
        } else if (isHyper(cs.getBurningType()) && hyper != null && prev < hyper.maxLevel()) {
            kind = hyper.kind();
        } else {
            kind = Kind.BEYOND;
        }
        Window w = window(kind);
        if (w == null || prev < firstLevel(cs, w) || prev >= w.maxLevel()) {
            return 0;
        }
        int extra = Math.min(w.extraLevels(), w.maxLevel() - reached);
        return Math.max(0, Math.min(extra, GameConstants.MAX_CHAR_LEVEL - reached));
    }

    /** The server's instant for run decisions; tests replace it. */
    private static volatile Supplier<Instant> clock = Instant::now;

    public static Instant now() {
        return clock.get();
    }

    /** @return the clock it replaces */
    static Supplier<Instant> useClock(Supplier<Instant> replacement) {
        Supplier<Instant> previous = clock;
        clock = replacement;
        return previous;
    }

    /** @return whether the character's burn is a run's ({@link #applyRunBurn}), not one of its world's switch */
    public static boolean isRunBurn(Char chr) {
        return chr != null && chr.getAvatarData() != null && chr.hasQuestManager() && hasFlag(chr, FLAG_RUN);
    }

    /**
     * @return the ACTIVE run whose burn the character holds: the run holds the burn's track in the character's world
     * and the character is its designation of that track
     */
    static Optional<EventContext> runOfBurn(Char chr) {
        if (!isRunBurn(chr)) {
            return Optional.empty();
        }
        return RunBurns.track(chr.getAvatarData().getCharacterStat().getBurningType())
                .flatMap(track -> RunBurns.governing(chr, track, now()))
                .filter(run -> designation(chr, run).isPresent());
    }

    /**
     * @return whether a run governs the run burn's track but the character's designations could not be read: the burn
     * can be neither confirmed nor ended then, and the next question reads them again
     */
    static boolean runBurnUnconfirmed(Char chr) {
        return isRunBurn(chr) && !chr.getBurningEvents().isLoaded()
                && RunBurns.track(chr.getAvatarData().getCharacterStat().getBurningType())
                .flatMap(track -> RunBurns.governing(chr, track, now())).isPresent();
    }

    private static Optional<Enrollment> designation(Char chr, EventContext run) {
        return chr.getBurningEvents().enrollment(run.run().id(), run.track())
                .filter(e -> e.characterId() == chr.getId() && e.state() == Enrollment.State.ENROLLED);
    }

    /** @return the run that governs this burning type in the character's world now */
    private static Optional<EventContext> governingRun(Char chr, int type) {
        return RunBurns.track(resolveType(chr, type)).flatMap(track -> RunBurns.governing(chr, track, now()));
    }

    /**
     * @param runId the run the character would join
     * @return whether a burn other than that run's holds the character and still adds levels: a world switch's, or
     * another run's below its cap. One character never has two burns.
     */
    public static boolean burnsOutsideRun(Char chr, long runId) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded()) {
            return false;
        }
        if (!isRunBurn(chr)) {
            return isBurningNow(cs);
        }
        return runOfBurn(chr).filter(run -> run.run().id() != runId)
                .filter(run -> cs.getLevel() < RunBurns.cap(run.profile(), run.track())).isPresent();
    }

    /**
     * Writes a run's burn as the character's own v272 burn, after its designation's commit, so the client, the
     * burning skills and the counts see one burn: the type from the level it joined at. Nothing of the account's
     * allowance is spent, and the run's end stops it ({@link #syncRunBurn}).
     */
    public static void applyRunBurn(Char chr, int type, int startLevel) {
        addFlag(chr, FLAG_RUN);
        Optional<EventContext> run = RunBurns.track(type).flatMap(track -> RunBurns.governing(chr, track, now()));
        boolean existing = run.map(r -> RunBurns.on(r, RunBurns.EXISTING_WINDOW)).orElse(true);
        Window startedIn = switch (type) {
            case TYPE_BEYOND -> window(Kind.BEYOND);
            case TYPE_TERA -> window(Kind.TERA);
            default -> hyperStartWindow(chr.getLevel(), type, existing);
        };
        begin(chr, type, startedIn, startLevel, run);
        showRun(chr.getAvatarData().getCharacterStat(), run);
    }

    /** Fills the stat block's burn from the character's run before the stat is encoded (login, field entry, list). */
    public static void syncDisplay(Char chr) {
        if (chr == null || chr.getAvatarData() == null) {
            return;
        }
        try {
            CharacterStat cs = chr.getAvatarData().getCharacterStat();
            if (cs.getBurningType() == TYPE_NONE) {
                cs.setBurningRunDisplay(null);
                return;
            }
            showRun(cs, runOfBurn(chr));
        } catch (RuntimeException e) {
            log.error("Burning: stat block of " + chr.getName(), e);
        }
    }

    /** The run's levels and window for the stat block, or none (v272's) when no run holds the burn. */
    private static void showRun(CharacterStat cs, Optional<EventContext> run) {
        cs.setBurningRunDisplay(run.map(r -> new RunDisplay(RunBurns.from(r.profile(), r.track(), cs.getJob(), cs.getBurningType()),
                RunBurns.cap(r.profile(), r.track()), RunBurns.bonus(r.profile(), r.track()),
                r.run().config().start(), r.run().config().end())).orElse(null));
    }

    /**
     * A character's burn against its run, at login, level up, a run's phase change and before a burn starts: a run's
     * burn whose run is no longer ACTIVE ends, with nothing charged; a designation of an ACTIVE run whose burn never
     * reached the character's stats (lost between the commit and the save) is written again.
     */
    public static void syncRunBurn(Char chr) {
        syncRunBurn(chr, true);
    }

    /**
     * @param finishAtCap whether a run's burn at its run's cap is marked done here (a level up does it itself, after
     *                    the steps up to the cap)
     */
    private static void syncRunBurn(Char chr, boolean finishAtCap) {
        if (chr == null || chr.getAvatarData() == null) {
            return;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (isRunBurn(chr)) {
            Optional<EventContext> run = runOfBurn(chr);
            if (run.isEmpty()) {
                if (runBurnUnconfirmed(chr)) {
                    log.warn(String.format("Burning: %s (%d)'s run burn is kept; its designation couldn't be read",
                            chr.getName(), chr.getId()));
                    return;
                }
                endRunBurn(chr);
                return;
            }
            showRun(cs, run);
            if (finishAtCap && !cs.isBurningEnded()
                    && cs.getLevel() >= RunBurns.cap(run.get().profile(), run.get().track())) {
                cs.setBurningEnded(true);
                BurningSkills.sync(chr);
            }
            return;
        }
        if (cs.getBurningType() != TYPE_NONE) {
            return;
        }
        for (Track track : RUN_TRACKS) {
            Optional<EventContext> run = RunBurns.governing(chr, track, now());
            Optional<Enrollment> held = run.flatMap(r -> designation(chr, r));
            if (held.isPresent() && chr.getLevel() < RunBurns.cap(run.get().profile(), track)) {
                applyRunBurn(chr, RunBurns.type(track, held.get().worldId()), held.get().enrolledLevel());
                return;
            }
        }
    }

    /** After a phase change: the online characters of the runs' worlds follow their runs. */
    public static void runPhasesChanged(List<BurningEventRun> changed) {
        for (Char chr : Server.getInstance().getAllOnlineCharacters()) {
            if (chr.getAccount() == null || changed.stream().noneMatch(r -> r.includes(chr.getAccount().getWorldId()))) {
                continue;
            }
            chr.write(EventListPacket.invalidate());
            try {
                boolean held = CharacterMutation.lockMutable(chr);
                try {
                    syncRunBurn(chr);
                    ChallengerPass.reconcileSkill(chr);
                } finally {
                    CharacterMutation.unlock(held);
                }
            } catch (RuntimeException e) {
                log.error("Burning: the run burn of " + chr.getName() + " follows its run at its next login", e);
            }
        }
        try {
            RewardDisplaySender.worldsChanged(changed.stream().flatMap(r -> r.config().worlds().stream())
                    .collect(Collectors.toSet()));
        } catch (RuntimeException e) {
            log.error("Burning: the online characters of the runs' worlds see the new rewards at their next channel "
                    + "entry", e);
        }
        try {
            ShinePass.runPhasesChanged(changed);
        } catch (RuntimeException e) {
            log.error("Burning: the online characters of Shine Pass runs sync at their next login", e);
        }
    }

    /** A run's burn whose run is over: no burn is left, nothing is charged, the levels it gave stay. */
    private static void endRunBurn(Char chr) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        int type = cs.getBurningType();
        cs.setBurningType(TYPE_NONE);
        cs.setBurningStartLevel(0);
        cs.setBurningEnded(false);
        cs.setBurningRunDisplay(null);
        removeFlag(chr, FLAG_RUN);
        if (hasFlag(chr, FLAG_GREET)) {
            removeFlag(chr, FLAG_GREET);
        }
        if (type == TYPE_NONE) {
            return;
        }
        log.info(String.format("Burning: %s (%d)'s %s ended with its run at level %d.", chr.getName(), chr.getId(),
                name(type), chr.getLevel()));
        if (isOnline(chr)) {
            BurningSkills.sync(chr);
            chr.chatMessage(ChatType.Notice2, String.format("The burning event is over: %s's Burning has ended. The "
                    + "flame goes after you change channel or log in again.", chr.getName()));
        }
    }

    /**
     * Why the character can't join the run that governs the burn in its world: the run's own rules, never the world's
     * burning switch or the account's allowance.
     */
    private static String runBlocker(Char chr, EventContext run) {
        if (burnsOutsideRun(chr, run.run().id())) {
            return String.format("%s is a Burning character: %s", chr.getName(), describe(chr));
        }
        return BurningEventEnrollment.blocker(chr, run);
    }

    /** @return null when the character joined the run's burn, otherwise why not */
    private static String joinRun(Char chr, EventContext run) {
        String blocker = runBlocker(chr, run);
        if (blocker != null) {
            return blocker;
        }
        BurningEventEnrollment.Answer answer = BurningEventEnrollment.join(chr, run);
        return answer.result() == ActionResult.APPLIED ? null : answer.reason();
    }

    /** @return why the character can't start this burning type, or null if it can */
    public static String getBlocker(Char chr, int type) {
        if (chr == null || chr.getAvatarData() == null) {
            return NOT_FOUND;
        }
        syncRunBurn(chr);
        Optional<EventContext> run = governingRun(chr, type);
        if (run.isPresent()) {
            return runBlocker(chr, run.get());
        }
        return getBlocker(chr, type, false, ServerFeatures.forCharacter(chr));
    }

    /**
     * @param ignoreAllowance leave out the burns the account has left: a Burninator is its own allowance
     * @param settings        the character's world's settings
     */
    private static String getBlocker(Char chr, int type, boolean ignoreAllowance, FeatureValues settings) {
        return getBlocker(chr, type, ignoreAllowance, settings, false);
    }

    /** @param anyLevel an Admin's grant: Hyper Burning MAX at any level below 260, not just the event's levels */
    private static String getBlocker(Char chr, int type, boolean ignoreAllowance, FeatureValues settings,
                                     boolean anyLevel) {
        if (chr == null || chr.getAvatarData() == null) {
            return NOT_FOUND;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (cs.getBurningType() != TYPE_NONE) {
            if (cs.isBurningEnded()) {
                boolean reborn = chr.getQuestManager() != null && RebirthModule.isReborn(chr);
                return chr.getName() + (hasFlag(chr, FLAG_ENDED) || !reborn ? " ended its Burning early." :
                        "'s Burning ended with its rebirth.");
            }
            if (cs.getLevel() >= finalLevel(cs)) {
                return chr.getName() + " has finished Burning.";
            }
            return String.format("%s is a Burning character: %s", chr.getName(), describe(chr));
        }
        if (!settings.on(ServerFeatures.Feature.BURNING)) {
            return "Burning characters are turned off on this server.";
        }
        List<Char> others = getActiveBurningChars(chr.getAccount(), chr.getId());
        if (others.size() >= MAX_BURNING_PER_ACCOUNT) {
            return String.format("Your account already has %d Burning characters (%s); that's the most at once.",
                    others.size(), others.stream().map(Char::getName).collect(Collectors.joining(", ")));
        }
        if (chr.getQuestManager() != null && RebirthModule.isReborn(chr)) {
            return "Only a character that hasn't been reborn can burn.";
        }
        if (isExcludedJob(chr.getJob())) {
            return "This class can't burn.";
        }
        int level = chr.getLevel();
        int newMax = JobConstants.isZero(chr.getJob()) ? NEW_ZERO_MAX_LEVEL : NEW_CHAR_MAX_LEVEL;
        int resolved = resolveType(chr, type);
        if (resolved == TYPE_TERA) {
            return teraBlocker(chr, settings);
        }
        if (resolved == TYPE_HYPER_CHALLENGER) {
            return quanahBlocker(chr, newMax);
        }
        if (resolved == TYPE_BEYOND) {
            Window beyond = window(Kind.BEYOND);
            if (beyond == null) {
                return NOT_AVAILABLE;
            }
            if (level < beyond.startMin() || level > beyond.startMax()) {
                return String.format("Burning Beyond starts at level %d-%d.", beyond.startMin(), beyond.startMax());
            }
            return ignoreAllowance ? null : allowanceBlocker(chr, BurnType.BEYOND, settings);
        }
        Window existing = window(Kind.HYPER_EXISTING);
        if (existing == null || window(Kind.HYPER) == null) {
            return NOT_AVAILABLE;
        }
        if (anyLevel) {
            Window hyper = window(Kind.HYPER);
            return level >= hyper.maxLevel() ? String.format("Hyper Burning MAX ends at level %d.", hyper.maxLevel())
                    : null;
        }
        if (level > newMax && (level < existing.startMin() || level > existing.startMax())) {
            return String.format("Hyper Burning MAX is for a new character (up to level %d) or one at level %d-%d.",
                    newMax, existing.startMin(), existing.startMax());
        }
        return ignoreAllowance ? null : allowanceBlocker(chr, BurnType.HYPER, settings);
    }

    private static String teraBlocker(Char chr, FeatureValues settings) {
        Window tera = window(Kind.TERA);
        if (tera == null || !settings.on(ServerFeatures.Feature.TERA_BURNING)
                || (tera.challengerOnly() && !ChallengerWorld.isChallenger(settings))) {
            return TERA_WORLDS;
        }
        String young = teraLevelBlocker(chr.getLevel(), chr.getJob());
        if (young != null) {
            return young;
        }
        return teraCountBlocker(teraCharacters(chr.getAccount()));
    }

    static final String TERA_WORLDS = "Tera Burning is for Challenger World characters.";

    /** @return why a character of that level and class is no new character for Tera Burning, or null */
    public static String teraLevelBlocker(int level, int job) {
        int newMax = JobConstants.isZero(job) ? NEW_ZERO_MAX_LEVEL : NEW_CHAR_MAX_LEVEL;
        return level > newMax ? String.format("Tera Burning is for a new character (up to level %d).", newMax) : null;
    }

    /** @param taken the account's Tera Burning characters, the one asking not among them */
    public static String teraCountBlocker(int taken) {
        Window tera = window(Kind.TERA);
        if (tera == null || tera.maxChars() <= 0 || taken < tera.maxChars()) {
            return null;
        }
        return String.format("Your account already has %d Tera Burning characters, the most it can have.",
                tera.maxChars());
    }

    /** @return why the world holds no Tera Burning, as v272's rule has it (Challenger worlds), or null */
    public static String teraWorldBlocker(int worldId) {
        Window tera = window(Kind.TERA);
        return tera == null || tera.challengerOnly() && !ChallengerWorld.isChallengerWorld(worldId) ? TERA_WORLDS
                : null;
    }

    private static String quanahBlocker(Char chr, int newMax) {
        if (window(Kind.HYPER_CHALLENGER) == null) {
            return NOT_AVAILABLE;
        }
        if (chr.getLevel() > newMax) {
            return String.format("A Quanah World Leap character is chosen at creation (up to level %d).", newMax);
        }
        if (challengerHyperCharacters(chr.getAccount()) >= QUANAH_CHARACTERS_PER_ACCOUNT) {
            return "Your account already has its Quanah World Leap character.";
        }
        return null;
    }

    private static String allowanceBlocker(Char chr, BurnType type, FeatureValues settings) {
        int left = BurnAllowance.left(chr.getAccount(), type, settings);
        if (left == BurnAllowance.UNKNOWN) {
            return COULD_NOT_CHECK;
        }
        return left > 0 ? null : String.format("Your account has no %s left. Events can give more.", type.many());
    }

    private static int resolveType(Char chr, int type) {
        if (type == TYPE_AUTO) {
            Window beyond = window(Kind.BEYOND);
            return beyond != null && chr.getLevel() >= beyond.minLevel() ? TYPE_BEYOND : TYPE_HYPER_MAX;
        }
        return type == TYPE_BEYOND || type == TYPE_TERA || type == TYPE_HYPER_CHALLENGER ? type : TYPE_HYPER_MAX;
    }

    /**
     * Makes the character a Burning character. Works online, at character select and for bots.
     *
     * @param type {@link #TYPE_HYPER_MAX}, {@link #TYPE_HYPER_CHALLENGER}, {@link #TYPE_TERA}, {@link #TYPE_BEYOND}
     *             or {@link #TYPE_AUTO}
     * @return null if it now burns, otherwise why not
     */
    public static String startBurning(Char chr, int type) {
        if (chr == null || chr.getAvatarData() == null) {
            return NOT_FOUND;
        }
        return start(chr, type, false, ServerFeatures.forCharacter(chr));
    }

    /**
     * An Admin's grant (!hyperburn): Hyper Burning MAX for a character at any level below 260, which the event only
     * allows a new character (up to level 30) or one at level 200-258. Spends nothing from the account.
     *
     * @return null if it now burns, otherwise why not
     */
    public static String grantHyperBurning(Char chr) {
        if (chr == null || chr.getAvatarData() == null) {
            return NOT_FOUND;
        }
        return start(chr, TYPE_HYPER_MAX, true, ServerFeatures.forCharacter(chr), true);
    }

    /**
     * Runs the work under the lock a world-switch burn starts under, so a run's limit on an account's burning
     * characters and a world-switch burn are decided one at a time. Take it before the character mutation lock.
     */
    public static synchronized <T> T underStartLock(Supplier<T> work) {
        return work.get();
    }

    /**
     * @param fromItem a Burninator: it spends nothing, and the account is seeded first so this burn is never counted
     * @param settings the character's world's settings, read before anything is spent
     */
    private static String start(Char chr, int type, boolean fromItem, FeatureValues settings) {
        return start(chr, type, fromItem, settings, false);
    }

    /** @param anyLevel see {@link #grantHyperBurning} */
    private static synchronized String start(Char chr, int type, boolean fromItem, FeatureValues settings,
                                             boolean anyLevel) {
        if (type == TYPE_HYPER_CHALLENGER && !ChallengerWorld.isChallenger(settings)) {
            type = TYPE_HYPER_MAX;
        }
        if (!fromItem && chr != null && chr.getAvatarData() != null) {
            syncRunBurn(chr);
            Optional<EventContext> run = governingRun(chr, type);
            if (run.isPresent()) {
                return joinRun(chr, run.get());
            }
        }
        if (fromItem && chr != null && !BurnAllowance.seed(chr.getAccount())) {
            return COULD_NOT_CHECK;
        }
        String blocker = getBlocker(chr, type, fromItem, settings, anyLevel);
        if (blocker != null) {
            return blocker;
        }
        type = anyLevel ? TYPE_HYPER_MAX : resolveType(chr, type);
        // spent before the burn is set: a crash in between can cost a burn, but can never give a free one
        if (!fromItem && type != TYPE_TERA && type != TYPE_HYPER_CHALLENGER && !BurnAllowance.spend(chr.getAccount(),
                type == TYPE_BEYOND ? BurnType.BEYOND : BurnType.HYPER, settings)) {
            return COULD_NOT_CHECK;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        int level = chr.getLevel();
        Window startedIn;
        int start;
        if (type == TYPE_TERA) {
            startedIn = window(Kind.TERA);
            start = startedIn.minLevel();
        } else if (type == TYPE_BEYOND) {
            startedIn = window(Kind.BEYOND);
            start = level;
        } else {
            startedIn = hyperStartWindow(level, type, true);
            start =startedIn.kind() == Kind.HYPER_EXISTING ? level : firstLevel(cs, startedIn);
        }
        if (hasFlag(chr, FLAG_RUN)) {
            removeFlag(chr, FLAG_RUN);
        }
        cs.setBurningRunDisplay(null);
        begin(chr, type, startedIn, start, Optional.empty());
        return null;
    }

    /**
     * @param existingWindow whether a character from the window's level starts in the existing-character window
     * @return the Hyper Burning MAX window a burn from this level starts in: the existing character's from 200
     */
    private static Window hyperStartWindow(int level, int type, boolean existingWindow) {
        Window existing = window(Kind.HYPER_EXISTING);
        return existingWindow && existing != null && level >= existing.startMin() ? existing : window(hyperKind(type));
    }

    /**
     * Sets the burn on the character's stats, with the records, greeting and skills a start gives.
     *
     * @param run the run whose burn it is: its switches decide the step records and the greeting
     */
    private static void begin(Char chr, int type, Window startedIn, int start, Optional<EventContext> run) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        int level = chr.getLevel();
        cs.setBurningType(type);
        cs.setBurningStartLevel(start);
        cs.setBurningEnded(false);
        setStartRecord(chr, startedIn, level);
        if (isHyper(type)) {
            writeHyperRecords(chr, type, level, run);
        }
        log.info(String.format("Burning: %s (%d) started %s at level %d.", chr.getName(), chr.getId(),
                name(type), level));
        boolean greeting = isHyper(type) && run.map(r -> RunBurns.on(r, RunBurns.START_GREETING)).orElse(true);
        if (greeting && !isOnline(chr)) {
            addFlag(chr, FLAG_GREET);
        }
        if (isOnline(chr)) {
            if (greeting) {
                greet(chr, run);
            }
            BurningSkills.sync(chr);
            AutoSave.saveNow(chr);
            chr.chatMessage(ChatType.Notice2, String.format("%s is now a Burning character: %s", chr.getName(),
                    describe(chr)));
            chr.chatMessage(ChatType.Notice2, "The flame shows after you change channel or log in again.");
        }
    }

    private static String name(int type) {
        return switch (type) {
            case TYPE_BEYOND -> "Burning Beyond";
            case TYPE_TERA -> "Tera Burning";
            case TYPE_HYPER_CHALLENGER -> "Hyper Burning MAX (Quanah World Leap)";
            default -> "Hyper Burning MAX";
        };
    }

    /** The quest-ex record the client reads the start level from (EventCharacterBurning StartLevSet). */
    private static void setStartRecord(Char chr, Window w, int level) {
        if (w == null || w.startRecord() == 0 || w.startRecordKey().isEmpty()) {
            return;
        }
        setRecord(chr, w.startRecord(), startRecordValue(w, level));
    }

    static String startRecordValue(Window w, int level) {
        return (w.season().isEmpty() ? "" : "season=" + w.season() + ";") + w.startRecordKey() + "=" + level;
    }

    /** The event window's records GMS v272 writes when a Hyper Burning MAX starts: the gifts still ahead and the start. */
    private static void writeHyperRecords(Char chr, int type, int level, Optional<EventContext> run) {
        Window challenger = window(Kind.HYPER_CHALLENGER);
        Window hyper = window(Kind.HYPER);
        if (type == TYPE_HYPER_CHALLENGER && challenger != null && hyper != null) {
            LocalDateTime end = run.map(r -> LocalDateTime.ofInstant(r.run().config().end(), ZoneOffset.UTC))
                    .orElse(challenger.end());
            setRecord(chr, EXPIRY_RECORD, expiryValue(challenger, hyper, end));
            setRecord(chr, TERA_BLINK_RECORD, TERA_BLINK_NOT_DONE);
        }
        syncHyperRecords(chr, type, level, run);
        if (run.isPresent() && !RunBurns.on(run.get(), RunBurns.STEP_RECORDS)) {
            return;
        }
        ensureGiftStepRecords(chr, level);
        setRecord(chr, PROGRESS_RECORD, "before=" + level);
    }

    /**
     * Ensures every Hyper Burning MAX level step above the burn's start level carries start=1: HyperStepup and
     * QuanahBurning hide and disable any level step without it.
     */
    static void ensureGiftStepRecords(Char chr, int startLevel) {
        QuestManager qm = chr == null ? null : chr.getQuestManager();
        if (qm == null) {
            return;
        }
        for (int[] q : GIFT_QUESTS) {
            if (q[1] <= startLevel) {
                continue;
            }
            Quest quest = qm.getQuestById(q[0]);
            if (quest != null && GIFT_START_VALUE.equals(quest.getProperty(GIFT_START_KEY))) {
                continue;
            }
            if (quest == null) {
                quest = new Quest(q[0], QuestStatus.NotStarted);
                qm.getQuests().put(q[0], quest);
            }
            quest.putRecordKeys(Map.of(GIFT_START_KEY, GIFT_START_VALUE));
            if (isOnline(chr)) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            }
        }
    }

    /**
     * The records the Event List's Hyper Burning MAX entry reads: the burn's expiry (102449) and the event's season with
     * its start level (101242). GMS v272 writes both for every Hyper Burning MAX type, the expiry under the client type;
     * a run's burn expires with the run.
     */
    static void syncHyperRecords(Char chr, int type, int startLevel, Optional<EventContext> run) {
        Window hyper = window(Kind.HYPER);
        Window existing = window(Kind.HYPER_EXISTING);
        Window challenger = window(Kind.HYPER_CHALLENGER);
        if (hyper == null || existing == null) {
            return;
        }
        boolean isChallenger = type == TYPE_HYPER_CHALLENGER && challenger != null;
        LocalDateTime endTime = run.map(r -> LocalDateTime.ofInstant(r.run().config().end(), ZoneOffset.UTC))
                .orElse(isChallenger ? challenger.end() : hyper.end());
        String end = endTime.format(EXPIRY_TIME);
        String expiry = isChallenger ? expiryValue(challenger, hyper, endTime)
                : hyper.clientType() + "=" + end + ";" + existing.clientType() + "=" + end;
        if (!expiry.equals(record(chr, EXPIRY_RECORD))) {
            setRecord(chr, EXPIRY_RECORD, expiry);
        }
        // a run that keeps the existing-character window off writes no season for an existing character's burn; a new
        // character's still needs it, or the Event List hides its Hyper Burning MAX entry
        if (!isChallenger && run.isPresent() && !RunBurns.on(run.get(), RunBurns.EXISTING_WINDOW)
                && existing.hasStartRange() && startLevel >= existing.startMin()) {
            return;
        }
        String season = startRecordValue(isChallenger ? challenger : existing, startLevel);
        if (!season.equals(record(chr, SEASON_RECORD))) {
            setRecord(chr, SEASON_RECORD, season);
        }
    }

    /** A record's whole value, or null when the character has none yet. */
    private static String record(Char chr, int questId) {
        QuestManager qm = chr.getQuestManager();
        Quest quest = qm == null ? null : qm.getQuestById(questId);
        return quest == null ? null : quest.getQRValue();
    }

    static String expiryValue(Window challenger, Window hyper) {
        return expiryValue(challenger, hyper, challenger.end());
    }

    private static String expiryValue(Window challenger, Window hyper, LocalDateTime endTime) {
        String end = endTime.format(EXPIRY_TIME);
        return challenger.clientType() + "=" + end + ";" + hyper.clientType() + "=" + end;
    }

    /** A record the client reads while the quest itself hasn't started. */
    private static void setRecord(Char chr, int questId, String value) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        try {
            Quest quest = qm.getQuestById(questId);
            if (quest == null) {
                quest = new Quest(questId, QuestStatus.NotStarted);
                qm.getQuests().put(questId, quest);
            }
            quest.setQrValue(value);
            if (isOnline(chr)) {
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
            }
        } catch (Exception e) {
            log.error("Burning: record " + questId + " of " + chr.getName(), e);
        }
    }

    /** The start effect and notice GMS shows at a Hyper Burning MAX character's first entry after the burn starts. */
    private static void greet(Char chr, Optional<EventContext> run) {
        int[] levels = greetingLevels(run, chr.getAvatarData().getCharacterStat());
        chr.write(FieldPacket.fieldEffect(startEffect()));
        chr.write(WvsContext.message(MessagePacket.systemMessage(greeting(levels))));
        chr.write(NpcNoticePacket.show(greetingNotice(levels)));
    }

    /** @return {first level, extra levels, last level} the greeting names: the run's own, else Hyper Burning MAX's */
    private static int[] greetingLevels(Optional<EventContext> run, CharacterStat cs) {
        if (run.isPresent()) {
            EventContext r = run.get();
            return new int[]{RunBurns.from(r.profile(), Track.HYPER_MAX, cs.getJob(), cs.getBurningType()),
                    RunBurns.bonus(r.profile(), Track.HYPER_MAX),
                    RunBurns.cap(r.profile(), Track.HYPER_MAX)};
        }
        Window hyper = window(Kind.HYPER);
        return new int[]{hyper.minLevel(), hyper.extraLevels(), hyper.maxLevel()};
    }

    /** The Maple Administrator's box GMS v272 shows right after the greeting (10 s, not listed). */
    static NpcNoticePacket.Notice greetingNotice() {
        return greetingNotice(greetingLevels(Optional.empty(), null));
    }

    private static NpcNoticePacket.Notice greetingNotice(int[] levels) {
        return new NpcNoticePacket.Notice(GREETING_NPC, "", GREETING_NOTICE_MS, String.format("You have logged in as a "
                + "#rHyper Burning MAX character#k. Go experience unlimited growth with the #b1+%d Level Up#k perk "
                + "until you reach #rLv. %d#k!", levels[1], levels[2]), 0, false);
    }

    static FieldEffect startEffect() {
        return FieldEffect.getFieldEffectFromWz(START_EFFECT, 0);
    }

    static String greeting() {
        return greeting(greetingLevels(Optional.empty(), null));
    }

    private static String greeting(int[] levels) {
        return String.format("You have logged in as a Hyper Burninator character. You can receive the 1+%d Level Up "
                + "benefit from Lv. %d to %d.", levels[1], levels[0], levels[2]);
    }

    /** @return whether a burn that started while the character was away still has its start greeting to show */
    static boolean greetingPending(Char chr) {
        return hasFlag(chr, FLAG_GREET);
    }

    /**
     * At login: the start greeting of a burn that started while the character was away, after the job story's SKIP /
     * PLAY screen when that is still to come.
     */
    public static void onLogin(Char chr) {
        syncRunBurn(chr);
        CharacterStat stats = chr.getAvatarData() == null ? null : chr.getAvatarData().getCharacterStat();
        if (stats != null && isHyper(stats.getBurningType()) && !stats.isBurningEnded() && !runBurnUnconfirmed(chr)) {
            syncHyperRecords(chr, stats.getBurningType(), stats.getBurningStartLevel(), runOfBurn(chr));
        }
        if (chr.getQuestManager() != null && hasFlag(chr, FLAG_GREET)
                && !(JobConstants.isLethe(chr.getJob()) && StorySkipModule.choiceOpen(chr))
                && !TutorialModule.storyScreenDue(chr)) {
            removeFlag(chr, FLAG_GREET);
            greet(chr, runOfBurn(chr));
        }
    }

    public static boolean isBurninator(int itemId) {
        for (int[] row : BURNINATORS) {
            if (row[0] == itemId) {
                return true;
            }
        }
        return false;
    }

    /**
     * A Burninator item: starts the character's burning if its level is in the item's range.
     * Every Burninator starts Hyper Burning MAX (the only burning here); the +2 ones keep their level range.
     *
     * @return null if burning started (the caller consumes the item), otherwise why not
     */
    public static String useBurninator(Char chr, int itemId) {
        for (int[] row : BURNINATORS) {
            if (row[0] != itemId) {
                continue;
            }
            int level = chr.getLevel();
            if (level < row[1] || level >= row[2]) {
                return String.format("This Burninator works for levels %d-%d.", row[1], row[2] - 1);
            }
            return start(chr, TYPE_HYPER_MAX, true, ServerFeatures.forCharacter(chr));
        }
        return "This isn't a Burninator.";
    }

    /** What the character's burning does now, for messages: a run's burn says the run's levels. */
    public static String describe(Char chr) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        Optional<EventContext> run = runOfBurn(chr);
        if (run.isEmpty()) {
            return describe(cs);
        }
        BurningEventData p = run.get().profile();
        Track track = run.get().track();
        int bonus = RunBurns.bonus(p, track);
        return String.format("%s (%s), each level up from level %d gives %d more %s until level %d.",
                RunBurns.title(track), run.get().run().config().name(), Math.max(RunBurns.from(p, track, cs.getJob(), cs.getBurningType()),
                        cs.getBurningStartLevel()), bonus, bonus == 1 ? "level" : "levels", RunBurns.cap(p, track));
    }

    /** What the character's burning does now, for messages. */
    public static String describe(CharacterStat cs) {
        Window hyper = window(Kind.HYPER);
        Window beyond = window(Kind.BEYOND);
        Window tera = window(Kind.TERA);
        if (hyper == null || beyond == null) {
            return NOT_AVAILABLE;
        }
        if (cs.getBurningType() == TYPE_TERA && tera != null) {
            return String.format("Tera Burning, each level up from level %d gives %d more levels until level %d.",
                    firstLevel(cs, tera), tera.extraLevels(), tera.maxLevel());
        }
        if (isHyper(cs.getBurningType()) && cs.getLevel() < hyper.maxLevel()) {
            return String.format("Hyper Burning MAX, each level up from level %d gives %d more levels until level %d, "
                    + "then Burning Beyond (+%d) until %d.", firstLevel(cs, hyper), hyper.extraLevels(),
                    hyper.maxLevel(), beyond.extraLevels(), beyond.maxLevel());
        }
        return String.format("Burning Beyond, each level up gives %d more level until level %d.", beyond.extraLevels(),
                beyond.maxLevel());
    }

    /** The rules, for the question before it's started. */
    public static String getRules() {
        Window hyper = window(Kind.HYPER);
        Window existing = window(Kind.HYPER_EXISTING);
        Window beyond = window(Kind.BEYOND);
        if (hyper == null || existing == null || beyond == null) {
            return NOT_AVAILABLE;
        }
        return String.format("#bHyper Burning MAX#k: each level up from level %d (Zero %d) gives %d more levels until "
                        + "level %d, then #bBurning Beyond#k gives %d more per level up until %d. For a new character "
                        + "(up to level %d) or one at level %d-%d; at %d-%d Burning Beyond alone. "
                        + "Each start uses one of your account's burns. Up to %d characters at once per account, first life only "
                        + "(a rebirth ends it), and it can't be moved.",
                hyper.minLevel(), hyper.zeroMinLevel(), hyper.extraLevels(), hyper.maxLevel(), beyond.extraLevels(),
                beyond.maxLevel(), NEW_CHAR_MAX_LEVEL, existing.startMin(), existing.startMax(), beyond.startMin(),
                beyond.startMax(), MAX_BURNING_PER_ACCOUNT);
    }

    /** The rules of the run that holds the burn in the character's world: its own levels, no burn spent. */
    static String getRunRules(EventContext run) {
        BurningEventData p = run.profile();
        int from = RunBurns.from(p, run.track());
        int bonus = RunBurns.bonus(p, run.track());
        int cap = RunBurns.cap(p, run.track());
        return String.format("#b%s#k holds #b%s#k in this world: each level up from level %d gives %d more %s until "
                        + "level %d. Joining it uses none of your account's burns.", run.run().config().name(),
                RunBurns.title(run.track()), from, bonus, bonus == 1 ? "level" : "levels", cap);
    }

    /** Tera Burning's rules, for Challenger World characters. */
    public static String getTeraRules() {
        Window tera = window(Kind.TERA);
        if (tera == null) {
            return NOT_AVAILABLE;
        }
        return String.format("#bTera Burning#k: each level up from level %d gives %d more levels until level %d. For a "
                        + "new Challenger World character (up to level %d), up to %d characters per account; it uses "
                        + "none of your account's burns.", tera.minLevel(), tera.extraLevels(), tera.maxLevel(),
                NEW_CHAR_MAX_LEVEL, tera.maxChars());
    }

    /** What Burning does and what this account has left, for the question before it's started. */
    public static String getRules(Char chr) {
        Optional<EventContext> run = governingRun(chr, TYPE_AUTO);
        if (run.isPresent()) {
            return getRunRules(run.get());
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        int hyper = BurnAllowance.left(chr.getAccount(), BurnType.HYPER, settings);
        int beyond = BurnAllowance.left(chr.getAccount(), BurnType.BEYOND, settings);
        return hyper == BurnAllowance.UNKNOWN || beyond == BurnAllowance.UNKNOWN ? getRules()
                : getRules() + " " + BurnAllowance.describeLeft(hyper, beyond);
    }

    /**
     * Server-only record: flags separated by ';' ("ended": ended early,
     * "greet": a Hyper Burning MAX started while away, greeted at the next login).
     */
    private static final int BURNING_QR = 89999963;
    private static final String FLAG_ENDED = "ended";

    /** @return whether the player ended the character's Burning early (not a run's cap or a rebirth) */
    static boolean endedEarly(Char chr) {
        return chr.getQuestManager() != null && hasFlag(chr, FLAG_ENDED);
    }
    private static final String FLAG_GREET = "greet";
    /** the character's burn is a run's: the run's end stops it */
    private static final String FLAG_RUN = "run";
    /** the run tracks a lost burn is written again for, Beyond first: a character past Hyper's cap holds Beyond */
    private static final List<Track> RUN_TRACKS = List.of(Track.BEYOND, Track.HYPER_MAX, Track.TERA_BURNING);

    private static boolean hasFlag(Char chr, String flag) {
        if (chr.getQuestManager() == null) {
            return false;
        }
        String rec = chr.getQuestManager().getHiddenRecord(BURNING_QR);
        return rec != null && Arrays.asList(rec.split(";")).contains(flag);
    }

    private static void addFlag(Char chr, String flag) {
        if (chr.getQuestManager() == null || hasFlag(chr, flag)) {
            return;
        }
        String rec = chr.getQuestManager().getHiddenRecord(BURNING_QR);
        chr.getQuestManager().setHiddenRecord(BURNING_QR, rec == null || rec.isEmpty() ? flag : rec + ";" + flag);
    }

    private static void removeFlag(Char chr, String flag) {
        String rec = chr.getQuestManager().getHiddenRecord(BURNING_QR);
        chr.getQuestManager().setHiddenRecord(BURNING_QR, Arrays.stream(rec.split(";"))
                .filter(f -> !f.isEmpty() && !f.equals(flag)).collect(Collectors.joining(";")));
    }

    /** @return why this character can't end its Burning, or null if it can */
    public static String getEndBlocker(Char chr) {
        if (chr == null || chr.getAvatarData() == null) {
            return "Character not found.";
        }
        syncRunBurn(chr);
        if (runOfBurn(chr).isPresent() && !chr.getAvatarData().getCharacterStat().isBurningEnded()) {
            return chr.getName() + "'s event Burning can't be ended early.";
        }
        return isBurningNow(chr.getAvatarData().getCharacterStat()) ? null : chr.getName() + " isn't burning.";
    }

    /**
     * Ends the character's Burning for good (GMS lets players end Hyper Burning): no more extra levels, and the
     * account's slot is free again. Levels already gained stay.
     *
     * @return null when ended, otherwise why not
     */
    public static synchronized String endBurning(Char chr) {
        String blocker = getEndBlocker(chr);
        if (blocker != null) {
            return blocker;
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setBurningEnded(true);
        addFlag(chr, FLAG_ENDED);
        log.info(String.format("Burning: %s (%d) ended it early at level %d.", chr.getName(), chr.getId(),
                chr.getLevel()));
        if (isOnline(chr)) {
            BurningSkills.sync(chr);
            chr.chatMessage(ChatType.Notice2, chr.getName() + "'s Burning has ended. The flame goes after you change "
                    + "channel or log in again.");
        }
        return null;
    }

    /** After a level up (Char#addExp): client gift quests marked, level rewards, skills, the hand-over to Beyond. */
    public static void onLevelUp(Char chr, int oldLevel, int newLevel) {
        try {
            syncRunBurn(chr, false);
            CharacterStat cs = chr.getAvatarData().getCharacterStat();
            if (cs.getBurningType() == TYPE_NONE || cs.isBurningEnded() || newLevel <= oldLevel) {
                return;
            }
            Optional<EventContext> run = runOfBurn(chr);
            if (run.isEmpty() && runBurnUnconfirmed(chr)) {
                return;
            }
            // a run's burn stops at its own cap: nothing past it is the run's, and Beyond is its own designation
            int cap = run.map(r -> RunBurns.cap(r.profile(), r.track())).orElse(Integer.MAX_VALUE);
            int upTo = Math.min(newLevel, cap);
            BurningRewards.onLevelUp(chr, oldLevel, upTo);
            BurningGifts.onLevelUp(chr, oldLevel, upTo);
            if (newLevel >= cap) {
                cs.setBurningEnded(true);
            }
            BurningSkills.sync(chr);
            if (isHyper(cs.getBurningType())) {
                for (int[] q : GIFT_QUESTS) {
                    if (q[1] > oldLevel && q[1] <= upTo) {
                        announceGift(chr, q[0], q[1], run);
                    }
                }
            }
            if (!isOnline(chr)) {
                return;
            }
            int hyperMax = maxOf(Kind.HYPER);
            Window beyond = window(Kind.BEYOND);
            if (run.isEmpty() && isHyper(cs.getBurningType()) && beyond != null && oldLevel < hyperMax
                    && newLevel >= hyperMax) {
                chr.chatMessage(ChatType.Notice2, String.format("Hyper Burning MAX complete! Burning Beyond goes on: "
                        + "each level up gives %d more level until level %d.", beyond.extraLevels(), beyond.maxLevel()));
            }
            int end = run.isPresent() ? cap : finalLevel(cs);
            if (oldLevel < end && newLevel >= end) {
                chr.chatMessage(ChatType.Notice2, "Burning complete!");
            }
        } catch (Exception e) {
            log.error("Burning: level up of " + chr.getName(), e);
        }
    }

    /** A gift level reached: the Maple Administrator's notice and the gift's record. */
    private static void announceGift(Char chr, int questId, int level, Optional<EventContext> run) {
        boolean gifts = run.map(r -> RunBurns.on(r, RunBurns.LEVEL_REWARDS)).orElse(true);
        boolean records = run.map(r -> RunBurns.on(r, RunBurns.STEP_RECORDS)).orElse(true);
        if (gifts && isOnline(chr)) {
            chr.write(NpcNoticePacket.show(giftNotice(level)));
        }
        if (records) {
            setRecord(chr, questId, GIFT_READY + ";" + GIFT_NOTICE);
        }
    }

    static NpcNoticePacket.Notice giftNotice(int level) {
        return new NpcNoticePacket.Notice(GREETING_NPC, GIFT_NOTICE_TITLE, GIFT_NOTICE_MS, String.format("You've reached "
                + "#rLv. %d#k!\r\nClick on #bHyper Burning MAX#k in the Event List\r\nand claim your #rrewards#k!", level),
                GIFT_NOTICE_ID, true);
    }

    /** At a rebirth: burning ends for good. */
    public static void onRebirth(Char chr) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        if (cs.getBurningType() != TYPE_NONE && !cs.isBurningEnded()) {
            cs.setBurningEnded(true);
            BurningSkills.sync(chr);
            chr.chatMessage(ChatType.Notice2, "Your Burning ended with the rebirth (Burning is for the first life only).");
        }
    }

    /**
     * The client offers Burning (the dialog after creating a character, the character select Burning button) only
     * while its clock is inside an Etc.wz EventCharacterBurning window. The login screen takes its clock from
     * SELECT_WORLD_RESULT and the game resets it on SET_FIELD, so a clock moved into the window only lives on the login
     * screen.
     *
     * @return now when it is inside the Hyper Burning window, otherwise the middle of the window
     */
    static LocalDateTime offerClock(LocalDateTime now) {
        Window hyper = window(Kind.HYPER);
        if (hyper == null || hyper.contains(now)) {
            return now;
        }
        return hyper.start().plus(Duration.between(hyper.start(), hyper.end()).dividedBy(2));
    }

    /** @return the clock for SELECT_WORLD_RESULT: inside the Hyper Burning window while the account can pick one */
    public static FileTime getLoginClock(Account acc) {
        // outside the catch below: a world without settings fails the world selection instead of passing as no offer
        FeatureValues settings = acc == null ? null : ServerFeatures.forAccount(acc);
        try {
            // first of all: burned characters are counted before any can be deleted at character select
            BurnAllowance.seed(acc);
            // Hyper only: this clock is outside the client's Burning Beyond window, so the button can't start a Beyond
            if (offersHyper(acc, settings)) {
                return FileTime.fromDate(offerClock(LocalDateTime.now()));
            }
        } catch (Exception e) {
            log.error("Burning: login clock", e);
        }
        return FileTime.currentTime();
    }

    /**
     * @return whether the account can still start a Hyper Burning MAX, so the client may offer one: where a run
     * governs it, whether the run's burn limit still takes a character of the account
     */
    static boolean offersHyper(Account acc, FeatureValues settings) {
        if (acc != null && RunBurns.governs(acc.getWorldId(), Track.HYPER_MAX, now())) {
            return BurningEventEnrollment.newCharacterBlocker(acc, Track.HYPER_MAX) == null;
        }
        return acc != null && settings != null && settings.on(ServerFeatures.Feature.BURNING)
                && getActiveBurningChars(acc, 0).size() < MAX_BURNING_PER_ACCOUNT
                && BurnAllowance.left(acc, BurnType.HYPER, settings) > 0;
    }

    /**
     * In-op 184 (v265 183; was read as a world status request): the answer of the client's "make this character Burning?"
     * dialog, after creating a character or from the character select Burning button.
     * byte 0, int (unused), int charId, byte burning type (the dialog's pick: 1 Mega, 3 Tera, 5 Hyper, 6 Hyper for
     * 200+, 7/8 Remaster, 10 Beyond; 3 starts Tera Burning, 10 Burning Beyond, the others Hyper Burning MAX), int job.
     * Answered with the account's new {@link BurningCounts}, then CHARACTER_BURNING: byte 1, int charId, the stat extra
     * block (the character list entry gets the flame); a refusal sends the character's unchanged block
     * ({@link #refuseAtLogin}).
     */
    public static void handleLoginRequest(Client c, InPacket inPacket) {
        inPacket.decodeByte();
        inPacket.decodeInt();
        int charId = inPacket.decodeInt();
        int clientType = inPacket.decodeByte();
        inPacket.decodeInt(); // job
        Account acc = c.getAccount();
        Char chr = acc == null ? null : acc.getCharById(charId);
        // a character at character select has no client yet: the settings are its account's world's
        String blocker = chr == null || chr.getAvatarData() == null ? NOT_FOUND : start(chr, typeOfClient(clientType),
                false, ServerFeatures.forAccount(acc));
        if (blocker != null) {
            refuseAtLogin(c, chr, charId, blocker);
            return;
        }
        long save = PerfLog.start();
        try {
            ((CharDao) SworDaoFactory.getByClass(Char.class)).saveBurningDesignation(chr);
        } catch (Exception e) {
            log.error("Burning: could not save " + chr.getName(), e);
        } finally {
            PerfLog.end("creation", "Burning designation save", save);
        }
        c.write(BurningCounts.of(acc).packet());
        c.write(characterBurning(BURNING_SET, charId, chr.getAvatarData().getCharacterStat()));
    }

    /**
     * The login screen shows no notice from the server, so the reason waits for the character's first field; the
     * character's unchanged block answers the dialog.
     */
    static void refuseAtLogin(Client c, Char chr, int charId, String blocker) {
        log.info(String.format("Burning: request for character %d refused: %s", charId, blocker));
        if (chr == null || chr.getAvatarData() == null) {
            return;
        }
        chr.chatMessageAtNextField(ChatType.Notice2, String.format(REFUSED_AT_LOGIN, blocker));
        c.write(characterBurning(BURNING_SET, charId, chr.getAvatarData().getCharacterStat()));
    }

    private static final String REFUSED_AT_LOGIN = "This character didn't start Burning: %s";

    static int typeOfClient(int clientType) {
        Window w = BurningWindows.byClientType(clientType);
        if (w == null) {
            return TYPE_HYPER_MAX;
        }
        return switch (w.kind()) {
            case TERA -> TYPE_TERA;
            case BEYOND -> TYPE_BEYOND;
            case HYPER_CHALLENGER -> TYPE_HYPER_CHALLENGER;
            default -> TYPE_HYPER_MAX;
        };
    }

    /** The only result the v272 client takes: it errors out (38) on 0 and 2, so a refusal resends the unchanged block. */
    static final int BURNING_SET = 1;

    /** CHARACTER_BURNING (login): byte result, then for 1 the character id, a byte (272) and its stat extra block. */
    public static OutPacket characterBurning(int result, int charId, CharacterStat cs) {
        return characterBurning(result, charId, cs, LocalDateTime.now(ZoneOffset.UTC));
    }

    static OutPacket characterBurning(int result, int charId, CharacterStat cs, LocalDateTime nowUtc) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_BURNING);
        outPacket.encodeByte(result);
        if (result == BURNING_SET) {
            outPacket.encodeInt(charId);
            outPacket.encodeByte(0);
            cs.encodeStatExtra(outPacket, nowUtc, designationSeason(cs));
        }
        return outPacket;
    }

    /** GMS names the event's season (EventHyper/0/season) for a Hyper Burning MAX designation, none for type 100. */
    static String designationSeason(CharacterStat cs) {
        Window w = displayKind(cs) == Kind.HYPER ? window(Kind.HYPER) : null;
        return w == null ? "" : w.season();
    }

    /**
     * @return the window the client shows the burning in (FILETIME start, end): its event's, while now is before the
     * event's end; null after it (the character keeps burning on this server)
     */
    public static long[] displayTimes(CharacterStat cs, LocalDateTime nowUtc) {
        Kind kind = displayKind(cs);
        Window w = kind == null ? null : window(kind);
        if (w == null) {
            return null;
        }
        RunDisplay run = cs.getBurningRunDisplay();
        if (run != null) {
            return nowUtc.isAfter(LocalDateTime.ofInstant(run.end(), ZoneOffset.UTC)) ? null
                    : new long[]{clientFileTime(run.start()), clientFileTime(run.end())};
        }
        if (nowUtc.isAfter(w.end())) {
            return null;
        }
        return new long[]{fileTime(w.start()), fileTime(w.end())};
    }

    private static long clientFileTime(Instant at) {
        return FileTime.fromEpochMillis(at.toEpochMilli()).toClientFileTime();
    }

    static long fileTime(LocalDateTime utc) {
        return (utc.toEpochSecond(ZoneOffset.UTC) + FILETIME_EPOCH_OFFSET_SECONDS) * FILETIME_UNITS_PER_SECOND;
    }

    private static final long FILETIME_EPOCH_OFFSET_SECONDS = 11_644_473_600L;
    private static final long FILETIME_UNITS_PER_SECOND = 10_000_000L;

    private static boolean isOnline(Char chr) {
        return chr.isOnline() && chr.getClient() != null && chr.getField() != null;
    }
}
