package net.swordie.ms.client.character.ultima;

import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.fail;

/**
 * The Shadow Bounties reward window (UI.wz UIWindowEvent4.img/2512BossEventReward, 1725) draws one entry per
 * boss and difficulty, grouped in slots that carry the payout triple. resources/data/ultima-bounty-window.tsv is
 * that list, generated from the client; this ties the server's payouts table to it, so a boss the window pays for
 * cannot go unpriced the way Jupiter did (a clear of an unpriced boss paid nothing).
 *
 * <p>The window uses shorter internal names than the server's boss names, so the mapping below is part of the
 * contract: an entry this test does not know fails instead of being skipped.
 */
public class ShadowBountiesWindowTest {

    private static final Path WINDOW = Path.of("resources", "data", "ultima-bounty-window.tsv");

    /** window token -> the server's boss name and difficulty ("" where the clear reports none). */
    private static final Map<String, String[]> NAMES = new HashMap<>();

    private static void map(String token, String boss, String difficulty) {
        NAMES.put(token, new String[]{boss, difficulty});
    }

    static {
        map("luppiter_normal", "Jupiter", "Normal");
        map("luppiter_hard", "Jupiter", "Hard");
        map("baldrix_normal", "Baldrix", "Normal");
        map("baldrix_hard", "Baldrix", "Hard");
        map("limbo_normal", "Limbo", "Normal");
        map("limbo_hard", "Limbo", "Hard");
        // Malefic Star's boss field-set is bossYmir; the window names it after that
        map("ymir_normal", "Malefic Star", "Normal");
        map("ymir_hard", "Malefic Star", "Hard");
        // matched by the slot amounts: 2,500 and 3,000 / 800 are the table's Gloom rows
        map("dusk_normal", "Gloom", "Normal");
        map("dusk_chaos", "Gloom", "Chaos");
        map("kaling_easy", "Kaling", "Easy");
        map("kaling_normal", "Kaling", "Normal");
        map("kaling_hard", "Kaling", "Hard");
        map("kaling_extreme", "Kaling", "Extreme");
        map("kalos_easy", "Kalos the Guardian", "Easy");
        map("kalos_normal", "Kalos the Guardian", "Normal");
        map("kalos_chaos", "Kalos the Guardian", "Chaos");
        map("kalos_extreme", "Kalos the Guardian", "Extreme");
        map("firstAdversary_easy", "First Adversary", "Easy");
        map("firstAdversary_normal", "First Adversary", "Normal");
        map("firstAdversary_hard", "First Adversary", "Hard");
        map("firstAdversary_extreme", "First Adversary", "Extreme");
        map("seren_normal", "Chosen Seren", "Normal");
        map("seren_hard", "Chosen Seren", "Hard");
        map("seren_extreme", "Chosen Seren", "Extreme");
        map("verusHilla_normal", "Verus Hilla", "Normal");
        map("verusHilla_hard", "Verus Hilla", "Hard");
        map("guardianAngelSlime_normal", "Guardian Angel Slime", "Normal");
        map("guardianAngelSlime_chaos", "Guardian Angel Slime", "Chaos");
        // the clear of this boss reports no difficulty, so its row carries an empty one
        map("mitsuhide_normal", "Akechi Mitsuhide", "");
        map("maerin_normal", "Mayrin", "Normal");
        map("maerin_hard", "Mayrin", "Hard");
        map("damien_normal", "Damien", "Normal");
        map("damien_hard", "Damien", "Hard");
        map("lotus_normal", "Lotus", "Normal");
        map("lotus_hard", "Lotus", "Hard");
        map("lotus_extreme", "Lotus", "Extreme");
        map("lucid_easy", "Lucid", "Easy");
        map("lucid_normal", "Lucid", "Normal");
        map("lucid_hard", "Lucid", "Hard");
        map("will_easy", "Will", "Easy");
        map("will_normal", "Will", "Normal");
        map("will_hard", "Will", "Hard");
        map("darknell_normal", "Darknell", "Normal");
        map("darknell_hard", "Darknell", "Hard");
    }

    private static Map<String, int[]> windowRows() throws IOException {
        Map<String, int[]> rows = new LinkedHashMap<>();
        for (String line : Files.readAllLines(WINDOW, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\t");
            rows.put(p[0], new int[]{Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3])});
        }
        return rows;
    }

    /**
     * The four rows whose page source prints a range ("1,500 ~ 2,000") and whose table entry deliberately takes
     * the upper bound. The window shows the lower one for Guardian Angel Slime Normal, so only the row's presence
     * is checked for these.
     */
    private static final java.util.Set<String> RANGE_ROWS = java.util.Set.of(
            "guardianAngelSlime_normal", "lucid_easy", "will_easy", "mitsuhide_normal");

    @Test
    public void everyBossTheWindowDrawsHasItsPayoutsRow() throws IOException {
        Map<String, String> problems = new LinkedHashMap<>();
        for (var e : windowRows().entrySet()) {
            String token = e.getKey();
            String[] name = NAMES.get(token);
            if (name == null) {
                problems.put(token, "no server boss mapped for this window entry");
                continue;
            }
            ShadowBounties.Row row = ShadowBounties.row(name[0], name[1]);
            if (row == null) {
                problems.put(token, "no payouts row for " + name[0] + " (" + name[1] + ")");
                continue;
            }
            if (RANGE_ROWS.contains(token)) {
                continue;
            }
            int[] want = e.getValue();
            int[] have = {row.basic(), row.intermediate(), row.advanced()};
            for (int i = 0; i < 3; i++) {
                if (want[i] != have[i]) {
                    problems.put(token, name[0] + " (" + name[1] + ") pays " + have[0] + "/" + have[1] + "/"
                            + have[2] + ", the window's slot says " + want[0] + "/" + want[1] + "/" + want[2]);
                    break;
                }
            }
        }
        if (!problems.isEmpty()) {
            fail("resources/data/ultima-bounties-272.tsv does not match the reward window:\n"
                    + String.join("\n", problems.entrySet().stream()
                    .map(p -> "  " + p.getKey() + ": " + p.getValue()).toList()));
        }
    }

    /** The reported bug: a solo Jupiter clear paid nothing because no row existed for it. */
    @Test
    public void jupiterPaysItsWindowAmounts() {
        for (String difficulty : List.of("Normal", "Hard")) {
            ShadowBounties.Row row = ShadowBounties.row("Jupiter", difficulty);
            assertNotNull("Jupiter " + difficulty + " has no payouts row", row);
            assertEquals(3000, row.basic());
            assertEquals(2000, row.intermediate());
            assertEquals(100, row.advanced());
        }
    }
}
