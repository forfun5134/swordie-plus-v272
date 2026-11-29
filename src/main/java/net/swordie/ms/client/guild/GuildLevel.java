package net.swordie.ms.client.guild;

import net.swordie.ms.loaders.DataTable;

import java.util.function.Supplier;

/**
 * Guild levels from the guild EXP (total points) each level starts at: the levels row of
 * resources/data/guild-contents-table.tsv, the same values GUILD_CONTENTS_TABLE sends the client.
 */
public final class GuildLevel {

    private static final Supplier<int[]> STARTS = DataTable.cached("guild-contents-table", t -> {
        for (var r : t.rows()) {
            if (r.str("kind").trim().equals("levels")) {
                return r.ints("value");
            }
        }
        throw new IllegalStateException("guild-contents-table.tsv has no levels row");
    });

    private GuildLevel() {
    }

    public static int max() {
        return STARTS.get().length;
    }

    /** The total guild EXP the level starts at; Integer.MAX_VALUE past the last level. */
    public static int start(int level) {
        int[] starts = STARTS.get();
        if (level > starts.length) {
            return Integer.MAX_VALUE;
        }
        return starts[Math.max(1, level) - 1];
    }

    /** The highest level the total guild EXP has reached. */
    public static int forPoints(int points) {
        int level = 1;
        while (level < max() && points >= start(level + 1)) {
            level++;
        }
        return level;
    }
}
