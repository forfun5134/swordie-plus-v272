package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.RebirthModule;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Designating a character for a burning-event run's track. Each designation is a row (a place) per run, login (User),
 * track and character; the places, their recipient history and the receipt commit together on one connection, and the
 * character only holds the designation after that commit. How many places there are is the run's burn limit
 * ({@link Limit}); Item Burning Plus always has one per login across the run's worlds.
 * <ul>
 * <li>Hyper Burning MAX: a character the server made during the run, in the new-character range, or an
 * existing one (made before, or with no creation record) in the existing-character range.</li>
 * <li>Burning Beyond: the Beyond enrollment range, chosen explicitly (a Hyper character doesn't become one).</li>
 * <li>Item Burning Plus: a character the server made during the run, its minimum level and prerequisite quest, and
 * Zero's story; legacy burns don't matter to it.</li>
 * <li>Tera Blink has no designation of its own: it follows the run's Hyper Burning MAX character.</li>
 * </ul>
 * The limit is decided inside the enrollment's transaction, with the run's row and the places it counts locked, and,
 * when it counts the account's world-switch burns too, under {@link BurningModule#underStartLock} with them.
 * A Hyper or Beyond designation is the character's one burn: after the commit {@link BurningModule#applyRunBurn}
 * writes it as v272's own burn, so the client, the burning skills and the counts see one burn. Nothing of the
 * account's allowance ({@code BurnAllowance}) is used, and the world's burning setting is not consulted: the run
 * governs the burn in its worlds. A character a world-switch burn still holds is not designated (one burn at a time);
 * one whose burn ended may be. A deleted Hyper character frees its place for a replacement, whose milestones the login
 * has already claimed stay claimed; Beyond and Item places stay used.
 */
public final class BurningEventEnrollment {
    private static final Logger log = LogManager.getLogger(BurningEventEnrollment.class);

    public static final String MIGRATION = "V322_Burning_Event_Recipients.sql";
    public static final String RECIPIENTS_TABLE = "burning_event_recipients";
    public static final String CHARACTERS_MIGRATION = "V331_Burning_Event_Enrollment_Characters.sql";
    private static final String HOLDERS = "SELECT e.track, e.character_id, e.world_id, e.state, c.id IS NOT NULL, "
            + "cs.name FROM " + BurningEventStore.ENROLLMENTS_TABLE + " e "
            + "LEFT JOIN characters c ON c.id = e.character_id "
            + "LEFT JOIN avatardata a ON a.id = c.avatardata LEFT JOIN characterstats cs ON cs.id = "
            + "a.characterstat WHERE e.run_id = ? AND e.user_id = ? AND ";
    private static final String HOLDERS_ORDER = " ORDER BY e.enrolled_at_ms, e.character_id";
    private static final String HOLDERS_LOCK = " FOR UPDATE OF e FOR SHARE OF c";
    private static final String HOLDERS_OF_TRACK = HOLDERS + "e.track = ?" + HOLDERS_ORDER;
    private static final String HOLDERS_OF_WORLD = HOLDERS + "e.world_id = ? AND e.track IN (?, ?, ?)" + HOLDERS_ORDER;
    private static final String HOLDERS_OF_TRACK_LOCKED = HOLDERS_OF_TRACK + HOLDERS_LOCK;
    private static final String HOLDERS_OF_WORLD_LOCKED = HOLDERS_OF_WORLD + HOLDERS_LOCK;

    /** Test hooks inside the transaction. */
    interface Faults {
        void at(String point) throws SQLException;
    }

    static final Faults NO_FAULTS = point -> {
    };
    /** after the rules passed and the quota row is locked */
    static final String FAULT_CHECKED = "checked";
    /** after every row is written, before the receipt and the commit */
    static final String FAULT_WRITTEN = "written";

    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String OPERATION_PREFIX = "enroll:";
    private static final String RELEASE_DELETED = "DELETED";
    /** the id a character the account would make has before it exists */
    private static final int NEW_CHARACTER = 0;

    private static final String HYPER_EXISTING_MIN = "hyper.existing_min_level";
    private static final String HYPER_EXISTING_MAX = "hyper.existing_max_level";
    private static final String HYPER_NEW_MIN = "hyper.new_min_level";
    private static final String HYPER_NEW_MAX = "hyper.new_max_level";
    private static final String BEYOND_MIN = "beyond.enroll_min_level";
    private static final String BEYOND_MAX = "beyond.enroll_max_level";
    private static final String ITEM_MIN = "item.min_level";
    private static final String ITEM_QUEST = "item.prerequisite_quest";
    private static final String ITEM_QUEST_HINT = "item.prerequisite_hint";
    private static final String ZERO_QUEST = "all.zero_prerequisite_quest";
    static final String BURNING_ALREADY = "This character is burning already: one burn at a time.";
    static final String ITEM_CHALLENGER_ONLY = "This Item Burning Plus is available only in Challenger World.";

    private static final BurningEventEnrollment SERVER = new BurningEventEnrollment(HikariCPDataSource::getConnection,
            NO_FAULTS, Instant::now);

    private final EconomicTransaction transactions;
    private final Faults faults;
    private final Supplier<Instant> clock;

    /**
     * One designation as committed: the quota row's current recipient.
     *
     * @param recipient its place in the recipient history (1 = the first); 0 for a row written without history
     */
    public record Enrollment(long runId, int userId, Track track, int recipient, int characterId, int worldId,
                             int enrolledLevel, Instant enrolledAt, CreationEvidence evidence,
                             Instant characterCreatedAt, State state) {
        public enum State {
            ENROLLED,
            /** its character was deleted: a Hyper designation may point at a replacement */
            RELEASED
        }
    }

    /**
     * The facts the rules look at.
     *
     * @param burning        a burn other than this run's holds the character and is still going
     * @param completedQuest whether the character completed a quest
     */
    public record Candidate(int level, int job, boolean burning, boolean reborn, IntPredicate completedQuest,
                            CreationEvidence evidence) {

        /** @param runId the run the character would join: its own burn is not another burn */
        public static Candidate of(Char chr, CreationEvidence evidence, long runId) {
            QuestManager qm = chr.getQuestManager();
            return new Candidate(chr.getLevel(), chr.getJob(), BurningModule.burnsOutsideRun(chr, runId),
                    qm != null && RebirthModule.isReborn(chr), q -> qm != null && qm.hasQuestCompleted(q), evidence);
        }
    }

    /**
     * What an enrollment came to.
     *
     * @param reason why it was refused, in the player's words; null when it applied
     */
    public record Answer(ActionResult result, String reason) {
        static Answer of(ActionResult result) {
            return new Answer(result, result == ActionResult.APPLIED ? null : message(result));
        }
    }

    /**
     * How many characters a run lets into an event: the run's {@link EventSettings#LIMIT_SCOPE} and
     * {@link EventSettings#MAX_CHARACTERS} for the leveling burns, one per login for Item Burning Plus.
     */
    record Limit(EventSettings.LimitScope scope, int characters) {
        static final Limit ONE_PER_LOGIN = new Limit(EventSettings.LimitScope.LOGIN, 1);

        static Limit of(Track track, BurningEventData profile) {
            return track.levelingBurn() ? new Limit(EventSettings.limitScope(profile),
                    EventSettings.maxCharacters(profile)) : ONE_PER_LOGIN;
        }

        /** @return whether the account's characters in the world count, both leveling burns and world switches */
        boolean accountWorld() {
            return !scope.perEvent();
        }
    }

    /**
     * A place a limit counts.
     *
     * @param exists whether its character still exists
     * @param name   its character's name, or null
     */
    record Holder(Track track, int characterId, int worldId, Enrollment.State state, boolean exists, String name) {
        /**
         * @return whether it takes a login's place (271.5): a used place stays used, but a deleted Hyper character's
         * is free for a replacement
         */
        boolean occupies() {
            return state == Enrollment.State.ENROLLED && (exists || track != Track.HYPER_MAX);
        }

        Holder released() {
            return new Holder(track, characterId, worldId, Enrollment.State.RELEASED, exists, name);
        }

        /** @return how the player is told about it: never a character's number */
        String label() {
            return name != null ? name : exists ? "another character" : "a deleted character";
        }
    }

    static final class Refused extends RuntimeException {
        private final ActionResult result;
        /** whether the reason is a rule the player is told, not a server-side detail */
        private final boolean shown;

        Refused(ActionResult result, String reason) {
            this(result, reason, false);
        }

        Refused(ActionResult result, String reason, boolean shown) {
            super(reason, null, false, false);
            this.result = result;
            this.shown = shown;
        }

        ActionResult result() {
            return result;
        }
    }

    BurningEventEnrollment(EconomicTransaction.Connections connections, Faults faults, Supplier<Instant> clock) {
        this.transactions = new EconomicTransaction(connections);
        this.faults = faults;
        this.clock = clock;
    }

    /** @return why the character can't take the track, or null if it can */
    public static String blocker(Track track, Candidate c, BurningEventData profile) {
        if (track == Track.TERA_BLINK) {
            return "Tera Blink follows the run's Hyper Burning MAX character: designate that one.";
        }
        if (track.levelingBurn()) {
            if (BurningModule.isExcludedJob(c.job())) {
                return "This class can't burn.";
            }
            if (c.reborn()) {
                return "Only a character that hasn't been reborn can burn.";
            }
            if (c.burning()) {
                return BURNING_ALREADY;
            }
        }
        if (JobConstants.isZero(c.job())) {
            Optional<String> quest = profile.optionalRule(ZERO_QUEST);
            if (quest.isEmpty()) {
                return "Zero's story prerequisite isn't in this event's rules yet, so Zero can't join.";
            }
            if (!c.completedQuest().test(Integer.parseInt(quest.get()))) {
                return "Zero joins after its story quest.";
            }
        }
        int level = c.level();
        return switch (track) {
            case HYPER_MAX -> {
                if (c.evidence().existing()) {
                    int min = rule(profile, HYPER_EXISTING_MIN);
                    int max = rule(profile, HYPER_EXISTING_MAX);
                    yield level < min || level > max ? String.format("A character made before the event joins "
                            + "Hyper Burning MAX at level %d-%d.", min, max) : null;
                }
                int newMin = rule(profile, HYPER_NEW_MIN);
                int newMax = rule(profile, HYPER_NEW_MAX);
                yield level < newMin || level > newMax ? String.format("A character made during the event joins "
                        + "Hyper Burning MAX at level %d-%d.", newMin, newMax) : null;
            }
            case BEYOND -> {
                int min = rule(profile, BEYOND_MIN);
                int max = rule(profile, BEYOND_MAX);
                yield level < min || level > max ? String.format("Burning Beyond starts at level %d-%d.", min, max)
                        : null;
            }
            case ITEM_BURNING_PLUS -> {
                // GMS v269: only a character the server made during the run, never inferred from level
                if (c.evidence() != CreationEvidence.NEW) {
                    yield "Item Burning Plus is for characters made during the event.";
                }
                int min = rule(profile, ITEM_MIN);
                if (level < min) {
                    yield String.format("Item Burning Plus starts at level %d.", min);
                }
                int quest = rule(profile, ITEM_QUEST);
                yield quest <= 0 || c.completedQuest().test(quest) ? null : itemQuestNeeded(profile);
            }
            case TERA_BURNING -> BurningModule.teraLevelBlocker(level, c.job());
            case TERA_BLINK -> throw new IllegalStateException("Tera Blink was handled above");
            case CHALLENGER_PASS, BURNING_EXPRESS, SHINE_PASS -> null;
        };
    }

    /**
     * @return why the run's track isn't held in that world of the run, or null: Tera Burning is v272's, in Challenger
     * worlds only; Item Burning Plus follows the run's world scope
     */
    public static String worldBlocker(Track track, BurningEventData profile, int worldId) {
        return switch (track) {
            case TERA_BURNING -> BurningModule.teraWorldBlocker(worldId);
            case ITEM_BURNING_PLUS -> EventSettings.worldScope(profile) == EventSettings.WorldScope.CHALLENGER
                    && !ChallengerWorld.isChallengerWorld(worldId) ? ITEM_CHALLENGER_ONLY : null;
            default -> null;
        };
    }

    /** @return what to tell a character who hasn't done Item Burning Plus's quest: its name and how to get to it */
    static String itemQuestNeeded(BurningEventData profile) {
        String name = StringData.getQuestStringById(rule(profile, ITEM_QUEST));
        String quest = name == null || name.isBlank() ? "its prerequisite quest" : "the quest \"" + name + "\"";
        return "Item Burning Plus opens once you complete " + quest + "."
                + profile.optionalRule(ITEM_QUEST_HINT).map(hint -> "\r\n" + hint).orElse("");
    }

    /**
     * Why the character can't join the run's track now, from what the server holds in memory (the creation record,
     * the character's designations): what character select and @menu show before anything is written. The
     * enrollment checks the same rules again on the database.
     *
     * @return the reason, or null if it can join
     */
    public static String blocker(Char chr, EventContext ctx) {
        if (ctx.track() == Track.TERA_BLINK) {
            return blocker(ctx.track(), null, ctx.profile());
        }
        boolean joined = chr.getBurningEvents().enrollment(ctx.run().id(), ctx.track())
                .filter(e -> e.characterId() == chr.getId() && e.state() == Enrollment.State.ENROLLED).isPresent();
        if (joined) {
            return message(ActionResult.ALREADY_APPLIED);
        }
        String world = worldBlocker(ctx.track(), ctx.profile(), ctx.worldId());
        if (world != null) {
            return world;
        }
        CreationEvidence evidence = CreationEvidence.of(chr.getCreatedAt(), ctx.run(), ctx.at());
        String blocker = blocker(ctx.track(), Candidate.of(chr, evidence, ctx.run().id()), ctx.profile());
        return blocker != null ? blocker : limitBlocker(chr, ctx);
    }

    /**
     * A login's limit counts its places as 271.5 did. An account-world limit counts, as v272's world switch does, the
     * characters burning at once ({@link BurningModule#burnsAtOnce}): the run's places whose characters exist and still
     * burn, and the account's other burning characters; a place whose character isn't on the account's list counts.
     *
     * @param holders  the places the limit counts, a deleted Hyper character's already released
     * @param accounts the characters of the account in the world (an account-world limit reads them)
     * @return why the limit leaves the character out, or null
     */
    static String refusal(List<Holder> holders, Track track, int characterId, Limit limit,
                          Collection<Char> accounts) {
        if (!limit.accountWorld()) {
            List<Holder> taken = holders.stream().filter(h -> h.track() == track && h.characterId() != characterId
                    && h.occupies()).toList();
            if (taken.size() < limit.characters()) {
                return null;
            }
            String event = RunBurns.title(track);
            if (limit.characters() > 1) {
                return String.format("This login already has %d %s characters in this run (%s); that's the most.",
                        taken.size(), event, taken.stream().map(Holder::label).collect(Collectors.joining(", ")));
            }
            Holder holder = taken.get(0);
            if (!holder.exists()) {
                return "This login's " + event + " character of this run was deleted.";
            }
            String world = WorldNames.label(holder.worldId());
            return "This login's " + event + " character of this run is #b" + holder.label() + "#k"
                    + (world == null ? "" : " in " + world) + ".";
        }
        Map<Integer, Char> listed = new LinkedHashMap<>();
        for (Char c : accounts) {
            listed.put(c.getId(), c);
        }
        Map<Integer, String> burning = new LinkedHashMap<>();
        for (Holder h : holders) {
            Char c = listed.get(h.characterId());
            if (h.state() == Enrollment.State.ENROLLED && h.exists() && (c == null || BurningModule.burnsAtOnce(c))) {
                burning.putIfAbsent(h.characterId(), c == null ? h.label() : c.getName());
            }
        }
        for (Char c : listed.values()) {
            if (BurningModule.burnsAtOnce(c)) {
                burning.putIfAbsent(c.getId(), c.getName());
            }
        }
        if (!burning.containsKey(characterId) && burning.size() >= limit.characters()) {
            return String.format("Your account already has %d Burning characters in this world (%s); that's the most "
                    + "at once.", burning.size(), String.join(", ", burning.values()));
        }
        return track == Track.TERA_BURNING ? BurningModule.teraCountBlocker(teraCharacters(holders, characterId,
                listed.values())) : null;
    }

    /**
     * @return the account's Tera Burning characters besides this one, as v272's max_chars counts them (every
     * character that took it), the run's places with them
     */
    private static int teraCharacters(List<Holder> holders, int characterId, Collection<Char> accounts) {
        Set<Integer> res = new HashSet<>();
        for (Holder h : holders) {
            if (h.track() == Track.TERA_BURNING && h.state() == Enrollment.State.ENROLLED && h.exists()) {
                res.add(h.characterId());
            }
        }
        for (Char c : accounts) {
            if (c.getAvatarData() != null
                    && c.getAvatarData().getCharacterStat().getBurningType() == BurningModule.TYPE_TERA) {
                res.add(c.getId());
            }
        }
        res.remove(characterId);
        return res.size();
    }

    /** @return the characters of the character's account in its world, when the limit counts them */
    private static Collection<Char> accounts(Char chr, Limit limit) {
        return accounts(chr.getAccount(), limit);
    }

    private static Collection<Char> accounts(Account acc, Limit limit) {
        return limit.accountWorld() && acc != null ? acc.getCharacters() : List.of();
    }

    private static int rule(BurningEventData profile, String key) {
        return Integer.parseInt(profile.rule(key));
    }

    /** Designates the character for the context's run and track, at the server's clock. */
    public static ActionResult enroll(Char chr, EventContext ctx) {
        return SERVER.apply(chr, ctx);
    }

    /** {@link #enroll(Char, EventContext)}, with the reason a refusal gives the player. */
    public static Answer join(Char chr, EventContext ctx) {
        return SERVER.answer(chr, ctx);
    }

    /**
     * The character select Burning dialog: designates the character for its world's running event of that track.
     * An event refusal is returned to the dialog without starting a world-switch burn.
     *
     * @return empty only when no run of the track is open for enrollment there (the
     * dialog's world-switch burn applies then)
     */
    public static Optional<ActionResult> atCharacterSelect(Char chr, Track track) {
        return SERVER.atCharacterSelect(BurningEventService.get(), chr, track);
    }

    Optional<ActionResult> atCharacterSelect(BurningEventService service, Char chr, Track track) {
        Instant now = clock.get();
        Optional<EventContext> ctx = service.active(chr, track, now);
        return ctx.map(c -> apply(chr, c));
    }

    /** {@link #enroll(Char, EventContext)} with this instance's connections, faults and clock. */
    ActionResult apply(Char chr, EventContext ctx) {
        return answer(chr, ctx).result();
    }

    /** {@link #join(Char, EventContext)} with this instance's connections, faults and clock. */
    Answer answer(Char chr, EventContext ctx) {
        if (chr == null || ctx == null || chr.getAvatarData() == null || chr.getAccount() == null
                || ctx.characterId() != chr.getId() || ctx.userId() != chr.getUserId() || chr.getUserId() <= 0
                || ctx.worldId() != chr.getAccount().getWorldId()) {
            log.info(String.format("[Burning events] Enrollment refused: the context (character %s, login %s, world "
                    + "%s) isn't this character's", ctx == null ? "-" : ctx.characterId(),
                    ctx == null ? "-" : ctx.userId(), ctx == null ? "-" : ctx.worldId()));
            return Answer.of(ActionResult.INELIGIBLE);
        }
        if (ctx.track() == Track.TERA_BLINK) {
            return new Answer(ActionResult.INELIGIBLE, blocker(ctx.track(), null, ctx.profile()));
        }
        Limit limit;
        try {
            limit = Limit.of(ctx.track(), ctx.profile());
        } catch (RuntimeException e) {
            log.error("[Burning events] Run " + ctx.run().id() + " has no burn limit", e);
            return Answer.of(ActionResult.RETRY);
        }
        return limit.accountWorld() ? BurningModule.underStartLock(() -> mutable(chr, ctx)) : mutable(chr, ctx);
    }

    private Answer mutable(Char chr, EventContext ctx) {
        boolean held;
        try {
            held = CharacterMutation.lockMutable(chr);
        } catch (IllegalStateException e) {
            return Answer.of(ActionResult.RETRY);
        }
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return Answer.of(ActionResult.RETRY);
            }
            return run(chr, ctx);
        } finally {
            CharacterMutation.unlock(held);
        }
    }

    private Answer run(Char chr, EventContext ctx) {
        Instant now = clock.get();
        EventContext.QuotaKey key = ctx.quotaKey();
        Enrollment[] written = {null};
        EconomicTransaction.Outcome outcome;
        try {
            outcome = transactions.execute(scope(key), OPERATION_PREFIX + chr.getId(),
                    con -> written[0] = write(con, chr, ctx, now));
        } catch (Refused r) {
            log.info(String.format("[Burning events] %s (%d) not enrolled in run %d %s: %s", chr.getName(),
                    chr.getId(), key.runId(), key.track(), r.getMessage()));
            return new Answer(r.result, r.result == ActionResult.INELIGIBLE && r.shown ? r.getMessage()
                    : message(r.result));
        } catch (RuntimeException e) {
            log.error(String.format("[Burning events] Enrollment of %s (%d) in run %d %s failed", chr.getName(),
                    chr.getId(), key.runId(), key.track()), e);
            return Answer.of(ActionResult.RETRY);
        }
        return switch (outcome) {
            case COMMITTED -> Answer.of(publish(chr, written[0]));
            case ALREADY_COMMITTED -> {
                chr.getBurningEvents().forget();
                yield Answer.of(ActionResult.ALREADY_APPLIED);
            }
            case ROLLED_BACK -> Answer.of(ActionResult.RETRY);
            case UNKNOWN -> {
                log.error(String.format("[Burning events] Enrollment of %s (%d) in run %d %s has an unknown outcome; "
                        + "the character reloads it at its next login", chr.getName(), chr.getId(), key.runId(),
                        key.track()));
                quarantine(chr);
                yield Answer.of(ActionResult.RETRY);
            }
        };
    }

    /**
     * Writes the designation on the caller's connection (Item Burning Plus writes its box in the same transaction).
     *
     * @throws Refused nothing was written
     */
    Enrollment write(Connection con, Char chr, EventContext ctx, Instant now) throws SQLException {
        Track track = ctx.track();
        BurningEventData profile = ctx.profile();
        BurningEventRun run = BurningEventStore.lock(con, ctx.run().id());
        if (run == null || !run.config().profileId().equals(profile.id()) || !profile.available(track)) {
            throw new Refused(ActionResult.INELIGIBLE, "the run or its rules are gone");
        }
        if (!run.offers(track) || !run.includes(ctx.worldId())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run doesn't hold that track in world " + ctx.worldId());
        }
        if (!run.phase(now).progressionOpen()) {
            throw new Refused(ActionResult.INELIGIBLE, "the run is " + run.phase(now));
        }
        Limit limit = Limit.of(track, profile);
        if (limit.accountWorld()) {
            lockAccount(con, chr.getAccount().getId());
        }
        Instant created = owner(con, chr, ctx);
        CreationEvidence evidence = CreationEvidence.of(created, run, now);
        String blocker = worldBlocker(track, profile, ctx.worldId());
        if (blocker == null) {
            blocker = blocker(track, Candidate.of(chr, evidence, run.id()), profile);
        }
        if (blocker != null) {
            throw new Refused(ActionResult.INELIGIBLE, blocker, true);
        }
        EventContext.QuotaKey key = ctx.quotaKey();
        List<Holder> holders = new ArrayList<>();
        Holder free = null;
        for (Holder h : holders(con, ctx, limit, true)) {
            if (h.track() == track && h.characterId() == chr.getId() && h.state() == Enrollment.State.ENROLLED) {
                throw new Refused(ActionResult.ALREADY_APPLIED, "already designated");
            }
            if (h.state() == Enrollment.State.ENROLLED && !h.occupies()) {
                release(con, key.runId(), key.userId(), h.track(), h.characterId(), now);
                h = h.released();
            }
            if (free == null && h.track() == track && h.state() == Enrollment.State.RELEASED) {
                free = h;
            }
            holders.add(h);
        }
        faults.at(FAULT_CHECKED);
        String refusal = refusal(holders, track, chr.getId(), limit, accounts(chr, limit));
        if (refusal != null) {
            throw new Refused(ActionResult.INELIGIBLE, refusal, true);
        }
        Enrollment enrollment = new Enrollment(key.runId(), key.userId(), track, lastRecipient(con, key) + 1,
                chr.getId(), ctx.worldId(), chr.getLevel(), now, evidence, created, Enrollment.State.ENROLLED);
        if (free == null) {
            insertQuota(con, enrollment);
        } else if (!repoint(con, enrollment, free.characterId())) {
            throw new SQLException("The released place changed");
        }
        insertRecipient(con, enrollment);
        faults.at(FAULT_WRITTEN);
        return enrollment;
    }

    private ActionResult publish(Char chr, Enrollment enrollment) {
        try {
            chr.getBurningEvents().publish(enrollment);
            if (RunBurns.burns(enrollment.track())) {
                BurningModule.applyRunBurn(chr, RunBurns.type(enrollment.track(), enrollment.worldId()),
                        enrollment.enrolledLevel());
            }
            log.info(String.format("[Burning events] %s (%d) of login %d enrolled in run %d %s at level %d (%s)",
                    chr.getName(), chr.getId(), enrollment.userId(), enrollment.runId(), enrollment.track(),
                    enrollment.enrolledLevel(), enrollment.evidence()));
            if (chr.isOnline() && chr.getClient() != null && chr.getField() != null) {
                chr.chatMessage(ChatType.Notice2, message(ActionResult.APPLIED));
            }
            return ActionResult.APPLIED;
        } catch (RuntimeException e) {
            log.error("[Burning events] Enrolled " + chr.getId() + " but could not show it", e);
            quarantine(chr);
            return ActionResult.RETRY;
        }
    }

    private static void quarantine(Char chr) {
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(chr);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        chr.getBurningEvents().forget();
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }

    public static String message(ActionResult result) {
        return switch (result) {
            case APPLIED -> "You've joined the burning event.";
            case ALREADY_APPLIED -> "This character has already joined this burning event.";
            case INELIGIBLE -> "This character can't join this burning event.";
            case FULL_INVENTORY -> "Make room in your inventory, then try again.";
            case RETRY -> "Joining the burning event could not be confirmed. Reconnect and try again.";
        };
    }

    /**
     * After a character is deleted, on the caller's connection: its Hyper designations are released for a
     * replacement. Beyond and Item designations, claims and the recipient history stay. Does nothing while the
     * character still exists. A release this misses is made by the login's next Hyper enrollment.
     */
    public static void onCharacterDeleted(Connection con, int characterId) throws SQLException {
        onCharacterDeleted(con, characterId, Instant.now());
    }

    static void onCharacterDeleted(Connection con, int characterId, Instant now) throws SQLException {
        if (exists(con, characterId)) {
            return;
        }
        List<EventContext.QuotaKey> keys = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id, user_id FROM "
                + BurningEventStore.ENROLLMENTS_TABLE + " WHERE character_id = ? AND track = ? AND state = ? FOR UPDATE")) {
            ps.setInt(1, characterId);
            ps.setString(2, Track.HYPER_MAX.name());
            ps.setString(3, Enrollment.State.ENROLLED.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    keys.add(new EventContext.QuotaKey(rs.getLong(1), rs.getInt(2), Track.HYPER_MAX));
                }
            }
        }
        for (EventContext.QuotaKey key : keys) {
            release(con, key.runId(), key.userId(), key.track(), characterId, now);
            log.info(String.format("[Burning events] Deleted character %d released login %d's Hyper place of run %d",
                    characterId, key.userId(), key.runId()));
        }
    }

    /** {@link #onCharacterDeleted(Connection, int)} in its own transaction, after the character's row was deleted. */
    public static void characterDeleted(int characterId) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                onCharacterDeleted(con, characterId);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
        } catch (SQLException | RuntimeException e) {
            log.error("[Burning events] Could not release the designations of deleted character " + characterId
                    + "; the login's next enrollment releases them", e);
        }
    }

    static Enrollment enrollment(ResultSet rs) throws SQLException {
        long created = rs.getLong(10);
        Instant createdAt = rs.wasNull() ? null : Instant.ofEpochMilli(created);
        return new Enrollment(rs.getLong(1), rs.getInt(2), Track.valueOf(rs.getString(3)), rs.getInt(4), rs.getInt(5),
                rs.getInt(6), rs.getInt(7), Instant.ofEpochMilli(rs.getLong(8)),
                CreationEvidence.valueOf(rs.getString(9)), createdAt, Enrollment.State.valueOf(rs.getString(11)));
    }

    private static String scope(EventContext.QuotaKey key) {
        return SCOPE_PREFIX + key.runId() + ":" + key.userId() + ":" + key.track().name();
    }

    /** Whether a character is owned by the login in that world and its creation timestamp. */
    public record OwnerCheck(boolean owned, Instant createdAt) {
    }

    /** @return whether the login already holds an enrollment for the run and track */
    public static boolean hasRunEnrollment(Connection con, long runId, int userId, Track track) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE run_id = ? AND user_id = ? AND track = ? AND state = ? LIMIT 1")) {
            ps.setLong(1, runId);
            ps.setInt(2, userId);
            ps.setString(3, track.name());
            ps.setString(4, Enrollment.State.ENROLLED.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** @return whether this character holds an enrollment for the run and track */
    public static boolean isCharacterEnrolled(Connection con, long runId, int characterId, Track track)
            throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE run_id = ? AND character_id = ? AND track = ? AND state = ? LIMIT 1")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            ps.setString(3, track.name());
            ps.setString(4, Enrollment.State.ENROLLED.name());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** @return the runs in which this character holds an enrollment for the track */
    public static List<Long> enrolledRuns(Connection con, int characterId, Track track) throws SQLException {
        List<Long> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT run_id FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE character_id = ? AND track = ? AND state = ? ORDER BY run_id")) {
            ps.setInt(1, characterId);
            ps.setString(2, track.name());
            ps.setString(3, Enrollment.State.ENROLLED.name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getLong(1));
                }
            }
        }
        return res;
    }

    /** Checks character ownership in that world and returns its server-made creation instant. */
    public static OwnerCheck ownerCheck(Connection con, Char chr, int userId, int worldId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT ch.created_at_ms FROM characters ch JOIN accounts a "
                + "ON a.id = ch.accid WHERE ch.id = ? AND ch.userid = ? AND ch.accid = ? AND a.userid = ? "
                + "AND a.worldid = ? FOR SHARE")) {
            ps.setInt(1, chr.getId());
            ps.setInt(2, userId);
            ps.setInt(3, chr.getAccount().getId());
            ps.setInt(4, userId);
            ps.setInt(5, worldId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return new OwnerCheck(false, null);
                }
                long created = rs.getLong(1);
                return new OwnerCheck(true, rs.wasNull() ? null : Instant.ofEpochMilli(created));
            }
        }
    }

    /**
     * Enrolls a character into an 11-stage {@code PER_RUN_LOGIN} Item Burning Plus run on the caller's transaction.
     *
     * @return the new enrollment, or null if the login already holds an enrollment in this run
     */
    public static Enrollment enrollElevenStage(Connection con, BurningEventRun run, Char chr, int worldId,
                                               Instant createdAt, Instant now) throws SQLException {
        EventContext.QuotaKey key = new EventContext.QuotaKey(run.id(), chr.getUserId(), Track.ITEM_BURNING_PLUS);
        try (PreparedStatement ps = con.prepareStatement(HOLDERS_OF_TRACK_LOCKED)) {
            ps.setLong(1, key.runId());
            ps.setInt(2, key.userId());
            ps.setString(3, key.track().name());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    if (Enrollment.State.valueOf(rs.getString(4)) == Enrollment.State.ENROLLED) {
                        return null;
                    }
                }
            }
        }
        Enrollment enrollment = new Enrollment(key.runId(), key.userId(), Track.ITEM_BURNING_PLUS,
                lastRecipient(con, key) + 1, chr.getId(), worldId, chr.getLevel(), now,
                CreationEvidence.of(createdAt, run, now), createdAt, Enrollment.State.ENROLLED);
        insertQuota(con, enrollment);
        insertRecipient(con, enrollment);
        return enrollment;
    }

    /** Publishes a committed enrollment onto the character's in-memory progress cache. */
    public static void publishEnrollment(Char chr, Enrollment enrollment) {
        if (chr != null && enrollment != null) {
            chr.getBurningEvents().publish(enrollment);
        }
    }

    /** Forgets the character's cached enrollments so the next question reads committed state again. */
    public static void forgetEnrollments(Char chr) {
        if (chr != null) {
            chr.getBurningEvents().forget();
        }
    }

    /** @return the character's server-made creation instant, or null; refused unless the login owns it in that world */
    private static Instant owner(Connection con, Char chr, EventContext ctx) throws SQLException {
        OwnerCheck check = ownerCheck(con, chr, ctx.userId(), ctx.worldId());
        if (!check.owned()) {
            throw new Refused(ActionResult.INELIGIBLE, "the login doesn't own the character in world "
                    + ctx.worldId());
        }
        return check.createdAt();
    }

    /**
     * @return why the run's burn limit leaves this character out now (another of the login's characters holds the
     * event's place, "... is Name in World", or the account's world has its most Burning characters), or null; read
     * without locks, so the enrollment decides again
     */
    public static String limitBlocker(Char chr, EventContext ctx) {
        return limitBlocker(ctx, chr.getId(), chr.getAccount());
    }

    /**
     * What the creation dialog and the character select Burning button offer: whether the run active in the
     * account's world would still take a character of it now, by {@link #limitBlocker(Char, EventContext)}.
     *
     * @return why the run's burn limit leaves out a new character of the account, or null (also with no run)
     */
    public static String newCharacterBlocker(Account acc, Track track) {
        return newCharacterBlocker(BurningEventService.get(), acc, track, BurningModule.now());
    }

    static String newCharacterBlocker(BurningEventService service, Account acc, Track track, Instant now) {
        if (acc == null || acc.getUser() == null) {
            return null;
        }
        return service.active(acc.getUser().getId(), NEW_CHARACTER, acc.getWorldId(), track, now)
                .map(ctx -> limitBlocker(ctx, NEW_CHARACTER, acc)).orElse(null);
    }

    private static String limitBlocker(EventContext ctx, int characterId, Account acc) {
        try (Connection con = HikariCPDataSource.getConnection()) {
            Limit limit = Limit.of(ctx.track(), ctx.profile());
            List<Holder> holders = holders(con, ctx, limit, false);
            con.rollback();
            return refusal(holders, ctx.track(), characterId, limit, accounts(acc, limit));
        } catch (SQLException | RuntimeException e) {
            log.error("[Burning events] Could not read the places of login " + ctx.userId(), e);
            return null;
        }
    }

    /**
     * @param lock lock the places, and their characters' rows for share, as an enrollment does
     * @return the places the limit counts: the login's of the event, or with an account-world limit those of the
     * login in the context's world (its account there) in both leveling burns
     */
    private static List<Holder> holders(Connection con, EventContext ctx, Limit limit, boolean lock)
            throws SQLException {
        String sql = limit.accountWorld() ? (lock ? HOLDERS_OF_WORLD_LOCKED : HOLDERS_OF_WORLD)
                : (lock ? HOLDERS_OF_TRACK_LOCKED : HOLDERS_OF_TRACK);
        List<Holder> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setLong(1, ctx.run().id());
            ps.setInt(2, ctx.userId());
            if (limit.accountWorld()) {
                ps.setInt(3, ctx.worldId());
                ps.setString(4, Track.HYPER_MAX.name());
                ps.setString(5, Track.BEYOND.name());
                ps.setString(6, Track.TERA_BURNING.name());
            } else {
                ps.setString(3, ctx.track().name());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(new Holder(Track.valueOf(rs.getString(1)), rs.getInt(2), rs.getInt(3),
                            Enrollment.State.valueOf(rs.getString(4)), rs.getBoolean(5), rs.getString(6)));
                }
            }
        }
        return res;
    }

    /** The account's row: the places of an account-world limit are decided one enrollment at a time. */
    private static void lockAccount(Connection con, int accountId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT id FROM accounts WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, accountId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new Refused(ActionResult.INELIGIBLE, "account " + accountId + " isn't stored");
                }
            }
        }
    }

    /** @return the login's latest recipient of the event's places, 0 for none */
    private static int lastRecipient(Connection con, EventContext.QuotaKey key) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT COALESCE(MAX(seq), 0) FROM " + RECIPIENTS_TABLE
                + " WHERE run_id = ? AND user_id = ? AND track = ?")) {
            quotaKey(ps, key);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getInt(1);
            }
        }
    }

    private static boolean exists(Connection con, int characterId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM characters WHERE id = ? FOR SHARE")) {
            ps.setInt(1, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static void quotaKey(PreparedStatement ps, EventContext.QuotaKey key) throws SQLException {
        ps.setLong(1, key.runId());
        ps.setInt(2, key.userId());
        ps.setString(3, key.track().name());
    }

    private static void release(Connection con, long runId, int userId, Track track, int characterId, Instant now)
            throws SQLException {
        if (EconomicTransaction.update(con, "UPDATE " + BurningEventStore.ENROLLMENTS_TABLE + " SET state = ?, "
                        + "state_changed_at_ms = ?, revision = revision + 1 WHERE run_id = ? AND user_id = ? AND track = ? "
                        + "AND character_id = ? AND state = ?", Enrollment.State.RELEASED.name(), now.toEpochMilli(),
                runId, userId, track.name(), characterId, Enrollment.State.ENROLLED.name()) != 1) {
            throw new SQLException("The place to release changed");
        }
        EconomicTransaction.update(con, "UPDATE " + RECIPIENTS_TABLE + " SET released_at_ms = ?, release_reason = ? "
                        + "WHERE run_id = ? AND user_id = ? AND track = ? AND character_id = ? AND released_at_ms IS NULL",
                now.toEpochMilli(), RELEASE_DELETED, runId, userId, track.name(), characterId);
    }

    private static void insertQuota(Connection con, Enrollment e) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + BurningEventStore.ENROLLMENTS_TABLE
                + " (run_id, user_id, track, character_id, world_id, enrolled_level, enrolled_at_ms, creation_evidence, "
                + "character_created_at_ms, state, state_changed_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, e.runId());
            ps.setInt(2, e.userId());
            ps.setString(3, e.track().name());
            recipientColumns(ps, 4, e);
            ps.setString(10, e.state().name());
            ps.setLong(11, e.enrolledAt().toEpochMilli());
            ps.executeUpdate();
        }
    }

    /** Gives the released place of a deleted character to its replacement. */
    private static boolean repoint(Connection con, Enrollment e, int released) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + BurningEventStore.ENROLLMENTS_TABLE
                + " SET character_id = ?, world_id = ?, enrolled_level = ?, enrolled_at_ms = ?, creation_evidence = ?, "
                + "character_created_at_ms = ?, state = ?, state_changed_at_ms = ?, revision = revision + 1 "
                + "WHERE run_id = ? AND user_id = ? AND track = ? AND character_id = ? AND state = ?")) {
            recipientColumns(ps, 1, e);
            ps.setString(7, e.state().name());
            ps.setLong(8, e.enrolledAt().toEpochMilli());
            ps.setLong(9, e.runId());
            ps.setInt(10, e.userId());
            ps.setString(11, e.track().name());
            ps.setInt(12, released);
            ps.setString(13, Enrollment.State.RELEASED.name());
            return ps.executeUpdate() == 1;
        }
    }

    private static void insertRecipient(Connection con, Enrollment e) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + RECIPIENTS_TABLE + " (run_id, user_id, track, "
                + "seq, character_id, world_id, enrolled_level, enrolled_at_ms, creation_evidence, "
                + "character_created_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, e.runId());
            ps.setInt(2, e.userId());
            ps.setString(3, e.track().name());
            ps.setInt(4, e.recipient());
            recipientColumns(ps, 5, e);
            ps.executeUpdate();
        }
    }

    /** character, world, level, enrolled at, evidence, created at: six parameters from the first */
    private static void recipientColumns(PreparedStatement ps, int first, Enrollment e) throws SQLException {
        ps.setInt(first, e.characterId());
        ps.setInt(first + 1, e.worldId());
        ps.setInt(first + 2, e.enrolledLevel());
        ps.setLong(first + 3, e.enrolledAt().toEpochMilli());
        ps.setString(first + 4, e.evidence().name());
        if (e.characterCreatedAt() == null) {
            ps.setNull(first + 5, Types.BIGINT);
        } else {
            ps.setLong(first + 5, e.characterCreatedAt().toEpochMilli());
        }
    }
}
