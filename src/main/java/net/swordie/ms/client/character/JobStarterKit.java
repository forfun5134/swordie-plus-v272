package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The starter kit a character gets when it first chooses its job path with @job (see {@link JobPathModule}): a
 * level 10 weapon of its class plus the secondary weapon (and ammunition) the class needs from its 1st job.
 * <p>
 * Classes whose secondary weapons only start at the 2nd job (level 30) in the game data, like the Explorer medallions
 * and books, get the weapon only. Dual Blades get their first Katara (level 20) right away, since they need it at
 * their level 20 advancement.
 */
public class JobStarterKit {

    private static final Logger log = LogManager.getLogger();

    /** Server-only record: the secondary weapons the kit and the login check gave the character ("1352000,1352200"). */
    static final int SECONDARY_GIVEN_QR = 89999944;

    private record Kits(Map<Integer, int[]> kits, Map<Integer, Integer> secondaryAt30, Map<Integer, Set<Integer>> worn) {
    }

    /**
     * resources/data/job-starter-kits.tsv: final job of a path -> item ids of its kit, its secondary weapon when
     * that one needs level 30 (given by {@link #giveMissingSecondary}), and the kit items the class's GMS job
     * advancement puts on. HashMaps, so iteration order stays the same.
     */
    private static final Supplier<Kits> KITS = DataTable.cached("job-starter-kits", t -> {
        Map<Integer, int[]> kits = new HashMap<>();
        Map<Integer, Integer> secondary = new HashMap<>();
        Map<Integer, Set<Integer>> worn = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            kits.put(r.i("job"), r.ints("items"));
            if (r.has("secondaryAt30")) {
                secondary.put(r.i("job"), r.i("secondaryAt30"));
            }
            if (r.has("worn")) {
                Set<Integer> ids = new HashSet<>();
                for (int id : r.ints("worn")) {
                    ids.add(id);
                }
                worn.put(r.i("job"), Collections.unmodifiableSet(ids));
            }
        }
        return new Kits(Collections.unmodifiableMap(kits), Collections.unmodifiableMap(secondary),
                Collections.unmodifiableMap(worn));
    });

    private static Map<Integer, int[]> kits() {
        return KITS.get().kits();
    }

    private static Map<Integer, Integer> secondaryAt30() {
        return KITS.get().secondaryAt30();
    }

    private static Set<Integer> worn(int kitJob) {
        return KITS.get().worn().getOrDefault(kitJob, Set.of());
    }

    /** 1st jobs that start their own path inside a branch (the branch's other classes share x00). */
    private static final Map<Integer, Integer> FIRST_JOB_PATHS = Map.of(JobEnum.PATHFINDER_1.getJobId(), JobEnum.PATHFINDER_4.getJobId(), JobEnum.PIRATE_CANNONEER.getJobId(), JobEnum.CANNON_MASTER.getJobId(), JobEnum.JETT_1.getJobId(), JobEnum.JETT_4.getJobId(), JobEnum.DEMON_AVENGER_1.getJobId(), JobEnum.DEMON_AVENGER_4.getJobId());

    /**
     * The last job of the path a job belongs to, whose kit it uses: a 1st-3rd job (!testclass 3310) needs the same
     * weapon. A shared 1st job (100, 3100) gets its branch's first path. Jobs with no kit come back unchanged.
     */
    public static int kitJob(int job) {
        if (kits().containsKey(job)) {
            return job;
        }
        Integer first = FIRST_JOB_PATHS.get(job);
        if (first != null) {
            return first;
        }
        int path = job % 100 / 10;
        int best = -1;
        for (int k : kits().keySet()) {
            if (k / 100 != job / 100 || k < job || k % 100 / 10 != (path == 0 ? 1 : path)) {
                continue;
            }
            if (best == -1 || k < best) {
                best = k;
            }
        }
        return best == -1 ? job : best;
    }

    /**
     * The job whose kit a class named or numbered by its beginner (Lethe 19000) uses: the last job of the class's path.
     * A job that has a kit, or belongs to no class branch, comes back unchanged. Of several paths in one branch
     * (Noblesse) the first is taken.
     */
    public static int classJob(int job) {
        int kit = kitJob(job);
        if (kits().containsKey(kit)) {
            return kit;
        }
        JobEnum entry = JobEnum.getJobById(job);
        if (entry == null || entry.getBeginnerJobId() == 0) {
            return job;
        }
        int best = -1;
        for (int k : kits().keySet()) {
            JobEnum candidate = JobEnum.getJobById(k);
            if (candidate != null && candidate.getBeginnerJobId() == entry.getBeginnerJobId() && (best == -1 || k < best)) {
                best = k;
            }
        }
        return best == -1 ? job : best;
    }

    /** @return the level-30 secondary of the path the given job belongs to, or 0 */
    public static int getSecondaryAt30(int job) {
        return secondaryAt30().getOrDefault(kitJob(job), 0);
    }

    /** Whether the item is a weapon or secondary out of some class's kit (test characters collect them). */
    public static boolean isKitEquip(int itemId) {
        if (!ItemConstants.isEquip(itemId)) {
            return false;
        }
        if (secondaryAt30().containsValue(itemId)) {
            return true;
        }
        for (int[] ids : kits().values()) {
            for (int id : ids) {
                if (id == itemId) {
                    return true;
                }
            }
        }
        return false;
    }


    /**
     * @return the items (with their quantities) of the kit of the path the given job belongs to; empty if it has
     * none. Items missing from the game data are left out.
     */
    public static List<Item> getKit(int job) {
        List<Item> res = new ArrayList<>();
        for (int itemId : kits().getOrDefault(kitJob(job), new int[0])) {
            Item item = ItemData.getItemDeepCopy(itemId);
            if (item == null) {
                continue;
            }
            if (ItemConstants.isEquip(itemId)) {
                item.setQuantity(1);
            } else {
                ItemInfo info = ItemData.getItemInfoByID(itemId);
                item.setQuantity(info != null && info.getSlotMax() > 0 ? info.getSlotMax() : 1000);
            }
            res.add(item);
        }
        return res;
    }

    /**
     * The class's own secondary weapon (prefix 135: Magic Arrows, Carte Magique, Light Orb, ...) from its kit, for a
     * character without one. The kit only comes with @job, so characters created normally never received it. GMS hands
     * a secondary out once, with the job advancement: one given before ({@link #SECONDARY_GIVEN_QR}) and then sold or
     * dropped doesn't come back.
     *
     * @return the secondary's item id to give, or 0 (none needed, already given once, the same one or one of its kind
     * the class uses worn or carried, or no single kit fits the job)
     */
    public static int getMissingSecondary(Char chr) {
        int found = getClassSecondary(chr);
        return found == 0 || wasGiven(chr, found) || holdsSecondary(chr, found) ? 0 : found;
    }

    /** @return the secondary the class's kit has for the character's job and level, or 0 */
    private static int getClassSecondary(Char chr) {
        int job = chr.getJob();
        if (chr.getLevel() < 10 || job % 1000 == 0 || job / 100 == 0) {
            return 0; // beginners
        }
        int found = 0;
        Map<Integer, int[]> candidates = new HashMap<>(kits());
        if (chr.getLevel() >= 30) {
            secondaryAt30().forEach((key, id) -> candidates.put(-key, new int[]{id}));
            // a path's level-30 secondary replaces its kit's own (Ark's Secondary Pass over Initial Path)
            secondaryAt30().keySet().forEach(key -> candidates.computeIfPresent(key, (k, ids) ->
                    Arrays.stream(ids).filter(id -> !ItemConstants.isSecondary(id)).toArray()));
        }
        for (var e : candidates.entrySet()) {
            int key = Math.abs(e.getKey());
            if (key / 100 != job / 100 || job < 1000 && key / 10 != job / 10) {
                continue; // another family (Explorers share theirs: Jett 57x isn't a Buccaneer 51x)
            }
            for (int id : e.getValue()) {
                if (id / 10000 == 135) {
                    if (found != 0 && found != id) {
                        return 0; // two classes of this family need different ones: not sure which
                    }
                    found = id;
                }
            }
        }
        return found;
    }

    /** @return whether the character wears or carries the secondary, or another of its kind the class uses */
    private static boolean holdsSecondary(Char chr, int secondary) {
        if (chr.hasItem(secondary)) {
            return true;
        }
        int kind = secondary / 100; // 13520xx Magic Arrows, 13521xx Carte Magique, ...
        // 13528xx: Kodachis, Leaves, Fists, Brace Bands, Compasses; 13522xx: Explorer medallions to charms;
        // 13529xx: Wrist Bands to Wild Beaks
        boolean shared = kind == 13528 || kind == 13522 || kind == 13529;
        for (var inv : List.of(chr.getEquippedInventory(), chr.getEquipInventory())) {
            for (Item item : inv.getItems()) {
                int id = item.getItemId();
                if (id / 100 == kind && (!shared || EquipDropFilter.isUsableBy(id, chr))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static Set<Integer> givenSecondaries(Char chr) {
        Set<Integer> ids = new LinkedHashSet<>();
        String value = chr.getQuestManager().getHiddenRecord(SECONDARY_GIVEN_QR);
        if (value != null && !value.isEmpty()) {
            for (String s : value.split(",")) {
                try {
                    ids.add(Integer.parseInt(s.trim()));
                } catch (NumberFormatException e) {
                    log.warn(String.format("Char %d: bad secondary-given record entry '%s'", chr.getId(), s));
                }
            }
        }
        return ids;
    }

    static boolean wasGiven(Char chr, int secondary) {
        return givenSecondaries(chr).contains(secondary);
    }

    /** Adds the secondary to the record, dropping the oldest ids when the list would outgrow a quest record. */
    private static void markGiven(Char chr, int secondary) {
        List<Integer> ids = new ArrayList<>(givenSecondaries(chr));
        if (ids.contains(secondary)) {
            return;
        }
        ids.add(secondary);
        String value = joinIds(ids);
        while (value.length() > GameConstants.HIDDEN_RECORD_MAX_LENGTH) {
            ids.remove(0);
            value = joinIds(ids);
        }
        chr.getQuestManager().setHiddenRecord(SECONDARY_GIVEN_QR, value);
    }

    private static String joinIds(List<Integer> ids) {
        return ids.stream().map(String::valueOf).collect(Collectors.joining(","));
    }

    /**
     * Gives the class's secondary weapon if it has none and never got it (a job path's advancement, then login and level up); one already held is
     * recorded as given. An Angelic Buster with nothing in the secondary slot puts her Pink Soul Ring on.
     */
    public static void giveMissingSecondary(Char chr) {
        int secondary = getClassSecondary(chr);
        if (secondary != 0 && !wasGiven(chr, secondary)) {
            if (holdsSecondary(chr, secondary)) {
                markGiven(chr, secondary);
            } else {
                int toGive = JobAdvanceGearModule.resolveKitSecondary(chr, secondary);
                if (chr.canHold(toGive, 1)) {
                    chr.addItemToInventory(toGive, 1);
                    markGiven(chr, secondary);
                    boolean wornNow = wearCarriedUnchangeableSecondary(chr);
                    chr.chatMessage("Your class's skills need a secondary weapon: you received "
                            + StringData.getItemStringById(toGive) + (wornNow
                            ? ", now worn as your secondary weapon." : ". Equip it from your Equip tab."));
                    return;
                }
            }
        }
        if (wearCarriedUnchangeableSecondary(chr)) {
            Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
            String name = worn == null ? null : StringData.getItemStringById(worn.getItemId());
            chr.chatMessage("Your " + (name == null ? "secondary weapon" : name)
                    + " is now worn as your secondary weapon.");
        }
    }

    /**
     * Equips an unchangeable class secondary sitting in the Equip tab while slot -10 is empty (the client won't let
     * the player equip it by hand), then catches it up to the character's current job tier.
     */
    private static boolean wearCarriedUnchangeableSecondary(Char chr) {
        if (AngelicBuster.wearCarriedSoulRing(chr)) {
            JobAdvanceGearModule.repairSecondary(chr);
            return true;
        }
        Equip carried = JobAdvanceGearModule.carriedUnchangeableSecondary(chr);
        if (carried == null) {
            return false;
        }
        int slot = BodyPart.Shield.getVal();
        short from = (short) carried.getBagIndex();
        Inventory equipTab = chr.getEquipInventory();
        equipTab.removeItem(carried, false);
        carried.setBagIndex(slot);
        chr.equip(carried, slot);
        chr.write(WvsContext.scriptEquip(
                List.of(new ItemOperation(InventoryOperation.Move, carried, from, (short) -slot)), null));
        JobAdvanceGearModule.repairSecondary(chr);
        return true;
    }

    /**
     * @return whether the Char has room for the kit of the path that ends with the given job
     */
    public static boolean canHold(Char chr, int finalJob) {
        List<Item> kit = getKit(chr, finalJob);
        return kit.isEmpty() || chr.canHold(kit); // canHold consumes the list, so it gets a fresh one
    }

    /**
     * @return the kit without one-of-a-kind items and equips the Char already has, worn or in a tab: each rebirth's
     * @job would otherwise add another untradeable starter secondary
     */
    private static List<Item> getKit(Char chr, int finalJob) {
        List<Item> kit = getKit(finalJob);
        kit.removeIf(item -> chr.isOneOfAKindBlocked(item.getItemId(), item.getQuantity())
                || ItemConstants.isEquip(item.getItemId()) && (chr.hasItem(item.getItemId())
                || JobAdvanceGearModule.isSupersededStarterSecondary(chr, item.getItemId())));
        return kit;
    }

    /**
     * @return how many free Equip and Use slots the kit needs, for a message
     */
    public static String getSpaceNeeded(Char chr, int finalJob) {
        int equips = 0;
        int others = 0;
        for (Item item : getKit(chr, finalJob)) {
            if (ItemConstants.isEquip(item.getItemId())) {
                equips++;
            } else {
                others++;
            }
        }
        return others == 0 ? String.format("%d free Equip slot(s)", equips)
                : String.format("%d free Equip slot(s) and %d free Use slot(s)", equips, others);
    }

    /**
     * The story skip's kit, given with the 1st job as GMS gives its items then: only what the character doesn't
     * already wear or carry (the class's own advancement may have handed out the same weapon), and only if it all fits.
     */
    static void giveMissing(Char chr, int finalJob) {
        List<Item> kit = getKit(chr, finalJob);
        kit.removeIf(item -> chr.hasItem(item.getItemId()));
        if (!kit.isEmpty() && chr.canHold(new ArrayList<>(kit))) {
            kit.forEach(item -> giveItem(chr, finalJob, item));
        }
    }

    /**
     * Gives the kit of the path that ends with the given job (check {@link #canHold(Char, int)} first).
     *
     * @return the names of the items given (empty if the path has no kit)
     */
    public static List<String> give(Char chr, int finalJob) {
        List<String> names = new ArrayList<>();
        for (Item item : getKit(chr, finalJob)) {
            int kitId = item.getItemId();
            int givenId = JobAdvanceGearModule.resolveKitSecondary(chr, kitId);
            Item given = givenId == kitId ? item : ItemData.getItemDeepCopy(givenId);
            if (given == null) {
                given = item;
                givenId = kitId;
            }
            if (givenId != kitId && chr.hasItem(givenId)) {
                continue;
            }
            boolean worn = giveItem(chr, finalJob, kitId, given);
            String name = StringData.getItemStringById(givenId);
            name = name == null ? String.valueOf(givenId) : name;
            names.add(given.getQuantity() > 1 ? name + " x" + given.getQuantity() : worn ? name + " (equipped)" : name);
        }
        return names;
    }

    /**
     * Gives the level-30 secondary the class's 2nd job puts on (Ark's Secondary Pass, the worn column), unless the
     * character already has one or has no room for it.
     */
    static void giveSecondaryAt30(Char chr, int job) {
        int kitJob = kitJob(job);
        int id = secondaryAt30().getOrDefault(kitJob, 0);
        if (id == 0 || !worn(kitJob).contains(id) || chr.hasItem(id) || !chr.canHold(id, 1)) {
            return;
        }
        Item item = ItemData.getItemDeepCopy(id);
        if (item != null) {
            giveItem(chr, kitJob, id, item);
        }
    }

    private static boolean giveItem(Char chr, int finalJob, Item item) {
        return giveItem(chr, finalJob, item.getItemId(), item);
    }

    /**
     * Gives one kit item, worn when it goes on with the class's job advancement ({@link #isWornOnGive}), else into
     * its tab. What is worn there moves to the first free slot of its tab in the same update, as GMS's advancement
     * does; with that tab full it stays on and the kit item goes into the Equip tab.
     *
     * @return whether it was put on
     */
    private static boolean giveItem(Char chr, int finalJob, int kitId, Item item) {
        if (ItemConstants.isSecondary(kitId)) {
            markGiven(chr, kitId);
        }
        if (ItemConstants.isSecondary(item.getItemId())) {
            markGiven(chr, item.getItemId());
        }
        if (isWornOnGive(chr, finalJob, kitId, item)) {
            chr.getScriptManager().giveAndEquip(item.getItemId());
            return true;
        }
        chr.addItemToInventory(item.getItemId(), item.getQuantity());
        return false;
    }

    /**
     * Whether a kit item is put on as it is given: an item of the worn column (what the class's GMS advancement puts
     * on) over whatever is worn there, a weapon not in it only on an empty weapon slot, and only one the character
     * can wear. A worn cash item, or one whose tab is full, stays on.
     */
    private static boolean isWornOnGive(Char chr, int finalJob, int kitId, Item item) {
        int id = item.getItemId();
        if (!ItemConstants.isEquip(id) || !(item instanceof Equip equip)) {
            return false;
        }
        int part = ItemConstants.getBodyPartFromItem(id, chr.getAvatarData().getAvatarLook().getGender());
        boolean listed = worn(kitJob(finalJob)).contains(kitId);
        if (!listed && part != BodyPart.Weapon.getVal()) {
            return false;
        }
        Item current = chr.getEquippedInventory().getItemBySlot(part);
        if (current != null && (!listed || ((Equip) current).isCash() || chr.getEquipInventory().isFull())) {
            return false;
        }
        return chr.getEquipRequirementFailure(equip, current) == null;
    }
}
