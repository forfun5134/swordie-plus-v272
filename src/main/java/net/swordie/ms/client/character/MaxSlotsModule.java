package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.familiar.FamiliarCodexManager;
import net.swordie.ms.client.character.familiar.FamiliarCodexUpdateMask;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * The max_slots setting: every slot the Cash Shop sells is open (character slots, inventory tabs, storage, Beauty
 * Album rooms, familiar storage, the second pendant slot). New accounts and characters start with them and older
 * ones are raised when they log in. Nothing is ever lowered, also with the setting off.
 * <p>
 * Each world has its own setting. Character slots belong to the login, which has no world: a new login starts with
 * {@link #START_CHARACTERS}, raised when the player picks a world whose setting is on. A new account or character
 * opens the slots of its own world's setting.
 */
public final class MaxSlotsModule {

    private static final Logger log = LogManager.getLogger(MaxSlotsModule.class);

    /** Character slots of a new login (the users.characterslots column default). */
    public static final int START_CHARACTERS = 4;

    private MaxSlotsModule() {
    }

    /** @param settings the new account's world's settings */
    public static int newTrunkSlots(FeatureValues settings) {
        return settings.on(ServerFeatures.Feature.MAX_SLOTS) ? GameConstants.MAX_TRUNK_SIZE
                : GameConstants.DEFAULT_TRUNK_SIZE;
    }

    /**
     * When the player picks a world, before its character list is sent: the login's character slots, by that world's
     * setting.
     */
    public static void raiseCharacterSlots(User user, FeatureValues settings) {
        if (settings.on(ServerFeatures.Feature.MAX_SLOTS)
                && user.getCharacterSlots() < ServerConstants.MAX_CHARACTERS) {
            log.info("[Slots] login id {}: character slots {} -> {}", user.getId(), user.getCharacterSlots(),
                    ServerConstants.MAX_CHARACTERS);
            user.setCharacterSlots(ServerConstants.MAX_CHARACTERS);
        }
    }

    /**
     * @param characters the login's characters in the world, never hidden behind a closed slot
     * @return the character slots open to this login in a world: its own with character_slot_limit on, else all
     */
    public static int characterSlots(User user, FeatureValues settings, int characters) {
        if (!settings.on(ServerFeatures.Feature.CHARACTER_SLOT_LIMIT)) {
            return ServerConstants.MAX_CHARACTERS;
        }
        return Math.min(ServerConstants.MAX_CHARACTERS, Math.max(user.getCharacterSlots(), characters));
    }

    /**
     * Before the character data is sent (Char#initBeforeWarp): inventories below the maximum are raised, and saved
     * that way.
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
        if (!settings.on(ServerFeatures.Feature.MAX_SLOTS)) {
            return;
        }
        for (Inventory inventory : new Inventory[]{chr.getEquipInventory(), chr.getConsumeInventory(),
                chr.getEtcInventory(), chr.getInstallInventory()}) {
            if (inventory != null && inventory.getSlots() < Inventory.MAX_SLOTS) {
                inventory.setSlots(Inventory.MAX_SLOTS);
            }
        }
    }

    /**
     * On entering the game: storage, Beauty Album, familiar storage and the pendant slot (inventories: before the
     * character data, {@link #raiseInventories}).
     */
    public static void onLogin(Char chr) {
        if (!ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.MAX_SLOTS)) {
            return;
        }
        try {
            Trunk trunk = chr.getAccount().getTrunk();
            if (trunk != null && trunk.getSlotCount() < GameConstants.MAX_TRUNK_SIZE) {
                trunk.setSlotCount(GameConstants.MAX_TRUNK_SIZE);
            }
            BeautyAlbum album = chr.getBeautyAlbum();
            if (album.openAll()) {
                BeautyModule.ALBUM_DAO.save(album);
            }
            FamiliarCodexManager fcm = chr.getFamiliarCodexManager();
            if (fcm != null && fcm.getFamiliarSlots() < GameConstants.MAX_FAMILIAR_SLOTS) {
                fcm.setFamiliarSlots(GameConstants.MAX_FAMILIAR_SLOTS);
                fcm.updateForClient(FamiliarCodexUpdateMask.FamiliarSlots.getVal());
            }
        } catch (Exception e) {
            log.error("[Slots] could not open the slots of character " + chr.getId(), e);
        }
        PendantSlotModule.onLogin(chr);
    }
}
