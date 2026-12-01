package net.swordie.ms.world.events;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.events.BurningEventExpiry;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.eventlist.RewardDisplaySender;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunOverrideStore.Stored;
import net.swordie.ms.world.eventlist.RunEntries;
import net.swordie.ms.world.registry.WorldNames;
import net.swordie.ms.world.registry.WorldRecord;
import net.swordie.ms.world.registry.WorldRegistryStore;
import net.swordie.ms.world.registry.WorldRules;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
import java.util.function.IntPredicate;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Burning-event runs a host schedules: their rules, their phase at an instant and the context a character acts in.
 * Phases follow from UTC instants alone; {@link #reconcile} records the phase each run is in (at the start, every
 * minute through {@link net.swordie.ms.world.ServerEvents#tick} and before every change), so a boundary passed while
 * the server was off is caught up at the next start. Lookups use the runs this service last read, never the database.
 */
public final class BurningEventService {
    private static final Logger log = LogManager.getLogger(BurningEventService.class);

    public static final int MAX_NAME = 60;
    private static final int MAX_ACTOR = 32;
    /** created_by of a run the server schedules itself */
    static final String DEFAULT_ACTOR = "server";

    private static volatile BurningEventService instance;

    private final BurningEventData profile;
    private final RunWorlds.Gate worlds;
    private volatile List<BurningEventRun> runs = List.of();
    /** the views of the runs that have overrides, by run id; every other run reads the shipped profile */
    private volatile Map<Long, RunView> views = Map.of();
    /** the stored rows that no longer apply and were logged already */
    private final Set<Stored> reportedIgnored = ConcurrentHashMap.newKeySet();
    /** the runs whose view couldn't be built at the last refresh: they play by the shipped profile until it can */
    private final Set<Long> unbuilt = ConcurrentHashMap.newKeySet();
    private final OverridesReader overrides;
    /** whether {@link #keepOldRunsOn2715} has run against this database */
    private volatile boolean oldRunsKept;
    private final BooleanSupplier sharesLiveDatabase;
    /** why each default run that isn't scheduled yet waits, as last logged */
    private final Map<String, String> notices = new ConcurrentHashMap<>();
    private static final String NO_LONGER_APPLIED = "nothing (it no longer applied)";

    /** One run as the host's list shows it. */
    public record RunStatus(BurningEventRun run, RunPhase phase, Map<Track, Integer> participants) {
    }

    /**
     * A run's settings as last read.
     *
     * @param view    the profile the run plays by: the shipped one with the run's overrides on top
     * @param ignored the stored rows that no longer apply (their key, moment or event is gone, or their value no
     *                longer passes): the run plays as if they weren't there
     */
    public record RunSettings(BurningEventRun run, RunPhase phase, BurningEventData view, List<Stored> ignored) {
    }

    /**
     * One stored setting a save or a fill changed.
     *
     * @param from the value before (the default when the run had no row)
     * @param to   the value after; for a reset, the default it went back to
     */
    public record Written(RunOverrideStore.Scope scope, String key, String from, String to, boolean reset) {
        String line() {
            String what = scope == RunOverrideStore.Scope.RULE ? key
                    : scope.name().toLowerCase(Locale.ROOT) + " " + key;
            return what + " from " + from + " to " + (reset ? "the default " : "") + to;
        }
    }

    /** A run's settings after a fill from a preset, and what the fill changed. */
    public record Filled(RunSettings settings, List<Written> changed) {
    }

    /**
     * A run just scheduled.
     *
     * @param leftOut the rows of the run it took settings from that don't apply to it, so weren't copied
     */
    public record Scheduled(BurningEventRun run, List<Stored> leftOut) {
    }

    private record Copy(int copied, List<Stored> leftOut) {
        String describe(long fromRun) {
            return "took " + copied + " settings from run " + fromRun
                    + (leftOut.isEmpty() ? "" : "; left out, as they no longer apply: " + keys(leftOut));
        }
    }

    /** Reads a run's overrides from its stored rows, as {@link EventSettings#overrides} does. */
    interface OverridesReader {
        RunOverrides read(BurningEventData shipped, BurningEventRun run, List<Stored> rows, List<Stored> ignored);
    }

    /** A run's view and the rows and tracks it was built from, so an unchanged run keeps its view. */
    private record RunView(List<Stored> rows, Set<Track> tracks, BurningEventData view, List<Stored> ignored) {
    }

    /** A service for which every registry world counts as open ({@link RunWorlds#REGISTERED}). */
    public BurningEventService(BurningEventData profile) {
        this(profile, RunWorlds.REGISTERED);
    }

    /** @param worlds which registry worlds a new or changed schedule may include */
    public BurningEventService(BurningEventData profile, RunWorlds.Gate worlds) {
        this(profile, worlds, EventSettings::overrides);
    }

    BurningEventService(BurningEventData profile, RunWorlds.Gate worlds, OverridesReader overrides) {
        this(profile, worlds, overrides, () -> false);
    }

    /** @param sharesLiveDatabase whether this is a test server on the live database, which it never writes */
    BurningEventService(BurningEventData profile, RunWorlds.Gate worlds, BooleanSupplier sharesLiveDatabase) {
        this(profile, worlds, EventSettings::overrides, sharesLiveDatabase);
    }

    private BurningEventService(BurningEventData profile, RunWorlds.Gate worlds, OverridesReader overrides,
                                BooleanSupplier sharesLiveDatabase) {
        this.profile = profile;
        this.worlds = worlds;
        this.overrides = overrides;
        this.sharesLiveDatabase = sharesLiveDatabase;
    }

    /** @return the server's service, with the shipped rule profile and the server's open worlds */
    public static BurningEventService get() {
        BurningEventService service = instance;
        if (service == null) {
            synchronized (BurningEventService.class) {
                service = instance;
                if (service == null) {
                    service = new BurningEventService(BurningEventData.load(), RunWorlds.SERVER, EventSettings::overrides,
                            Server::sharesLiveDatabase);
                    instance = service;
                }
            }
        }
        return service;
    }

    /** @return the shipped profile */
    public BurningEventData profile() {
        return profile;
    }

    /** @return the profile the run plays by: the shipped profile itself when it has no overrides */
    public BurningEventData profile(BurningEventRun run) {
        return profile(run.id());
    }

    /** @return the profile the run plays by; the shipped profile for a run that has no overrides or isn't known */
    public BurningEventData profile(long runId) {
        RunView view = views.get(runId);
        return view == null ? profile : view.view();
    }

    /** @return which registry worlds a new or changed schedule may include */
    public RunWorlds.Gate worlds() {
        return worlds;
    }

    /** @return the host's summary of a track: the rewards a run of it pays and the milestones it withholds */
    public String summary(Track track) {
        return profile.summary(track);
    }

    /** @return the runs as last read, oldest first */
    public List<BurningEventRun> runs() {
        return runs;
    }

    public RunPhase phase(BurningEventRun run, Instant now) {
        return run.phase(now);
    }

    /**
     * Checks a draft with every existing world open:
     * {@link #validate(RunDraft, BurningEventData, Collection, IntPredicate, IntFunction, Instant)}.
     */
    public static void validate(RunDraft draft, BurningEventData profile, Collection<BurningEventRun> others,
                                IntPredicate worldExists, Instant now) throws BurningEventRefusal {
        validate(draft, profile, others, worldExists, worldId -> null, now);
    }

    /**
     * Checks a draft against the rules and the other runs (an edited run is not among them). A world's burning
     * setting is no refusal: while the run holds a leveling track there, the run decides that burn, not the setting.
     *
     * @param worldExists  whether the registry has the world (and it isn't deleted)
     * @param closedReason why an existing world isn't open to a new or changed schedule now; null when it is
     */
    public static void validate(RunDraft draft, BurningEventData profile, Collection<BurningEventRun> others,
                                IntPredicate worldExists, IntFunction<String> closedReason, Instant now)
            throws BurningEventRefusal {
        validate(draft, profile, others, worldExists, closedReason, WorldNames::label, now);
    }

    /** @param worldName the name a refusal calls a world by; null for its number only */
    public static void validate(RunDraft draft, BurningEventData profile, Collection<BurningEventRun> others,
                                IntPredicate worldExists, IntFunction<String> closedReason,
                                IntFunction<String> worldName, Instant now) throws BurningEventRefusal {
        validate(draft, profile, others, worldExists, closedReason, worldName, now, List.of());
    }

    static void validate(RunDraft draft, BurningEventData profile, Collection<BurningEventRun> others,
                         IntPredicate worldExists, IntFunction<String> closedReason,
                         IntFunction<String> worldName, Instant now, List<Stored> pendingRows)
            throws BurningEventRefusal {
        String name = draft.name().trim();
        if (name.isEmpty() || name.length() > MAX_NAME) {
            throw new BurningEventRefusal(Reason.INVALID_NAME, "The name must be 1 to " + MAX_NAME + " characters.")
                    .at(RunDraft.Field.NAME);
        }
        if (draft.worlds().isEmpty()) {
            throw new BurningEventRefusal(Reason.NO_WORLDS, "Pick at least one world.").at(RunDraft.Field.WORLDS);
        }
        if (draft.tracks().isEmpty()) {
            throw new BurningEventRefusal(Reason.NO_TRACKS, "Pick at least one event.").at(RunDraft.Field.TRACKS);
        }
        if (!draft.profileId().equals(profile.id())) {
            throw new BurningEventRefusal(Reason.UNKNOWN_PROFILE, "This server has the rule profile " + profile.id()
                    + ", not " + draft.profileId() + ".").at(RunDraft.Field.PROFILE_ID);
        }
        if (!draft.start().isBefore(draft.end())) {
            throw new BurningEventRefusal(Reason.BAD_CHRONOLOGY, "The end must be after the start.")
                    .at(RunDraft.Field.END);
        }
        if (draft.claimDeadline().isBefore(draft.end()) || draft.equipmentExpiry().isBefore(draft.end())) {
            throw new BurningEventRefusal(Reason.BAD_CHRONOLOGY,
                    "Claims and event equipment must last at least until the end.")
                    .at(draft.claimDeadline().isBefore(draft.end()) ? RunDraft.Field.CLAIM_DEADLINE
                            : RunDraft.Field.EQUIPMENT_EXPIRY);
        }
        if (draft.start().isBefore(now.truncatedTo(ChronoUnit.MINUTES))) {
            throw new BurningEventRefusal(Reason.START_IN_PAST, "The start is in the past.").at(RunDraft.Field.START);
        }
        if (draft.tracks().contains(Track.TERA_BLINK) && !draft.tracks().containsAll(Track.TERA_BLINK.requires())) {
            throw new BurningEventRefusal(Reason.TERA_NEEDS_HYPER,
                    "Tera Blink needs Hyper Burning MAX in the same run.")
                    .at(Track.TERA_BLINK);
        }
        boolean elevenStageItem = isElevenStageItem(profile, pendingRows);
        for (Track track : draft.tracks()) {
            if (track == Track.ITEM_BURNING_PLUS && elevenStageItem) {
                continue;
            }
            if (!profile.available(track)) {
                throw new BurningEventRefusal(Reason.TRACK_UNAVAILABLE, track + " is not available yet: "
                        + String.join("; ", profile.blockers(track)) + ".").at(track);
            }
        }
        checkChallengerWorlds(draft.worlds(), draft.tracks().stream().filter(Track::requiresChallengerWorld)
                .collect(Collectors.toSet()), profile, List.of());
        Set<Integer> unknown = new TreeSet<>();
        Map<Integer, String> closed = new TreeMap<>();
        for (int worldId : draft.worlds()) {
            if (!worldExists.test(worldId)) {
                unknown.add(worldId);
                continue;
            }
            String reason = closedReason.apply(worldId);
            if (reason != null) {
                closed.put(worldId, reason);
            }
        }
        if (!unknown.isEmpty()) {
            throw new BurningEventRefusal(Reason.UNKNOWN_WORLD, "No such world: " + unknown + ".")
                    .inWorld(unknown.iterator().next());
        }
        if (!closed.isEmpty()) {
            List<String> named = new ArrayList<>();
            closed.forEach((worldId, reason) -> named.add(closedWorld(worldId, worldName.apply(worldId), reason)));
            throw new BurningEventRefusal(Reason.WORLD_NOT_OPEN, "Only open worlds can take part in a run; "
                    + String.join(", ", named) + (named.size() == 1 ? " isn't" : " aren't") + " open now.")
                    .inWorld(closed.keySet().iterator().next());
        }
        for (BurningEventRun other : others) {
            for (Track track : draft.tracks()) {
                if (other.overlaps(draft, track)) {
                    BurningEventRefusal refusal = new BurningEventRefusal(Reason.OVERLAP, track + " already runs in "
                            + "one of these worlds then (run " + other.id() + ", " + other.config().name() + ").")
                            .ofRun(other.id()).at(track);
                    draft.worlds().stream().filter(other::includes).findFirst().ifPresent(refusal::inWorld);
                    throw refusal;
                }
            }
        }
    }

    /**
     * Refuses events held in Challenger worlds only when none of the run's worlds is one: Tera Burning (v272's rule),
     * and Item Burning Plus whose world scope is Challenger worlds (its 11 stages unless the run says any world).
     *
     * @param rows the run's settings rows; the scope follows them
     */
    static void checkChallengerWorlds(Set<Integer> worlds, Set<Track> tracks, BurningEventData profile,
                                      List<Stored> rows) throws BurningEventRefusal {
        if (worlds.stream().anyMatch(ChallengerWorld::isChallengerWorld)) {
            return;
        }
        for (Track track : tracks.stream().sorted().toList()) {
            boolean challengerOnly = track.requiresChallengerWorld()
                    || track == Track.ITEM_BURNING_PLUS
                    && itemScope(profile, rows) == EventSettings.WorldScope.CHALLENGER
                    || track == Track.CHALLENGER_PASS
                    && challengerScope(profile, rows) == EventSettings.WorldScope.CHALLENGER;
            if (challengerOnly) {
                throw new BurningEventRefusal(Reason.NEEDS_CHALLENGER_WORLD, RunBurns.title(track) + " is held in "
                        + "Challenger worlds only: pick one among the run's worlds.").at(RunDraft.Field.WORLDS)
                        .at(track);
            }
        }
    }

    /** @return whether the run's Item Burning Plus resolves to 11 stages (which uses v272 client data, not 271.5 TSVs) */
    private static boolean isElevenStageItem(BurningEventData profile, List<Stored> rows) {
        Optional<String> raw = rule(rows, EventSettings.STAGE_PROFILE);
        if (raw.isEmpty()) {
            try {
                raw = profile.optionalRule(EventSettings.STAGE_PROFILE);
            } catch (IllegalStateException e) {
                return false;
            }
        }
        return raw.map(EventSettings.StageProfile.ELEVEN.name()::equals).orElse(false);
    }

    /** @return the worlds the run's Challenger Pass holds; defaults to CHALLENGER unless challenger.world_scope is ANY */
    public static EventSettings.WorldScope challengerScope(BurningEventData profile, List<Stored> rows) {
        Optional<String> scope = rule(rows, EventSettings.CHALLENGER_WORLD_SCOPE);
        if (scope.isPresent()) {
            return EventSettings.WorldScope.valueOf(scope.get());
        }
        return EventSettings.challengerWorldScope(profile);
    }

    /** @return the worlds the run's Item Burning Plus holds by its stored rows: its world scope, else its stages' */
    public static EventSettings.WorldScope itemScope(BurningEventData profile, List<Stored> rows) {
        Optional<String> scope = rule(rows, EventSettings.WORLD_SCOPE);
        if (scope.isPresent()) {
            return EventSettings.WorldScope.valueOf(scope.get());
        }
        return itemStages(profile, rows).map(EventSettings.StageProfile::worlds).orElse(EventSettings.WorldScope.ANY);
    }

    /** @return the stages the run's Item Burning Plus plays by its stored rows; empty when the profile has none */
    public static Optional<EventSettings.StageProfile> itemStages(BurningEventData profile, List<Stored> rows) {
        return rule(rows, EventSettings.STAGE_PROFILE).or(() -> profile.optionalRule(EventSettings.STAGE_PROFILE))
                .map(EventSettings.StageProfile::valueOf);
    }

    private static Optional<String> rule(List<Stored> rows, String key) {
        return rows.stream().filter(r -> r.scope() == RunOverrideStore.Scope.RULE && r.key().equals(key))
                .map(Stored::value).findFirst();
    }

    /** {@link #checkChallengerWorlds} for a run's worlds and events with its stored rows, on the caller's transaction. */
    private void checkChallengerWorlds(Connection con, long runId, RunDraft config) throws BurningEventRefusal,
            SQLException {
        checkChallengerWorlds(config.worlds(), config.tracks(), profile, RunOverrideStore.read(con, runId));
    }

    public static void checkCancel(BurningEventRun run, Instant now) throws BurningEventRefusal {
        if (run.phase(now) != RunPhase.SCHEDULED) {
            throw new BurningEventRefusal(Reason.NOT_CANCELLABLE, "Only a run that hasn't started can be cancelled; "
                    + "end an active run instead.").ofRun(run.id());
        }
    }

    public static void checkEnd(BurningEventRun run, Instant now) throws BurningEventRefusal {
        if (run.phase(now) != RunPhase.ACTIVE) {
            throw new BurningEventRefusal(Reason.NOT_ACTIVE, "Only an active run can be ended.").ofRun(run.id());
        }
    }

    public BurningEventRun schedule(RunDraft draft, Instant now) throws BurningEventRefusal, SQLException {
        return schedule(draft, now, "");
    }

    public BurningEventRun schedule(RunDraft draft, Instant now, String actor)
            throws BurningEventRefusal, SQLException {
        return schedule(draft, now, actor, null);
    }

    public BurningEventRun schedule(RunDraft draft, Instant now, String actor, Long settingsFrom)
            throws BurningEventRefusal, SQLException {
        return scheduleFrom(draft, now, actor, settingsFrom).run();
    }

    public Scheduled scheduleFrom(RunDraft draft, Instant now, String actor, Long settingsFrom)
            throws BurningEventRefusal, SQLException {
        return scheduleFrom(draft, now, actor, settingsFrom, null);
    }

    /**
     * @param settingsFrom the run whose settings the new run starts from, for the events both hold (rows that don't
     *                     validate for the new run are left out); null for the defaults
     * @param preset       the preset ({@link EventPresets}) the new run's settings are filled from first, the copied
     *                     ones then on top; null for none
     * @return the new run and the rows of the copy that were left out
     * @throws BurningEventRefusal UNKNOWN_PRESET as well as the draft's refusals
     */
    public synchronized Scheduled scheduleFrom(RunDraft draft, Instant now, String actor, Long settingsFrom,
                                               String preset) throws BurningEventRefusal, SQLException {
        return scheduleFrom(draft, now, actor, settingsFrom, preset, Map.of());
    }

    /**
     * @param settingsFrom    the run whose settings the new run starts from, for the events both hold (rows that don't
     *                        validate for the new run are left out); null for the defaults
     * @param preset          the preset ({@link EventPresets}) the new run's settings are filled from first, the copied
     *                        ones then on top; null for none
     * @param initialSettings contract-4 rule overrides applied on top of preset and copied settings before world-scope checks
     * @return the new run and the rows of the copy that were left out
     * @throws BurningEventRefusal UNKNOWN_PRESET as well as the draft's refusals
     */
    public synchronized Scheduled scheduleFrom(RunDraft draft, Instant now, String actor, Long settingsFrom,
                                               String preset, Map<String, String> initialSettings)
            throws BurningEventRefusal, SQLException {
        String by = actor(actor);
        keepOldRunsOn2715(now);
        List<Stored> filled = preset == null ? List.of() : EventPresets.overrides(preset, draft.tracks(), profile);
        Map<Track, List<SettingChange>> initialByTrack = groupInitialSettings(draft.tracks(), initialSettings);
        List<Stored> pending = pendingRules(initialSettings, filled);
        try (Connection con = HikariCPDataSource.getConnection()) {
            long id;
            Copy copied = new Copy(0, List.of());
            try {
                List<BurningEventRun> all = BurningEventStore.readAll(con, true);
                recordPhases(con, all, now);
                Map<Integer, WorldRecord> registry = existingWorlds(con);
                validate(draft, profile, all, registry::containsKey, closedReason(registry),
                        registryName(registry), now, pending);
                id = insert(con, draft, filled, by, now);
                if (settingsFrom != null) {
                    copied = copySettings(con, settingsFrom, id, by, now);
                }
                if (!initialByTrack.isEmpty()) {
                    BurningEventRun created = BurningEventStore.read(con, id);
                    for (Track event : draft.tracks().stream().sorted().toList()) {
                        List<SettingChange> changes = initialByTrack.get(event);
                        if (changes != null && !changes.isEmpty()) {
                            List<Stored> rows = RunOverrideStore.read(con, id);
                            write(con, created, RunPhase.SCHEDULED, event, rows, changes, by, now);
                        }
                    }
                }
                checkChallengerWorlds(con, id, draft);
                con.commit();
            } catch (BurningEventRefusal | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            log.info(String.format("[Burning events] %s scheduled run %d: %s, %s in worlds %s, %s to %s", by, id,
                    draft.name(), draft.tracks(), draft.worlds(), draft.start(), draft.end()));
            for (Track track : draft.tracks()) {
                log.info("[Burning events] Run " + id + " " + profile.summary(track));
            }
            if (preset != null) {
                log.info("[Burning events] Run " + id + " was filled from preset " + preset + ": " + keys(filled));
            }
            if (settingsFrom != null) {
                log.info("[Burning events] Run " + id + " " + copied.describe(settingsFrom));
            }
            if (initialSettings != null && !initialSettings.isEmpty()) {
                log.info("[Burning events] Run " + id + " initialSettings applied: " + initialSettings.keySet());
            }
            BurningEventRun scheduledRun = refresh(con, id);
            if (scheduledRun != null && scheduledRun.phase(now).claimsOpen()) {
                refreshEventLists(scheduledRun.config().worlds(), id);
                if (scheduledRun.offers(Track.SHINE_PASS)) {
                    pushShinePass(scheduledRun.config().worlds(), id);
                }
            }
            return new Scheduled(scheduledRun, copied.leftOut());
        }
    }

    private static Map<Track, List<SettingChange>> groupInitialSettings(Set<Track> tracks,
                                                                        Map<String, String> initialSettings)
            throws BurningEventRefusal {
        if (initialSettings == null || initialSettings.isEmpty()) {
            return Map.of();
        }
        Map<Track, List<SettingChange>> grouped = new EnumMap<>(Track.class);
        for (Map.Entry<String, String> entry : initialSettings.entrySet()) {
            String key = entry.getKey();
            Track owner = EventSettings.trackIn(RunOverrideStore.Scope.RULE, key, tracks).orElse(null);
            if (owner == null) {
                throw new BurningEventRefusal(Reason.UNKNOWN_SETTING,
                        EventSettings.label(RunOverrideStore.Scope.RULE, key) + " isn't one of this run's settings.")
                        .about(key);
            }
            grouped.computeIfAbsent(owner, k -> new ArrayList<>())
                    .add(new SettingChange(RunOverrideStore.Scope.RULE, key, entry.getValue(), false));
        }
        return grouped;
    }

    private static List<Stored> pendingRules(Map<String, String> initialSettings, List<Stored> filled) {
        if ((initialSettings == null || initialSettings.isEmpty()) && filled.isEmpty()) {
            return List.of();
        }
        List<Stored> rows = new ArrayList<>();
        if (initialSettings != null) {
            initialSettings.forEach((k, v) -> rows.add(new Stored(0, RunOverrideStore.Scope.RULE, k, v)));
        }
        rows.addAll(filled);
        return rows;
    }

    /**
     * Stores a checked draft and the preset's settings for it, on the caller's transaction. The settings are written as
     * before the start, even for a run that starts this minute: what may change only until the start is set here.
     *
     * @return the new run's id
     */
    private long insert(Connection con, RunDraft draft, List<Stored> filled, String by, Instant now)
            throws BurningEventRefusal, SQLException {
        RunPhase phase = new BurningEventRun(0, draft, null, null, RunPhase.SCHEDULED, 0, by, now).phase(now);
        long id = BurningEventStore.insert(con, draft, phase, by, now);
        BurningEventRun created = BurningEventStore.read(con, id);
        for (Track event : draft.tracks().stream().sorted().toList()) {
            List<SettingChange> changes = fill(event, draft.tracks(), List.of(), filled, true);
            if (!changes.isEmpty()) {
                write(con, created, RunPhase.SCHEDULED, event, List.of(), changes, by, now);
            }
        }
        return id;
    }

    /**
     * Changes a run that hasn't started; a started run may only move its claim and equipment deadlines later.
     */
    public synchronized BurningEventRun edit(long id, long expectedRevision, RunDraft draft, Instant now, String actor)
            throws BurningEventRefusal, SQLException {
        String by = actor(actor);
        BurningEventExpiry.Extended extended = BurningEventExpiry.Extended.NONE;
        Set<Integer> listed = new HashSet<>(draft.worlds());
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                BurningEventRun run = locked(con, id, expectedRevision, now);
                listed.addAll(run.config().worlds());
                if (run.phase(now) == RunPhase.SCHEDULED) {
                    List<BurningEventRun> others = BurningEventStore.readAll(con, true).stream()
                            .filter(r -> r.id() != id).toList();
                    Map<Integer, WorldRecord> registry = existingWorlds(con);
                    validate(draft, profile, others, registry::containsKey, closedReason(registry),
                            registryName(registry), now, RunOverrideStore.read(con, id));
                    checkChallengerWorlds(con, id, draft);
                } else if (!run.phase(now).claimsOpen() || !run.config().onlyExtends(draft)) {
                    throw new BurningEventRefusal(Reason.NOT_EDITABLE, "A started run can only give claims and event "
                            + "equipment more time.").ofRun(id);
                }
                if (!BurningEventStore.update(con, id, expectedRevision, run.config(), draft, by, now)) {
                    throw stale(id, expectedRevision, null);
                }
                if (run.phase(now) != RunPhase.SCHEDULED) {
                    // what the run handed out already gets the extra time with it
                    extended = BurningEventExpiry.extend(con, run, profile, run.config().equipmentExpiry(),
                            draft.equipmentExpiry(), now);
                }
                con.commit();
            } catch (BurningEventRefusal | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            try {
                BurningEventExpiry.publish(extended);
            } catch (RuntimeException e) {
                log.error("[Burning events] Run " + id + "'s longer item expiry is stored but didn't reach every online "
                        + "character; each reads it at its next login", e);
            }
            log.info(String.format("[Burning events] %s edited run %d", by, id));
            BurningEventRun edited = refresh(con, id);
            refreshEventLists(listed, id);
            sendRewardDisplays(listed, id);
            if (edited != null && edited.offers(Track.SHINE_PASS)) {
                pushShinePass(listed, id);
            }
            return edited;
        }
    }

    public synchronized BurningEventRun cancel(long id, long expectedRevision, Instant now, String actor)
            throws BurningEventRefusal, SQLException {
        return settle(id, expectedRevision, now, actor, true);
    }

    /** Ends an active run now: progression and enrollment close, claims stay open until their deadline. */
    public synchronized BurningEventRun end(long id, long expectedRevision, Instant now, String actor)
            throws BurningEventRefusal, SQLException {
        return settle(id, expectedRevision, now, actor, false);
    }

    private BurningEventRun settle(long id, long expectedRevision, Instant now, String actor, boolean cancel)
            throws BurningEventRefusal, SQLException {
        String by = actor(actor);
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                BurningEventRun run = locked(con, id, expectedRevision, now);
                RunPhase phase;
                if (cancel) {
                    checkCancel(run, now);
                    phase = RunPhase.CANCELLED;
                } else {
                    checkEnd(run, now);
                    phase = run.endedEarly(now).phase(now);
                }
                if (!BurningEventStore.settle(con, id, expectedRevision, cancel, phase, by, now)) {
                    throw stale(id, expectedRevision, null);
                }
                con.commit();
            } catch (BurningEventRefusal | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            log.info(String.format("[Burning events] %s %s run %d", by, cancel ? "cancelled" : "ended", id));
            BurningEventRun settled = refresh(con, id);
            // the phase is recorded here, so the minute tick sees no change: the online characters follow now
            try {
                BurningModule.runPhasesChanged(List.of(settled));
            } catch (RuntimeException e) {
                log.error("[Burning events] Run " + id + "'s online characters follow it at their next level up or "
                        + "login", e);
            }
            return settled;
        }
    }

    private BurningEventRun locked(Connection con, long id, long expectedRevision, Instant now)
            throws BurningEventRefusal, SQLException {
        BurningEventRun run = BurningEventStore.lock(con, id);
        if (run == null) {
            throw new BurningEventRefusal(Reason.NOT_FOUND, "There is no run " + id + ".").ofRun(id);
        }
        if (run.revision() != expectedRevision) {
            throw stale(id, expectedRevision, run.revision());
        }
        recordPhases(con, List.of(run), now);
        return run;
    }

    /** @param revision the run's revision now; null when unknown */
    private static BurningEventRefusal stale(long id, long expectedRevision, Long revision) {
        return new BurningEventRefusal(Reason.STALE_REVISION, "Run " + id + " was changed in the meantime: reload it.")
                .ofRun(id).revisions(expectedRevision, revision);
    }

    /** @return the run's settings as last read */
    public RunSettings settings(long runId, Instant now) throws BurningEventRefusal {
        BurningEventRun run = run(runId).orElseThrow(() -> new BurningEventRefusal(Reason.NOT_FOUND,
                "There is no run " + runId + ".").ofRun(runId));
        RunView view = views.get(runId);
        return new RunSettings(run, run.phase(now), view == null ? profile : view.view(),
                view == null ? List.of() : view.ignored());
    }

    /** @return how many of the run's logins took each burning level reward, by its claim key */
    public Map<String, Integer> rewardClaims(long runId) throws SQLException {
        try (Connection con = HikariCPDataSource.getConnection()) {
            Map<String, Integer> res = RewardClaims.counts(con, runId);
            con.rollback();
            return res;
        }
    }

    /** @return how many of the run's settings differ from the defaults (rows that no longer apply don't count) */
    public int changedSettings(long runId) {
        return profile(runId).overrides().size();
    }

    /** @return {@link #changedSettings(long)} as a launcher speaking the contract sees it */
    public int changedSettings(long runId, int contract) {
        RunOverrides own = profile(runId).overrides();
        if (EventRunContract.hasPasses(contract)) {
            return own.size();
        }
        int hiddenRules = (int) EventSettings.all().stream()
                .filter(s -> !EventRunContract.shows(s.track(), contract) && own.rule(s.key()).isPresent())
                .count();
        if (!EventRunContract.editsRewards(contract)) {
            return own.size() - own.rewards().size() - hiddenRules;
        }
        int hiddenRewards = (int) own.rewards().keySet().stream()
                .filter(k -> RunRewards.slotOf(k).isEmpty()).count();
        return own.size() - hiddenRewards - hiddenRules;
    }

    /**
     * Saves changes to one event's settings of a run: all of them or, refused, none. A value equal to the default is
     * stored as no row; a reset of a row that no longer applies removes it. The run's view is replaced after the
     * commit, so its next read uses the new values.
     */
    public synchronized RunSettings saveSettings(long runId, long expectedRevision, Track event,
                                                 List<SettingChange> changes, Instant now, String actor)
            throws BurningEventRefusal, SQLException {
        String by = actor(actor);
        List<Written> changed = new ArrayList<>();
        Collection<Integer> worlds;
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                BurningEventRun run = locked(con, runId, expectedRevision, now);
                List<Stored> rows = RunOverrideStore.read(con, runId);
                changed.addAll(write(con, run, run.phase(now), event, rows, changes, by, now));
                checkChallengerWorlds(con, runId, run.config());
                if (!changed.isEmpty() && !BurningEventStore.touch(con, runId, expectedRevision, by, now)) {
                    throw stale(runId, expectedRevision, null);
                }
                con.commit();
            } catch (BurningEventRefusal | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            for (Written w : changed) {
                log.info(String.format("[Burning events] %s changed run %d's %s", by, runId, w.line()));
            }
            BurningEventRun saved = refresh(con, runId);
            worlds = saved == null ? Set.of() : saved.config().worlds();
        }
        refreshEventLists(worlds, runId);
        sendRewardDisplays(worlds, runId);
        if (event == Track.SHINE_PASS) {
            pushShinePass(worlds, runId);
        }
        missionRuleChanged(changed, worlds, runId);
        return settings(runId, now);
    }

    /** After a commit: online characters of Shine Pass worlds get updated 2886 config and state. */
    private static void pushShinePass(Collection<Integer> worlds, long runId) {
        try {
            ShinePass.worldsChanged(worlds);
        } catch (RuntimeException e) {
            log.error("[Burning events] Run " + runId + "'s online characters sync Shine Pass at their next login", e);
        }
    }

    /** After a commit: the online characters of the run's worlds ask for the Event List again. */
    private static void refreshEventLists(Collection<Integer> worlds, long runId) {
        try {
            RunEntries.refresh(worlds);
        } catch (RuntimeException e) {
            log.error("[Burning events] Run " + runId + "'s online characters ask for the Event List at their next "
                    + "login", e);
        }
    }

    /** After a commit: the online characters of the run's worlds get the rewards it now shows. */
    private static void sendRewardDisplays(Collection<Integer> worlds, long runId) {
        try {
            RewardDisplaySender.worldsChanged(worlds);
        } catch (RuntimeException e) {
            log.error("[Burning events] Run " + runId + "'s online characters see its new rewards at their next "
                    + "channel entry", e);
        }
    }

    /** After a commit that switched the run's Tera Blink mission rule: its online characters follow the new rule. */
    private static void missionRuleChanged(List<Written> changed, Collection<Integer> worlds, long runId) {
        if (changed.stream().noneMatch(w -> w.scope() == RunOverrideStore.Scope.RULE
                && w.key().equals(EventSettings.MISSION_RULE))) {
            return;
        }
        try {
            HyperBlink.missionRuleChanged(worlds);
        } catch (RuntimeException e) {
            log.error("[Burning events] Run " + runId + "'s online characters follow its new mission rule at their "
                    + "next login", e);
        }
    }

    /**
     * Fills a run's settings from a preset ({@link EventPresets}): every event the run holds ends up with the preset's
     * values, its own changes to them (dialogue included) reset, all of it saved or, refused, none. A run that has
     * started keeps the settings that can't change then: a preset that would change one is refused.
     *
     * @return the settings after the fill and every row it changed, resets included
     * @throws BurningEventRefusal UNKNOWN_PRESET, NOT_FOUND, STALE_REVISION, and the refusals of a save
     */
    public synchronized Filled applyPreset(long runId, long expectedRevision, String preset, Instant now,
                                           String actor) throws BurningEventRefusal, SQLException {
        return applyPreset(runId, expectedRevision, preset, now, actor, true);
    }

    /** @param resetRewards whether the run's reward slots go back to their defaults with the rest of its changes */
    public synchronized Filled applyPreset(long runId, long expectedRevision, String preset, Instant now,
                                           String actor, boolean resetRewards)
            throws BurningEventRefusal, SQLException {
        return applyPreset(runId, expectedRevision, preset, now, actor,
                key -> resetRewards);
    }

    /** Resets only the reward slots visible to {@code contract} when {@link EventRunContract#editsRewards(int)}. */
    public synchronized Filled applyPreset(long runId, long expectedRevision, String preset, Instant now,
                                           String actor, int contract)
            throws BurningEventRefusal, SQLException {
        return applyPreset(runId, expectedRevision, preset, now, actor,
                key -> EventRunContract.hasPasses(contract)
                        || EventRunContract.editsRewards(contract) && RunRewards.slotOf(key).isPresent());
    }

    private Filled applyPreset(long runId, long expectedRevision, String preset, Instant now,
                               String actor, Predicate<String> resetReward)
            throws BurningEventRefusal, SQLException {
        String by = actor(actor);
        List<Written> changed = new ArrayList<>();
        Collection<Integer> worlds;
        boolean offersShinePass;
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                BurningEventRun run = locked(con, runId, expectedRevision, now);
                List<Stored> filled = EventPresets.overrides(preset, run.config().tracks(), profile);
                List<Stored> rows = RunOverrideStore.read(con, runId);
                for (Track event : run.config().tracks().stream().sorted().toList()) {
                    List<SettingChange> changes = fill(event, run.config().tracks(), rows, filled, resetReward);
                    if (!changes.isEmpty()) {
                        changed.addAll(write(con, run, run.phase(now), event, rows, changes, by, now));
                    }
                }
                checkChallengerWorlds(con, runId, run.config());
                if (!changed.isEmpty() && !BurningEventStore.touch(con, runId, expectedRevision, by, now)) {
                    throw stale(runId, expectedRevision, null);
                }
                con.commit();
            } catch (BurningEventRefusal | SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            log.info(String.format("[Burning events] %s filled run %d from preset %s", by, runId, preset));
            for (Written w : changed) {
                log.info(String.format("[Burning events] %s changed run %d's %s", by, runId, w.line()));
            }
            BurningEventRun filledRun = refresh(con, runId);
            worlds = filledRun == null ? Set.of() : filledRun.config().worlds();
            offersShinePass = filledRun != null && filledRun.offers(Track.SHINE_PASS);
        }
        refreshEventLists(worlds, runId);
        sendRewardDisplays(worlds, runId);
        if (offersShinePass) {
            pushShinePass(worlds, runId);
        }
        missionRuleChanged(changed, worlds, runId);
        return new Filled(settings(runId, now), List.copyOf(changed));
    }

    /**
     * Once per database: every run that is not over or cancelled and was made before the shipped profile became
     * v272's takes the 271.5 preset's values it doesn't set itself, so it plays as it was made to (an 8-stage Item
     * Burning Plus run keeps its participants' context and claims). The run's own rows stay; the key in
     * {@link DefaultRuns#TABLE} records that it ran, in the same transaction, so it never repeats.
     *
     * @return the runs it filled
     */
    public synchronized List<Long> keepOldRunsOn2715(Instant now) throws SQLException {
        if (oldRunsKept || sharesLiveDatabase.getAsBoolean()) {
            return List.of();
        }
        List<Long> filled = new ArrayList<>();
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                if (DefaultRuns.recorded(con, EventPresets.UPGRADE_KEY)) {
                    con.rollback();
                    oldRunsKept = true;
                    return List.of();
                }
                for (BurningEventRun run : BurningEventStore.readAll(con, true)) {
                    RunPhase phase = run.phase(now);
                    if (phase == RunPhase.ENDED || phase == RunPhase.CANCELLED) {
                        continue;
                    }
                    List<Stored> own = RunOverrideStore.read(con, run.id());
                    int written = 0;
                    for (Stored row : EventPresets.overrides(EventPresets.OLD_RUNS, run.config().tracks(), profile)) {
                        boolean set = own.stream().anyMatch(r -> r.scope() == row.scope() && r.key().equals(row.key()));
                        if (!set) {
                            RunOverrideStore.put(con, run.id(), row.scope(), row.key(), row.value(), DEFAULT_ACTOR,
                                    now);
                            written++;
                        }
                    }
                    if (written > 0) {
                        filled.add(run.id());
                    }
                }
                DefaultRuns.record(con, EventPresets.UPGRADE_KEY, null, now);
                con.commit();
            } catch (BurningEventRefusal e) {
                con.rollback();
                throw new IllegalStateException("The shipped presets have no " + EventPresets.OLD_RUNS, e);
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            oldRunsKept = true;
            if (!filled.isEmpty()) {
                log.info("[Burning events] Runs " + filled + " were made before the v272 settings and keep the "
                        + EventPresets.OLD_RUNS + " preset's values");
            }
            refresh(con, 0);
        }
        return filled;
    }

    /**
     * @param held the run's events
     * @return the changes that make one event's stored rows the preset's: its values set, every other row reset
     */
    private static List<SettingChange> fill(Track event, Set<Track> held, List<Stored> rows, List<Stored> filled,
                                            boolean resetRewards) {
        return fill(event, held, rows, filled, key -> resetRewards);
    }

    private static List<SettingChange> fill(Track event, Set<Track> held, List<Stored> rows, List<Stored> filled,
                                            Predicate<String> resetReward) {
        List<SettingChange> res = new ArrayList<>();
        for (Stored row : filled) {
            boolean already = rows.stream().anyMatch(r -> r.scope() == row.scope() && r.key().equals(row.key())
                    && r.value().equals(row.value()));
            if (EventSettings.trackIn(row.scope(), row.key(), held).orElse(null) == event && !already) {
                res.add(new SettingChange(row.scope(), row.key(), row.value(), false));
            }
        }
        for (Stored row : rows) {
            boolean ofEvent = EventSettings.trackIn(row.scope(), row.key(), held).orElse(null) == event;
            boolean kept = filled.stream().anyMatch(f -> f.scope() == row.scope() && f.key().equals(row.key()));
            if (ofEvent && !kept && (row.scope() != RunOverrideStore.Scope.REWARD || resetReward.test(row.key()))) {
                res.add(new SettingChange(row.scope(), row.key(), null, true));
            }
        }
        return res;
    }

    /**
     * Writes one event's checked changes to the run's stored rows, on the caller's transaction. A value equal to the
     * default is stored as no row; a reset of a row that no longer applies removes it.
     *
     * @return what changed
     */
    private List<Written> write(Connection con, BurningEventRun run, RunPhase phase, Track event, List<Stored> rows,
                                List<SettingChange> changes, String by, Instant now)
            throws BurningEventRefusal, SQLException {
        long runId = run.id();
        List<Written> changed = new ArrayList<>();
        EventSettings.checkOnce(run, event, changes);
        List<Stored> ignored = new ArrayList<>();
        RunOverrides current = overrides.read(profile, run, rows, ignored);
        List<SettingChange> checked = new ArrayList<>();
        List<Stored> gone = new ArrayList<>();
        for (SettingChange c : changes) {
            Stored row = stored(rows, c);
            if (c.reset() && row == null) {
                continue;
            }
            if (c.reset() && ignored.contains(row)) {
                gone.add(row);
            } else {
                checked.add(c);
            }
        }
        if (gone.isEmpty() || !checked.isEmpty()) {
            EventSettings.validate(profile, run, phase, event, current, checked);
        } else {
            EventSettings.checkLive(run, phase);
        }
        for (Stored row : gone) {
            RunOverrideStore.remove(con, runId, row.scope(), row.key());
            changed.add(new Written(row.scope(), row.key(), row.value(), NO_LONGER_APPLIED, false));
        }
        for (SettingChange c : checked) {
            Stored row = stored(rows, c);
            String shipped = EventSettings.defaultValue(profile, c.scope(), c.key());
            String before = row == null ? shipped : row.value();
            String value = c.reset() ? null : EventSettings.stored(c.scope(), c.key(), c.value());
            if (value == null || EventSettings.isDefault(profile, c.scope(), c.key(), value)) {
                if (row != null) {
                    RunOverrideStore.remove(con, runId, c.scope(), c.key());
                    changed.add(new Written(c.scope(), c.key(), before, shipped, true));
                }
            } else if (row == null || !row.value().equals(value)) {
                RunOverrideStore.put(con, runId, c.scope(), c.key(), value, by, now);
                changed.add(new Written(c.scope(), c.key(), before, value, false));
            }
        }
        return changed;
    }

    /** @return the stored row the change is about, or null */
    private static Stored stored(List<Stored> rows, SettingChange change) {
        return rows.stream().filter(r -> r.scope() == change.scope() && r.key().equals(change.key())).findFirst()
                .orElse(null);
    }

    /**
     * Copies a run's settings into a new run inside its create's transaction: the rows of the events both runs hold
     * that validate for the new run. @return what was copied and left out, for the log
     */
    private Copy copySettings(Connection con, long fromRun, long toRun, String by, Instant now)
            throws BurningEventRefusal, SQLException {
        BurningEventRun from = BurningEventStore.read(con, fromRun);
        if (from == null) {
            throw new BurningEventRefusal(Reason.NOT_FOUND, "There is no run " + fromRun + " to take the settings "
                    + "from.").ofRun(fromRun);
        }
        BurningEventRun to = BurningEventStore.read(con, toRun);
        List<Stored> rows = RunOverrideStore.read(con, fromRun).stream()
                .filter(r -> EventSettings.trackIn(r.scope(), r.key(), from.config().tracks()).isPresent()
                        && EventSettings.trackIn(r.scope(), r.key(), to.config().tracks()).isPresent())
                .toList();
        List<Stored> dropped = new ArrayList<>();
        overrides.read(profile, to, rows, dropped);
        int copied = 0;
        for (Stored row : rows) {
            if (!dropped.contains(row)) {
                RunOverrideStore.put(con, toRun, row.scope(), row.key(), row.value(), by, now);
                copied++;
            }
        }
        return new Copy(copied, List.copyOf(dropped));
    }

    private static List<String> keys(List<Stored> rows) {
        return rows.stream().map(r -> r.scope() + " " + r.key()).toList();
    }

    /** Schedules every default run not scheduled before ({@link DefaultRuns}); a test server on the live database none. */
    public void seedDefaults(Instant now) throws SQLException {
        if (sharesLiveDatabase.getAsBoolean()) {
            return;
        }
        for (DefaultRuns.DefaultRun d : DefaultRuns.all()) {
            seedDefault(d, now);
        }
    }

    /**
     * Schedules the default run once, in its worlds that are in the registry and open now (and have its requirement
     * on), from its start or the next minute when that has passed. The run it replaces is cancelled in the same
     * transaction when nobody took part in it; a run someone took part in is kept, and the default waits while that run
     * is still to come or active (once ended early, its claims stay open beside the default). A default that has ended
     * is recorded without a run. A default no world can take now, one waiting for its run, or one refused is tried
     * again later, unrecorded, and logged once for each reason.
     *
     * @return the run it scheduled
     */
    synchronized Optional<BurningEventRun> seedDefault(DefaultRuns.DefaultRun d, Instant now) throws SQLException {
        Long id = null;
        BurningEventRun replaced = null;
        Set<Integer> leftOut = new TreeSet<>();
        try (Connection con = HikariCPDataSource.getConnection()) {
            try {
                List<BurningEventRun> all = BurningEventStore.readAll(con, true);
                if (DefaultRuns.recorded(con, d.key())) {
                    con.rollback();
                    return Optional.empty();
                }
                Instant start = d.start().isBefore(now) ? now.truncatedTo(ChronoUnit.MINUTES).plus(1, ChronoUnit.MINUTES)
                        : d.start();
                BurningEventRun old = d.replaces() == null ? null : replaceable(con, d.replaces(), all, now);
                boolean participants = old != null && BurningEventStore.hasParticipants(con, old.id());
                if (participants && old.phase(now) != RunPhase.CLAIM_ONLY) {
                    con.rollback();
                    notice(d, "run " + old.id() + " (" + old.config().name() + "), which it replaces, has "
                            + "participants, so it stays and the default waits for it to end or be cancelled", true);
                    return Optional.empty();
                }
                BurningEventRun cancelled = participants ? null : old;
                if (start.isBefore(d.end())) {
                    recordPhases(con, all, now);
                    Map<Integer, WorldRecord> registry = existingWorlds(con);
                    IntFunction<String> closed = closedReason(registry);
                    Set<Integer> worlds = new TreeSet<>();
                    for (int worldId : registry.keySet()) {
                        if (d.takes(worldId) && closed.apply(worldId) == null) {
                            worlds.add(worldId);
                        }
                    }
                    d.worlds().stream().filter(w -> !worlds.contains(w)).forEach(leftOut::add);
                    if (worlds.isEmpty()) {
                        con.rollback();
                        notice(d, "it waits for a world that can take it"
                                + (leftOut.isEmpty() ? "" : "; not open now: " + leftOut), false);
                        return Optional.empty();
                    }
                    if (cancelled != null) {
                        if (!BurningEventStore.settle(con, cancelled.id(), cancelled.revision(), true,
                                RunPhase.CANCELLED, DEFAULT_ACTOR, now)) {
                            throw new SQLException("Run " + cancelled.id() + " changed while it was being replaced");
                        }
                        replaced = cancelled;
                    }
                    long oldId = cancelled == null ? 0 : cancelled.id();
                    List<BurningEventRun> others = all.stream().filter(r -> r.id() != oldId).toList();
                    RunDraft draft = RunDraft.of(d.name(), worlds, d.tracks(), start, d.end(), profile.id());
                    validate(draft, profile, others, registry::containsKey, closed, registryName(registry), now);
                    id = insert(con, draft, EventPresets.overrides(d.preset(), d.tracks(), profile), DEFAULT_ACTOR,
                            now);
                    checkChallengerWorlds(con, id, draft);
                }
                DefaultRuns.record(con, d.key(), id, now);
                con.commit();
            } catch (BurningEventRefusal e) {
                con.rollback();
                notice(d, "it can't be scheduled: " + e.getMessage(), true);
                return Optional.empty();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            notices.remove(d.key());
            if (id == null) {
                log.info("[Burning events] The default run " + d.key() + " was left out: it has ended.");
                return Optional.empty();
            }
            BurningEventRun run = refresh(con, id);
            if (replaced != null) {
                log.info(String.format("[Burning events] Cancelled run %d (%s): the default run %s takes its place",
                        replaced.id(), replaced.config().name(), d.key()));
            }
            log.info(String.format("[Burning events] Scheduled the default run %d: %s, %s in worlds %s, %s to %s", id,
                    d.name(), d.tracks(), run.config().worlds(), run.config().start(), run.config().end()));
            if (!leftOut.isEmpty()) {
                log.warn("[Burning events] The default run " + id + " leaves out worlds " + leftOut
                        + ": not in the registry or not open now");
            }
            return Optional.of(run);
        }
    }

    /** Logs why the default run isn't scheduled now, once while the reason stays the same. */
    private void notice(DefaultRuns.DefaultRun d, String why, boolean error) {
        if (!why.equals(notices.put(d.key(), why))) {
            String line = "[Burning events] The default run " + d.key() + " isn't scheduled now: " + why;
            if (error) {
                log.error(line);
            } else {
                log.info(line);
            }
        }
    }

    /**
     * @return the run the default with that key was recorded with, while it is neither over nor cancelled; null when
     * there is none
     */
    private static BurningEventRun replaceable(Connection con, String key, List<BurningEventRun> all, Instant now)
            throws SQLException {
        Optional<Long> runId = DefaultRuns.runOf(con, key);
        if (runId.isEmpty()) {
            return null;
        }
        return all.stream().filter(r -> r.id() == runId.get())
                .filter(r -> r.phase(now) != RunPhase.CANCELLED && r.phase(now) != RunPhase.ENDED)
                .findFirst().orElse(null);
    }

    /** Records the phase every run is in now and reloads the runs; a test server on the live database only reloads. */
    public synchronized void reconcile(Instant now) throws SQLException {
        try (Connection con = HikariCPDataSource.getConnection()) {
            if (sharesLiveDatabase.getAsBoolean()) {
                refresh(con, 0);
                return;
            }
            try {
                recordPhases(con, BurningEventStore.readAll(con, true), now);
                con.commit();
            } catch (SQLException | RuntimeException e) {
                con.rollback();
                throw e;
            }
            refresh(con, 0);
        }
    }

    private static void recordPhases(Connection con, List<BurningEventRun> all, Instant now) throws SQLException {
        for (BurningEventRun run : all) {
            RunPhase phase = run.phase(now);
            if (phase != run.recordedPhase() && BurningEventStore.recordPhase(con, run.id(), run.recordedPhase(), phase,
                    now)) {
                log.info(String.format("[Burning events] Run %d (%s) is now %s", run.id(), run.config().name(), phase));
            }
        }
    }

    /** Reloads the runs after the caller's commit. @return the run with that id, or null */
    private BurningEventRun refresh(Connection con, long id) throws SQLException {
        List<BurningEventRun> all = BurningEventStore.readAll(con, false);
        Map<Long, List<Stored>> stored = RunOverrideStore.readAll(con);
        con.rollback();
        views = views(all, stored);
        runs = all;
        return all.stream().filter(r -> r.id() == id).findFirst().orElse(null);
    }

    /** @return the views of the runs that have overrides; a run whose rows and tracks are unchanged keeps its view */
    private Map<Long, RunView> views(List<BurningEventRun> all, Map<Long, List<Stored>> stored) {
        Map<Long, RunView> before = views;
        Map<Long, RunView> res = new HashMap<>();
        for (BurningEventRun run : all) {
            List<Stored> rows = stored.getOrDefault(run.id(), List.of());
            if (rows.isEmpty()) {
                continue;
            }
            RunView old = before.get(run.id());
            if (old != null && old.rows().equals(rows) && old.tracks().equals(run.config().tracks())) {
                res.put(run.id(), old);
                continue;
            }
            List<Stored> ignored = new ArrayList<>();
            BurningEventData view;
            try {
                view = profile.with(overrides.read(profile, run, rows, ignored));
            } catch (RuntimeException e) {
                // the last good view stays, built from its own rows, so the next refresh tries again
                if (unbuilt.add(run.id())) {
                    log.error("[Burning events] Run " + run.id() + "'s settings can't be read now; it plays by "
                            + (old == null ? "the defaults" : "its last settings") + " until they can", e);
                }
                if (old != null) {
                    res.put(run.id(), old);
                }
                continue;
            }
            if (unbuilt.remove(run.id())) {
                log.info("[Burning events] Run " + run.id() + "'s settings could be read again");
            }
            for (Stored row : ignored) {
                if (reportedIgnored.add(row)) {
                    log.warn(String.format("[Burning events] Run %d's setting %s %s = %s no longer applies; the run "
                            + "plays by the default", run.id(), row.scope(), row.key(), row.value()));
                }
            }
            res.put(run.id(), new RunView(List.copyOf(rows), run.config().tracks(), view, List.copyOf(ignored)));
        }
        return Map.copyOf(res);
    }

    /** @return the registry's worlds that aren't deleted, by id */
    private static Map<Integer, WorldRecord> existingWorlds(Connection con) throws SQLException {
        Map<Integer, WorldRecord> res = new TreeMap<>();
        for (WorldRecord record : WorldRegistryStore.readAll(con).values()) {
            if (!record.deleted()) {
                res.put(record.worldId(), record);
            }
        }
        return res;
    }

    private static IntFunction<String> registryName(Map<Integer, WorldRecord> registry) {
        return worldId -> registry.containsKey(worldId) ? registry.get(worldId).name() : WorldNames.label(worldId);
    }

    private IntFunction<String> closedReason(Map<Integer, WorldRecord> registry) {
        return worldId -> worlds.closedReason(registry.get(worldId));
    }

    /** @return the closed world as the host knows it, e.g. "Kronos (world 45, not launched)" */
    private static String closedWorld(int worldId, String label, String reason) {
        String why = closedText(reason);
        return label == null ? "world " + worldId + " (" + why + ")" : label + " (world " + worldId + ", " + why + ")";
    }

    /** @return a closed reason (a {@link WorldRules.Shown} name or {@link RunWorlds#NO_PROFILE}) in words */
    private static String closedText(String reason) {
        return reason.equals(RunWorlds.NO_PROFILE) ? "no game settings yet"
                : reason.toLowerCase(Locale.ROOT).replace('_', ' ');
    }

    static String actor(String actor) {
        String by = actor == null ? "" : actor;
        return by.substring(0, Math.min(by.length(), MAX_ACTOR));
    }

    /**
     * The world's run of the track, whoever asks: the active one, else the one taking claims that ended last. Player
     * actions don't use it: progression goes to {@link #active}, claims to the run the character holds ({@link #held}),
     * since a run scheduled right after another is active while the earlier one still takes its claims.
     */
    public Optional<EventContext> context(Char chr, Track track, Instant at) {
        if (chr == null || chr.getAccount() == null) {
            return Optional.empty();
        }
        return context(chr.getUserId(), chr.getId(), chr.getAccount().getWorldId(), track, at);
    }

    /** {@link #context(Char, Track, Instant)} by ids. */
    public Optional<EventContext> context(int userId, int characterId, int worldId, Track track, Instant at) {
        return open(worldId, track, at)
                .max(Comparator.comparing((BurningEventRun r) -> r.phase(at) == RunPhase.ACTIVE)
                        .thenComparing(BurningEventRun::progressionEnd))
                .map(r -> new EventContext(r, profile(r), track, userId, characterId, worldId, at));
    }

    /**
     * @return the run of the track open for progression in the character's world (at most one: runs of a track never
     * overlap there): enrollment, the burn, Tera Blink and new boss evidence go to it
     */
    public Optional<EventContext> active(Char chr, Track track, Instant at) {
        if (chr == null || chr.getAccount() == null) {
            return Optional.empty();
        }
        return active(chr.getUserId(), chr.getId(), chr.getAccount().getWorldId(), track, at);
    }

    /** {@link #active(Char, Track, Instant)} by ids. */
    public Optional<EventContext> active(int userId, int characterId, int worldId, Track track, Instant at) {
        return activeIn(worldId, track, at)
                .map(r -> new EventContext(r, profile(r), track, userId, characterId, worldId, at));
    }

    /**
     * @return the runs of the track in the character's world whose claims are open and in which the character holds a
     * stake (its Hyper or Beyond designation, its Item Burning participation), the latest first: its claims, stages,
     * keys and equipment belong to these runs, whichever run is active now
     */
    public List<EventContext> held(Char chr, Track track, Instant at) {
        if (chr == null || chr.getAccount() == null || chr.getId() <= 0) {
            return List.of();
        }
        int worldId = chr.getAccount().getWorldId();
        return open(worldId, track, at).filter(r -> holds(chr, r, track))
                .sorted(Comparator.comparing(BurningEventRun::progressionEnd).reversed())
                .map(r -> new EventContext(r, profile(r), track, chr.getUserId(), chr.getId(), worldId, at))
                .toList();
    }

    /** @return the run the character holds a stake in (the latest), else the active run */
    public Optional<EventContext> own(Char chr, Track track, Instant at) {
        List<EventContext> held = held(chr, track, at);
        return held.isEmpty() ? active(chr, track, at) : Optional.of(held.get(0));
    }

    /** @return the world's run of the track open for progression (ACTIVE) at that instant, whoever asks */
    public Optional<BurningEventRun> activeIn(int worldId, Track track, Instant at) {
        return open(worldId, track, at).filter(r -> r.phase(at).progressionOpen())
                .max(Comparator.comparing(BurningEventRun::progressionEnd));
    }

    /**
     * @return the world's run of the track whose claims are open at that instant: the active one, else the one that
     * ended last; what a list of the world's events shows. Not Item Burning Plus's 11-stage runs ({@link #itemRunIn}).
     */
    public Optional<BurningEventRun> openIn(int worldId, Track track, Instant at) {
        return open(worldId, track, at).max(Comparator.comparing((BurningEventRun r) -> r.phase(at) == RunPhase.ACTIVE)
                .thenComparing(BurningEventRun::progressionEnd));
    }

    /**
     * @return the world's run of Item Burning Plus whose claims are open at that instant, whatever its stages: the
     * active one, else the one that ended last. Its stage profile says which Item Burning Plus the world plays.
     */
    public Optional<BurningEventRun> itemRunIn(int worldId, Instant at) {
        return runs.stream().filter(r -> r.includes(worldId) && r.offers(Track.ITEM_BURNING_PLUS)
                        && r.config().profileId().equals(profile.id()) && r.phase(at).claimsOpen())
                .max(Comparator.comparing((BurningEventRun r) -> r.phase(at) == RunPhase.ACTIVE)
                        .thenComparing(BurningEventRun::progressionEnd));
    }

    /** @return the run with that id as last read */
    public Optional<BurningEventRun> run(long id) {
        return runs.stream().filter(r -> r.id() == id).findFirst();
    }

    /**
     * @return the world's runs of the track whose claims are open, under this server's profile. A run's 11-stage Item
     * Burning Plus isn't among them: it governs v272's own 11 stages there instead ({@link #itemRunIn}).
     */
    private Stream<BurningEventRun> open(int worldId, Track track, Instant at) {
        if (!profile.available(track)) {
            return Stream.empty();
        }
        return runs.stream().filter(r -> r.includes(worldId) && r.offers(track)
                && r.config().profileId().equals(profile.id()) && r.phase(at).claimsOpen()
                && (track != Track.ITEM_BURNING_PLUS
                || EventSettings.stageProfile(profile(r)) == EventSettings.StageProfile.EIGHT));
    }

    /** @return whether the character holds a stake in the run's track (Tera Blink has none of its own) */
    private static boolean holds(Char chr, BurningEventRun run, Track track) {
        return switch (track) {
            case HYPER_MAX, BEYOND, TERA_BURNING, ITEM_BURNING_PLUS -> chr.getBurningEvents()
                    .enrollment(run.id(), track).filter(e -> e.characterId() == chr.getId()).isPresent();
            case TERA_BLINK, CHALLENGER_PASS, BURNING_EXPRESS, SHINE_PASS -> false;
        };
    }

    /** @return each run's enrolled logins per track */
    public Map<Long, Map<Track, Integer>> participants() throws SQLException {
        try (Connection con = HikariCPDataSource.getConnection()) {
            Map<Long, Map<Track, Integer>> res = BurningEventStore.participantCounts(con);
            con.rollback();
            return res;
        }
    }

    /** @return every run with its phase now and its participants, for the host's list; changes nothing */
    public List<RunStatus> status(Instant now) throws SQLException {
        Map<Long, Map<Track, Integer>> counts = participants();
        return runs.stream().map(r -> new RunStatus(r, r.phase(now), counts.getOrDefault(r.id(), Map.of()))).toList();
    }
}
