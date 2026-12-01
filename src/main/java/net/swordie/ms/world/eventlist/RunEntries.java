package net.swordie.ms.world.eventlist;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.client.character.events.BurningExpress;
import net.swordie.ms.client.character.events.ShinePass;
import net.swordie.ms.client.character.events.ItemBurningWindow;
import net.swordie.ms.connection.packet.EventListPacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.eventlist.WinterCountdown;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunBurns;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import net.swordie.ms.world.settings.WorldFeatureService;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Supplier;

/**
 * The Event List rows a burning-event run drives (resources/data/burning-events/event-list-runs.tsv), laid over v272's
 * rows per character. A row is the v272 one, unchanged, wherever no run holds its track: v272's world switches govern
 * there. Winter Countdown's row takes the character's world's own dates.
 */
public final class RunEntries {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm", Locale.ROOT);
    private static final DateTimeFormatter UNTIL = DateTimeFormatter.ofPattern("MM/dd/yyyy (EEE) hh:mm a", Locale.US)
            .withZone(ZoneOffset.UTC);
    private static final String UNTIL_PREFIX = "Until ";
    private static final String UNTIL_SUFFIX = " UTC";
    private static final String CLAIM_PERIOD_PREFIX = "\\n[Claim Period] ";
    private static final String CHALLENGER_WORLD_SCOPE = EventSettings.CHALLENGER_WORLD_SCOPE;
    private static final String CHALLENGER_MIN_LEVEL = EventSettings.CHALLENGER_MIN_LEVEL;
    private static final int DEFAULT_CHALLENGER_MIN_LEVEL = 260;
    private static final int CHALLENGER_MAIN_RECORD = 506175;
    private static final int[] CHALLENGER_TRACK_RECORDS = {506176, 506177, 506178};
    private static final int CHALLENGER_MAX_LEVEL = 30;
    private static final String CHALLENGER_ALERT_TERMS = buildChallengerAlertTerms();
    private static final String ITEM_MIN_LEVEL = "item.min_level";
    private static final String ITEM_PREREQ_QUEST = "item.prerequisite_quest";
    private static final int DEFAULT_ITEM_MIN_LEVEL = 200;
    private static final int DEFAULT_ITEM_PREREQ_QUEST = 1466;
    private static final int EIGHT_STAGE_WINDOW_RECORD = 102705;
    private static final int EIGHT_STAGE_LEVEL_QUEST_START = 102707;
    private static final int EIGHT_STAGE_BOSS_QUEST_START = 102715;
    private static final int EIGHT_STAGE_CREST_QUEST_START = 102790;
    private static final int EIGHT_STAGE_COUNT = 8;
    private static final int EIGHT_STAGE_CREST_FIRST_STAGE = 4;
    private static final int WINTER_CATEGORY = 3;
    private static final int WINTER_ID = 7;
    static final int MAPLE_ADMINISTRATOR = 9010000;
    static final String ITEM_BURNING_JOIN_SCRIPT = "itemBurningJoin";

    private static final Set<ServerFeatures.Feature> WINTER_SETTINGS = EnumSet.of(
            ServerFeatures.Feature.WINTER_COUNTDOWN, ServerFeatures.Feature.WINTER_START,
            ServerFeatures.Feature.WINTER_DDAY, ServerFeatures.Feature.WINTER_END);

    private static final Supplier<List<Row>> ROWS = DataTable.cached("burning-events/event-list-runs", RunEntries::rows);

    private RunEntries() {
    }

    private record Row(int category, int id, Track track, EventSettings.StageProfile stages, String title,
                       String description, String eligibility, int ui) {
    }

    /** What the run lookups need, so the rows can be tested without a server. */
    public interface Runs {
        /** @return the world's run of the track whose claims are open at that instant */
        Optional<BurningEventRun> holding(int worldId, Track track, Instant at);

        /** @return whether the run plays the 8-stage Item Burning Plus (else v272's own 11 stages) */
        boolean eightStages(BurningEventRun run);

        /** @return the profile the run plays by */
        default BurningEventData profile(BurningEventRun run) {
            return BurningEventService.get().profile(run);
        }
    }

    /** Supplies dynamic Event List entries for tracks absent from event-list-272.tsv and handles clicks on them. */
    public interface Injector {
        List<EventList.Entry> entries(Runs runs, Char chr, int category, Instant now);

        default boolean onClick(Runs runs, Char chr, int category, int id, boolean participate, Instant now) {
            return false;
        }
    }

    /** The server's runs. */
    public static final Runs SERVER = new Runs() {
        @Override
        public Optional<BurningEventRun> holding(int worldId, Track track, Instant at) {
            BurningEventService service = BurningEventService.get();
            if (track == Track.ITEM_BURNING_PLUS) {
                return service.itemRunIn(worldId, at)
                        .filter(r -> EventSettings.worldScope(service.profile(r)) == EventSettings.WorldScope.ANY
                                || ChallengerWorld.isChallengerWorld(worldId));
            }
            if (track == Track.CHALLENGER_PASS) {
                return service.openIn(worldId, track, at)
                        .filter(r -> challengerScope(service.profile(r)) == EventSettings.WorldScope.ANY
                                || ChallengerWorld.isChallengerWorld(worldId));
            }
            return service.openIn(worldId, track, at);
        }

        @Override
        public boolean eightStages(BurningEventRun run) {
            BurningEventService service = BurningEventService.get();
            return EventSettings.stageProfile(service.profile(run)) == EventSettings.StageProfile.EIGHT;
        }

        @Override
        public BurningEventData profile(BurningEventRun run) {
            return BurningEventService.get().profile(run);
        }
    };

    private static final List<Injector> INJECTORS = new CopyOnWriteArrayList<>(
            List.of(BurningExpress.EVENT_LIST_INJECTOR, ShinePass.EVENT_LIST_INJECTOR));

    public static void registerInjector(Injector injector) {
        if (injector != null && !INJECTORS.contains(injector)) {
            INJECTORS.add(injector);
        }
    }

    public static void unregisterInjector(Injector injector) {
        INJECTORS.remove(injector);
    }

    public static List<EventList.Entry> injected(Char chr, int category, Instant now) {
        return injected(SERVER, chr, category, now);
    }

    public static List<EventList.Entry> injected(Runs runs, Char chr, int category, Instant now) {
        if (chr == null || INJECTORS.isEmpty()) {
            return List.of();
        }
        List<EventList.Entry> out = new ArrayList<>();
        for (Injector injector : INJECTORS) {
            List<EventList.Entry> added = injector.entries(runs, chr, category, now);
            if (added != null) {
                out.addAll(added);
            }
        }
        return out.isEmpty() ? List.of() : List.copyOf(out);
    }

    public static EventList.Entry overlay(Char chr, EventList.Entry entry, Instant now) {
        return overlay(SERVER, chr, entry, now);
    }

    /**
     * @return the entry as this character's list shows it: with its run's dates while a run of its track is open in the
     * character's world, the v272 entry otherwise; null when the entry isn't listed for the character
     */
    public static EventList.Entry overlay(Runs runs, Char chr, EventList.Entry entry, Instant now) {
        if (chr == null || chr.getAccount() == null) {
            return entry;
        }
        int world = chr.getAccount().getWorldId();
        if (entry.category() == WINTER_CATEGORY && entry.id() == WINTER_ID) {
            EventList.Entry winter = WinterCountdown.listEntry(chr);
            return winter == null ? null : inWorld(winter, world);
        }
        Row row = row(runs, entry.category(), entry.id(), null);
        if (row == null) {
            return entry;
        }
        Optional<BurningEventRun> run = runs.holding(world, row.track(), now).filter(r -> r.phase(now).claimsOpen());
        if (run.isEmpty()) {
            return entry;
        }
        row = row(runs, entry.category(), entry.id(), run.get());
        if (row == null) {
            return entry;
        }
        DateTimeFormatter clientDate = DATE.withZone(FileTime.clientZone());
        String from = clientDate.format(run.get().config().start());
        Instant progEnd = run.get().progressionEnd();
        Instant claimEnd = run.get().config().claimDeadline();
        boolean hasClaimWindow = claimEnd.isAfter(progEnd);
        Instant visibleEnd = hasClaimWindow ? claimEnd : progEnd;
        String period = UNTIL_PREFIX + UNTIL.format(progEnd) + UNTIL_SUFFIX
                + (hasClaimWindow ? CLAIM_PERIOD_PREFIX + UNTIL_PREFIX + UNTIL.format(claimEnd) + UNTIL_SUFFIX : "");
        String eligibility = text(row.eligibility(), entry.eligibility());
        byte[] shownIf = entry.shownIf();
        byte[][] states = entry.states();
        byte[] alertIf = entry.alertIf();
        int minLevel = entry.minLevel();
        if (row.track() == Track.ITEM_BURNING_PLUS) {
            BurningEventData profile = runs.profile(run.get());
            if (EventSettings.worldScope(profile) == EventSettings.WorldScope.ANY) {
                eligibility = itemAnyWorldEligibility(profile);
            }
            if (runs.eightStages(run.get())) {
                ConditionOverlay itemEight = itemEightStageConditions(profile);
                shownIf = itemEight.shownIf();
                states = itemEight.states();
                alertIf = itemEight.alertIf();
            }
        } else if (row.track() == Track.CHALLENGER_PASS) {
            BurningEventData profile = runs.profile(run.get());
            int passMinLevel = itemRuleInt(profile, CHALLENGER_MIN_LEVEL, DEFAULT_CHALLENGER_MIN_LEVEL);
            eligibility = challengerEligibility(challengerScope(profile), passMinLevel);
            alertIf = challengerAlertIf(run.get().config().start(), visibleEnd);
            minLevel = Math.min(minLevel, passMinLevel);
        }
        return inWorld(new EventList.Entry(entry.category(), entry.id(), text(row.title(), entry.title()),
                text(row.description(), entry.description()), eligibility, period, from, clientDate.format(visibleEnd),
                from, "", entry.action(), entry.openAction(), entry.coverFlags(),
                row.ui() == 0 ? entry.ui() : row.ui(), entry.icon(), entry.background(), entry.tag(),
                minLevel, entry.jobs(), entry.ranks(), entry.worlds(), shownIf, states,
                alertIf, entry.rewards(), entry.endFlags(), entry.stateMode(), entry.click()), world);
    }

    private record ConditionOverlay(byte[] shownIf, byte[][] states, byte[] alertIf) {
    }

    private static ConditionOverlay itemEightStageConditions(BurningEventData profile) {
        int record = itemRuleInt(profile, "item.window_record", EIGHT_STAGE_WINDOW_RECORD);
        int levelStart = ruleRangeStart(profile, "item.level_quests", EIGHT_STAGE_LEVEL_QUEST_START);
        int bossStart = ruleRangeStart(profile, "item.boss_quests", EIGHT_STAGE_BOSS_QUEST_START);
        int crestStart = ruleRangeStart(profile, "item.crest_quests", EIGHT_STAGE_CREST_QUEST_START);
        int stages = EIGHT_STAGE_COUNT;
        int crestFirstStage = EIGHT_STAGE_CREST_FIRST_STAGE;
        String lastR = "r" + (stages - 1);
        byte[] shownIf = EventListConditions.encode("{\"expr\":[0,[[17,\"!=\",100],[1,[[4," + record
                + ",\"==\",\"start\",0,\"1\"],[33,[[53,[3,\"1\"]],[59,11,\"start\",1]]]]]]]}");
        byte[][] states = new byte[][]{
                EventListConditions.encode("{\"expr\":[4," + record + ",\"==\",\"start\",1,\"0\"]}"),
                EventListConditions.encode("{\"expr\":[4," + record + ",\"==\",\"start\",1,\"1\"]}"),
                EventListConditions.encode("{\"sets\":[[[2," + record + ",\"same\",\"" + lastR + "\",\"1\"]]]}")
        };
        StringBuilder terms = new StringBuilder();
        for (int stage = 0; stage < stages; stage++) {
            if (stage > 0) {
                terms.append(',');
            }
            terms.append("[0,[[4,").append(record).append(",\"==\",\"step\",0,\"").append(stage).append("\"]");
            if (stage == stages - 1) {
                terms.append(",[4,").append(record).append(",\"!=\",\"").append(lastR).append("\",1,\"1\"]");
            }
            terms.append(",[2,").append(levelStart + stage).append(",2,\"\",4,0]");
            terms.append(",[2,").append(bossStart + stage).append(",2,\"\",4,0]");
            if (stage >= crestFirstStage) {
                terms.append(",[2,").append(crestStart + stage - crestFirstStage).append(",2,\"\",4,0]");
            }
            terms.append("]]");
        }
        byte[] alertIf = EventListConditions.encode("{\"expr\":[1,[" + terms + "]]}");
        return new ConditionOverlay(shownIf, states, alertIf);
    }

    private static int ruleRangeStart(BurningEventData profile, String key, int fallback) {
        Optional<String> raw = profile == null ? Optional.empty() : ruleValue(profile, key);
        if (raw.isEmpty() || raw.get().isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.get().split("-")[0].trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static EventSettings.WorldScope challengerScope(BurningEventData profile) {
        return ruleValue(profile, CHALLENGER_WORLD_SCOPE).map(EventSettings.WorldScope::valueOf)
                .orElse(EventSettings.WorldScope.CHALLENGER);
    }

    private static String challengerEligibility(EventSettings.WorldScope scope, int minLevel) {
        return scope == EventSettings.WorldScope.ANY
                ? "Lv. " + minLevel + "+ characters or Lv. " + minLevel
                + "+ Zero characters that have completed Story Quest Act 2"
                : "Lv. " + minLevel + "+ Challenger World characters or Lv. " + minLevel
                + "+ Zero characters that have completed Story Quest Act 2";
    }

    private static String buildChallengerAlertTerms() {
        StringBuilder terms = new StringBuilder();
        for (int t = 0; t < CHALLENGER_TRACK_RECORDS.length; t++) {
            int record = CHALLENGER_TRACK_RECORDS[t];
            boolean needsActive = t > 0;
            for (int lv = 1; lv <= CHALLENGER_MAX_LEVEL; lv++) {
                if (terms.length() > 0) {
                    terms.append(',');
                }
                terms.append("[0,[[4,").append(CHALLENGER_MAIN_RECORD).append(",\">=\",\"lv\",0,\"")
                        .append(lv).append("\"],[4,").append(record).append(",\"==\",\"r").append(lv)
                        .append("\",1,\"0\"]");
                if (needsActive) {
                    terms.append(",[4,").append(record).append(",\"==\",\"active\",1,\"1\"]");
                }
                terms.append("]]");
            }
        }
        return terms.toString();
    }

    private static byte[] challengerAlertIf(Instant start, Instant end) {
        long startFt = FileTime.fromEpochMillis(start.toEpochMilli()).toClientFileTime();
        long endFt = FileTime.fromEpochMillis(end.toEpochMilli()).toClientFileTime();
        return EventListConditions.encode("{\"expr\":[0,[[1,[" + CHALLENGER_ALERT_TERMS + "]],[9,"
                + startFt + "," + endFt + "]]]}");
    }

    private static String itemAnyWorldEligibility(BurningEventData profile) {
        int minLevel = itemRuleInt(profile, ITEM_MIN_LEVEL, DEFAULT_ITEM_MIN_LEVEL);
        int prereqQuest = itemRuleInt(profile, ITEM_PREREQ_QUEST, DEFAULT_ITEM_PREREQ_QUEST);
        return prereqQuest == 0 ? "Lv. " + minLevel + "+ characters"
                : "Lv. " + minLevel + "+ characters\\nthat have completed the 'A Greater Power' quest";
    }

    private static int itemRuleInt(BurningEventData profile, String key, int fallback) {
        Optional<String> raw = ruleValue(profile, key);
        if (raw.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.get().trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static Optional<String> ruleValue(BurningEventData profile, String key) {
        Optional<String> raw = profile.overrides().rule(key);
        if (raw.isPresent()) {
            return raw;
        }
        try {
            return profile.optionalRule(key);
        } catch (IllegalStateException e) {
            return Optional.empty();
        }
    }

    /** The entry listed in the character's world too, when it is listed by world at all. */
    private static EventList.Entry inWorld(EventList.Entry e, int world) {
        if (e.worlds().length == 0 || Arrays.stream(e.worlds()).anyMatch(w -> w == world)) {
            return e;
        }
        int[] worlds = Arrays.copyOf(e.worlds(), e.worlds().length + 1);
        worlds[worlds.length - 1] = world;
        return new EventList.Entry(e.category(), e.id(), e.title(), e.description(), e.eligibility(), e.period(),
                e.start(), e.end(), e.shownFrom(), e.season(), e.action(), e.openAction(), e.coverFlags(), e.ui(),
                e.icon(), e.background(), e.tag(), e.minLevel(), e.jobs(), e.ranks(), worlds, e.shownIf(), e.states(),
                e.alertIf(), e.rewards(), e.endFlags(), e.stateMode(), e.click());
    }

    private static String text(String own, String v272) {
        return own.isBlank() ? v272 : own;
    }

    /** @param run the run holding the track: picks the row of its stage profile; null reads the track's first row */
    private static Row row(Runs runs, int category, int id, BurningEventRun run) {
        for (Row row : ROWS.get()) {
            if (row.category() != category || row.id() != id) {
                continue;
            }
            if (run == null || row.stages() == null
                    || (row.stages() == EventSettings.StageProfile.EIGHT) == runs.eightStages(run)) {
                return row;
            }
        }
        return null;
    }

    public static boolean onClick(Char chr, int category, int id, boolean participate) {
        return onClick(SERVER, chr, category, id, participate, ResetClock.now().toInstant());
    }

    /**
     * A click on a run-driven row. Item Burning Plus of an 8-stage run opens its window, or starts its join dialog
     * when the character's equipment isn't out yet; Participate on a leveling burn row joins the character to the run
     * that governs it, when the character burns no other way.
     *
     * @return whether the click was answered here (false: v272's answer stands)
     */
    public static boolean onClick(Runs runs, Char chr, int category, int id, boolean participate, Instant now) {
        if (chr == null) {
            return false;
        }
        for (Injector injector : INJECTORS) {
            if (injector.onClick(runs, chr, category, id, participate, now)) {
                return true;
            }
        }
        if (chr.getAccount() == null) {
            return false;
        }
        Row row = row(runs, category, id, null);
        if (row == null) {
            return false;
        }
        int world = chr.getAccount().getWorldId();
        Optional<BurningEventRun> run = runs.holding(world, row.track(), now).filter(r -> r.phase(now).claimsOpen());
        if (run.isEmpty()) {
            return false;
        }
        if (row.track() == Track.ITEM_BURNING_PLUS) {
            if (!runs.eightStages(run.get())) {
                return false;
            }
            if (!ItemBurningWindow.open(chr)) {
                ScriptManagerImpl sm = chr.getScriptManager();
                if (sm != null) {
                    sm.startScript(MAPLE_ADMINISTRATOR, ITEM_BURNING_JOIN_SCRIPT, ScriptType.Npc);
                }
            }
            return true;
        }
        if (!participate || !RunBurns.burns(row.track()) || run.get().phase(now) != RunPhase.ACTIVE
                || chr.getAvatarData().getCharacterStat().getBurningType() != BurningModule.TYPE_NONE) {
            return false;
        }
        String refusal = BurningModule.startBurning(chr, RunBurns.type(row.track(), world));
        if (refusal != null) {
            chr.chatMessage(ChatType.Notice2, refusal);
        }
        return true;
    }

    /** Asks every online character of these worlds for the Event List again. */
    public static void refresh(Collection<Integer> worlds) {
        refresh(worlds, Server.getInstance().getAllOnlineCharacters());
    }

    static void refresh(Collection<Integer> worlds, Collection<Char> online) {
        for (Char chr : online) {
            if (chr.getAccount() != null && worlds.contains(chr.getAccount().getWorldId())) {
                chr.write(EventListPacket.invalidate());
            }
        }
    }

    /** A saved or switched Winter Countdown setting changes its row's dates in that world. */
    public static void watchWinter(WorldFeatureService service, Supplier<Collection<Char>> online) {
        service.addListener((worldId, changed) -> {
            if (changed.stream().anyMatch(WINTER_SETTINGS::contains)) {
                refresh(Set.of(worldId), online.get());
            }
        });
    }

    private static List<Row> rows(DataTable t) {
        List<Row> list = new ArrayList<>();
        for (var r : t.rows()) {
            list.add(new Row(r.i("category"), r.i("id"), Track.valueOf(r.str("track").trim()),
                    r.has("stage_profile") ? EventSettings.StageProfile.valueOf(r.str("stage_profile").trim()) : null,
                    r.str("title"), r.str("description"), r.str("eligibility"), r.has("ui") ? r.i("ui") : 0));
        }
        return List.copyOf(list);
    }
}
