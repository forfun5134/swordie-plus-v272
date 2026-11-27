package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * A world's slot settings: character slots per world, extra inventory slots and extra storage slots. 0 is the official
 * count. Each one only opens slots: a lower setting, or 0, never closes a slot a login, character or account already
 * has, and never hides a character or an item.
 * <p>
 * Character slots belong to the login, which has no world: a new login starts with {@link #START_CHARACTERS}, and a
 * world's setting opens at least that many in that world without changing the login's own count.
 */
public final class MaxSlotsModule {

    private static final Logger log = LogManager.getLogger(MaxSlotsModule.class);

    /** Character slots of a new login (the users.characterslots column default). */
    public static final int START_CHARACTERS = 4;

    private MaxSlotsModule() {
    }

    /** @param settings the new account's world's settings */
    public static int newTrunkSlots(FeatureValues settings) {
        return storageSlots(settings);
    }

    /**
     * @param characters the login's characters in the world, never hidden behind a closed slot
     * @return the character slots open to this login in a world: its own (as on GMS), or the world's character slots
     * when that is more
     */
    public static int characterSlots(User user, FeatureValues settings, int characters) {
        int open = Math.max(user.getCharacterSlots(), settings.getInt(Feature.CHARACTER_SLOTS));
        return Math.min(ServerConstants.MAX_CHARACTERS, Math.max(open, characters));
    }

    /** @return the slots each inventory tab opens to in a world with these settings */
    public static int inventorySlots(FeatureValues settings) {
        return Math.min(Inventory.MAX_SLOTS, Inventory.START_SLOTS + settings.getInt(Feature.EXTRA_INVENTORY_SLOTS));
    }

    /** @return the storage slots an account opens to in a world with these settings */
    public static int storageSlots(FeatureValues settings) {
        return Math.min(GameConstants.MAX_TRUNK_SIZE,
                GameConstants.DEFAULT_TRUNK_SIZE + settings.getInt(Feature.EXTRA_STORAGE_SLOTS));
    }

    /**
     * Before the character data is sent (Char#initBeforeWarp): inventories below the world's size are raised, and
     * saved that way.
     */
    public static void raiseInventories(Char chr) {
        raiseInventories(chr, ServerFeatures.forCharacter(chr));
    }

    /**
     * Also for a new character (its inventories start at {@link Inventory#START_SLOTS}), before its first save.
     *
     * @param settings the character's world's settings, as the caller read them
     */
    public static void raiseInventories(Char chr, FeatureValues settings) {
        int slots = inventorySlots(settings);
        for (Inventory inventory : new Inventory[]{chr.getEquipInventory(), chr.getConsumeInventory(),
                chr.getEtcInventory(), chr.getInstallInventory()}) {
            if (inventory != null && inventory.getSlots() < slots) {
                inventory.setSlots(slots);
            }
        }
    }

    /** On entering the game: the account's storage (inventories: before the character data, {@link #raiseInventories}). */
    public static void onLogin(Char chr) {
        int slots = storageSlots(ServerFeatures.forCharacter(chr));
        try {
            Trunk trunk = chr.getAccount().getTrunk();
            if (trunk != null && trunk.getSlotCount() < slots) {
                trunk.setSlotCount(slots);
            }
        } catch (Exception e) {
            log.error("[Slots] could not open the storage slots of character " + chr.getId(), e);
        }
    }
}
