package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MasterPieceReward;
import net.swordie.ms.enums.MasterPieceFailReason;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

/**
 * Wisp's Wondrous Wonderberry and the Luna Crystals. The pets come from Item.wz/Pet info/wonderGrade: 1 and 2 are
 * the Wonderberry pets (Wonder Black / Royal Wonder), 6 the moonlight (Luna) pets the crystals make.
 */
public class WonderPets {
    private static final Logger log = LogManager.getLogger();
    public static final int WONDERBERRY = 5068300, WONDERBERRY_2 = 5068301;
    public static final int LUNA_CRYSTAL = 5069100, SPECIAL_LUNA_CRYSTAL = 5069101;
    public static final int LUNA_GRADE = 6;

    private static volatile Map<Integer, Integer> grades;

    private static Map<Integer, Integer> grades() {
        if (grades == null) {
            synchronized (WonderPets.class) {
                if (grades == null) {
                    Map<Integer, Integer> map = new HashMap<>();
                    try {
                        WzObject<?, ?> petDir = new WzFile(ServerConstants.WZ_DIR + "/Item.wz").getChild("Pet");
                        for (WzObject<?, ?> img : petDir) {
                            String name = img.getName().replace(".img", "");
                            if (!Util.isNumber(name)) {
                                continue;
                            }
                            WzObject<?, ?> info = img.getChild("info");
                            WzObject<?, ?> grade = info == null ? null : info.getChild("wonderGrade");
                            if (grade instanceof WzProperty<?> p && p.getIntValue() > 0) {
                                map.put(Integer.parseInt(name), p.getIntValue());
                            }
                        }
                    } catch (RuntimeException e) {
                        log.error("Could not read the Wonder pet grades from Item.wz/Pet", e);
                    }
                    grades = map;
                }
            }
        }
        return grades;
    }

    public static int gradeOf(int petId) {
        return grades().getOrDefault(petId, 0);
    }

    private static List<Integer> ofGrades(int... wanted) {
        List<Integer> list = new ArrayList<>();
        for (var e : grades().entrySet()) {
            for (int g : wanted) {
                if (e.getValue() == g && ItemData.getPetInfoByID(e.getKey()) != null) {
                    list.add(e.getKey());
                }
            }
        }
        Collections.sort(list);
        return list;
    }

    private static void hand(Char chr, Item pet, Item used, Item... alsoUsed) {
        for (Item i : alsoUsed) {
            chr.consumeItemFull(i);
        }
        chr.consumeItem(used, 1);
        chr.addItemToInventory(pet);
    }

    public static boolean isWonderberry(int itemId) {
        return itemId == WONDERBERRY || itemId == WONDERBERRY_2;
    }

    /** A random Wonderberry pet id, or 0 when Item.wz has none. */
    public static int rollWonderberryPet() {
        List<Integer> pool = ofGrades(1, 2);
        return pool.isEmpty() ? 0 : Util.getRandomFromCollection(pool);
    }

    /** Wonderberry: a random Wonderberry pet. @return null if done, else why not */
    public static String openWonderberry(Char chr, Item berry) {
        return openWonderberries(chr, berry, 1);
    }

    /**
     * Use All on a Wonderberry stack: opens min(count, stack) berries, stopping early when the pet inventory is full,
     * and answers with one window listing every pet.
     *
     * @return null if all asked were opened, else why it stopped
     */
    public static String openWonderberries(Char chr, Item berry, int count) {
        int wanted = Math.max(1, Math.min(count, berry.getQuantity()));
        List<Item> pets = new ArrayList<>();
        String why = null;
        for (int i = 0; i < wanted; i++) {
            int petId = rollWonderberryPet();
            if (petId == 0) {
                why = "The Wonderberry has nothing to give right now.";
                break;
            }
            Item pet = ItemData.getItemDeepCopy(petId);
            if (pet == null) {
                why = "That pet can't be made right now.";
                break;
            }
            if (!chr.canHold(pet.deepCopy())) {
                why = "Please make room in your Cash inventory first.";
                break;
            }
            hand(chr, pet, berry);
            pets.add(pet);
        }
        if (!pets.isEmpty()) {
            chr.write(WvsContext.cashGachaponResult(WvsContext.GachaponWindowMode.FIELD, berry.getItemId(), pets));
        }
        return why;
    }

    /** The count in the tail of the cash item request (int 1, int, int 0, int 2, int count), 1 when the tail is short. */
    public static int requestedCount(InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 20) {
            return 1;
        }
        for (int i = 0; i < 4; i++) {
            inPacket.decodeInt();
        }
        return Math.max(1, inPacket.decodeInt());
    }

    /**
     * Luna Crystal: two Wonderberry pets (base, material) become one moonlight pet. The Special Luna Crystal also takes
     * a moonlight pet as the base. The new pet is already in the inventory when this returns; the caller sends the
     * answer to the window.
     */
    public static MasterPieceReward useLunaCrystal(Char chr, Item crystal, long baseSn, long materialSn) {
        Item base = chr.getCashInventory().getItemBySN(baseSn);
        Item material = chr.getCashInventory().getItemBySN(materialSn);
        if (!(base instanceof PetItem basePet) || !(material instanceof PetItem materialPet)) {
            return MasterPieceReward.fail(MasterPieceFailReason.WRONG_ITEM);
        }
        if (base == material) {
            return MasterPieceReward.fail(MasterPieceFailReason.IDENTICAL_ITEMS);
        }
        if (basePet.getActiveState() != 0 || materialPet.getActiveState() != 0) {
            return MasterPieceReward.fail(MasterPieceFailReason.CANNOT_USE_NOW);
        }
        int baseGrade = gradeOf(base.getItemId()), materialGrade = gradeOf(material.getItemId());
        boolean special = crystal.getItemId() == SPECIAL_LUNA_CRYSTAL;
        boolean baseOk = baseGrade == 1 || baseGrade == 2 || special && baseGrade == LUNA_GRADE;
        if (!baseOk || materialGrade != 1 && materialGrade != 2) {
            return MasterPieceReward.fail(MasterPieceFailReason.WRONG_ITEM);
        }
        List<Integer> pool = ofGrades(LUNA_GRADE);
        Item pet = pool.isEmpty() ? null : ItemData.getItemDeepCopy(Util.getRandomFromCollection(pool));
        if (pet == null) {
            return MasterPieceReward.fail(MasterPieceFailReason.FAILED);
        }
        if (!chr.canHold(pet.deepCopy())) {
            return MasterPieceReward.fail(MasterPieceFailReason.CASH_INVENTORY_FULL);
        }
        hand(chr, pet, crystal, base, material);
        return MasterPieceReward.of(pet);
    }
}
