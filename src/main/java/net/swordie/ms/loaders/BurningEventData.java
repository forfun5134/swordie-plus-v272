package net.swordie.ms.loaders;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.Track;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * A burning-event rule profile: the values client data doesn't hold, in resources/data/burning-events/&lt;id&gt;-&lt;table&gt;.tsv.
 * Every row carries its data-manifest row and status. A track is available only while every row it needs is
 * RESOLVED or CONFLICT_RESOLVED and every table it needs exists; no other row is ever handed out, so an unresolved
 * value can't reach play. Resolving the rows in the files lifts the block without a code change.
 */
public final class BurningEventData {
    private static final Logger log = LogManager.getLogger(BurningEventData.class);

    public static final String PROFILE_ID = "v271_burning_events_2026";
    /** the host-facing name of {@link #PROFILE_ID} */
    public static final String PROFILE_LABEL = "v271.5 burning events (2026)";
    /** when the profile's weeks start ("THURSDAY 00:00 UTC"): Item Burning Plus counts its Challenge Crests by them */
    public static final String WEEK_START_RULE = "item.crest_week_start";
    public static final Path DIR = DataTable.DIR.resolve("burning-events");
    private static final Set<String> USABLE = Set.of("RESOLVED", "CONFLICT_RESOLVED");
    private static final String STATUS = "status";
    private static final String MANIFEST = "manifest";
    /** a rules key prefix that applies to every track */
    private static final String ALL_TRACKS = "all";
    /** rules the leveling burns share: the burn limit counts Hyper Burning MAX and Burning Beyond together */
    private static final String BURNS = "burn";
    private static final String MILESTONES = ".milestones";
    private static final String WITHHELD = ".withheld_milestones";
    /** a list rule's value when it lists nothing */
    private static final String NONE = "-";

    public enum Table {
        RULES("rules", "key", "value"),
        REWARDS("rewards", "track", "milestone", "world_scope", "item", "quantity", "expiry", "trade", "policy"),
        TERA("tera", "mission", "quest", "exp", "items"),
        STAGES("stages", "stage", "world_scope", "target"),
        CRESTS("crests", "boss", "difficulty", "crest"),
        /** Item Burning Plus equipment: stage 0 is the issued state, stage n what its upgrade changes */
        EQUIPMENT("equipment", "stage", "world_scope", "jobs", "slots", "perk", "value");

        private final String fileName;
        private final List<String> columns;

        Table(String fileName, String... columns) {
            this.fileName = fileName;
            this.columns = List.of(columns);
        }

        public String fileName() {
            return fileName;
        }
    }

    private static final Map<Track, Set<Table>> NEEDS = new EnumMap<>(Map.ofEntries(
            Map.entry(Track.HYPER_MAX, Set.of(Table.RULES)),
            Map.entry(Track.BEYOND, Set.of(Table.RULES)),
            Map.entry(Track.TERA_BLINK, Set.of(Table.RULES, Table.TERA, Table.REWARDS)),
            Map.entry(Track.ITEM_BURNING_PLUS, Set.of(Table.RULES, Table.STAGES, Table.CRESTS, Table.EQUIPMENT)),
            Map.entry(Track.TERA_BURNING, Set.of(Table.RULES)),
            Map.entry(Track.CHALLENGER_PASS, Set.of(Table.RULES)),
            Map.entry(Track.BURNING_EXPRESS, Set.of(Table.RULES)),
            Map.entry(Track.SHINE_PASS, Set.of(Table.RULES))));

    /**
     * One row of a profile table.
     *
     * @param track the track it belongs to; null for a rule of every track
     */
    public record Row(Table table, int line, Track track, Map<String, String> cells, String status, String manifest) {

        public String str(String column) {
            String value = cells.get(column);
            if (value == null) {
                throw new IllegalArgumentException(table.fileName + " has no column " + column);
            }
            return value;
        }

        public int i(String column) {
            return Integer.parseInt(str(column).trim());
        }

        boolean usable() {
            return USABLE.contains(status);
        }

        boolean appliesTo(Track other) {
            return track == null || track == other;
        }
    }

    private final String id;
    private final Map<Table, List<Row>> tables;
    private final Map<Table, String> unreadable;
    private final RunOverrides overrides;
    private final Map<Track, List<String>> blockers = new EnumMap<>(Track.class);

    private BurningEventData(String id, Map<Table, List<Row>> tables, Map<Table, String> unreadable) {
        this.id = id;
        this.tables = tables;
        this.unreadable = unreadable;
        this.overrides = RunOverrides.EMPTY;
        for (Track track : Track.values()) {
            blockers.put(track, Collections.unmodifiableList(findBlockers(track)));
        }
    }

    private BurningEventData(BurningEventData shipped, RunOverrides overrides) {
        this.id = shipped.id;
        this.tables = shipped.tables;
        this.unreadable = shipped.unreadable;
        this.overrides = overrides;
        this.blockers.putAll(shipped.blockers);
    }

    /** @return this profile with the run's overrides on top; the tables are shared */
    public BurningEventData with(RunOverrides overrides) {
        return overrides.isEmpty() ? this : new BurningEventData(this, overrides);
    }

    public RunOverrides overrides() {
        return overrides;
    }

    /** @return the shipped profile */
    public static BurningEventData load() {
        return read(DIR, PROFILE_ID);
    }

    /** @return the profile whose tables are in this folder; a table that is missing or can't be read blocks its tracks */
    public static BurningEventData read(Path dir, String profileId) {
        Map<Table, List<Row>> tables = new EnumMap<>(Table.class);
        Map<Table, String> unreadable = new EnumMap<>(Table.class);
        for (Table table : Table.values()) {
            String name = profileId + "-" + table.fileName;
            Path file = dir.resolve(name + ".tsv");
            if (!Files.exists(file)) {
                continue;
            }
            try {
                tables.put(table, rows(table, DataTable.read(file, name)));
            } catch (RuntimeException e) {
                log.error("[Burning events] Could not read " + file + "; its tracks stay unavailable", e);
                unreadable.put(table, e.getMessage());
            }
        }
        return new BurningEventData(profileId, tables, unreadable);
    }

    private static List<Row> rows(Table table, DataTable data) {
        List<Row> rows = new ArrayList<>();
        for (DataTable.Row row : data.rows()) {
            Map<String, String> cells = new LinkedHashMap<>();
            for (String column : table.columns) {
                cells.put(column, row.str(column).trim());
            }
            rows.add(new Row(table, row.line(), track(table, cells, row.line()), Collections.unmodifiableMap(cells),
                    row.str(STATUS).trim(), row.str(MANIFEST).trim()));
        }
        return Collections.unmodifiableList(rows);
    }

    private static Track track(Table table, Map<String, String> cells, int line) {
        return switch (table) {
            case RULES -> {
                String key = cells.get("key");
                String prefix = key.contains(".") ? key.substring(0, key.indexOf('.')) : "";
                if (prefix.equals(ALL_TRACKS) || prefix.equals(BURNS)) {
                    yield null;
                }
                Track ruleTrack = switch (prefix) {
                    case "challenger" -> Track.CHALLENGER_PASS;
                    case "express" -> Track.BURNING_EXPRESS;
                    case "shine" -> Track.SHINE_PASS;
                    default -> Track.byManifestKey(prefix.toUpperCase(Locale.ROOT));
                };
                yield known(ruleTrack, table, line, key);
            }
            case REWARDS -> known(Track.byManifestKey(cells.get("track")), table, line, cells.get("track"));
            case TERA -> Track.TERA_BLINK;
            case STAGES, CRESTS, EQUIPMENT -> Track.ITEM_BURNING_PLUS;
        };
    }

    private static Track known(Track track, Table table, int line, String text) {
        if (track == null) {
            throw new IllegalStateException(table.fileName + " line " + line + ": no track for " + text);
        }
        return track;
    }

    private List<String> findBlockers(Track track) {
        List<String> res = new ArrayList<>();
        for (Table table : Table.values()) {
            if (!NEEDS.get(track).contains(table)) {
                continue;
            }
            if (unreadable.containsKey(table)) {
                res.add("the " + table.fileName + " table can't be read: " + unreadable.get(table));
                continue;
            }
            List<Row> rows = tables.get(table);
            if (rows == null) {
                res.add("the profile has no " + table.fileName + " table yet");
                continue;
            }
            List<Row> own = rows.stream().filter(r -> r.appliesTo(track)).toList();
            if (own.isEmpty() && table != Table.RULES) {
                res.add("the " + table.fileName + " table has no " + track.manifestKey() + " rows yet");
            }
            for (Row row : own) {
                if (!row.usable()) {
                    res.add(table.fileName + " line " + row.line() + " (" + row.manifest() + ") is " + row.status());
                }
            }
        }
        return res;
    }

    /** @return the profile id a run stores */
    public String id() {
        return id;
    }

    /** @return the profile's host-facing name; its id when it has none */
    public String label() {
        return PROFILE_ID.equals(id) ? PROFILE_LABEL : id;
    }

    public boolean available(Track track) {
        return blockers(track).isEmpty();
    }

    /** @return why the track is unavailable; empty when it is available */
    public List<String> blockers(Track track) {
        List<String> res = blockers.get(track);
        if (track != Track.ITEM_BURNING_PLUS || !res.isEmpty()) {
            return res;
        }
        return weaponGaps();
    }

    private static final String WEAPON_FLAME = "WEAPON_ATTACK_FLAME";
    private static final String SETS_RULE = "item.equipment_sets";
    /** null until the item and set data could be checked */
    private volatile List<String> weaponGaps;

    /**
     * @return a reason for every Challenger weapon whose base attack an attack-flame row doesn't list (its box could
     * never be opened); empty when every weapon is listed, or while the item and set data aren't loaded yet
     */
    private List<String> weaponGaps() {
        List<String> res = weaponGaps;
        if (res != null) {
            return res;
        }
        List<Row> flames = tables.getOrDefault(Table.EQUIPMENT, List.of()).stream()
                .filter(r -> r.str("perk").equals(WEAPON_FLAME)).toList();
        Optional<String> setsRule = optionalRule(SETS_RULE);
        if (setsRule.isEmpty()) {
            return List.of();
        }
        List<Integer> sets = Arrays.stream(setsRule.get().split(";")).map(String::trim).map(Integer::parseInt)
                .toList();
        res = new ArrayList<>();
        for (int setId : sets) {
            var set = EtcData.getSetItemInfoById(setId);
            if (set == null) {
                return List.of();
            }
            for (int itemId : new TreeSet<>(set.getItemIds())) {
                var info = ItemData.getEquipInfoById(itemId);
                if (info == null || !ItemConstants.isWeapon(itemId)) {
                    continue;
                }
                int base = Math.max(info.getiPad(), info.getiMad());
                for (Row row : flames) {
                    Set<Integer> bases = new HashSet<>();
                    for (String pair : row.str("value").split(",")) {
                        bases.add(Integer.parseInt(pair.split(":")[0].trim()));
                    }
                    if (!bases.contains(base)) {
                        res.add("equipment line " + row.line() + " (" + row.manifest() + ") has no attack flame for "
                                + "Challenger weapon " + itemId + " (base attack " + base + ")");
                    }
                }
            }
        }
        weaponGaps = List.copyOf(res);
        return weaponGaps;
    }

    /**
     * @return a resolved rule's value
     * @throws IllegalStateException the rule is missing or not resolved
     */
    public String rule(String key) {
        for (Row row : tables.getOrDefault(Table.RULES, List.of())) {
            if (row.str("key").equals(key)) {
                if (!row.usable()) {
                    throw new IllegalStateException("Rule " + key + " (" + row.manifest() + ") is " + row.status());
                }
                return overrides.rule(key).orElse(row.str("value"));
            }
        }
        throw new IllegalStateException("The profile " + id + " has no rule " + key);
    }

    /**
     * @return a resolved rule's value, or empty when the profile has no such rule
     * @throws IllegalStateException the rule is there but not resolved
     */
    public Optional<String> optionalRule(String key) {
        boolean present = tables.getOrDefault(Table.RULES, List.of()).stream().anyMatch(r -> r.str("key").equals(key));
        return present ? Optional.of(rule(key)) : Optional.empty();
    }

    /** @return the track's reward milestones in the profile's order (rules {@code <track>.milestones}); empty if none */
    public List<String> milestones(Track track) {
        return ruleList(track, MILESTONES);
    }

    /**
     * @return the milestones that are never claimable (rules {@code <track>.withheld_milestones}): one of their rewards
     * has no resolved item, so they get no reward rows at all rather than a partial reward
     */
    public Set<String> withheldMilestones(Track track) {
        return new LinkedHashSet<>(ruleList(track, WITHHELD));
    }

    /** @return the milestones a run of the track can pay: listed, not withheld, and with reward rows */
    public List<String> claimableMilestones(Track track) {
        if (!available(track)) {
            return List.of();
        }
        Set<String> withheld = withheldMilestones(track);
        Set<String> paid = new HashSet<>();
        for (Row row : rows(Table.REWARDS, track)) {
            paid.add(row.str("milestone"));
        }
        return milestones(track).stream().filter(m -> !withheld.contains(m) && paid.contains(m)).toList();
    }

    /** @return whether the track is available and has no reward rows: its step rewards are the game's own */
    public boolean ownStepRewards(Track track) {
        return available(track) && rows(Table.REWARDS, track).isEmpty();
    }

    /** @return what a host scheduling the track gets: its claimable and withheld milestones, or why it is unavailable */
    public String summary(Track track) {
        if (!available(track)) {
            return track + " is not available: " + String.join("; ", blockers(track)) + ".";
        }
        if (rows(Table.REWARDS, track).isEmpty()) {
            return track + ": its step rewards are the game's own, nothing is withheld.";
        }
        List<String> claimable = claimableMilestones(track);
        List<String> excluded = milestones(track).stream().filter(m -> !claimable.contains(m)).toList();
        if (milestones(track).isEmpty()) {
            return track + ": no reward milestones.";
        }
        String res = track + ": claimable rewards " + String.join(", ", claimable) + ".";
        if (!excluded.isEmpty()) {
            res += " Withheld until their reward items are resolved (" + ruleManifest(trackPrefix(track) + WITHHELD)
                    + "): " + String.join(", ", excluded) + ".";
        }
        return res;
    }

    /** @return the manifest ids of the track's withheld-milestones rule; empty when it has none */
    public String withheldManifest(Track track) {
        String key = trackPrefix(track) + WITHHELD;
        return tables.getOrDefault(Table.RULES, List.of()).stream().filter(r -> r.str("key").equals(key))
                .map(Row::manifest).findFirst().orElse("");
    }

    private List<String> ruleList(Track track, String suffix) {
        Optional<String> value = optionalRule(trackPrefix(track) + suffix);
        if (value.isEmpty() || value.get().equals(NONE)) {
            return List.of();
        }
        return Arrays.stream(value.get().split(";")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    private String ruleManifest(String key) {
        return tables.getOrDefault(Table.RULES, List.of()).stream().filter(r -> r.str("key").equals(key))
                .map(Row::manifest).findFirst().orElse("-");
    }

    private static String trackPrefix(Track track) {
        return track.manifestKey().toLowerCase(Locale.ROOT);
    }

    /**
     * @return the table's rows for an available track
     * @throws IllegalStateException the track is unavailable
     */
    public List<Row> rows(Table table, Track track) {
        if (!available(track)) {
            throw new IllegalStateException(track + " is unavailable: " + String.join("; ", blockers(track)));
        }
        return tables.getOrDefault(table, List.of()).stream().filter(r -> r.appliesTo(track)).toList();
    }
}
