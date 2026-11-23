package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * The Soul Collection book (Etc.wz/SoulCollection.img): {@code <boss>/soulList/<slot>/<n>} is a soul item id. The boss
 * index is the page the client's book keeps (CHANGE_SOUL_COLLECTION_RESULT); the slot is the bit the soul sets in that
 * page's flag. Every boss has souls of the same kinds (Beefy, Swift, ...), so a soul's page can only be told from this
 * table. Read on first use.
 */
public final class SoulCollectionData {

    private static final Logger log = LogManager.getLogger(SoulCollectionData.class);

    /** Where a soul item goes in the book. */
    public record Slot(int boss, int slot) {
        public int bit() {
            return 1 << slot;
        }
    }

    private static final Map<Integer, Slot> BY_ITEM = new HashMap<>();
    private static final Map<Integer, Integer> SLOTS_BY_BOSS = new HashMap<>();
    /** A page's soulSkill, and its soulSkillH (the Magnificent soul's) at index 1 when it has one. */
    private static final Map<Integer, int[]> SKILLS_BY_BOSS = new HashMap<>();
    /** The slot of a page's hidden soul, the Magnificent one, on every 9-soul page. */
    public static final int HIDDEN_SLOT = 8;
    private static volatile boolean loaded;

    private SoulCollectionData() {
    }

    /** @return where the soul goes in the book, or null when the item isn't a soul the book takes */
    public static Slot getSlot(int itemId) {
        ensureLoaded();
        return BY_ITEM.get(itemId);
    }

    /** @return how many souls the boss's page holds (7 or 9), 0 for a page the book doesn't have */
    public static int getSlotCount(int boss) {
        ensureLoaded();
        return SLOTS_BY_BOSS.getOrDefault(boss, 0);
    }

    /** @return the book's pages */
    public static synchronized Set<Integer> getBosses() {
        ensureLoaded();
        return new TreeSet<>(SLOTS_BY_BOSS.keySet());
    }

    /** @return where the soul a weapon holds (its soul option id) goes in the book, or null for one the book doesn't take */
    public static Slot getSlotBySoulOption(int soulOptionId) {
        return soulOptionId <= 0 ? null : getSlot(ItemConstants.SOUL_ITEM_BASE_ID + soulOptionId - 1);
    }

    /**
     * @return the soul skill a weapon holding this soul gets: the page's soulSkill, or its soulSkillH for the hidden
     * (Magnificent) soul when the page has one; 0 for a soul the book doesn't take
     */
    public static int getSoulSkill(int soulOptionId) {
        Slot slot = getSlotBySoulOption(soulOptionId);
        int[] skills = slot == null ? null : SKILLS_BY_BOSS.get(slot.boss());
        if (skills == null) {
            return 0;
        }
        return slot.slot() == HIDDEN_SLOT && skills[1] > 0 ? skills[1] : skills[0];
    }

    /** Sets a page's soul skills (the WZ reader, and tests). */
    public static synchronized void setSkills(int boss, int soulSkill, int hiddenSoulSkill) {
        SKILLS_BY_BOSS.put(boss, new int[]{soulSkill, hiddenSoulSkill});
    }

    /** Adds one soul of the book (the WZ reader, and tests). */
    public static synchronized void add(int itemId, int boss, int slot) {
        BY_ITEM.put(itemId, new Slot(boss, slot));
        SLOTS_BY_BOSS.merge(boss, slot + 1, Math::max);
    }

    private static int intChild(WzObject<?, ?> node, String name) {
        return node.getChild(name) instanceof WzProperty<?> prop ? prop.getIntValue() : 0;
    }

    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("SoulCollection.img");
            if (root == null) {
                log.warn("Etc.wz has no SoulCollection.img: the Soul Collection takes no souls");
                return;
            }
            for (WzObject<?, ?> boss : root) {
                WzObject<?, ?> soulList = boss.getChild("soulList");
                if (soulList == null) {
                    continue;
                }
                setSkills(Integer.parseInt(boss.getName()), intChild(boss, "soulSkill"), intChild(boss, "soulSkillH"));
                for (WzObject<?, ?> slot : soulList) {
                    for (WzObject<?, ?> item : slot) {
                        if (item instanceof WzProperty<?> prop) {
                            add(prop.getIntValue(), Integer.parseInt(boss.getName()), Integer.parseInt(slot.getName()));
                        }
                    }
                }
            }
            log.info(String.format("Loaded %d Soul Collection souls on %d pages", BY_ITEM.size(), SLOTS_BY_BOSS.size()));
        } catch (Exception e) {
            log.error("Could not read SoulCollection.img", e);
        }
    }
}
