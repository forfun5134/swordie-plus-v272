package net.swordie.ms.client.character.events;

import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.world.events.Track;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Item Burning Plus as a rule profile describes it: the box, the Challenger sets and body parts the box fills, Zero's
 * weapon slots and what every stage sets on each piece. Built only from an available track's rows, so an unresolved
 * value never reaches an item; a row it can't read throws, which keeps the whole track from running.
 */
public final class ItemBurningProfile {

    static final String BOX = "item.box";
    static final String SETS = "item.equipment_sets";
    static final String SLOTS = "item.slots";
    static final String ZERO_OVERLAY = "item.zero_overlay";
    /** the body part of a weapon (BodyPart.Weapon) */
    public static final int WEAPON_SLOT = 11;

    private static final String ALL = "ALL";
    private static final String ARMOR = "ARMOR";
    private static final String WEAPON = "WEAPON";
    private static final String JOB_PREFIX = "JOB:";
    /** every class profile but Xenon's and Demon Avenger's */
    private static final String ORDINARY = "ORDINARY";
    private static final String SCOPE_REGULAR = "REGULAR";
    private static final String SCOPE_HEROIC = "HEROIC";
    private static final String SCOPE_INTERACTIVE = "INTERACTIVE";
    private static final int POTENTIAL_LINES = 3;

    /** What a stage's row sets on a piece. */
    public enum Perk {
        /** the stars, replacing the piece's */
        STAR_FORCE,
        /** the three potential lines */
        POTENTIAL,
        /** the three bonus potential lines */
        BONUS_POTENTIAL,
        /** bonus stats (flames) */
        BONUS_STATS,
        /** stats on top of the item's own data, as scrolls add them */
        SCROLL_STATS,
        /** the weapon's attack flame by the weapon's own base attack ({@code base:flame,...}) */
        WEAPON_ATTACK_FLAME
    }

    /** A stat a BONUS_STATS or SCROLL_STATS value names: some only flames have, some only scrolls. */
    public enum Stat {
        STR(true, true), DEX(true, true), INT(true, true), LUK(true, true), ATT(true, true), MATT(true, true),
        DEF(true, true), HP(true, true), MP(true, true),
        /** All Stats %, a flame */
        ALL_STAT(false, true), BOSS(false, true), DAMAGE(false, true),
        /** STR, DEX, INT and LUK each, a scroll */
        ALL(true, false);

        private final boolean scroll;
        private final boolean flame;

        Stat(boolean scroll, boolean flame) {
            this.scroll = scroll;
            this.flame = flame;
        }

        public boolean scroll() {
            return scroll;
        }

        public boolean flame() {
            return flame;
        }
    }

    /**
     * The class profile a piece's values follow: the main stat's four ordinary profiles (main, secondary and attack
     * stat), and Xenon's and Demon Avenger's own.
     */
    public enum ClassProfile {
        STR, DEX, INT, LUK, XENON, DA;

        public boolean ordinary() {
            return this != XENON && this != DA;
        }

        /** @return whether the attack it raises is Magic ATT */
        public boolean magic() {
            return this == INT;
        }
    }

    /**
     * What a piece holds at a stage: null or empty for a part no row sets yet.
     *
     * @param starForce      the stars, or null
     * @param potential      three option ids, or null
     * @param bonusPotential three option ids, or null
     * @param weaponFlame    the attack flame by the weapon's base attack, empty for none
     */
    public record EquipState(Integer starForce, int[] potential, int[] bonusPotential, Map<Stat, Integer> bonusStats,
                             Map<Stat, Integer> scrollStats, Map<Integer, Integer> weaponFlame) {
        public EquipState {
            bonusStats = bonusStats.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(bonusStats));
            scrollStats = scrollStats.isEmpty() ? Map.of() : Collections.unmodifiableMap(new EnumMap<>(scrollStats));
            weaponFlame = Map.copyOf(weaponFlame);
        }

        public boolean isEmpty() {
            return starForce == null && potential == null && bonusPotential == null && bonusStats.isEmpty()
                    && scrollStats.isEmpty() && weaponFlame.isEmpty();
        }
    }

    /** One equipment row. */
    record Change(int stage, String scope, String jobs, String slots, Perk perk, String value, String where) {
    }

    private final int box;
    private final List<Integer> sets;
    private final List<Integer> slots;
    private final Set<Integer> zeroOverlay;
    private final int stages;
    private final List<Change> changes;

    private ItemBurningProfile(int box, List<Integer> sets, List<Integer> slots, Set<Integer> zeroOverlay, int stages,
                               List<Change> changes) {
        this.box = box;
        this.sets = sets;
        this.slots = slots;
        this.zeroOverlay = zeroOverlay;
        this.stages = stages;
        this.changes = changes;
    }

    /**
     * @return the track's equipment rules
     * @throws IllegalStateException Item Burning Plus is unavailable in the profile, or one of its rows can't be read
     */
    public static ItemBurningProfile of(BurningEventData profile) {
        Track track = Track.ITEM_BURNING_PLUS;
        if (!profile.available(track)) {
            throw new IllegalStateException(track + " is unavailable: " + String.join("; ", profile.blockers(track)));
        }
        int box = number(profile.rule(BOX), BOX);
        List<Integer> sets = numbers(profile.rule(SETS), SETS);
        List<Integer> slots = numbers(profile.rule(SLOTS), SLOTS);
        Set<Integer> zero = Collections.unmodifiableSet(new LinkedHashSet<>(numbers(profile.rule(ZERO_OVERLAY),
                ZERO_OVERLAY)));
        if (!slots.contains(WEAPON_SLOT) || !zero.contains(WEAPON_SLOT)) {
            throw new IllegalStateException(SLOTS + " and " + ZERO_OVERLAY + " must both hold the weapon slot");
        }
        int stages = 0;
        for (BurningEventData.Row row : profile.rows(BurningEventData.Table.STAGES, track)) {
            int stage = row.i("stage");
            if (stage != stages + 1) {
                throw new IllegalStateException("stages line " + row.line() + " is stage " + stage + ", not "
                        + (stages + 1));
            }
            stages = stage;
        }
        List<Change> changes = new ArrayList<>();
        for (BurningEventData.Row row : profile.rows(BurningEventData.Table.EQUIPMENT, track)) {
            changes.add(change(row, stages));
        }
        if (changes.stream().noneMatch(c -> c.stage() == 0)) {
            throw new IllegalStateException("the equipment table has no stage 0 (the issued state)");
        }
        return new ItemBurningProfile(box, sets, slots, zero, stages, List.copyOf(changes));
    }

    private static Change change(BurningEventData.Row row, int stages) {
        String where = "equipment line " + row.line() + " (" + row.manifest() + ")";
        int stage;
        try {
            stage = row.i("stage");
        } catch (NumberFormatException e) {
            throw new IllegalStateException(where + " has no stage");
        }
        if (stage < 0 || stage > stages) {
            throw new IllegalStateException(where + " is stage " + stage + " of " + stages);
        }
        String scope = row.str("world_scope");
        if (!scope.equals(SCOPE_REGULAR) && !scope.equals(SCOPE_HEROIC) && !scope.equals(SCOPE_INTERACTIVE)) {
            throw new IllegalStateException(where + " has world scope " + scope);
        }
        String jobs = row.str("jobs");
        if (jobs.startsWith(JOB_PREFIX)) {
            number(jobs.substring(JOB_PREFIX.length()), where);
        } else if (!jobs.equals(ALL) && !jobs.equals(ORDINARY) && profileNamed(jobs) == null) {
            number(jobs, where);
        }
        String slots = row.str("slots");
        if (!slots.equals(ALL) && !slots.equals(ARMOR) && !slots.equals(WEAPON)) {
            numbers(slots, where);
        }
        Perk perk;
        try {
            perk = Perk.valueOf(row.str("perk"));
        } catch (IllegalArgumentException e) {
            throw new IllegalStateException(where + " has perk " + row.str("perk") + ", which nothing applies yet");
        }
        Change change = new Change(stage, scope, jobs, slots, perk, row.str("value"), where);
        apply(change, new Builder());
        return change;
    }

    private static ClassProfile profileNamed(String name) {
        for (ClassProfile p : ClassProfile.values()) {
            if (p.name().equals(name)) {
                return p;
            }
        }
        return null;
    }

    /** @return the Item Burning Box the track hands out */
    public int box() {
        return box;
    }

    /** @return the Challenger sets the box chooses from */
    public List<Integer> sets() {
        return sets;
    }

    /** @return the body parts the box fills, in the client's order */
    public List<Integer> slots() {
        return slots;
    }

    /** @return the body parts the box fills for this character: Zero's weapon comes from its own Lapis and Lazuli */
    public List<Integer> issuedSlots(boolean zero) {
        return zero ? slots.stream().filter(s -> !zeroOverlay.contains(s)).toList() : slots;
    }

    /** @return Zero's weapon slots, whose worn Lapis or Lazuli count toward the Challenger set */
    public Set<Integer> zeroOverlay() {
        return zeroOverlay;
    }

    /** @return the number of stages; stage 0 is the issued equipment */
    public int stages() {
        return stages;
    }

    /**
     * @param setId    the piece's Challenger set
     * @param profile  the character's class profile
     * @param jobGroup the character's job / 100
     * @param slot     the piece's body part
     * @return the piece's preset at the stage: for each perk, the rows of the latest stage up to {@code stage} that
     * sets it (a stage's preset replaces the earlier one; rows of one stage add up)
     */
    public EquipState state(int stage, boolean heroic, int setId, ClassProfile profile, int jobGroup, int slot) {
        if (stage < 0 || stage > stages) {
            throw new IllegalArgumentException("stage " + stage + " of " + stages);
        }
        Map<Perk, Integer> latest = new EnumMap<>(Perk.class);
        for (Change c : changes) {
            if (c.stage() <= stage && appliesTo(c, heroic, setId, profile, jobGroup, slot)) {
                latest.merge(c.perk(), c.stage(), Math::max);
            }
        }
        Builder b = new Builder();
        for (Change c : changes) {
            if (latest.getOrDefault(c.perk(), -1) == c.stage() && appliesTo(c, heroic, setId, profile, jobGroup, slot)) {
                apply(c, b);
            }
        }
        return b.build();
    }

    private static boolean appliesTo(Change c, boolean heroic, int setId, ClassProfile profile, int jobGroup,
                                     int slot) {
        boolean scope = switch (c.scope()) {
            case SCOPE_HEROIC -> heroic;
            case SCOPE_INTERACTIVE -> !heroic;
            default -> true;
        };
        if (!scope) {
            return false;
        }
        String jobs = c.jobs();
        if (jobs.startsWith(JOB_PREFIX)) {
            if (Integer.parseInt(jobs.substring(JOB_PREFIX.length())) != jobGroup) {
                return false;
            }
        } else if (jobs.equals(ORDINARY)) {
            if (!profile.ordinary()) {
                return false;
            }
        } else if (profileNamed(jobs) != null) {
            if (profileNamed(jobs) != profile) {
                return false;
            }
        } else if (!jobs.equals(ALL) && Integer.parseInt(jobs) != setId) {
            return false;
        }
        return switch (c.slots()) {
            case ALL -> true;
            case ARMOR -> slot != WEAPON_SLOT;
            case WEAPON -> slot == WEAPON_SLOT;
            default -> numbers(c.slots(), c.where()).contains(slot);
        };
    }

    private static final class Builder {
        private Integer starForce;
        private int[] potential;
        private int[] bonusPotential;
        private final Map<Stat, Integer> bonusStats = new EnumMap<>(Stat.class);
        private final Map<Stat, Integer> scrollStats = new EnumMap<>(Stat.class);
        private final Map<Integer, Integer> weaponFlame = new TreeMap<>();

        EquipState build() {
            return new EquipState(starForce, potential, bonusPotential, bonusStats, scrollStats, weaponFlame);
        }
    }

    private static void apply(Change c, Builder b) {
        switch (c.perk()) {
            case STAR_FORCE -> b.starForce = nonNegative(c.value(), c.where());
            case POTENTIAL -> b.potential = lines(c.value(), c.where());
            case BONUS_POTENTIAL -> b.bonusPotential = lines(c.value(), c.where());
            case BONUS_STATS -> b.bonusStats.putAll(stats(c.value(), false, c.where()));
            case SCROLL_STATS -> b.scrollStats.putAll(stats(c.value(), true, c.where()));
            case WEAPON_ATTACK_FLAME -> b.weaponFlame.putAll(byBase(c.value(), c.where()));
        }
    }

    private static Map<Integer, Integer> byBase(String value, String where) {
        Map<Integer, Integer> res = new TreeMap<>();
        for (String part : value.split(",")) {
            String[] kv = part.trim().split(":");
            if (kv.length != 2) {
                throw new IllegalStateException(where + " has a bad base:flame pair " + part);
            }
            res.put(nonNegative(kv[0], where), nonNegative(kv[1], where));
        }
        return res;
    }

    private static int[] lines(String value, String where) {
        List<Integer> ids = new ArrayList<>();
        for (String part : value.split(",")) {
            ids.add(number(part, where));
        }
        // a line of 0 is an empty line (a Unique preset has two)
        if (ids.size() != POTENTIAL_LINES || ids.get(0) <= 0 || ids.stream().anyMatch(id -> id < 0)) {
            throw new IllegalStateException(where + " needs " + POTENTIAL_LINES + " option ids, not " + value);
        }
        return ids.stream().mapToInt(Integer::intValue).toArray();
    }

    private static Map<Stat, Integer> stats(String value, boolean scroll, String where) {
        Map<Stat, Integer> res = new EnumMap<>(Stat.class);
        for (String part : value.split(",")) {
            String[] kv = part.trim().split(":");
            if (kv.length != 2) {
                throw new IllegalStateException(where + " has a bad stat " + part);
            }
            Stat stat;
            try {
                stat = Stat.valueOf(kv[0].trim());
            } catch (IllegalArgumentException e) {
                throw new IllegalStateException(where + " has an unknown stat " + kv[0]);
            }
            if (scroll ? !stat.scroll() : !stat.flame()) {
                throw new IllegalStateException(where + ": " + stat + " isn't a " + (scroll ? "scroll" : "flame")
                        + " stat");
            }
            res.put(stat, nonNegative(kv[1], where));
        }
        return res;
    }

    private static int nonNegative(String text, String where) {
        int n = number(text, where);
        if (n < 0) {
            throw new IllegalStateException(where + " has a negative value " + text);
        }
        return n;
    }

    private static int number(String text, String where) {
        try {
            return Integer.parseInt(text.trim());
        } catch (NumberFormatException e) {
            throw new IllegalStateException(where + " has no number in " + text);
        }
    }

    private static List<Integer> numbers(String text, String where) {
        List<Integer> res = new ArrayList<>();
        for (String part : text.split(";")) {
            res.add(number(part, where));
        }
        if (new TreeSet<>(res).size() != res.size()) {
            throw new IllegalStateException(where + " lists a value twice: " + text);
        }
        return List.copyOf(res);
    }

    /** @return the option ids as a list, for messages and tests */
    static List<Integer> list(int[] ids) {
        return ids == null ? List.of() : Arrays.stream(ids).boxed().toList();
    }
}
