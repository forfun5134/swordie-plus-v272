package net.swordie.ms.handlers.user;

import net.swordie.ms.loaders.DataTable;

import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Whether GMS unlocks the client after a skill cast that went through (resources/data/skill-use-unlock.tsv). The client
 * locks only for some skills' senders, and GMS answers exactly those with the empty excl stat change.
 */
public final class SkillUseUnlock {

    private static final Supplier<Map<Integer, Boolean>> UNLOCKS = DataTable.cached("skill-use-unlock",
            t -> t.rows().stream().collect(Collectors.toUnmodifiableMap(r -> r.i("skill"), r -> r.b("unlock"))));

    private SkillUseUnlock() {}

    /** A skill in no GMS log keeps the unlock: a missing one leaves the client locked. */
    public static boolean unlocksAfterCast(int skillId) {
        return UNLOCKS.get().getOrDefault(skillId, true);
    }
}
