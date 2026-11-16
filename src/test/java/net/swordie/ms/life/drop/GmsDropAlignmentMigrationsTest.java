package net.swordie.ms.life.drop;

import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GmsDropAlignmentMigrationsTest {
    private static final Path FIELD_MATERIALS = Path.of("sql/migration/V276_Field_Material_Rates_GMS.sql");
    private static final Path BOSS_REWARDS = Path.of("sql/migration/V277_Boss_Rewards_Client_Lists.sql");
    private static final Path DROPLETS_NODESTONES = Path.of("sql/migration/V278_Droplet_Stones_And_Nodestones.sql");
    private static final Path RARE_RATES_LISTED = Path.of("sql/migration/V283_Boss_Rare_Rates_And_Listed_Rewards.sql");
    private static final Pattern GUARDED_UPDATE = Pattern.compile(
            "UPDATE mob_drops SET chance = (\\d+) WHERE mobid = (\\d+) AND itemid = (\\d+) AND chance = (\\d+) AND minquant = (\\d+) AND maxquant = (\\d+);");
    private static final Pattern GUARDED_INSERT = Pattern.compile(
            "INSERT INTO mob_drops \\(mobid, itemid, chance, minquant, maxquant\\) SELECT (\\d+), (\\d+), (\\d+), (\\d+), (\\d+) FROM DUAL "
                    + "WHERE NOT EXISTS \\(SELECT 1 FROM mob_drops WHERE mobid = (\\d+) AND itemid = (\\d+)\\);");
    private static final Pattern SWAP = Pattern.compile("UPDATE mob_drops SET itemid = (\\d+) WHERE .*");
    private static final int TWISTED_TIME = 4021031;
    private static final int REBIRTH_FLAME = 2048716;
    private static final int OLD_VESTIGE_COUPON = 2831435;
    private static final int VESTIGE_COUPON = 2831464;
    private static final int CHAOS_SCROLL_OF_GOODNESS_60 = 2049179;
    private static final int NODESTONE = 2435719;
    private static final Set<Integer> DROPLET_STONES = Set.of(4001878, 4001889);
    private static final Set<Integer> SYMBOL_COUPONS = Set.of(2636137, 2636138, 2636320, 2636321, 2636395, 2636553, 2638105, 2831353);
    private static final Set<Integer> RING_BOXES = Set.of(2028407, 2028408, 2028409, 2028410);
    private static final Set<Integer> PITCHED = Set.of(1012632, 1022278, 1032316, 1113306, 1122430, 1132308);
    private static final Set<Integer> DAWN = Set.of(1012757, 1032330, 1122443);
    private static final int GUARDIAN_ANGEL_RING = 1113313;
    private static final int GRINDSTONE_OF_LIFE = 2539001;
    private static final int GRINDSTONE_OF_FAITH = 2539003;
    private static final int BONUS_MYSTICAL_CUBE = 2730008;
    private static final Set<Integer> UMBRA_BOXES = Set.of(2633914, 2633915);
    private static final Set<Integer> SOL_ERDA = Set.of(2636421, 2636422);

    private static List<String> statements(Path migration) throws IOException {
        return Files.readAllLines(migration).stream()
                .filter(l -> !l.isBlank() && !l.startsWith("--")).map(String::trim).toList();
    }

    private static int measuredPer10000(int item, int newChance) {
        if (item == TWISTED_TIME) {
            return 24;
        }
        if (item / 1000 == 4000) {
            return newChance == 6000 ? 5780 : 949;
        }
        return 0;
    }

    @Test
    public void fieldMaterialUpdatesMatchTheOldRowAndMoveOnlyTheMeasuredFamilies() throws IOException {
        List<String> statements = statements(FIELD_MATERIALS);
        assertFalse(statements.isEmpty());
        for (String s : statements) {
            Matcher m = GUARDED_UPDATE.matcher(s);
            assertTrue("unguarded: " + s, m.matches());
            int newChance = Integer.parseInt(m.group(1));
            int item = Integer.parseInt(m.group(3));
            int oldChance = Integer.parseInt(m.group(4));
            int family = item / 1000;
            boolean etc = family == 4000 && oldChance == 7500 && (newChance == 6000 || newChance == 500);
            boolean ore = Set.of(4004, 4006, 4007, 4020).contains(family) && oldChance == 7500 && newChance == 50;
            boolean twistedTime = item == TWISTED_TIME && oldChance == 50 && newChance == 35;
            assertTrue(s, etc || ore || twistedTime);
        }
    }

    @Test
    public void everyFieldMaterialChanceLandsNearerTheGmsRateThanTheOldOne() throws IOException {
        for (String s : statements(FIELD_MATERIALS)) {
            Matcher m = GUARDED_UPDATE.matcher(s);
            assertTrue(m.matches());
            int newChance = Integer.parseInt(m.group(1));
            int item = Integer.parseInt(m.group(3));
            int oldChance = Integer.parseInt(m.group(4));
            int measured = measuredPer10000(item, newChance);
            assertTrue(s, Math.abs(newChance - measured) < Math.abs(oldChance - measured));
        }
    }

    @Test
    public void bossRewardsAddNoFlameOrOldCouponAndEveryInsertChecksFirst() throws IOException {
        List<String> statements = statements(BOSS_REWARDS);
        assertFalse(statements.isEmpty());
        for (String s : statements) {
            if (s.startsWith("INSERT")) {
                Matcher m = GUARDED_INSERT.matcher(s);
                assertTrue("unguarded: " + s, m.matches());
                assertEquals(s, m.group(1), m.group(6));
                assertEquals(s, m.group(2), m.group(7));
                int item = Integer.parseInt(m.group(2));
                assertFalse(s, item == REBIRTH_FLAME || item == OLD_VESTIGE_COUPON);
            } else if (s.startsWith("UPDATE")) {
                Matcher m = SWAP.matcher(s);
                assertTrue(s, m.matches());
                int to = Integer.parseInt(m.group(1));
                assertTrue(s, to == VESTIGE_COUPON || to == CHAOS_SCROLL_OF_GOODNESS_60);
            } else {
                assertTrue(s, s.startsWith("DELETE"));
            }
        }
    }

    @Test
    public void dropletStonesGoToTheLowestChanceAndNodestonesKeepTheirRate() throws IOException {
        List<String> statements = statements(DROPLETS_NODESTONES);
        assertFalse(statements.isEmpty());
        for (String s : statements) {
            Matcher update = GUARDED_UPDATE.matcher(s);
            Matcher insert = GUARDED_INSERT.matcher(s);
            if (update.matches()) {
                assertTrue(s, DROPLET_STONES.contains(Integer.parseInt(update.group(3))));
                assertEquals(s, "1", update.group(1));
                assertEquals(s, "200", update.group(4));
            } else {
                assertTrue("unguarded: " + s, insert.matches());
                int item = Integer.parseInt(insert.group(2));
                int chance = Integer.parseInt(insert.group(3));
                assertTrue(s, DROPLET_STONES.contains(item) ? chance == 1 : item == NODESTONE && chance == 200);
            }
        }
    }

    private static int rareItemChance(int item) {
        if (PITCHED.contains(item)) {
            return 40;
        }
        if (DAWN.contains(item)) {
            return 250;
        }
        if (RING_BOXES.contains(item)) {
            return 140;
        }
        if (item == GUARDIAN_ANGEL_RING) {
            return 530;
        }
        if (item == GRINDSTONE_OF_LIFE) {
            return 330;
        }
        return -1;
    }

    @Test
    public void rareItemsTakeTheDecidedChancesAndCouponsDropToOneInTenThousand() throws IOException {
        int rare = 0;
        int coupons = 0;
        for (String s : statements(RARE_RATES_LISTED)) {
            Matcher m = GUARDED_UPDATE.matcher(s);
            if (!m.matches()) {
                continue;
            }
            int newChance = Integer.parseInt(m.group(1));
            int item = Integer.parseInt(m.group(3));
            int oldChance = Integer.parseInt(m.group(4));
            if (SYMBOL_COUPONS.contains(item)) {
                assertEquals(s, 990, oldChance);
                assertEquals(s, 100, newChance);
                coupons++;
            } else {
                assertEquals(s, rareItemChance(item), newChance);
                assertTrue(s, oldChance != newChance);
                rare++;
            }
        }
        assertEquals(42, rare);
        assertEquals(68, coupons);
        assertEquals(1, DropTuning.scaledChance(100, DropTuning.PERCENT));
    }

    @Test
    public void listedRewardsInsertOnlyWhenMissingAtTheChancesOfTheSameItem() throws IOException {
        int inserts = 0;
        for (String s : statements(RARE_RATES_LISTED)) {
            if (s.startsWith("UPDATE")) {
                assertTrue("unguarded: " + s, GUARDED_UPDATE.matcher(s).matches());
                continue;
            }
            Matcher m = GUARDED_INSERT.matcher(s);
            assertTrue("unguarded: " + s, m.matches());
            assertEquals(s, m.group(1), m.group(6));
            assertEquals(s, m.group(2), m.group(7));
            int item = Integer.parseInt(m.group(2));
            int chance = Integer.parseInt(m.group(3));
            assertFalse(s, item == BONUS_MYSTICAL_CUBE || item == REBIRTH_FLAME);
            if (item == CHAOS_SCROLL_OF_GOODNESS_60) {
                assertEquals(s, 800, chance);
            } else if (UMBRA_BOXES.contains(item)) {
                assertEquals(s, 300, chance);
            } else if (SOL_ERDA.contains(item) || item == GRINDSTONE_OF_FAITH) {
                assertEquals(s, 10000, chance);
            } else {
                assertEquals(s, rareItemChance(item), chance);
            }
            assertEquals(s, "1", m.group(4));
            assertEquals(s, "1", m.group(5));
            inserts++;
        }
        assertEquals(37, inserts);
    }
}
