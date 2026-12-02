package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.EquipSpecialAttribute;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.ItemData;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.List;

/**
 * Lapis and Lazuli always carry the same enhancements. When a destroyed Star Force roll breaks one, both turn into
 * traces in the equip inventory and the basic pair is equipped so Zero can still fight; the traces come back for free.
 */
public class ZeroWeaponModule {

    private static final Logger log = LogManager.getLogger(ZeroWeaponModule.class);
    public static final int WEAPON_SLOTS = 2;
    private static final int PAIR_ID_OFFSET = ItemConstants.SHARP_SHADOW - ItemConstants.MASSIVE_SHADOW;

    public static boolean isZeroWeapon(Char chr, Equip equip) {
        return equip != null && JobConstants.isZero(chr.getJob()) && ItemConstants.isLongOrBigSword(equip.getItemId());
    }

    /** @return Zero's other weapon slot: Lazuli's 11 for Lapis's 10 and back, from a slot of either sign */
    public static int otherWeaponSlot(int slot) {
        return Math.abs(slot) == BodyPart.Shield.getVal() ? BodyPart.Weapon.getVal() : BodyPart.Shield.getVal();
    }

    /** @return what is equipped in Zero's other weapon slot ({@link #otherWeaponSlot}); null when it is empty */
    public static Equip equipInOtherSlot(Char chr, int slot) {
        return (Equip) chr.getEquippedInventory().getItemBySlot(otherWeaponSlot(slot));
    }

    /** @return the other half of Zero's pair, equipped; null if there is none */
    public static Equip getPartner(Char chr, Equip equip) {
        Item other = chr.getEquippedInventory().getItemBySlot(otherWeaponSlot(equip.getBagIndex()));
        return other instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) ? e : null;
    }

    /** @return for a Zero character's Lapis or Lazuli, whatever equip is in the other weapon slot; null otherwise */
    public static Equip getOtherWeapon(Char chr, Equip equip) {
        if (!JobConstants.isZero(chr.getJob()) || !ItemConstants.isLongOrBigSword(equip.getItemId())) {
            return null;
        }
        Item other = chr.getEquippedInventory().getItemBySlot(equip.getBagIndex() == 10 ? 11 : 10);
        return other instanceof Equip ? (Equip) other : null;
    }

    /** @return whether this Zero weapon can't be enhanced because its partner is missing or a trace */
    public static boolean partnerBlocks(Char chr, Equip equip) {
        if (!isZeroWeapon(chr, equip) || equip.getInvType() != InvType.EQUIPPED) {
            return false;
        }
        Equip partner = getPartner(chr, equip);
        return partner == null || partner.isVestige();
    }

    /** Copies every enhancement of a Zero weapon to its partner and sends both. */
    public static void sync(Char chr, Equip equip) {
        Equip partner = getPartner(chr, equip);
        if (partner == null || partner == equip || equip.isVestige() || partner.isVestige()) {
            return;
        }
        partner.copySecondaryStatsFrom(equip);
        partner.sendToChar(chr);
    }

    private static int basicWeaponId(int itemId) {
        return ItemConstants.isLapis(itemId) ? ItemConstants.MASSIVE_SHADOW : ItemConstants.SHARP_SHADOW;
    }

    /** @return whether the pair is now traces; false (nothing changed) when the inventory has no room */
    public static boolean destroy(Char chr, Equip boomed) {
        Equip partner = getPartner(chr, boomed);
        if (partner == null || chr.getEquipInventory().getEmptySlots() < WEAPON_SLOTS) {
            return false;
        }
        partner.copySecondaryStatsFrom(boomed);
        boomed.makeVestige();
        partner.makeVestige();
        for (Equip weapon : List.of(boomed, partner)) {
            int bodyPart = Math.abs(weapon.getBagIndex());
            chr.unequip(weapon);
            weapon.updateToChar(chr);
            Equip basic = ItemData.getEquipDeepCopy(basicWeaponId(weapon.getItemId()), false);
            basic.setBagIndex(bodyPart);
            chr.equip(basic, bodyPart);
            basic.updateToChar(chr);
        }
        return true;
    }

    /** @return the trace's equipped basic weapon if the trace is one of Zero's destroyed weapons, else null */
    public static Equip replacementFor(Char chr, Equip trace) {
        if (!JobConstants.isZero(chr.getJob()) || trace == null || trace.getInvType() == InvType.EQUIPPED
                || !ItemConstants.isLongOrBigSword(trace.getItemId())
                || !trace.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
            return null;
        }
        Item worn = chr.getEquippedItemByBodyPart(ItemConstants.isLapis(trace.getItemId())
                ? BodyPart.Shield : BodyPart.Weapon);
        return worn instanceof Equip e && !e.isVestige() ? e : null;
    }

    /** Brings back the pair of traces with their enhancements. @return false when a trace or the worn pair is missing */
    public static boolean restore(Char chr, Equip trace) {
        List<Equip> traces = new ArrayList<>();
        for (Item item : chr.getEquipInventory().getItems()) {
            if (item instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId())
                    && e.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
                traces.add(e);
            }
        }
        if (traces.size() != WEAPON_SLOTS || !traces.contains(trace)
                || ItemConstants.isLapis(traces.get(0).getItemId()) == ItemConstants.isLapis(traces.get(1).getItemId())) {
            return false;
        }
        for (Equip t : traces) {
            Equip worn = replacementFor(chr, t);
            if (worn == null) {
                log.error("Zero trace {} has no basic weapon worn", t.getItemId());
                return false;
            }
            int bodyPart = Math.abs(worn.getBagIndex());
            short traceSlot = (short) t.getBagIndex();
            chr.unequip(worn);
            chr.consumeItemFull(worn);
            t.removeVestige();
            chr.equip(t, bodyPart);
            t.updateToChar(chr);
            if (t != trace) {
                chr.write(WvsContext.inventoryOperation(true, false, InventoryOperation.Remove, traceSlot, (byte) 0, 0, t));
            }
        }
        return true;
    }

    /** Lazuli is Alpha's weapon (the weapon slot), Lapis is Beta's (the secondary slot). */
    private static boolean belongsIn(BodyPart slot, int itemId) {
        return slot == BodyPart.Weapon ? ItemConstants.isLazuli(itemId) : ItemConstants.isLapis(itemId);
    }

    private static int partnerId(int itemId) {
        return ItemConstants.isLapis(itemId) ? itemId + PAIR_ID_OFFSET : itemId - PAIR_ID_OFFSET;
    }

    /**
     * Before the character data goes out: anything in Zero's weapon slots that isn't a Zero weapon is taken off (an
     * earlier repair put the wrong item there), and a Zero wearing only one half of the pair gets the other half back
     * with the same enhancements.
     */
    public static void repairPair(Char chr) {
        if (!JobConstants.isZero(chr.getJob())) {
            return;
        }
        Inventory equipped = chr.getEquippedInventory();
        for (Item item : new ArrayList<>(equipped.getItems())) {
            int slot = Math.abs(item.getBagIndex());
            if ((slot == BodyPart.Weapon.getVal() || slot == BodyPart.Shield.getVal())
                    && !ItemConstants.isLongOrBigSword(item.getItemId())) {
                equipped.removeItem(item, true);
                log.warn("Zero {}: removed {} from weapon slot {}", chr.getId(), item.getItemId(), slot);
            }
        }
        Item lazuli = chr.getEquippedItemByBodyPart(BodyPart.Weapon);
        Item lapis = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        if (lazuli == null && lapis == null) {
            wearUnequippedWeapon(chr);
            lazuli = chr.getEquippedItemByBodyPart(BodyPart.Weapon);
            lapis = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        }
        if ((lazuli == null) == (lapis == null)) {
            return;
        }
        BodyPart keptSlot = lazuli != null ? BodyPart.Weapon : BodyPart.Shield;
        Equip kept = (Equip) (lazuli != null ? lazuli : lapis);
        if (!belongsIn(keptSlot, kept.getItemId()) || kept.isVestige()) {
            return;
        }
        int missingId = partnerId(kept.getItemId());
        Equip partner = ItemData.getEquipDeepCopy(missingId, false);
        if (partner == null || !ItemConstants.isLongOrBigSword(missingId)) {
            log.error("Zero {} wears {} alone and {} isn't its pair", chr.getId(), kept.getItemId(), missingId);
            return;
        }
        partner.copySecondaryStatsFrom(kept);
        partner.setBagIndex(-(keptSlot == BodyPart.Weapon ? BodyPart.Shield : BodyPart.Weapon).getVal());
        equipped.addItem(partner);
        log.info("Zero {} got back its missing {} next to {}", chr.getId(), missingId, kept.getItemId());
    }

    /** Zero can't fight without its weapons: one taken off into the inventory goes back to its own slot. */
    private static void wearUnequippedWeapon(Char chr) {
        for (Item item : new ArrayList<>(chr.getEquipInventory().getItems())) {
            if (item instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId()) && !e.isVestige()) {
                BodyPart slot = ItemConstants.isLapis(e.getItemId()) ? BodyPart.Shield : BodyPart.Weapon;
                chr.getEquipInventory().removeItem(e, false);
                e.setBagIndex(-slot.getVal());
                chr.getEquippedInventory().addItem(e);
                log.info("Zero {} put {} back on from the inventory", chr.getId(), e.getItemId());
                return;
            }
        }
    }

    private static BodyPart slotOf(int itemId) {
        return ItemConstants.isLapis(itemId) ? BodyPart.Shield : BodyPart.Weapon;
    }

    private static Equip wornWhole(Char chr, BodyPart slot) {
        Item worn = chr.getEquippedItemByBodyPart(slot);
        return worn instanceof Equip e && belongsIn(slot, e.getItemId()) && !e.isVestige() ? e : null;
    }

    /**
     * Drops the worn pair and puts the new pair on in its own slots (Lazuli in the weapon slot, Lapis in the secondary);
     * the Equip inventory needs {@link #WEAPON_SLOTS} free slots for the swap.
     */
    public static void swapPair(Char chr, List<Equip> worn, List<Equip> next) {
        for (Equip old : worn) {
            chr.unequip(old);
        }
        for (Equip old : worn) {
            old.setBagIndex(0);
            chr.getEquipInventory().removeItem(old, true);
        }
        for (Equip equip : next) {
            int bodyPart = slotOf(equip.getItemId()).getVal();
            equip.setBagIndex(bodyPart);
            chr.equip(equip, bodyPart);
        }
        for (Equip equip : next) {
            equip.updateToChar(chr);
        }
    }

    /**
     * Turns the worn pair into {@code lazuliId} and {@code lapisId} where it is worn, every enhancement kept and the
     * Star Force set to {@code stars}. @return false (nothing changed) when the pair isn't worn whole, the Equip
     * inventory has no room for the swap, or an id isn't that half of a pair
     */
    public static boolean replacePair(Char chr, int lazuliId, int lapisId, short stars) {
        Equip lazuli = wornWhole(chr, BodyPart.Weapon);
        Equip lapis = wornWhole(chr, BodyPart.Shield);
        if (lazuli == null || lapis == null || chr.getEquipInventory().getEmptySlots() < WEAPON_SLOTS) {
            return false;
        }
        Equip nextLazuli = ItemConstants.isLazuli(lazuliId) ? ItemData.getEquipDeepCopy(lazuliId, false) : null;
        Equip nextLapis = ItemConstants.isLapis(lapisId) ? ItemData.getEquipDeepCopy(lapisId, false) : null;
        if (nextLazuli == null || nextLapis == null) {
            log.error("Zero {}: no pair {}/{} to replace {}/{}", chr.getId(), lazuliId, lapisId, lazuli.getItemId(),
                    lapis.getItemId());
            return false;
        }
        nextLazuli.copySecondaryStatsFrom(lazuli);
        nextLapis.copySecondaryStatsFrom(lapis);
        nextLazuli.setChuc(stars);
        nextLapis.setChuc(stars);
        swapPair(chr, List.of(lazuli, lapis), List.of(nextLazuli, nextLapis));
        return true;
    }

    public static boolean hasTraces(Char chr) {
        for (Item item : chr.getEquipInventory().getItems()) {
            if (item instanceof Equip e && ItemConstants.isLongOrBigSword(e.getItemId())
                    && e.hasSpecialAttribute(EquipSpecialAttribute.Vestige)) {
                return true;
            }
        }
        return false;
    }
}
