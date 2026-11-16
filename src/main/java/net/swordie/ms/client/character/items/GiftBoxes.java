package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.IntPredicate;

/**
 * Gift boxes whose equipment comes enhanced, as GMS v272 opens them: Star Force stars, an Epic potential of the
 * character's main stat (6%, 3%, 3%), flames rolled as they drop; the box used up first, then everything in one
 * inventory update and one gain effect (the box -1, then each item).
 */
public final class GiftBoxes {

    private static final Logger log = LogManager.getLogger();
    private static final int EPIC_TIER = 2;
    private static final int RARE_TIER = 1;
    private static final int TIER = 10000;
    private static final int STAT_PERCENT_OPTIONS = 40;
    private static final int USED_UP = -1;

    /** The stat percent potentials of Item.wz ItemOption 10041-10044 / 20041-20044, by their last digit. */
    public enum PotentialStat {
        STR(1, BaseStat.str), DEX(2, BaseStat.dex), INT(3, BaseStat.inte), LUK(4, BaseStat.luk);

        private final int index;
        private final BaseStat stat;

        PotentialStat(int index, BaseStat stat) {
            this.index = index;
            this.stat = stat;
        }

        public int getIndex() {
            return index;
        }

        public int option(int tier) {
            return tier * TIER + STAT_PERCENT_OPTIONS + index;
        }

        public static PotentialStat byIndex(int index) {
            for (PotentialStat p : values()) {
                if (p.index == index) {
                    return p;
                }
            }
            return null;
        }
    }

    /** The armor class groups of a job-tailored set, in the order of the set's pieces. */
    public enum EquipClass {
        WARRIOR("Warrior", JobConstants::isWarriorEquipJob),
        MAGICIAN("Magician", JobConstants::isMageEquipJob),
        BOWMAN("Bowman", JobConstants::isArcherEquipJob),
        THIEF("Thief", JobConstants::isThiefEquipJob),
        PIRATE("Pirate", JobConstants::isPirateEquipJob);

        private final String name;
        private final IntPredicate jobs;

        EquipClass(String name, IntPredicate jobs) {
            this.name = name;
            this.jobs = jobs;
        }

        public String getName() {
            return name;
        }

        public static EquipClass of(int job) {
            for (EquipClass c : values()) {
                if (c.jobs.test(job)) {
                    return c;
                }
            }
            return null;
        }
    }

    private enum Shown {
        BOX_FIRST, BOX_LAST, APART
    }

    private GiftBoxes() {
    }

    /** The potentials a character can choose: its main stat, or all four when that is none of them. */
    /** The answer to the potential menu: the stat at that index when the job is offered it, else null. */
    public static PotentialStat potentialChoice(int job, int index) {
        PotentialStat stat = PotentialStat.byIndex(index);
        return stat != null && potentialChoices(job).contains(stat) ? stat : null;
    }

    public static List<PotentialStat> potentialChoices(int job) {
        BaseStat main = JobConstants.getMainStatByJob(job);
        for (PotentialStat p : PotentialStat.values()) {
            if (p.stat == main) {
                return List.of(p);
            }
        }
        return List.of(PotentialStat.values());
    }

    public static PotentialStat mainPotential(int job) {
        List<PotentialStat> choices = potentialChoices(job);
        return choices.size() == 1 ? choices.get(0) : null;
    }

    /** One piece of each group, the one for the job's class group (groups in EquipClass order); empty if none. */
    public static List<Integer> classPieces(int job, List<List<Integer>> groups) {
        EquipClass c = EquipClass.of(job);
        List<Integer> out = new ArrayList<>();
        if (c == null) {
            return out;
        }
        for (List<Integer> group : groups) {
            if (c.ordinal() < group.size()) {
                out.add(group.get(c.ordinal()));
            }
        }
        return out;
    }

    /** Stars and the Epic lines of one stat (6%, 3%, 3%), on an equip that can have them. */
    public static void enhance(Equip equip, int stars, PotentialStat stat) {
        if (stars > 0) {
            equip.setChuc((short) stars);
        }
        if (stat != null && ItemConstants.canEquipTakePotential(equip)) {
            equip.setOptionBase(0, stat.option(EPIC_TIER));
            equip.setOptionBase(1, stat.option(RARE_TIER));
            equip.setOptionBase(2, stat.option(RARE_TIER));
        }
    }

    private static Item make(int id, int stars, PotentialStat stat, String grade, int days, FeatureValues settings) {
        Item item = ItemData.getItemDeepCopy(id);
        if (item == null) {
            log.error("Gift box item {} is not in the item data", id);
            return null;
        }
        if (item instanceof Equip equip) {
            if (ItemConstants.canEquipHaveFlame(equip)) {
                equip.randomizeFlameStats(true, settings);
            }
            if (!grade.isEmpty()) {
                SetBoxes.enhance(equip, stars, grade, settings);
            } else if (stars > 0) {
                enhance(equip, stars, stat);
            }
        }
        if (days > 0) {
            item.setDateExpire(FileTime.fromEpochMillis(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(days)));
        }
        return item;
    }

    /**
     * Opens a box: the equips at their stars (0 = none, no potential either) with the stat's lines, every item
     * expiring after days (0 = never).
     *
     * @return false when the items don't fit or one is unknown (nothing is used up then)
     */
    public static boolean open(Char chr, int boxId, List<Integer> ids, List<Integer> stars, PotentialStat stat,
                               int days) {
        return open(chr, boxId, ids, stars, stat, "", days, Shown.BOX_FIRST);
    }

    /**
     * Opens a coupon of plain items as GMS opens an outfit coupon: the coupon used up with its own effect, then the
     * items, newest first, with theirs.
     */
    public static boolean openApart(Char chr, int boxId, List<Integer> ids, int days) {
        List<Integer> newestFirst = new ArrayList<>(ids);
        Collections.reverse(newestFirst);
        return open(chr, boxId, newestFirst, List.of(), null, "", days, Shown.APART);
    }

    /** Opens a box of one equip at its stars with a potential of that grade ("Epic", "Unique", ...) rolled. */
    public static boolean openRolled(Char chr, int boxId, int id, int stars, String grade, int days) {
        return open(chr, boxId, List.of(id), List.of(stars), null, grade, days, Shown.BOX_FIRST);
    }

    /** As openRolled, the gain effect naming the item before the used-up coupon, as GMS shows a selector coupon's. */
    public static boolean openSelected(Char chr, int boxId, int id, String grade) {
        return open(chr, boxId, List.of(id), List.of(0), null, grade, 0, Shown.BOX_LAST);
    }

    private static boolean open(Char chr, int boxId, List<Integer> ids, List<Integer> stars, PotentialStat stat,
                                String grade, int days, Shown order) {
        boolean apart = order == Shown.APART;
        if (chr.getConsumeInventory().getItemByItemID(boxId) == null) {
            return false;
        }
        FeatureValues settings = ServerFeatures.forCharacter(chr);
        List<Item> items = new ArrayList<>();
        List<Tuple<Integer, Integer>> shown = new ArrayList<>();
        Tuple<Integer, Integer> usedUp = new Tuple<>(boxId, USED_UP);
        if (!apart) {
            shown.add(usedUp);
        }
        for (int i = 0; i < ids.size(); i++) {
            Item item = make(ids.get(i), i < stars.size() ? stars.get(i) : 0, stat, grade, days, settings);
            if (item == null) {
                return false;
            }
            items.add(item);
            shown.add(new Tuple<>(item.getItemId(), 1));
        }
        if (!InventoryModule.canHold(chr, new ArrayList<>(items))) {
            return false;
        }
        chr.consumeItem(boxId, 1, false);
        if (apart) {
            chr.write(UserPacket.effect(Effect.gainQuestItem(List.of(usedUp))));
        }
        InventoryModule.addItems(chr, items, true);
        if (order == Shown.BOX_LAST) {
            shown.remove(usedUp);
            shown.add(usedUp);
        }
        chr.write(UserPacket.effect(Effect.gainQuestItem(shown)));
        return true;
    }
}
