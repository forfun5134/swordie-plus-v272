package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.events.ItemBurningEquipment;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.EnchantStat;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The Star Force stats of Item Burning Plus's Challenger equipment as GMS gives them
 * (resources/data/burning-events/challenger-star-force.tsv). They replace the server's own Star Force stats on the
 * pieces the event bound only; every other item keeps the server's table.
 */
public final class ChallengerStarForce {
    private static final Logger log = LogManager.getLogger(ChallengerStarForce.class);

    private static final String FILE = "challenger-star-force";
    private static final String SETS_RULE = "item.equipment_sets";
    private static final Set<String> USABLE = Set.of("RESOLVED", "CONFLICT_RESOLVED");
    private static final List<EnchantStat> STATS = List.of(EnchantStat.STR, EnchantStat.DEX, EnchantStat.INT,
            EnchantStat.LUK);
    private static final List<EnchantStat> ATTACKS = List.of(EnchantStat.PAD, EnchantStat.MAD);
    /** the stars whose gains follow the item's own attack (GROWTH) */
    private static final int GROWTH_STARS = 15;
    private static final int GROWTH_STEP = 50;

    private enum Part { ARMOR, GLOVES, WEAPON }

    private enum Stat { STAT, ATT, HP, MP }

    private record Key(Part part, int level, int stars) {
    }

    private record Gain(int value, boolean growth) {
    }

    private record Table(Set<Integer> sets, Map<Key, Map<Stat, Gain>> gains) {
    }

    private static volatile Table table;

    private ChallengerStarForce() {
    }

    /**
     * Replaces the server's Star Force stats of an 8-stage Item Burning Plus piece (one the event bound) with the
     * event's; every other item, v272's Challenger gear of the same sets included, is left alone.
     */
    static void apply(Equip equip, Map<EnchantStat, Integer> stats) {
        EquipItemInfo info = equip.getInfo();
        if (info == null || equip.getChuc() <= 0) {
            return;
        }
        Table t = table();
        if (!t.sets().contains(info.getSetItemID()) || !ItemBurningEquipment.isBound(equip)) {
            return;
        }
        Part part = ItemConstants.isWeapon(equip.getItemId()) ? Part.WEAPON
                : ItemConstants.isGlove(equip.getItemId()) ? Part.GLOVES : Part.ARMOR;
        Map<Stat, Gain> gains = t.gains().get(new Key(part, info.getrLevel(), equip.getChuc()));
        if (gains == null) {
            return;
        }
        Gain stat = gains.get(Stat.STAT);
        if (stat != null) {
            for (EnchantStat es : STATS) {
                if (stats.getOrDefault(es, 0) > 0) {
                    stats.put(es, stat.value());
                }
            }
        }
        Gain att = gains.get(Stat.ATT);
        if (att != null) {
            for (EnchantStat es : ATTACKS) {
                if (stats.containsKey(es)) {
                    int own = es == EnchantStat.PAD ? equip.getiPad() : equip.getiMad();
                    stats.put(es, att.value() + (att.growth() ? growth(own, equip.getChuc()) : 0));
                }
            }
        }
        if (gains.containsKey(Stat.HP)) {
            stats.put(EnchantStat.MHP, gains.get(Stat.HP).value());
        }
        if (gains.containsKey(Stat.MP)) {
            stats.put(EnchantStat.MMP, gains.get(Stat.MP).value());
        }
    }

    /** @return what stars 1 to 15 add on top of this attack, each floor(attack / 50) + 1 of the attack so far */
    public static int growth(int attack, int stars) {
        int total = 0;
        for (int i = 0; i < Math.min(stars, GROWTH_STARS); i++) {
            int add = (attack + total) / GROWTH_STEP + 1;
            total += add;
        }
        return total;
    }

    private static Table table() {
        Table t = table;
        if (t == null) {
            t = read();
            table = t;
        }
        return t;
    }

    private static Table read() {
        try {
            BurningEventData profile = BurningEventData.load();
            Set<Integer> sets = new HashSet<>();
            Arrays.stream(profile.rule(SETS_RULE).split(";")).map(String::trim).map(Integer::parseInt)
                    .forEach(sets::add);
            Map<Key, Map<Stat, Gain>> gains = new HashMap<>();
            DataTable data = DataTable.read(BurningEventData.DIR.resolve(FILE + ".tsv"), FILE);
            for (DataTable.Row row : data.rows()) {
                if (!USABLE.contains(row.str("status").trim())) {
                    log.error("[Burning events] " + FILE + " line " + row.line() + " is " + row.str("status")
                            + ": Challenger equipment keeps the server's Star Force stats");
                    return new Table(Set.of(), Map.of());
                }
                Key key = new Key(Part.valueOf(row.str("part").trim()), row.i("level"), row.i("stars"));
                gains.computeIfAbsent(key, k -> new HashMap<>()).put(Stat.valueOf(row.str("stat").trim()),
                        new Gain(row.i("value"), row.str("rule").trim().equals("GROWTH")));
            }
            return new Table(Set.copyOf(sets), Map.copyOf(gains));
        } catch (RuntimeException e) {
            log.error("[Burning events] Could not read " + FILE + ": Challenger equipment keeps the server's Star "
                    + "Force stats", e);
            return new Table(Set.of(), Map.of());
        }
    }
}
