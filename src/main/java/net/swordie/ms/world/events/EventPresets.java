package net.swordie.ms.world.events;

import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.world.events.BurningEventRefusal.Reason;
import net.swordie.ms.world.events.RunOverrideStore.Scope;
import net.swordie.ms.world.events.RunOverrideStore.Stored;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;

/**
 * Run presets (resources/data/burning-events/presets.tsv): named values a run's settings are filled from. A preset is
 * never stored: filling a run writes the preset's values that differ from the shipped profile into the run's overrides,
 * and from then on the run is just its values. The shipped profile is {@value #SHIPPED}'s, so that preset has no rows.
 */
public final class EventPresets {
    /** what a refusal of an unknown preset names */
    public static final String PRESET = "preset";
    /** the preset the shipped profile is */
    public static final String SHIPPED = "v272";
    /** the preset that runs made before the shipped profile became v272's keep */
    public static final String OLD_RUNS = "271.5";
    /** records in DefaultRuns' table that the runs made before then were given {@link #OLD_RUNS} */
    static final String UPGRADE_KEY = "keep-271.5-settings";
    /** the run id of a row not stored yet */
    static final long NO_RUN = 0;
    private static final String TABLE = "burning-events/presets";
    private static final String NAME = "preset";
    private static final String SCOPE = "scope";
    private static final String KEY = "key";
    private static final String VALUE = "value";

    private static final Supplier<List<DataTable.Row>> ROWS = DataTable.cached(TABLE, DataTable::rows);

    private EventPresets() {
    }

    /** @return the presets a run can be filled from, by name */
    public static List<String> ids() {
        Set<String> res = new TreeSet<>();
        res.add(SHIPPED);
        for (DataTable.Row row : ROWS.get()) {
            res.add(row.str(NAME).trim());
        }
        return List.copyOf(res);
    }

    /** @return the table's rows, every preset's */
    static List<DataTable.Row> rows() {
        return ROWS.get();
    }

    /**
     * @param tracks the events of the run: a preset's rows of other events are left out
     * @return the preset's values for those events that the shipped profile has and that differ from it, as rows of no
     * run yet ({@link #NO_RUN})
     * @throws BurningEventRefusal UNKNOWN_PRESET: there is no such preset
     */
    public static List<Stored> overrides(String preset, Set<Track> tracks, BurningEventData shipped)
            throws BurningEventRefusal {
        if (preset == null || !ids().contains(preset)) {
            throw new BurningEventRefusal(Reason.UNKNOWN_PRESET, "There is no preset " + preset + "; this server has "
                    + String.join(", ", ids()) + ".").about(PRESET);
        }
        List<Stored> res = new ArrayList<>();
        for (DataTable.Row row : ROWS.get()) {
            if (!row.str(NAME).trim().equals(preset)) {
                continue;
            }
            Scope scope = Scope.valueOf(row.str(SCOPE).trim());
            String key = row.str(KEY).trim();
            String value = row.str(VALUE).trim();
            boolean held = EventSettings.trackIn(scope, key, tracks).isPresent();
            boolean shippedHasIt = scope != Scope.RULE || EventSettings.shippedRule(shipped, key).isPresent();
            if (held && shippedHasIt && !EventSettings.isDefault(shipped, scope, key, value)) {
                res.add(new Stored(NO_RUN, scope, key, EventSettings.stored(scope, key, value)));
            }
        }
        return res;
    }
}
