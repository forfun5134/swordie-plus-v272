package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The medal each job advancement gives (resources/data/job-medals.tsv, by the path's 1st job). The client then starts
 * and ends the medal's quest by itself.
 */
public final class JobMedals {

    private static final Supplier<Map<Integer, int[]>> MEDALS = DataTable.cached("job-medals", t -> {
        Map<Integer, int[]> medals = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            medals.put(r.i("job"), r.ints("medals"));
        }
        return Collections.unmodifiableMap(medals);
    });

    private JobMedals() {
    }

    /**
     * @return the medal of the advancement to path[index], or 0 when that advancement gives none: medals come with the
     * Lv. 10, 30, 60 and 100 advancements, so a Dual Blade's 1.5th and 2.5th jobs give none
     */
    public static int getMedal(List<Integer> path, int index) {
        int[] medals = path.isEmpty() ? null : MEDALS.get().get(path.get(0));
        int[] levels = JobPathModule.getAdvanceLevels(path);
        if (medals == null || index < 0 || index >= levels.length) {
            return 0;
        }
        int level = levels[index];
        int[] medalLevels = JobPathModule.getAdvanceLevels(List.of(path.get(0)));
        for (int i = 0; i < medalLevels.length && i < medals.length; i++) {
            if (medalLevels[i] == level) {
                return medals[i];
            }
        }
        return 0;
    }

    /** Gives the advancement's medal unless the character already holds or wears it. */
    public static void give(Char chr, List<Integer> path, int index) {
        int medal = getMedal(path, index);
        var sm = chr.getScriptManager();
        if (medal != 0 && !sm.isEquipped(medal) && !sm.hasItem(medal)) {
            sm.giveItem(medal);
        }
    }
}
