package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.StringData;

import java.util.ArrayList;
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

    /** The medals a full Equip tab held back at an advancement. */
    static final int OWED_QR = 89999968;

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

    /**
     * Gives the advancement's medal unless the character already holds or wears it. One that finds no free slot is
     * owed ({@link #OWED_QR}) and given by {@link #giveOwed} at a later login or level up.
     */
    public static void give(Char chr, List<Integer> path, int index) {
        int medal = getMedal(path, index);
        if (medal == 0 || giveIfRoom(chr, medal)) {
            return;
        }
        List<String> owed = owed(chr);
        if (!owed.contains(String.valueOf(medal))) {
            owed.add(String.valueOf(medal));
            chr.getQuestManager().setHiddenRecord(OWED_QR, String.join(",", owed));
        }
        chr.chatMessage("Your Equip inventory is full. " + StringData.getItemStringById(medal)
                + " will be given at your next login or level up with a free slot.");
    }

    /** Gives the medals a full Equip tab held back. */
    public static void giveOwed(Char chr) {
        List<String> owed = owed(chr);
        if (owed.isEmpty()) {
            return;
        }
        owed.removeIf(id -> !id.chars().allMatch(Character::isDigit) || giveIfRoom(chr, Integer.parseInt(id)));
        chr.getQuestManager().setHiddenRecord(OWED_QR, String.join(",", owed));
    }

    private static List<String> owed(Char chr) {
        String value = chr.getQuestManager().getHiddenRecord(OWED_QR);
        List<String> ids = new ArrayList<>();
        if (value != null && !value.isEmpty()) {
            for (String id : value.split(",")) {
                ids.add(id.trim());
            }
        }
        return ids;
    }

    /** @return whether the character holds or wears the medal now */
    private static boolean giveIfRoom(Char chr, int medal) {
        var sm = chr.getScriptManager();
        if (sm.isEquipped(medal) || sm.hasItem(medal)) {
            return true;
        }
        if (!chr.canHold(medal, 1)) {
            return false;
        }
        sm.giveItem(medal);
        return true;
    }
}
