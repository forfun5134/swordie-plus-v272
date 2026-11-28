package net.swordie.ms.client.character.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.HyperBlink;
import net.swordie.ms.client.character.events.BurningEventEnrollment.Enrollment;
import net.swordie.ms.client.character.events.TeraBlinkMissions.Mission;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventStore;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.Track;
import net.swordie.orm.connection.HikariCPDataSource;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntUnaryOperator;
import java.util.function.Supplier;

/**
 * Tera Blink while a run governs it: v272's World Inside the Hat ({@code HyperBlink}) stays the engine, and the run
 * decides who gets in and what a mission pays. Only the run's Hyper Burning MAX character enters. Under the run's EXP
 * rule a completed mission pays the run's mission EXP once per run and character, through the ordinary EXP path: its
 * row in {@value #MISSIONS_TABLE} is written and committed first, and the EXP is given after the commit, so a repeat,
 * a second packet or a crash never pays twice. Under its LEVEL rule a mission raises the character to the mission's
 * level (v272's {@code hyper-blink.tsv}) once per run, its row committed first in the same way. Where no run governs
 * the character's hat, v272's target levels apply.
 * <p>
 * The rule can be switched while the run is on. A mission with a row stays paid under either rule; a switch to LEVEL
 * raises a character the EXP rule paid to its missions' highest level once ({@link #catchUpLevel}), and a switch to
 * EXP takes no level away.
 * <p>
 * Cadena, Ark and Illium get no mission EXP while they are still in their job's tutorial.
 */
public final class TeraBlinkRun {
    private static final Logger log = LogManager.getLogger(TeraBlinkRun.class);

    public static final String MIGRATION = "V323_Burning_Event_Tera_Missions.sql";
    public static final String MISSIONS_TABLE = "burning_event_tera_missions";

    /** Test hooks inside the transaction and at publication. */
    interface Faults {
        void at(String point) throws SQLException;
    }

    static final Faults NO_FAULTS = point -> {
    };
    /** after the rules passed, before anything is written */
    static final String FAULT_CHECKED = "checked";
    /** after the row is written, before the receipt and the commit */
    static final String FAULT_WRITTEN = "written";
    /** after the commit, before the EXP is given */
    static final String FAULT_PUBLISH = "publish";

    static final String ENTRY_MINUTES_RULE = "tera.entry_minutes";
    static final String MISSION_EXP_RATE = "tera.mission_exp_rate";
    /** where leaving the hat lands */
    public static final String EXIT_FIELD_RULE = "tera.exit_field";
    /** where the hat's way out leads once the last mission is done */
    public static final String FINAL_FIELD_RULE = "tera.final_field";
    public static final int NO_MISSION = -1;
    /** what the EXP rule passes for a mission's target level: none */
    static final int NO_TARGET = 0;
    private static final int SECONDS_PER_MINUTE = 60;
    /** the run's scope for the login's track, shared with enrollment and claims */
    private static final String SCOPE_PREFIX = "burning-event:";
    private static final String OPERATION_PREFIX = "tera:";
    private static final String PUBLISHED = "PUBLISHED";
    private static final String UNPUBLISHED = "UNPUBLISHED";
    static final String NOT_THE_RUNS_CHARACTER = "Only this event's Hyper Burning MAX character can enter the World "
            + "Inside the Hat.";

    private static volatile TeraBlinkRun SERVER = new TeraBlinkRun(HikariCPDataSource::getConnection, NO_FAULTS,
            Instant::now);

    /** @return the server's instance it replaces; tests swap in one with faults or a clock */
    static TeraBlinkRun useServer(TeraBlinkRun next) {
        TeraBlinkRun old = SERVER;
        SERVER = next;
        return old;
    }

    private final EconomicTransaction.Connections connections;
    private final EconomicTransaction transactions;
    private final Faults faults;
    private final Supplier<Instant> clock;

    TeraBlinkRun(EconomicTransaction.Connections connections, Faults faults, Supplier<Instant> clock) {
        this.connections = connections;
        this.transactions = new EconomicTransaction(connections);
        this.faults = faults;
        this.clock = clock;
    }

    /** What a completed mission pays. */
    public enum MissionReward {
        /** v272: the mission raises the character to its level ({@code hyper-blink.tsv}) */
        TARGET_LEVEL,
        /** 271.5: the run's mission EXP, through the ordinary EXP path */
        EXP
    }

    /** A refusal inside a transaction: nothing is written. */
    private static final class Refused extends RuntimeException {
        private final ActionResult result;

        Refused(ActionResult result, String reason) {
            super(reason, null, false, false);
            this.result = result;
        }
    }

    /** @return the run that holds Tera Blink in the character's world now, whoever the character is */
    public static Optional<EventContext> context(Char chr) {
        return RunBurns.governing(chr, Track.TERA_BLINK, Instant.now());
    }

    /**
     * @return the run whose rules the character's hat follows: the world's run, when the character is its Hyper
     * Burning MAX designee. Anyone else (a world-switch Hyper character, say) keeps v272's hat.
     */
    public static Optional<EventContext> governing(Char chr) {
        return context(chr).filter(ctx -> designee(chr, ctx));
    }

    private static boolean designee(Char chr, EventContext ctx) {
        return entryBlocker(ctx, chr.getBurningEvents().enrollment(ctx.run().id(), Track.HYPER_MAX).orElse(null),
                chr.getId()) == null;
    }

    /**
     * @return what a completed mission pays under the run that governs the character's hat (none: v272's): the run's
     * mission rule, its LEVEL the mission's target level ({@code hyper-blink.tsv}) once per run, its EXP the mission's
     * EXP
     */
    public static MissionReward missionReward(Optional<EventContext> governing) {
        return governing.filter(ctx -> EventSettings.missionRule(ctx.profile()) == EventSettings.MissionRule.EXP)
                .map(ctx -> MissionReward.EXP).orElse(MissionReward.TARGET_LEVEL);
    }

    /** @return what a completed mission pays the character now */
    public static MissionReward missionReward(Char chr) {
        return missionReward(governing(chr));
    }

    /**
     * @param hyper the character's designation for the run's Hyper Burning MAX, or null
     * @return why the character can't enter the hat in that run now, or null if it can
     */
    static String entryBlocker(EventContext ctx, Enrollment hyper, int characterId) {
        BurningEventRun run = ctx.run();
        if (!run.offers(Track.TERA_BLINK) || !run.offers(Track.HYPER_MAX)) {
            return "the run doesn't hold Tera Blink with Hyper Burning MAX";
        }
        if (!ctx.progressionOpen()) {
            return "the run is " + ctx.phase();
        }
        if (hyper == null || hyper.runId() != run.id() || hyper.characterId() != characterId
                || hyper.state() != Enrollment.State.ENROLLED) {
            return "not the run's Hyper Burning MAX character";
        }
        return null;
    }

    /** @return why the character can't enter the hat in the run, in the player's words; null if it can */
    public static String refusal(Char chr, EventContext ctx) {
        Enrollment hyper = chr.getBurningEvents().enrollment(ctx.run().id(), Track.HYPER_MAX).orElse(null);
        String blocker = entryBlocker(ctx, hyper, chr.getId());
        if (blocker == null) {
            return null;
        }
        log.debug(String.format("[Tera Blink] %s (%d) can't enter run %d: %s", chr.getName(), chr.getId(),
                ctx.run().id(), blocker));
        return NOT_THE_RUNS_CHARACTER;
    }

    /** @return a mission's EXP at the profile's mission EXP rate */
    public static long missionExp(BurningEventData profile, long shippedExp) {
        return Math.round(shippedExp * Double.parseDouble(profile.rule(MISSION_EXP_RATE)));
    }

    /** @return whether the job's tutorial withholds mission EXP: Cadena, Ark and Illium before their first job */
    static boolean tutorialBlocksExp(int job) {
        return (JobConstants.isCadena(job) || JobConstants.isArk(job) || JobConstants.isIllium(job))
                && JobConstants.isBeginnerJob(job);
    }

    /** @return how long one visit lasts under the profile ({@value #ENTRY_MINUTES_RULE}) */
    public static int entrySeconds(BurningEventData profile) {
        return Integer.parseInt(profile.rule(ENTRY_MINUTES_RULE)) * SECONDS_PER_MINUTE;
    }

    /** @return the map a rule names, or the fallback when the profile has no such rule or the map isn't there */
    public static int field(BurningEventData profile, String rule, int fallback) {
        try {
            int field = profile.optionalRule(rule).map(Integer::parseInt).orElse(fallback);
            return FieldData.getFieldInfoById(field) != null ? field : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    /** @return the mission whose quest this is in the profile, or {@value #NO_MISSION} */
    public static int missionOf(BurningEventData profile, int questId) {
        try {
            for (Mission m : TeraBlinkMissions.missions(profile)) {
                if (m.quest() == questId) {
                    return m.number();
                }
            }
        } catch (IllegalStateException e) {
            return NO_MISSION;
        }
        return NO_MISSION;
    }

    /** @return the summoned monsters as the run's view sets them */
    public static TeraBlinkSummons summons(EventContext ctx) {
        return TeraBlinkSummons.of(ctx.profile());
    }

    /** @return the run's Tera Blink as Spiegelmann's scripts read it */
    public static Rule rule(Char chr) {
        Optional<EventContext> world = context(chr);
        return new Rule(chr, world.isPresent(), world.filter(ctx -> designee(chr, ctx)).orElse(null));
    }

    /** Tera Blink for one character as the scripts ask about it; outside a run's rules it is v272's hat. */
    public static final class Rule {
        private final Char chr;
        private final boolean worldRun;
        private final EventContext run;

        Rule(Char chr, boolean worldRun, EventContext run) {
            this.chr = chr;
            this.worldRun = worldRun;
            this.run = run;
        }

        /** @return whether a run's rules govern the character's hat (it is the run's Hyper Burning MAX character) */
        public boolean governs() {
            return run != null;
        }

        /** @return what a completed mission pays */
        public MissionReward reward() {
            return missionReward(Optional.ofNullable(run));
        }

        /**
         * @return why the character can't enter while a run holds Tera Blink in its world, in the player's words:
         * neither the run's character nor one v272's hat lets in; null when it can or no run holds Tera Blink
         */
        public String refusal() {
            return worldRun && run == null && !HyperBlink.canMeetSpiegelmann(chr) ? NOT_THE_RUNS_CHARACTER : null;
        }

        /** @return the minutes of one visit to the hat */
        public int entryMinutes() {
            return run == null ? 0 : entrySeconds(run.profile()) / SECONDS_PER_MINUTE;
        }

        /** @return the run's lines for a moment of the mission in progress; empty with no run or no such mission */
        public List<String> lines(String moment) {
            if (run == null || chr.getQuestManager() == null) {
                return List.of();
            }
            try {
                for (Mission m : TeraBlinkMissions.missions(run.profile())) {
                    if (chr.getQuestManager().hasQuestInProgress(m.quest())) {
                        return TeraBlinkDialogue.lines(run.profile(), m.number(), moment);
                    }
                }
            } catch (IllegalStateException e) {
                return List.of();
            }
            return List.of();
        }
    }

    /**
     * Pays a completed mission's EXP in the run, at the server's clock: its quest must be completed (the client's quest
     * data decided it could start, so the 272.3 mission chain is the game's own), the character must be the run's
     * Hyper Burning MAX character and the run must be open. A refused or failed hand-in writes nothing and gives
     * nothing.
     *
     * @return APPLIED; ALREADY_APPLIED (this character's run already has it); INELIGIBLE (not the run's character,
     * not completed, the run isn't open, no such mission); RETRY (the commit failed, or its outcome is unknown and the
     * character was disconnected to reload it)
     */
    public static ActionResult completeMission(Char chr, EventContext ctx, int mission) {
        return SERVER.complete(chr, ctx, mission, NO_TARGET);
    }

    /**
     * The run's LEVEL rule: a completed mission raises the character to its target level once per run, its row
     * committed first as under the EXP rule, so a crash before the save gives the level again at the next login and a
     * repeat gives nothing.
     *
     * @param target the mission's level ({@code hyper-blink.tsv})
     */
    public static ActionResult completeLevelMission(Char chr, EventContext ctx, int questId, int target) {
        int mission = missionOf(ctx.profile(), questId);
        if (mission == NO_MISSION || target <= 0) {
            return ActionResult.INELIGIBLE;
        }
        return SERVER.complete(chr, ctx, mission, target);
    }

    ActionResult complete(Char chr, EventContext ctx, int mission) {
        return complete(chr, ctx, mission, NO_TARGET);
    }

    /** @param target the level the mission raises the character to (LEVEL rule), or {@value #NO_TARGET} (EXP rule) */
    ActionResult complete(Char chr, EventContext ctx, int mission, int target) {
        if (!ownContext(chr, ctx)) {
            return ActionResult.INELIGIBLE;
        }
        List<Mission> missions;
        try {
            missions = TeraBlinkMissions.missions(ctx.profile());
        } catch (IllegalStateException e) {
            log.info("[Tera Blink] Closed: " + e.getMessage());
            return ActionResult.INELIGIBLE;
        }
        if (mission < 0 || mission >= missions.size()
                || !chr.getQuestManager().hasQuestCompleted(missions.get(mission).quest())) {
            return ActionResult.INELIGIBLE;
        }
        return locked(chr, ctx, missions.get(mission), target);
    }

    private ActionResult locked(Char chr, EventContext ctx, Mission m, int target) {
        CharacterMutation.LOCK.lock();
        try {
            if (CharacterMutation.isQuarantined(chr)) {
                return ActionResult.RETRY;
            }
            return run(chr, ctx, m, target);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
    }

    /** @return the row number of the catch-up that gives a mission's level: below every mission's, one per mission */
    static int catchUpMission(int mission) {
        return -1 - mission;
    }

    /**
     * The run's LEVEL rule over missions its EXP rule paid (the rule was switched while the run was on): the character
     * goes up to the highest level ({@code hyper-blink.tsv}) of the completed missions the run has a row of, never
     * down, through a committed row of its own as a LEVEL mission does, so it is given once and a give lost before the
     * save replays at the next login. The EXP paid stays, and those missions stay paid under either rule.
     *
     * @param levels a mission quest's level, 0 for none
     * @return APPLIED; ALREADY_APPLIED (given before); INELIGIBLE (no level above the character's, or not the run's
     * character); RETRY (as {@link #completeMission})
     */
    public static ActionResult catchUpLevel(Char chr, EventContext ctx, IntUnaryOperator levels) {
        return SERVER.catchUp(chr, ctx, levels);
    }

    ActionResult catchUp(Char chr, EventContext ctx, IntUnaryOperator levels) {
        if (!ownContext(chr, ctx)) {
            return ActionResult.INELIGIBLE;
        }
        List<Mission> missions;
        try {
            missions = TeraBlinkMissions.missions(ctx.profile());
        } catch (IllegalStateException e) {
            return ActionResult.INELIGIBLE;
        }
        Set<Integer> paid = paid(chr, ctx);
        if (paid == null) {
            return ActionResult.RETRY;
        }
        Mission highest = null;
        int target = NO_TARGET;
        for (Mission m : missions) {
            int level = levels.applyAsInt(m.quest());
            if (level > NO_TARGET && level >= target && paid.contains(m.number())
                    && chr.getQuestManager().hasQuestCompleted(m.quest())) {
                highest = m;
                target = level;
            }
        }
        if (highest == null || target <= chr.getLevel()) {
            return ActionResult.INELIGIBLE;
        }
        return locked(chr, ctx, new Mission(catchUpMission(highest.number()), highest.quest(), 0, List.of()), target);
    }

    /** @return the numbers of the character's rows in the run, catch-ups included; null when they can't be read */
    private Set<Integer> paid(Char chr, EventContext ctx) {
        Set<Integer> res = new HashSet<>();
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("SELECT mission FROM "
                + MISSIONS_TABLE + " WHERE run_id = ? AND character_id = ?")) {
            ps.setLong(1, ctx.run().id());
            ps.setInt(2, chr.getId());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    res.add(rs.getInt(1));
                }
            }
            con.rollback();
        } catch (SQLException e) {
            log.error("[Tera Blink] Could not read the missions of " + chr.getId() + "; they settle at a later login",
                    e);
            return null;
        }
        return res;
    }

    private ActionResult run(Char chr, EventContext ctx, Mission m, int target) {
        Instant now = clock.get();
        EventContext.QuotaKey quota = ctx.quotaKey();
        String operation = OPERATION_PREFIX + chr.getId() + ":" + m.number();
        long[] exp = {0};
        Stats from = Stats.of(chr);
        EconomicTransaction.Outcome outcome;
        try {
            outcome = transactions.execute(SCOPE_PREFIX + quota.runId() + ":" + quota.userId() + ":"
                    + quota.track().name(), operation, con -> exp[0] = write(con, chr, ctx, m, from, target, now, operation));
        } catch (Refused r) {
            log.info(String.format("[Tera Blink] %s (%d) mission %d of run %d not paid: %s", chr.getName(),
                    chr.getId(), m.number(), quota.runId(), r.getMessage()));
            return r.result;
        } catch (RuntimeException e) {
            log.error(String.format("[Tera Blink] Mission %d of run %d by %d failed", m.number(), quota.runId(),
                    chr.getId()), e);
            return ActionResult.RETRY;
        }
        return switch (outcome) {
            case COMMITTED -> publish(chr, ctx, m, exp[0], target);
            case ALREADY_COMMITTED -> ActionResult.ALREADY_APPLIED;
            case ROLLED_BACK -> ActionResult.RETRY;
            case UNKNOWN -> {
                log.error(String.format("[Tera Blink] Mission %d of run %d by %s (%d) has an unknown outcome; the "
                        + "character reloads at its next login", m.number(), quota.runId(), chr.getName(), chr.getId()));
                quarantine(chr);
                yield ActionResult.RETRY;
            }
        };
    }

    /** @return the EXP the committed row pays */
    private long write(Connection con, Char chr, EventContext ctx, Mission m, Stats from, int target, Instant now,
                       String operation) throws SQLException {
        BurningEventRun run = BurningEventStore.lock(con, ctx.run().id());
        if (run == null || !run.config().profileId().equals(ctx.profile().id())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run or its rules are gone");
        }
        if (!run.offers(Track.TERA_BLINK) || !run.offers(Track.HYPER_MAX) || !run.includes(ctx.worldId())) {
            throw new Refused(ActionResult.INELIGIBLE, "the run doesn't hold Tera Blink in world " + ctx.worldId());
        }
        if (!run.phase(now).progressionOpen()) {
            throw new Refused(ActionResult.INELIGIBLE, "the run is " + run.phase(now));
        }
        if (!hyperDesignee(con, run.id(), ctx.userId(), chr.getId())) {
            throw new Refused(ActionResult.INELIGIBLE, "not the run's Hyper Burning MAX character");
        }
        if (done(con, run.id(), chr.getId(), m.number())) {
            throw new Refused(ActionResult.ALREADY_APPLIED, "already paid");
        }
        long exp = target != NO_TARGET || tutorialBlocksExp(chr.getJob()) ? 0 : missionExp(ctx.profile(), m.exp());
        Stats to = target > from.level() ? from.atLevel(target) : from;
        faults.at(FAULT_CHECKED);
        insert(con, run.id(), chr.getId(), m, ctx, exp, now, operation, from, to,
                exp > 0 || to.level() > from.level() ? UNPUBLISHED : PUBLISHED);
        faults.at(FAULT_WRITTEN);
        return exp;
    }

    /**
     * Gives the committed row's EXP, under the character's {@link Gains} so no save of its stats runs half way through
     * it. If it can't reach the character, the character is quarantined, disconnected and never saved again
     * (a quarantined character is never saved): the stored character never got the EXP, so the next login replays
     * the row.
     */
    private ActionResult publish(Char chr, EventContext ctx, Mission m, long exp, int target) {
        RowKey row = new RowKey(ctx.run().id(), chr.getId(), m.number());
        Gains gains = chr.getTeraBlinkGains();
        synchronized (gains) {
            try {
                faults.at(FAULT_PUBLISH);
                if (exp > 0) {
                    chr.addQuestExp(exp);
                    gains.given.add(row);
                } else if (target > chr.getLevel()) {
                    HyperBlink.levelTo(chr, target);
                    gains.given.add(row);
                }
            } catch (SQLException | RuntimeException e) {
                log.error(String.format("[Tera Blink] Mission %d of run %d by %s (%d) is recorded (%d EXP) but the "
                        + "EXP could not be given; the character is not saved again and gets it at its next login",
                        m.number(), ctx.run().id(), chr.getName(), chr.getId(), exp), e);
                quarantine(chr);
                return ActionResult.APPLIED;
            }
        }
        log.info(String.format("[Tera Blink] %s (%d) completed mission %d of run %d (%d EXP, level %d)",
                chr.getName(), chr.getId(), m.number(), ctx.run().id(), exp, chr.getLevel()));
        return ActionResult.APPLIED;
    }

    /**
     * At login, under the run's EXP rule: a mission whose quest the character completed during the run but that has no
     * row (its hand-in rolled back or failed before the commit) is paid now, through the same committed row, so it is
     * paid once. A quest completed before the run started, or before the character was designated, is not the run's. Rows that can't be read settle at a later
     * login.
     *
     * @return how many missions were paid
     */
    public static int settleMissions(Char chr, EventContext ctx) {
        return SERVER.settle(chr, ctx);
    }

    int settle(Char chr, EventContext ctx) {
        if (!ownContext(chr, ctx)) {
            return 0;
        }
        List<Mission> missions;
        try {
            missions = TeraBlinkMissions.missions(ctx.profile());
        } catch (IllegalStateException e) {
            return 0;
        }
        Set<Integer> paid = paid(chr, ctx);
        if (paid == null) {
            return 0;
        }
        Instant start = ctx.run().config().start();
        Instant designated = chr.getBurningEvents().enrollment(ctx.run().id(), Track.HYPER_MAX)
                .map(Enrollment::enrolledAt).orElse(start);
        if (designated.isAfter(start)) {
            start = designated;
        }
        int res = 0;
        for (Mission m : missions) {
            if (paid.contains(m.number()) || !completedSince(chr, m.quest(), start)) {
                continue;
            }
            ActionResult result = complete(chr, ctx, m.number(), NO_TARGET);
            if (result == ActionResult.APPLIED) {
                res++;
            } else {
                log.info(String.format("[Tera Blink] Mission %d of %d not settled at login: %s", m.number(),
                        chr.getId(), result));
            }
        }
        return res;
    }

    /** @return whether the quest is completed, and not before the instant when its completion time is known */
    private static boolean completedSince(Char chr, int questId, Instant start) {
        Quest quest = chr.getQuestManager().getQuestById(questId);
        if (quest == null || quest.getStatus() != QuestStatus.Completed) {
            return false;
        }
        FileTime at = quest.getCompletedTime();
        return at == null || !at.toInstant().isBefore(start);
    }

    /** One stored mission row. */
    public record RowKey(long runId, int characterId, int mission) {
    }

    /**
     * The mission EXP one character object was given that no save has stored yet. Its monitor is held while EXP is
     * given and while a save writes the character's stats, so a save stores either none or all of a give.
     */
    public static final class Gains {
        private final Set<RowKey> given = ConcurrentHashMap.newKeySet();

        /** @return the rows given to this object since its last save */
        public Set<RowKey> given() {
            return Collections.unmodifiableSet(given);
        }
    }

    /**
     * A save's stats step. With no mission EXP given since the last save it is just the write. Otherwise the stats and
     * the PUBLISHED mark of the given rows go in one transaction (the save's own, or one opened for this step), so a
     * mark that fails fails the stats with it, and the next login replays the row on the stored character.
     */
    public static void savingStats(Char chr, Runnable writeStats) {
        Gains gains = chr.getTeraBlinkGains();
        synchronized (gains) {
            if (gains.given.isEmpty()) {
                writeStats.run();
                return;
            }
            List<RowKey> rows = List.copyOf(gains.given);
            UnitOfWork.run(() -> {
                writeStats.run();
                try {
                    setPublished(UnitOfWork.connection(), rows);
                } catch (SQLException e) {
                    throw new DatabaseException("Tera Blink missions not published: " + e.getMessage(), e);
                }
                UnitOfWork.afterCommit(() -> rows.forEach(gains.given::remove));
            });
        }
    }

    /**
     * Another writer is storing the character's stats on its own transaction (an Arcane reward's EXP): the rows given
     * so far are marked PUBLISHED on it too. They stay in {@link Gains} until a save, whose mark finds them done.
     */
    public static void storedWith(Connection con, Char chr) throws SQLException {
        Gains gains = chr.getTeraBlinkGains();
        synchronized (gains) {
            if (!gains.given.isEmpty()) {
                setPublished(con, List.copyOf(gains.given));
            }
        }
    }

    /**
     * At login, before the character counts as online: a row whose EXP no save stored (a crash after the commit, or a
     * give that failed) gives its EXP again through the ordinary path. The row keeps the mission EXP before the
     * character's rate bonus, so the replay pays it at the character's rate then. The next save publishes it.
     *
     * @return how many rows were replayed
     */
    public static int replayUnpublished(Char chr) {
        return SERVER.replay(chr);
    }

    int replay(Char chr) {
        List<Unpublished> rows = new ArrayList<>();
        try (Connection con = connections.open(); PreparedStatement ps = con.prepareStatement("SELECT run_id, mission, "
                + "exp, level_to FROM " + MISSIONS_TABLE + " WHERE character_id = ? AND state = ? ORDER BY "
                + "completed_at_ms, run_id, mission")) {
            ps.setInt(1, chr.getId());
            ps.setString(2, UNPUBLISHED);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    rows.add(new Unpublished(new RowKey(rs.getLong(1), chr.getId(), rs.getInt(2)), rs.getLong(3),
                            rs.getInt(4)));
                }
            }
            con.rollback();
        } catch (SQLException e) {
            log.error("[Tera Blink] Could not read the unpublished missions of " + chr.getId(), e);
            return 0;
        }
        if (rows.isEmpty()) {
            return 0;
        }
        Gains gains = chr.getTeraBlinkGains();
        int replayed = 0;
        CharacterMutation.LOCK.lock();
        try {
            synchronized (gains) {
                for (Unpublished r : rows) {
                    if (gains.given.contains(r.row())) {
                        continue;
                    }
                    try {
                        if (r.exp() > 0) {
                            chr.addQuestExp(r.exp());
                        } else if (r.level() > chr.getLevel()) {
                            HyperBlink.levelTo(chr, r.level());
                        }
                    } catch (RuntimeException e) {
                        log.error(String.format("[Tera Blink] %s (%d): mission %d of run %d could not be replayed; "
                                + "the character is not saved and tries again at its next login", chr.getName(),
                                chr.getId(), r.row().mission(), r.row().runId()), e);
                        quarantine(chr);
                        return replayed;
                    }
                    gains.given.add(r.row());
                    replayed++;
                    log.info(String.format("[Tera Blink] %s (%d): replayed mission %d of run %d (%d EXP, level %d)",
                            chr.getName(), chr.getId(), r.row().mission(), r.row().runId(), r.exp(), chr.getLevel()));
                }
            }
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        return replayed;
    }

    /** @param level the level the row raises the character to (LEVEL rule); its level before for an EXP row */
    private record Unpublished(RowKey row, long exp, int level) {
    }

    private static void setPublished(Connection con, List<RowKey> rows) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("UPDATE " + MISSIONS_TABLE + " SET state = ? WHERE run_id = ? "
                + "AND character_id = ? AND mission = ? AND state = ?")) {
            for (RowKey row : rows) {
                ps.setString(1, PUBLISHED);
                ps.setLong(2, row.runId());
                ps.setInt(3, row.characterId());
                ps.setInt(4, row.mission());
                ps.setString(5, UNPUBLISHED);
                ps.executeUpdate();
            }
        }
    }

    private static boolean ownContext(Char chr, EventContext ctx) {
        return chr != null && ctx != null && ctx.track() == Track.TERA_BLINK && chr.getAccount() != null
                && chr.getQuestManager() != null && chr.getUserId() > 0 && ctx.characterId() == chr.getId()
                && ctx.userId() == chr.getUserId() && ctx.worldId() == chr.getAccount().getWorldId();
    }

    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        if (chr.getClient() != null) {
            chr.getClient().close();
        }
    }

    /** The character's stats before or after a mission's EXP, kept with its row. */
    record Stats(int level, long exp, int ap, int sp, int str, int dex, int inte, int luk, int maxHp, int maxMp,
                 Map<Integer, Integer> pools) {
        static Stats of(Char chr) {
            CharacterStat cs = chr.getAvatarData().getCharacterStat();
            Map<Integer, Integer> pools = new TreeMap<>();
            if (cs.getExtendSP() != null) {
                for (var set : cs.getExtendSP().getSpSet()) {
                    pools.put((int) set.getJobLevel(), set.getSp());
                }
            }
            return new Stats(cs.getLevel(), cs.getExp(), cs.getAp(), cs.getSp(), cs.getStr(), cs.getDex(), cs.getInt(),
                    cs.getLuk(), cs.getMaxHp(), cs.getMaxMp(), pools);
        }

        /** @return these stats with the level a LEVEL-rule mission raises the character to */
        Stats atLevel(int target) {
            return new Stats(target, exp, ap, sp, str, dex, inte, luk, maxHp, maxMp, pools);
        }

        String poolsText() {
            StringBuilder res = new StringBuilder();
            pools.forEach((pool, sp) -> res.append(res.length() == 0 ? "" : ";").append(pool).append(':').append(sp));
            return res.toString();
        }
    }

    private static final String FROM_COLUMNS = "level_from, exp_from, ap_from, sp_from, str_from, dex_from, "
            + "int_from, luk_from, max_hp_from, max_mp_from, sp_pools_from";
    private static final String TO_NAMES = "level_to, exp_to, ap_to, sp_to, str_to, dex_to, int_to, luk_to, "
            + "max_hp_to, max_mp_to, sp_pools_to";

    /** @return the next parameter index */
    private static int setStats(PreparedStatement ps, int at, Stats stats) throws SQLException {
        ps.setInt(at++, stats.level());
        ps.setLong(at++, stats.exp());
        ps.setInt(at++, stats.ap());
        ps.setInt(at++, stats.sp());
        ps.setInt(at++, stats.str());
        ps.setInt(at++, stats.dex());
        ps.setInt(at++, stats.inte());
        ps.setInt(at++, stats.luk());
        ps.setInt(at++, stats.maxHp());
        ps.setInt(at++, stats.maxMp());
        ps.setString(at++, stats.poolsText());
        return at;
    }

    private static boolean done(Connection con, long runId, int characterId, int mission) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT 1 FROM " + MISSIONS_TABLE + " WHERE run_id = ? AND "
                + "character_id = ? AND mission = ? FOR UPDATE")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            ps.setInt(3, mission);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private static boolean hyperDesignee(Connection con, long runId, int userId, int characterId) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("SELECT state FROM " + BurningEventStore.ENROLLMENTS_TABLE
                + " WHERE run_id = ? AND user_id = ? AND track = ? AND character_id = ? FOR SHARE")) {
            ps.setLong(1, runId);
            ps.setInt(2, userId);
            ps.setString(3, Track.HYPER_MAX.name());
            ps.setInt(4, characterId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getString(1).equals(Enrollment.State.ENROLLED.name());
            }
        }
    }

    private static void insert(Connection con, long runId, int characterId, Mission m, EventContext ctx, long exp,
                               Instant now, String receipt, Stats from, Stats to, String state) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement("INSERT INTO " + MISSIONS_TABLE + " (run_id, character_id, "
                + "mission, user_id, world_id, quest_id, exp, automatic, completed_at_ms, receipt, " + FROM_COLUMNS
                + ", " + TO_NAMES + ", state) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, "
                + "?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            ps.setLong(1, runId);
            ps.setInt(2, characterId);
            ps.setInt(3, m.number());
            ps.setInt(4, ctx.userId());
            ps.setInt(5, ctx.worldId());
            ps.setInt(6, m.quest());
            ps.setLong(7, exp);
            ps.setBoolean(8, false);
            ps.setLong(9, now.toEpochMilli());
            ps.setString(10, receipt);
            int at = setStats(ps, 11, from);
            at = setStats(ps, at, to);
            ps.setString(at, state);
            ps.executeUpdate();
        }
    }
}
