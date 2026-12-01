package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.HeroicItemReward;
import net.swordie.ms.client.character.SwordieCoinRewards;
import net.swordie.ms.client.character.challenger.ChallengerMissions;
import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.events.EventBossEncounters.Difficulty;
import net.swordie.ms.client.character.events.EventBossEncounters.Encounter;
import net.swordie.ms.client.character.events.ItemBurningEquipment.Extra;
import net.swordie.ms.client.character.events.ItemBurningEquipment.Refused;
import net.swordie.ms.client.character.events.ItemBurningEquipment.StageExtra;
import net.swordie.ms.client.character.events.ItemBurningProgress.Participation;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.RunRewards;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.IntFunction;
import java.util.function.LongFunction;
import java.util.function.Supplier;

/**
 * Item Burning Plus missions: boss evidence, weekly Challenge Crests and stage claims.
 * <p>
 * A boss proof is one solo clear of one fight by the run's enrolled character (the only one who fought, was credited
 * or held the instance, in no party of two or more), recorded at the kill whatever the world's boss cooldown setting,
 * practice included; it counts for every stage that names that boss at the same or a lower difficulty, earlier or
 * later stages alike, and only in its own run. Crests are credited per character and week
 * (weeks start at the profile's {@code item.crest_week_start}): the week's credit is its highest single boss value, and
 * a clear pays only the part above what the week already credited. The balance (credited minus spent) survives the
 * weekly rollover; stages 5-8 spend their crests when claimed. A claim checks the stage's level, boss and crests, and
 * commits the crests, the first stages' Challenger Keys and the equipment upgrade in one transaction.
 */
public final class ItemBurningMissions {
    private static final Logger log = LogManager.getLogger(ItemBurningMissions.class);

    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String CLEAR = "clear:";
    private static final String TARGET_SEPARATOR = ";";
    private static final String VALUE_SEPARATOR = ":";
    private static final String BOSS_SEPARATOR = "/";
    private static final String LEVEL = "level";
    private static final String BOSS = "boss";
    private static final String CREST = "crest";
    static final String WEEK_START_RULE = BurningEventData.WEEK_START_RULE;
    static final String KEY_ITEM_RULE = "item.key_item";
    static final String KEYS_PER_STAGE_RULE = "item.keys_per_stage";
    static final String KEY_STAGES_RULE = "item.key_stages";
    static final String ITEM_KEY_SLOT = "item:key";
    static final String CREST_RECORD_RULE = "item.crest_record";
    static final String CREST_KEY_RULE = "item.crest_key";

    /** how often a boss clear is tried before it is only logged, and how long apart */
    static final int RECORD_ATTEMPTS = 3;
    private static final long RECORD_RETRY_SECONDS = 30;

    private static final ItemBurningMissions SERVER = new ItemBurningMissions(HikariCPDataSource::getConnection,
            ItemBurningEquipment.NO_FAULTS, Instant::now, runId -> BurningEventService.get().profile(runId),
            BurningEventExpiry::online,
            r -> EventManager.addEvent(r, RECORD_RETRY_SECONDS, TimeUnit.SECONDS));

    private final EconomicTransaction.Connections connections;
    private final EconomicTransaction transactions;
    private final ItemBurningEquipment equipment;
    private final ItemBurningEquipment.Faults faults;
    private final Supplier<Instant> clock;
    private final LongFunction<BurningEventData> runProfiles;
    private final IntFunction<Char> characters;
    private final Consumer<Runnable> later;

    /** A stage's objective: the level, the solo boss (or none) and the crests it spends. */
    public record Target(int level, String boss, Difficulty difficulty, int crests) {
        public boolean needsBoss() {
            return boss != null;
        }
    }

    /** One boss and difficulty's weekly crest value. */
    record CrestValue(String boss, Difficulty difficulty, int crests) {
    }

    /** When a crest week starts: the day, the time and the zone the profile names. */
    record WeekStart(DayOfWeek day, LocalTime time, ZoneId zone) {
        /** @return the start of the week the instant falls in */
        Instant of(Instant at) {
            ZonedDateTime local = at.atZone(zone);
            ZonedDateTime start = local.with(TemporalAdjusters.previousOrSame(day)).with(time);
            if (start.isAfter(local)) {
                start = start.minusWeeks(1);
            }
            return start.toInstant();
        }
    }

    /** the fight an instance's boss kill ends, one id per instance so the fight's second monster counts once */
    private static final Map<Instance, String> ENCOUNTERS = Collections.synchronizedMap(new WeakHashMap<>());

    /** What a recorded clear changed. */
    private record Recorded(int crests, int awarded) {
    }

    ItemBurningMissions(EconomicTransaction.Connections connections, ItemBurningEquipment.Faults faults,
                        Supplier<Instant> clock, Supplier<BurningEventData> profiles, IntFunction<Char> characters) {
        this(connections, faults, clock, profiles, characters, Runnable::run);
    }

    /** @param later runs a retry of a boss clear some time later */
    ItemBurningMissions(EconomicTransaction.Connections connections, ItemBurningEquipment.Faults faults,
                        Supplier<Instant> clock, Supplier<BurningEventData> profiles, IntFunction<Char> characters,
                        Consumer<Runnable> later) {
        this(connections, faults, clock, (LongFunction<BurningEventData>) runId -> profiles.get(), characters, later);
    }

    /** @param runProfiles the profile a run plays by, by run id */
    private ItemBurningMissions(EconomicTransaction.Connections connections, ItemBurningEquipment.Faults faults,
                                Supplier<Instant> clock, LongFunction<BurningEventData> runProfiles,
                                IntFunction<Char> characters, Consumer<Runnable> later) {
        this.later = later;
        this.connections = connections;
        this.transactions = new EconomicTransaction(connections);
        this.equipment = new ItemBurningEquipment(connections, faults, clock, runProfiles);
        this.faults = faults;
        this.clock = clock;
        this.runProfiles = runProfiles;
        this.characters = characters;
    }

    /**
     * A monster died to a kill in this field: when it ends a fight the event counts and one character fought it alone
     * (the only one who did damage, was credited or held the instance, in no party of two or more), that character's
     * clear is taken as evidence.
     */
    public static void onMobKilled(Field field, Mob mob) {
        if (field == null || mob == null || EventBossEncounters.of(mob.getTemplateId()) == null) {
            return;
        }
        Instance instance = field.getInstance();
        Set<Char> fighters = new LinkedHashSet<>();
        mob.getDamageDone().forEach((chr, damage) -> {
            if (chr != null && damage != null && damage > 0) {
                fighters.add(chr);
            }
        });
        fighters.addAll(SwordieCoinRewards.creditedInField(mob));
        Set<Integer> ids = new LinkedHashSet<>();
        fighters.forEach(chr -> ids.add(chr.getId()));
        if (instance != null) {
            ids.addAll(instance.getCharIds());
            instance.getChars().forEach(chr -> ids.add(chr.getId()));
        }
        if (fighters.size() != 1 || ids.size() != 1) {
            return;
        }
        Char chr = fighters.iterator().next();
        if (!ChallengerMissions.isAlone(chr)) {
            return;
        }
        boolean practice = chr.isBossPractice() || instance != null && instance.wasBossPracticeParticipant(chr.getId());
        String encounterId = instance == null ? UUID.randomUUID().toString()
                : ENCOUNTERS.computeIfAbsent(instance, i -> UUID.randomUUID().toString());
        onBossKill(chr, mob.getTemplateId(), encounterId, practice);
    }

    /**
     * The character cleared, alone, the fight this monster's death ends: its evidence for every run it takes part in.
     * Nothing here holds the fight up: a record that can't be confirmed is tried again a few times later (the proof's
     * key makes a repeat change nothing), then logged in full for an admin to replay. The difficulty is the monster's,
     * as each difficulty ends with its own monster ({@link EventBossEncounters}).
     *
     * @param encounterId the fight, the same for every monster whose death ends it
     */
    public static void onBossKill(Char chr, int mobTemplateId, String encounterId, boolean practice) {
        if (chr == null || chr.getItemBurning() == null) {
            return;
        }
        for (EventBossClear clear : evidence(BurningEventService.get(), mobTemplateId, encounterId,
                ServerFeatures.worldIdOf(chr), chr, practice, Instant.now())) {
            SERVER.recordWithRetries(clear, 1);
        }
    }

    /**
     * @return one clear per run the character takes part in that is active in the fight's world: a fight counts only
     * for the run open for progression, never for an earlier run still taking its claims
     */
    static List<EventBossClear> evidence(BurningEventService service, int templateId, String encounterId, int worldId,
                                         Char chr, boolean practice, Instant at) {
        Encounter encounter = EventBossEncounters.of(templateId);
        if (encounter == null || encounterId == null) {
            return List.of();
        }
        List<EventBossClear> res = new ArrayList<>();
        for (Participation p : chr.getItemBurning().participations()) {
            boolean active = service.run(p.runId()).filter(r -> r.includes(worldId)
                    && r.offers(Track.ITEM_BURNING_PLUS) && r.phase(at).progressionOpen()).isPresent();
            if (active) {
                res.add(new EventBossClear(p.runId(), encounterId, at, worldId, encounter, Set.of(chr.getId()),
                        chr.getId(), practice));
            }
        }
        return res;
    }

    /** Records the clear; one that can't be confirmed is tried again later, then logged in full. */
    void recordWithRetries(EventBossClear clear, int attempt) {
        ActionResult result;
        try {
            result = recordNow(clear);
        } catch (RuntimeException e) {
            log.error("[Burning events] Item Burning clear " + clear + " failed", e);
            result = ActionResult.RETRY;
        }
        if (result != ActionResult.RETRY) {
            return;
        }
        if (attempt < RECORD_ATTEMPTS) {
            log.warn(String.format("[Burning events] Item Burning clear %s could not be confirmed (attempt %d of %d); "
                    + "trying again later", clear, attempt, RECORD_ATTEMPTS));
            later.accept(() -> recordWithRetries(clear, attempt + 1));
        } else {
            log.error(String.format("[Burning events] Item Burning clear %s could not be recorded after %d attempts; "
                    + "recording it again later counts it once", clear, RECORD_ATTEMPTS));
        }
    }

    /** Claims a stage: its objectives met, it spends its crests, gives its keys and upgrades the equipment at once. */
    public static ActionResult claimStage(Char chr, EventContext ctx, int stage) {
        return SERVER.claimNow(chr, ctx, stage);
    }

    /** @return the stage objectives of the profile, stage 1 first */
    public static List<Target> targets(BurningEventData profile) {
        List<BurningEventData.Row> rows = new ArrayList<>(profile.rows(BurningEventData.Table.STAGES,
                Track.ITEM_BURNING_PLUS));
        rows.sort((a, b) -> Integer.compare(a.i("stage"), b.i("stage")));
        List<Target> res = new ArrayList<>();
        for (BurningEventData.Row row : rows) {
            if (row.i("stage") != res.size() + 1) {
                throw new IllegalStateException("Item Burning stage " + row.i("stage") + " doesn't follow "
                        + res.size());
            }
            res.add(target(row.str("target")));
        }
        return res;
    }

    /** @return a stage target as the stages table writes it: {@code level:265;boss:Verus Hilla/Hard;crest:600} */
    static Target target(String text) {
        int level = 0;
        int crests = 0;
        String boss = null;
        Difficulty difficulty = null;
        for (String part : text.split(TARGET_SEPARATOR)) {
            int at = part.indexOf(VALUE_SEPARATOR);
            if (at < 0) {
                throw new IllegalArgumentException("Bad Item Burning target part " + part);
            }
            String key = part.substring(0, at).trim().toLowerCase(Locale.ROOT);
            String value = part.substring(at + 1).trim();
            switch (key) {
                case LEVEL -> level = Integer.parseInt(value);
                case CREST -> crests = Integer.parseInt(value);
                case BOSS -> {
                    int slash = value.lastIndexOf(BOSS_SEPARATOR);
                    if (slash < 0) {
                        throw new IllegalArgumentException("Bad Item Burning boss " + value);
                    }
                    boss = value.substring(0, slash).trim();
                    difficulty = Difficulty.named(value.substring(slash + 1));
                }
                default -> throw new IllegalArgumentException("Unknown Item Burning target " + key);
            }
        }
        if (level <= 0 || crests < 0) {
            throw new IllegalArgumentException("Bad Item Burning target " + text);
        }
        return new Target(level, boss, difficulty, crests);
    }

    /** @return the weekly crest values of the profile */
    static List<CrestValue> crestTable(BurningEventData profile) {
        List<CrestValue> res = new ArrayList<>();
        for (BurningEventData.Row row : profile.rows(BurningEventData.Table.CRESTS, Track.ITEM_BURNING_PLUS)) {
            int crests = row.i("crest");
            if (crests <= 0) {
                throw new IllegalStateException("Crest row " + row.line() + " gives nothing");
            }
            res.add(new CrestValue(row.str("boss"), Difficulty.named(row.str("difficulty")), crests));
        }
        return res;
    }

    /** @return the crests a clear of this fight is worth this week (0: the boss gives none) */
    static int crestValue(List<CrestValue> table, Encounter encounter) {
        for (CrestValue v : table) {
            if (v.boss().equalsIgnoreCase(encounter.boss()) && v.difficulty() == encounter.difficulty()) {
                return v.crests();
            }
        }
        return 0;
    }

    /** @return what a clear worth this much adds to a week that credited that much already */
    static int award(int creditedThisWeek, int value) {
        return Math.max(0, value - creditedThisWeek);
    }

    /** @return the week rule as the profile writes it: {@code THURSDAY 00:00 UTC} */
    static WeekStart weekStart(String rule) {
        String[] parts = rule.trim().split("\\s+");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Bad crest week start " + rule);
        }
        return new WeekStart(DayOfWeek.valueOf(parts[0].toUpperCase(Locale.ROOT)), LocalTime.parse(parts[1]),
                ZoneId.of(parts[2]));
    }

    /** @return whether the text is a crest week start {@link #weekStart} reads ("THURSDAY 00:00 UTC") */
    public static boolean isWeekStart(String rule) {
        try {
            weekStart(rule);
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** @return the start of the week containing {@code at} under {@code rule}, in that rule's zone */
    public static ZonedDateTime weekStartOf(String rule, Instant at) {
        WeekStart ws = weekStart(rule);
        return ws.of(at).atZone(ws.zone());
    }

    /** @return whether these clears meet the stage's boss (no boss: always) */
    static boolean meetsBoss(Target target, List<Encounter> proofs) {
        if (!target.needsBoss()) {
            return true;
        }
        for (Encounter e : proofs) {
            if (e.meets(target.boss(), target.difficulty())) {
                return true;
            }
        }
        return false;
    }

    ActionResult recordNow(EventBossClear clear) {
        if (clear == null || clear.encounter() == null || clear.encounterId() == null
                || clear.encounterId().isBlank()) {
            return ActionResult.INELIGIBLE;
        }
        if (!clear.solo()) {
            log.info(String.format("[Burning events] Item Burning: %s by %d with %s isn't solo; nothing recorded",
                    clear.encounter(), clear.recipient(), clear.participants()));
            return ActionResult.INELIGIBLE;
        }
        BurningEventData profile = runProfiles.apply(clear.runId());
        if (!profile.available(Track.ITEM_BURNING_PLUS)) {
            return ActionResult.INELIGIBLE;
        }
        Instant now = clock.get();
        int user;
        try {
            user = userOf(clear.runId(), clear.recipient());
        } catch (SQLException e) {
            log.error("[Burning events] Could not read the Item Burning progress of " + clear.recipient(), e);
            return ActionResult.RETRY;
        }
        if (user <= 0) {
            return ActionResult.INELIGIBLE;
        }
        Char chr = characters.apply(clear.recipient());
        CharacterMutation.LOCK.lock();
        try {
            if (chr != null && CharacterMutation.isQuarantined(chr)) {
                return ActionResult.RETRY;
            }
            Recorded[] recorded = {null};
            EconomicTransaction.Outcome outcome;
            try {
                outcome = transactions.execute(SCOPE_PREFIX + clear.runId() + ":" + user + ":"
                                + Track.ITEM_BURNING_PLUS.name(), CLEAR + clear.recipient() + ":" + clear.encounterId()
                                + ":" + clear.encounter().boss() + ":" + clear.encounter().difficulty().label(),
                        con -> recorded[0] = write(con, clear, profile, now));
            } catch (Refused r) {
                log.info(String.format("[Burning events] Item Burning clear %s of %d in run %d not recorded: %s",
                        clear.encounter(), clear.recipient(), clear.runId(), r.getMessage()));
                return r.result();
            } catch (RuntimeException e) {
                log.error("[Burning events] Item Burning clear of " + clear.recipient() + " failed", e);
                return ActionResult.RETRY;
            }
            return switch (outcome) {
                case COMMITTED -> {
                    log.info(String.format("[Burning events] Character %d: %s in run %d recorded%s", clear.recipient(),
                            clear.encounter(), clear.runId(), clear.practice() ? " (practice)" : ""));
                    if (chr != null) {
                        chr.getItemBurning().publishCrests(clear.runId(), recorded[0].crests());
                        project(chr, profile, true);
                        if (recorded[0].awarded() > 0) {
                            tell(chr, String.format("You earned %,d Challenge Crests (%,d in all).",
                                    recorded[0].awarded(), recorded[0].crests()));
                        }
                    }
                    yield ActionResult.APPLIED;
                }
                case ALREADY_COMMITTED -> ActionResult.ALREADY_APPLIED;
                case ROLLED_BACK -> ActionResult.RETRY;
                case UNKNOWN -> {
                    if (chr != null) {
                        CharacterMutation.quarantine(chr);
                        chr.getItemBurning().forget();
                        if (chr.getClient() != null) {
                            chr.getClient().close();
                        }
                    }
                    yield ActionResult.RETRY;
                }
            };
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    private Recorded write(Connection con, EventBossClear clear, BurningEventData profile, Instant now)
            throws SQLException {
        BurningEventRun run = BurningEventStore.lock(con, clear.runId());
        if (run == null || !run.config().profileId().equals(profile.id()) || !run.offers(Track.ITEM_BURNING_PLUS)
                || !run.includes(clear.worldId())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run doesn't hold Item Burning Plus in world "
                    + clear.worldId());
        }
        if (clear.completedAt().isAfter(now) || !run.phase(clear.completedAt()).progressionOpen()) {
            throw new Refused(ActionResult.INELIGIBLE, "the clear at " + clear.completedAt()
                    + " is outside the run's progression");
        }
        Participation p = ItemBurningEquipment.lockProgress(con, run.id(), clear.recipient());
        if (p == null || p.state() == State.EXPIRED || p.state() == State.RELEASED
                || clear.completedAt().isBefore(grantedAt(con, run.id(), clear.recipient()))) {
            throw new Refused(ActionResult.INELIGIBLE, "the character wasn't in the run's Item Burning Plus then");
        }
        if (proofExists(con, clear)) {
            throw new Refused(ActionResult.ALREADY_APPLIED, "the fight was recorded already");
        }
        EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.PROOFS_TABLE + " (run_id, character_id, "
                        + "encounter_id, boss, difficulty, practice, world_id, cleared_at_ms, recorded_at_ms) VALUES "
                        + "(?, ?, ?, ?, ?, ?, ?, ?, ?)", run.id(), clear.recipient(), clear.encounterId(),
                clear.encounter().boss(), clear.encounter().difficulty().label(), clear.practice(), clear.worldId(),
                clear.completedAt().toEpochMilli(), now.toEpochMilli());
        int awarded = 0;
        int value = clear.practice() ? 0 : crestValue(crestTable(profile), clear.encounter());
        if (value > 0) {
            Instant week = weekStart(profile.rule(WEEK_START_RULE)).of(clear.completedAt());
            Integer credited = weekCredit(con, run.id(), clear.recipient(), week);
            awarded = award(credited == null ? 0 : credited, value);
            if (awarded > 0) {
                if (credited == null) {
                    EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.CREST_WEEKS_TABLE
                                    + " (run_id, character_id, week_start_ms, credited, boss, difficulty, encounter_id, "
                                    + "updated_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?, ?)", run.id(), clear.recipient(),
                            week.toEpochMilli(), value, clear.encounter().boss(),
                            clear.encounter().difficulty().label(), clear.encounterId(), now.toEpochMilli());
                } else if (EconomicTransaction.update(con, "UPDATE " + ItemBurningProgress.CREST_WEEKS_TABLE
                                + " SET credited = ?, boss = ?, difficulty = ?, encounter_id = ?, updated_at_ms = ? "
                                + "WHERE run_id = ? AND character_id = ? AND week_start_ms = ? AND credited = ?",
                        value, clear.encounter().boss(), clear.encounter().difficulty().label(), clear.encounterId(),
                        now.toEpochMilli(), run.id(), clear.recipient(), week.toEpochMilli(), credited) != 1) {
                    throw new SQLException("The crest week changed");
                }
            }
        }
        faults.at(ItemBurningEquipment.FAULT_WRITTEN);
        return new Recorded(balance(con, run.id(), clear.recipient()), awarded);
    }

    private static boolean proofExists(Connection con, EventBossClear clear) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + ItemBurningProgress.PROOFS_TABLE
                + " WHERE run_id = ? AND character_id = ? AND encounter_id = ? AND boss = ? AND difficulty = ? "
                + "FOR UPDATE")) {
            ps.setLong(1, clear.runId());
            ps.setInt(2, clear.recipient());
            ps.setString(3, clear.encounterId());
            ps.setString(4, clear.encounter().boss());
            ps.setString(5, clear.encounter().difficulty().label());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static Integer weekCredit(Connection con, long runId, int characterId, Instant week) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT credited FROM " + ItemBurningProgress.CREST_WEEKS_TABLE
                + " WHERE run_id = ? AND character_id = ? AND week_start_ms = ? FOR UPDATE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            ps.setLong(3, week.toEpochMilli());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : null;
            }
        }
    }

    private static Instant grantedAt(Connection con, long runId, int characterId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT granted_at_ms FROM "
                + ItemBurningProgress.PROGRESS_TABLE + " WHERE run_id = ? AND character_id = ?")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Instant.ofEpochMilli(rs.getLong(1)) : Instant.MAX;
            }
        }
    }

    /** @return the login of the run's enrolled character, 0 when it isn't enrolled */
    private int userOf(long runId, int characterId) throws SQLException {
        try (Connection con = connections.open();
             PreparedStatement ps = con.prepareStatement("SELECT user_id FROM " + ItemBurningProgress.PROGRESS_TABLE
                     + " WHERE run_id = ? AND character_id = ?")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    /** @return the run's crests of the character: credited over every week, minus what its claimed stages spent */
    static int balance(Connection con, long runId, int characterId) throws SQLException {
        int res = 0;
        try (PreparedStatement ps = con.prepareStatement("SELECT COALESCE(SUM(credited), 0) FROM "
                + ItemBurningProgress.CREST_WEEKS_TABLE + " WHERE run_id = ? AND character_id = ?")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    res += rs.getInt(1);
                }
            }
        }
        try (PreparedStatement ps = con.prepareStatement("SELECT COALESCE(SUM(crests_spent), 0) FROM "
                + ItemBurningProgress.STAGE_CLAIMS_TABLE + " WHERE run_id = ? AND character_id = ?")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    res -= rs.getInt(1);
                }
            }
        }
        return res;
    }

    ActionResult claimNow(Char chr, EventContext ctx, int stage) {
        if (chr == null || ctx == null) {
            return ActionResult.INELIGIBLE;
        }
        return equipment.upgradeNow(chr, ctx, stage, claim(chr, ctx, stage));
    }

    private StageExtra claim(Char chr, EventContext ctx, int stage) {
        return (con, run, p, now) -> {
            BurningEventData profile = ctx.profile();
            List<Target> targets = targets(profile);
            if (stage < 1 || stage > targets.size()) {
                throw new Refused(ActionResult.INELIGIBLE, "no stage " + stage);
            }
            Target target = targets.get(stage - 1);
            if (chr.getLevel() < target.level()) {
                throw new Refused(ActionResult.INELIGIBLE, "stage " + stage + " needs level " + target.level());
            }
            if (!meetsBoss(target, proofs(con, run.id(), chr.getId()))) {
                throw new Refused(ActionResult.INELIGIBLE, "stage " + stage + " needs a solo " + target.boss() + " ("
                        + target.difficulty().label() + ")");
            }
            int balance = balance(con, run.id(), chr.getId());
            if (balance < target.crests()) {
                throw new Refused(ActionResult.INELIGIBLE, "stage " + stage + " needs " + target.crests()
                        + " crests, the character has " + balance);
            }
            KeyGrant key = keyGrant(profile, stage, p.expiresAt());
            List<HeroicItemReward> plans = List.of();
            if (!key.isEmpty()) {
                plans = HeroicItemReward.prepareGrants(chr, List.of(new HeroicItemReward.Grant(key.itemId(), key.count(),
                        0, key.expiresAt(), null)), false);
                if (plans == null) {
                    throw new Refused(ActionResult.FULL_INVENTORY, "the Challenger Keys don't fit");
                }
            }
            int granted = key.isEmpty() ? 0 : key.count();
            int keyItem = key.itemId();
            EconomicTransaction.update(con, "INSERT INTO " + ItemBurningProgress.STAGE_CLAIMS_TABLE + " (run_id, "
                            + "character_id, stage, crests_spent, keys_granted, claimed_at_ms) VALUES (?, ?, ?, ?, ?, ?)",
                    run.id(), chr.getId(), stage, target.crests(), granted, now.toEpochMilli());
            int left = balance - target.crests();
            return new Extra(plans, () -> {
                chr.getItemBurning().publishCrests(run.id(), left);
                project(chr, profile, true);
                if (granted > 0) {
                    HeroicItemReward.receipt(chr, keyItem, granted);
                }
                if (target.crests() > 0) {
                    tell(chr, String.format("Stage %d used %,d Challenge Crests (%,d left).", stage, target.crests(),
                            left));
                }
            });
        };
    }

    record KeyGrant(int itemId, int count, long expiresAt) {
        boolean isEmpty() {
            return count <= 0 || itemId <= 0;
        }
    }

    static KeyGrant keyGrant(BurningEventData profile, int stage, Instant expiresAt) {
        int keyStages = Integer.parseInt(profile.rule(KEY_STAGES_RULE));
        if (stage > keyStages) {
            return new KeyGrant(0, 0, 0L);
        }
        Optional<RunRewards.RewardValue> override = profile.overrides().reward(ITEM_KEY_SLOT);
        int keyItem;
        int keys;
        if (override.isPresent()) {
            keyItem = override.get().item();
            keys = override.get().count();
        } else {
            keys = Integer.parseInt(profile.rule(KEYS_PER_STAGE_RULE));
            keyItem = keys > 0 ? Integer.parseInt(profile.rule(KEY_ITEM_RULE)) : 0;
        }
        long expiry = keyItem == IgnitiaSet.KEY_ITEM && expiresAt != null ? expiresAt.toEpochMilli() : 0L;
        return new KeyGrant(keyItem, keys, expiry);
    }

    /** @return the run's stored fights of the character */
    static List<Encounter> proofs(Connection con, long runId, int characterId) throws SQLException {
        List<Encounter> res = new ArrayList<>();
        try (PreparedStatement ps = con.prepareStatement("SELECT boss, difficulty FROM "
                + ItemBurningProgress.PROOFS_TABLE + " WHERE run_id = ? AND character_id = ? FOR SHARE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(new Encounter(rs.getString(1), Difficulty.named(rs.getString(2))));
                }
            }
        }
        return res;
    }

    /**
     * Writes the crests the character holds into the record the client reads (quest-ex {@code item.crest_record},
     * key {@code item.crest_key}); the week's own record keys are unknown, so the week stays on the server.
     *
     * @param send whether to tell the client now (at channel entry the record goes out with the character data)
     */
    static void project(Char chr, BurningEventData profile, boolean send) {
        if (chr == null || !profile.available(Track.ITEM_BURNING_PLUS)) {
            return;
        }
        var current = chr.getItemBurning().current();
        if (current.isEmpty()) {
            return;
        }
        var record = profile.optionalRule(CREST_RECORD_RULE);
        var key = profile.optionalRule(CREST_KEY_RULE);
        if (record.isEmpty() || key.isEmpty()) {
            return;
        }
        Map<String, String> values = new HashMap<>();
        values.put(key.get(), Integer.toString(chr.getItemBurning().crests(current.get().runId())));
        record(chr, Integer.parseInt(record.get()), values, Set.of(), send);
    }

    /** Sets and removes keys of a quest-ex record, kept with the character's quests. */
    static void record(Char chr, int questId, Map<String, String> put, Set<String> remove, boolean send) {
        Quest q = chr.getQuestManager().getQuestById(questId);
        if (q == null) {
            q = QuestData.createQuestFromId(questId);
            chr.getQuestManager().getQuests().put(questId, q);
        }
        q.convertQRValueToProperties();
        Map<String, String> before = q.getProperties();
        boolean changed = false;
        for (var e : put.entrySet()) {
            changed |= !e.getValue().equals(before.get(e.getKey()));
        }
        if (changed) {
            q.setProperties(put);
        }
        for (String key : remove) {
            changed |= q.removeProperty(key);
        }
        if (!changed) {
            return;
        }
        if (send && chr.isOnline() && chr.getClient() != null) {
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        }
    }

    private static void tell(Char chr, String text) {
        if (chr.isOnline() && chr.getClient() != null && chr.getField() != null) {
            chr.chatMessage(ChatType.Notice2, text);
        }
    }

    public static String message(ActionResult result) {
        return ItemBurningEquipment.message(result);
    }
}
