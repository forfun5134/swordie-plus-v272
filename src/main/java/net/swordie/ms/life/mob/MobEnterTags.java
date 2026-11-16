package net.swordie.ms.life.mob;

import net.swordie.ms.loaders.DataTable;

import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * What GMS sends with each monster entering a map (MOB_ENTER_FIELD) that the WZ data does not hold: the name before it,
 * per map (resources/data/mob-enter-tags.tsv), and the templates the client aims at their controller
 * (resources/data/mob-controller-target.tsv).
 */
public final class MobEnterTags {

    private static final Supplier<Map<Integer, String>> TAGS = DataTable.cached("mob-enter-tags",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("field"), r -> r.str("tag").trim())));
    private static final Supplier<Set<Integer>> CONTROLLER_TARGETS = DataTable.cached("mob-controller-target",
            t -> t.rows().stream().map(r -> r.i("template")).collect(Collectors.toUnmodifiableSet()));

    private MobEnterTags() {
    }

    public static String forField(int fieldId) {
        return TAGS.get().getOrDefault(fieldId, "");
    }

    public static boolean targetsController(int templateId) {
        return CONTROLLER_TARGETS.get().contains(templateId);
    }
}
