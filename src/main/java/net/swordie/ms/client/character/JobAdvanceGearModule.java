package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;

import java.util.*;
import java.util.function.Supplier;

/**
 * The weapons and secondary weapons a class's job advancement quests hand out, for sale once per character in @shop.
 * A character that skips those quests (@job) would otherwise never get them: the Demon Slayer's Force
 * Shields, the Kaiser's Nova Essences and the like. Each piece shows once the character reached the job tier of its
 * level (10: 1st job, 30: 2nd, 60: 3rd, 100: 4th) and costs about what Neville asks for a secondary of that level.
 */
public class JobAdvanceGearModule {

    /** Server-only record: the item ids already bought, comma separated. */
    public static final int BOUGHT_QR = 89999966;

    private static final int MAX_UPGRADE_TIER = 4;

    /**
     * Starter and tutorial secondary variants not sold in @jobgear: item id -> advancement tier (0 = pre-1st-job
     * tutorial piece, 1-2 = alternate 1st/2nd job pieces) so upgrades replace them in place instead of stranding them.
     */
    private static final Map<String, Map<Integer, Integer>> EXTRA_SECONDARY_TIERS = Map.of(
            "KAISER", Map.of(1352504, 0),
            "ANGELIC_BUSTER", Map.of(1352600, 0),
            "XENON", Map.of(1353000, 0),
            "DEMON_SLAYER", Map.of(1099001, 0, 1099019, 1, 1099020, 2),
            "DEMON_AVENGER", Map.of(1099001, 0, 1099021, 1, 1099022, 2),
            "MIHILE", Map.of(1098010, 1, 1098011, 2));

    /** Class name (as {@link EquipDropFilter#getClassNames}) -> the pieces its job advancements give, lowest first. */
    private static final Supplier<Map<String, int[]>> GEAR = DataTable.cached("job-advance-gear", t -> {
        Map<String, List<Integer>> m = new LinkedHashMap<>();
        for (DataTable.Row r : t.rows()) {
            m.computeIfAbsent(r.str("class").trim(), k -> new ArrayList<>()).add(r.i("item"));
        }
        Map<String, int[]> res = new LinkedHashMap<>();
        m.forEach((cls, ids) -> res.put(cls, ids.stream().mapToInt(Integer::intValue).toArray()));
        return res;
    });

    private JobAdvanceGearModule() {
    }

    public static int getReqLevel(int itemId) {
        var info = ItemData.getEquipInfoById(itemId);
        return info == null ? 0 : info.getrLevel();
    }

    /** @return the job tier a piece of this required level belongs to */
    private static int getTier(int reqLevel) {
        return reqLevel < 30 ? 1 : reqLevel < 60 ? 2 : reqLevel < 100 ? 3 : 4;
    }

    /** @return the meso price: Neville's for a secondary of that level */
    public static long getPrice(int itemId) {
        int lv = getReqLevel(itemId);
        return lv < 30 ? 3_000 : lv < 60 ? 80_000 : lv < 100 ? 330_000 : 580_000;
    }

    /** @return all pieces of the character's class, in order (empty if its class has none) */
    public static List<Integer> getClassGear(Char chr) {
        List<Integer> res = new ArrayList<>();
        for (String cls : EquipDropFilter.getClassNames(chr)) {
            for (int id : GEAR.get().getOrDefault(cls, new int[0])) {
                if (!res.contains(id) && ItemData.getEquipInfoById(id) != null) {
                    res.add(id);
                }
            }
        }
        return res;
    }

    /** @return the class's piece of that job tier (2: 2nd job), 0 if it has none */
    public static int getPieceForTier(Char chr, int tier) {
        for (int id : getClassGear(chr)) {
            if (getTier(getReqLevel(id)) == tier) {
                return id;
            }
        }
        return 0;
    }

    /** Classes whose job advancements upgrade their worn secondary in place (tiers 1-3 are unchangeable for Nova/Xenon). */
    public static boolean hasUpgradedSecondary(int jobId) {
        return JobConstants.isKaiser(jobId) || JobConstants.isAngelicBuster(jobId)
                || JobConstants.isXenon(jobId) || JobConstants.isDemon(jobId)
                || JobConstants.isMihile(jobId);
    }

    /** @return the tier (0-4) of itemId in this character's upgraded secondary chain, or -1 if it isn't part of it */
    public static int secondaryTier(Char chr, int itemId) {
        if (chr == null || itemId <= 0 || !hasUpgradedSecondary(chr.getJob())) {
            return -1;
        }
        for (String cls : EquipDropFilter.getClassNames(chr)) {
            int[] ids = GEAR.get().get(cls);
            if (ids != null) {
                for (int i = 0; i < ids.length; i++) {
                    if (ids[i] == itemId) {
                        var info = ItemData.getEquipInfoById(itemId);
                        return info != null ? getTier(info.getrLevel()) : i + 1;
                    }
                }
            }
            Map<Integer, Integer> extras = EXTRA_SECONDARY_TIERS.get(cls);
            if (extras != null && extras.containsKey(itemId)) {
                return extras.get(itemId);
            }
        }
        return -1;
    }

    /**
     * The upgraded secondary the character should wear for its current job instead of wornItemId, or 0 to leave the
     * slot alone. Only replaces a lower-tier secondary of the same class chain (never Princess No, Frozen, Astra or a
     * higher tier); when equipIfEmpty is true, also fills an empty secondary slot from 2nd job on.
     */
    public static int secondaryToWear(Char chr, int wornItemId, boolean equipIfEmpty) {
        if (chr == null || !hasUpgradedSecondary(chr.getJob())) {
            return 0;
        }
        int jobTier = Math.min(JobConstants.getAdvancementTier(chr.getJob()), MAX_UPGRADE_TIER);
        if (jobTier < 1) {
            return 0;
        }
        int wanted = getPieceForTier(chr, jobTier);
        if (wanted == 0 || wornItemId == wanted) {
            return 0;
        }
        if (wornItemId == 0) {
            return equipIfEmpty && jobTier > 1 ? wanted : 0;
        }
        int wornTier = secondaryTier(chr, wornItemId);
        return wornTier >= 0 && jobTier > wornTier ? wanted : 0;
    }

    /** Upgrades a worn lower-tier secondary (or fills an empty secondary slot from 2nd job on) after a job advancement. */
    public static void upgradeSecondaryOnAdvance(Char chr) {
        upgradeSecondary(chr, true);
    }

    /** Login repair: catches up a character still wearing a lower-tier upgraded secondary (keeping its potentials). */
    public static void repairSecondary(Char chr) {
        upgradeSecondary(chr, false);
    }

    private static void upgradeSecondary(Char chr, boolean equipIfEmpty) {
        if (chr == null || chr.getEquippedInventory() == null || !hasUpgradedSecondary(chr.getJob())) {
            return;
        }
        Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        int wanted = secondaryToWear(chr, worn == null ? 0 : worn.getItemId(), equipIfEmpty);
        if (wanted != 0) {
            chr.giveNewSecondary(wanted);
        }
    }

    /**
     * Whether a starter kit secondary is already superseded by a higher-tier secondary the character wears or carries
     * (e.g. @job advancing a beginner straight to 2nd-4th job before giving the starter kit).
     */
    static boolean isSupersededStarterSecondary(Char chr, int itemId) {
        int tier = secondaryTier(chr, itemId);
        if (tier >= 0) {
            for (var inv : List.of(chr.getEquippedInventory(), chr.getEquipInventory())) {
                for (Item owned : inv.getItems()) {
                    if (secondaryTier(chr, owned.getItemId()) > tier) {
                        return true;
                    }
                }
            }
            return false;
        }
        // Erel Light's Keir and Lethe's Quill are upgraded by their own advancement handlers before the kit runs
        int kitTier = getTier(getReqLevel(itemId));
        if (kitTier != 1 || !getClassGear(chr).contains(itemId)) {
            return false;
        }
        for (int id : getClassGear(chr)) {
            if (getTier(getReqLevel(id)) > 1 && chr.hasItem(id)) {
                return true;
            }
        }
        return false;
    }

    /**
     * For classes with upgraded secondaries, resolves a tier-1 starter kit secondary to the character's current job
     * tier so a Lv. 30-100+ character never receives a locked tier-1 secondary when the kit runs.
     */
    static int resolveKitSecondary(Char chr, int itemId) {
        if (!hasUpgradedSecondary(chr.getJob()) || secondaryTier(chr, itemId) != 1) {
            return itemId;
        }
        int jobTier = Math.min(JobConstants.getAdvancementTier(chr.getJob()), MAX_UPGRADE_TIER);
        if (jobTier <= 1) {
            return itemId;
        }
        int wanted = getPieceForTier(chr, jobTier);
        return wanted != 0 ? wanted : itemId;
    }

    /** Whether the character carries an unchangeable secondary of its class in its Equip tab while slot -10 is empty. */
    static Equip carriedUnchangeableSecondary(Char chr) {
        if (chr == null || chr.getEquippedInventory() == null || chr.getEquipInventory() == null
                || chr.getEquippedItemByBodyPart(BodyPart.Shield) != null) {
            return null;
        }
        for (Item item : chr.getEquipInventory().getItems()) {
            if (item instanceof Equip eq && eq.getInfo() != null && eq.getInfo().isUnchangeable()
                    && secondaryTier(chr, eq.getItemId()) >= 0) {
                return eq;
            }
        }
        return null;
    }

    /** @return whether the character reached the job tier (and level) of the piece */
    public static boolean isUnlocked(Char chr, int itemId) {
        int lv = getReqLevel(itemId);
        return chr.getLevel() >= lv && JobConstants.getAdvancementTier(chr.getJob()) >= getTier(lv);
    }

    private static Set<Integer> getBought(Char chr) {
        Set<Integer> res = new HashSet<>();
        String rec = chr.getQuestManager().getHiddenRecord(BOUGHT_QR);
        if (rec != null) {
            for (String s : rec.split(",")) {
                try {
                    res.add(Integer.parseInt(s.trim()));
                } catch (NumberFormatException ignored) {
                }
            }
        }
        return res;
    }

    public static boolean isBought(Char chr, int itemId) {
        return getBought(chr).contains(itemId);
    }

    /** @return whether the class has any pieces at all (the @shop entry shows only then) */
    public static boolean hasGear(Char chr) {
        return !getClassGear(chr).isEmpty();
    }

    /**
     * Sells one piece.
     *
     * @return what happened, for the player
     */
    public static String buy(Char chr, int itemId) {
        if (!getClassGear(chr).contains(itemId) || !EquipDropFilter.isUsableBy(itemId, chr)) {
            return "That isn't gear of your class.";
        }
        if (!isUnlocked(chr, itemId)) {
            return "You can get this once you reach the job advancement of level " + getReqLevel(itemId) + ".";
        }
        Set<Integer> bought = getBought(chr);
        if (bought.contains(itemId)) {
            return "You already got this one.";
        }
        long price = getPrice(itemId);
        if (chr.getMoney() < price) {
            return "You need " + String.format("%,d", price) + " mesos.";
        }
        if (!chr.canHold(itemId, 1)) {
            return "Make room in your Equip tab first.";
        }
        chr.deductMoney(price, ProgressionLog.Sink.SHOPS);
        chr.addItemToInventory(itemId, 1);
        bought.add(itemId);
        StringBuilder rec = new StringBuilder();
        for (int id : bought) {
            rec.append(rec.length() == 0 ? "" : ",").append(id);
        }
        chr.getQuestManager().setHiddenRecord(BOUGHT_QR, rec.toString());
        String name = StringData.getItemStringById(itemId);
        return "You got " + (name == null ? String.valueOf(itemId) : name) + ". It's in your Equip tab.";
    }
}
