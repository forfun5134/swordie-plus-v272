package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.enums.AvatarModifiedMask;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.events.IgnitiaEffects;
import net.swordie.ms.client.character.events.ItemBurningEquipment;
import net.swordie.ms.client.character.EquipPresetModule;
import net.swordie.ms.client.character.SymbolAreas;
import net.swordie.ms.client.character.ZeroWeaponModule;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.client.character.info.ZeroInfoCashLinkFlag;
import net.swordie.ms.client.character.info.ZeroInfoFlag;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.ItemPositionLock;
import net.swordie.ms.client.character.modules.BagItemModule;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.AndroidPacket;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.LoginPackets;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.AccountType;
import net.swordie.ms.enums.BagItemInventoryOperation;
import net.swordie.ms.enums.FieldOption;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.events.ActionResult;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import static net.swordie.ms.enums.InvType.*;
import static net.swordie.ms.enums.InventoryOperation.*;

public class InventoryHandler {

    private static final Logger log = LogManager.getLogger();


    /**
     * Client 0x145f20c90: 4 tick, 1 inventory, 2 from, 2 to, 4 quantity, 8 bytes of the client's drag state (0 on
     * GMS), then the item id the client has at from and the one it has at to (0 when that slot is empty).
     */
    @Handler(op = InHeader.USER_CHANGE_SLOT_POSITION_REQUEST)
    public static void handleUserChangeSlotPositionRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if(chr == null || !chr.isOnline() || chr.getUser() == null) {
            log.error(String.format("[CharId: %d] Dropped item or moving item in inventory while being offline.", chr.getId()));
            c.write(WvsContext.returnToTitle());
            c.close();
            return;
        }
        inPacket.decodeInt(); // update tick
        InvType invType = InvType.getInvTypeByVal(inPacket.decodeByte());
        short oldPos = inPacket.decodeShort();
        short newPos = inPacket.decodeShort();
        int quantity = inPacket.decodeInt();
        inPacket.decodeLong();
        int itemId = inPacket.decodeInt();
        int targetItemId = inPacket.decodeInt();
        moveSlot(chr, invType, oldPos, newPos, quantity, itemId, targetItemId);
    }

    @Handler(op = InHeader.IGNITIA_KEY_APPLY_REQUEST)
    public static void handleIgnitiaKeyApplyRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (chr == null || !chr.isOnline()) {
            return;
        }
        short slot = inPacket.decodeShort();
        int itemId = inPacket.decodeInt();
        int equipSlot = inPacket.decodeInt();
        Item key = chr.getInventoryByType(InvType.CONSUME).getItemBySlot(slot);
        if (itemId != IgnitiaSet.KEY_ITEM || key == null || key.getItemId() != itemId) {
            chr.dispose();
            return;
        }
        Item target = equipSlot <= 0 ? null : chr.getEquippedInventory().getItemBySlot((short) -equipSlot);
        if (target == null) {
            chr.chatMessage("Drop the key onto an item you are wearing.");
            chr.dispose();
            return;
        }
        Optional<EventContext> eightStage = IgnitiaEffects.eightStageContext(chr);
        if (eightStage.isPresent()) {
            ActionResult result = IgnitiaEffects.apply(chr, eightStage.get(), key.getId(), target.getId());
            if (result != ActionResult.APPLIED) {
                chr.chatMessage(ItemBurningEquipment.message(result));
            }
            chr.dispose();
            return;
        }
        IgnitiaSet.use(chr, key);
    }

    /**
     * Moves an item like the client's drag and drop does (also equipping and unequipping: negative positions are
     * equip slots), with all of its checks. Used by the slot change request and by @upgrades.
     */
    public static void moveSlot(Char chr, InvType invType, short oldPos, short newPos, int quantity) {
        moveSlot(chr, invType, oldPos, newPos, quantity, 0, 0);
    }

    /**
     * A move the client asked for: itemId and targetItemId are the items it shows at oldPos and newPos (0 = none named).
     * A move whose items aren't the ones the server has there is dropped, as the client's view is out of date.
     */
    public static void moveSlot(Char chr, InvType invType, short oldPos, short newPos, int quantity, int itemId,
                                int targetItemId) {
        // Bundle moves must keep their reads, merge debit and publication in one economic mutation.
        // Do not extend this lock across field drops or equipment effects.
        if (newPos > 0 && invType != EQUIP && invType != EQUIPPED && invType != DEC) {
            boolean mutationLocked = CharacterMutation.lockMutable(chr);
            try {
                moveSlotInternal(chr, invType, oldPos, newPos, quantity, itemId, targetItemId);
            } finally { CharacterMutation.unlock(mutationLocked); }
        } else {
            moveSlotInternal(chr, invType, oldPos, newPos, quantity, itemId, targetItemId);
        }
    }

    private static boolean shownAs(Item item, int clientItemId) {
        return item == null || clientItemId == 0 || item.getItemId() == clientItemId;
    }

    private static void moveSlotInternal(Char chr, InvType invType, short oldPos, short newPos, int quantity,
                                         int itemId, int targetItemId) {
        Client c = chr.getClient();
        if (EquipPresetModule.handleMove(chr, invType, oldPos, newPos)) {
            return; // a preset page that isn't applied
        }
        InvType invTypeFrom = invType == EQUIP ? oldPos < 0 ? EQUIPPED : EQUIP : invType;
        invTypeFrom = invTypeFrom == DEC ? oldPos < 0 ? EQUIPPED : DEC : invTypeFrom;
        Inventory inventoryFrom = chr.getInventoryByType(invTypeFrom);

        Item item = inventoryFrom.getItemBySlot(oldPos);

        if (item == null) {
            chr.dispose();
            return;
        }

        InvType invTypeTo = invType == EQUIP
                ? newPos < 0
                    ? EQUIPPED
                    : EQUIP
                : invType;
        invTypeTo = invTypeTo == DEC
                ? newPos < 0
                    ? EQUIPPED
                    : DEC
                : invTypeTo;

        Inventory inventoryTo = chr.getInventoryByType(invTypeTo);

        int maxSlots = inventoryTo.getSlots();
        if (invTypeTo != EQUIPPED && newPos > maxSlots) {
            chr.getOffenseManager().addOffense("Invalid position to move an item to.", maxSlots, newPos);
            chr.dispose();
            return;
        }

        Item swapItem = inventoryTo.getItemBySlot(newPos);
        if (!shownAs(item, itemId) || newPos != 0 && !shownAs(swapItem, targetItemId)) {
            log.debug(String.format("[CharId: %d] Slot move %d -> %d dropped: the client shows %d and %d there, the "
                    + "server has %d and %s", chr.getId(), oldPos, newPos, itemId, targetItemId, item.getItemId(),
                    swapItem == null ? "nothing" : swapItem.getItemId()));
            chr.dispose();
            return;
        }
        if (newPos != 0) {
            swapItem = EquipPresetModule.beforeMove(chr, invType, oldPos, newPos, item, swapItem);
        }
        if (swapItem != null && invTypeFrom != invTypeTo && chr.getEquipInventory().isFull() && newPos != 0) {
            chr.chatMessage("Your equip inventory is full. Please make some space.");
            chr.dispose();
            return;
        }

        if (newPos == 0) { // Drop
            dropItem(c, chr, oldPos, newPos, quantity, inventoryFrom, item);
        } else if (mergeOnto(chr, invTypeFrom, invTypeTo, item, swapItem)) {
            c.write(LoginPackets.userCommonIdPair(chr));
        } else {
            int beforeSizeOn = chr.getEquippedInventory().getItems().size();
            int beforeSize = chr.getEquipInventory().getItems().size();
            int beforeSizeDec = chr.getDecInventory().getItems().size();

            boolean equippedSlot = invType.isEquipType() && (oldPos < 0 || newPos < 0);
            String itemBefore = equippedSlot ? WvsContext.encodedItem(item) : null;
            String swapBefore = equippedSlot && swapItem != null ? WvsContext.encodedItem(swapItem) : null;
            Item takenOff = invTypeTo == EQUIPPED && invTypeFrom != EQUIPPED
                    ? wornOverallOrBottom(chr, item, newPos) : null;
            String takenOffBefore = takenOff != null ? WvsContext.encodedItem(takenOff) : null;
            // a heart that brings a worn android to life saves the android's look, which its item then carries
            Item wornAndroid = invTypeTo == EQUIPPED && ItemConstants.isMechanicalHeart(item.getItemId())
                    ? chr.getEquippedItemByBodyPart(BodyPart.Android) : null;
            String wornAndroidBefore = wornAndroid != null ? WvsContext.encodedItem(wornAndroid) : null;
            short takenOffFrom = takenOff != null ? (short) -takenOff.getBagIndex() : 0;
            short takenOffTo = takenOff == null ? 0 : swapItem == null ? oldPos
                    : (short) chr.getInventoryByType(takenOff.isCash() ? DEC : EQUIP).getFirstOpenSlot();

            if (invType.isEquipType() && invTypeFrom != invTypeTo) {
                if (equipItem(chr, oldPos, newPos, invTypeFrom, invTypeTo, item, swapItem, takenOff, takenOffTo)) return;

            } else if (invTypeFrom == EQUIPPED && invTypeTo == EQUIPPED) {
                swapEquippedItem(chr, newPos, item);
            }

            if (swapItem != null) {
                // all checks for valid slots should have been done at this point
                swapItem.setBagIndex(oldPos);
            }

            int afterSizeOn = chr.getEquippedInventory().getItems().size();
            int afterSize = chr.getEquipInventory().getItems().size();
            int afterSizeDec = chr.getDecInventory().getItems().size();

            if (afterSize + afterSizeOn + afterSizeDec != beforeSize + beforeSizeOn + beforeSizeDec) {
                throw new RuntimeException("Data duplication!");
            }

            item.setBagIndex(newPos);
            if (equippedSlot) {
                List<ItemOperation> ops = new ArrayList<>();
                if (resent(chr, item, itemBefore, oldPos, newPos)) {
                    ops.add(new ItemOperation(Refresh, item, oldPos, newPos));
                }
                if (swapItem != null && resent(chr, swapItem, swapBefore, newPos, oldPos)) {
                    ops.add(new ItemOperation(Refresh, swapItem, newPos, oldPos));
                }
                ops.add(new ItemOperation(Move, item, oldPos, newPos));
                if (takenOff != null) {
                    if (resent(chr, takenOff, takenOffBefore, takenOffFrom, takenOffTo)) {
                        ops.add(new ItemOperation(Refresh, takenOff, takenOffFrom, takenOffTo));
                    }
                    ops.add(new ItemOperation(Move, takenOff, takenOffFrom, takenOffTo));
                }
                if (wornAndroid != null && !wornAndroidBefore.equals(WvsContext.encodedItem(wornAndroid))) {
                    short androidSlot = (short) -wornAndroid.getBagIndex();
                    ops.add(new ItemOperation(Refresh, wornAndroid, androidSlot, androidSlot));
                }
                c.write(WvsContext.equipMove(ops, chr.nextStatChangePoint()));
                if (item instanceof Equip eq && eq.getInvType() == EQUIPPED && ZeroWeaponModule.isZeroWeapon(chr, eq)) {
                    ZeroWeaponModule.sync(chr, eq);
                }
                c.write(WvsContext.statChangePoint(chr, chr.nextStatChangePoint()));
            } else {
                BagItemModule.sendSetupBagSlot(chr, item);
                BagItemModule.sendSetupBagSlot(chr, swapItem);
                c.write(WvsContext.inventoryOperation(true, false, Move, oldPos, newPos, 0, item));
            }
            c.write(LoginPackets.userCommonIdPair(chr));
        }
        chr.setBulletIDForAttack(chr.calculateBulletIDForAttack());

        if (newPos < 0
                && -newPos >= BodyPart.APBase.getVal() && -newPos < BodyPart.APEnd.getVal()
                && chr.getAndroid() != null) {
            // update android look
            chr.getField().broadcastPacket(AndroidPacket.modified(chr.getAndroid()));
        }
    }

    /**
     * Dropping a stack onto a stack of the same item tops that one up (up to its slot max) instead of swapping them.
     * @return whether the stacks were merged
     */
    private static boolean mergeOnto(Char chr, InvType from, InvType to, Item item, Item target) {
        if (target == null || target == item || from != to || !from.isStackable(item.getItemId())
                || target.getItemId() != item.getItemId() || item.isInBag() || target.isInBag()
                || !Objects.equals(item.getDateExpire() == null ? null : item.getDateExpire().toLong(),
                        target.getDateExpire() == null ? null : target.getDateExpire().toLong())) {
            return false;
        }
        ItemInfo ii = ItemData.getItemInfoByID(item.getItemId());
        int slotMax = ii == null || ii.getSlotMax() <= 0 ? 1 : ii.getSlotMax();
        int move = Math.min(slotMax - target.getQuantity(), item.getQuantity());
        if (move <= 0) {
            return false; // the target is full: swap them
        }
        target.addQuantity(move);
        chr.write(WvsContext.inventoryOperation(true, false, UpdateQuantity, (short) target.getBagIndex(),
                (byte) -1, 0, target));
        chr.consumeItem(item, move);
        return true;
    }

    /**
     * Whether a moved equip is sent again before the move: when the move changed it, and (GMS v272, such
     * moves) whenever a non-cash equip goes onto or off a preset slot, as its Preset 1 bit 20 flips there.
     */
    private static boolean resent(Char chr, Item item, String before, short from, short to) {
        boolean wornSlotChange = (from < 0) != (to < 0);
        int wornSlot = -Math.min(from, to);
        return (wornSlotChange && !item.isCash() && EquipPresetModule.isPresetSlot(chr, wornSlot))
                || !before.equals(WvsContext.encodedItem(item));
    }

    private static boolean equipItem(Char chr, short oldPos, short newPos, InvType invTypeFrom, InvType invTypeTo,
                                     Item item, Item swapItem, Item takenOff, short takenOffTo) {
        // TODO: check uniqueness of equip before we allow the player to equip this

        /*if (!chr.canEquip(item)) {
            chr.chatMessage("You need more stat to equip that item.");
            chr.dispose();
            return true;
        }*/

        if (invTypeFrom == EQUIPPED) {
            return equipFromEquippedToEquip(chr, oldPos, invTypeTo, item, swapItem);
        } else {
            return equipFromEquipToEquipped(chr, newPos, item, swapItem, takenOff, takenOffTo);
        }
    }

    /**
     * Client 0x145feb220: 4 body part, 1 share (Beta wears Alpha's cash item there), 4 outfit page: -1 the worn outfit,
     * 0-2 a cash preset page, whose links sit in the ZERO_INFO mask block the client finds from quest ex 27043
     * (ZeroInfoCashLinkFlag.block). The client sends it with share 0 after each cash item put on one of Beta's slots.
     * A preset page's items aren't worn, so only its bit changes there.
     */
    @Handler(op = InHeader.ZERO_SHARE_CASH_EQUIP_PART)
    public static void handleZeroShareCashEquipPart(Char chr, InPacket inPacket) {
        int bodyPartVal = inPacket.decodeInt();
        boolean share = inPacket.decodeByte() != 0;
        int page = inPacket.decodeInt();

        BodyPart bodyPart = BodyPart.getByVal(bodyPartVal);
        if (bodyPart == null || !ZeroInfoCashLinkFlag.isPage(page)) {
            log.error("Zero cash link request for body part " + bodyPartVal + " on outfit page " + page + " dropped");
            chr.dispose();
            return;
        }
        BodyPart betaCashBodyPart = bodyPart.getBetaCashBodyPart();
        ZeroInfoCashLinkFlag cashLink = betaCashBodyPart == null ? null
                : ZeroInfoCashLinkFlag.getByBetaCashBodyPart(betaCashBodyPart);
        if (cashLink == null) {
            log.error("Found no Beta CashBodyPart for BodyPart " + bodyPartVal);
            chr.dispose();
            return;
        }

        boolean worn = page == -1;
        if (worn && share) {
            Equip betaEquip = (Equip) chr.getEquippedInventory().getItemBySlot(betaCashBodyPart.getVal()); // Beta
            if (betaEquip != null && chr.getDecInventory().isFull()) {
                chr.chatMessage("You do not have enough space.");
                chr.dispose();
                return;
            }
            if (betaEquip != null) {
                chr.unequip(betaEquip);
                int bagIndex = chr.getDecInventory().getFirstOpenSlot();
                betaEquip.setBagIndex(bagIndex);
                chr.write(WvsContext.inventoryOperation(true, false, Move, (short) -betaCashBodyPart.getVal(), (short) bagIndex,
                        0, betaEquip));
                betaEquip.updateToChar(chr);
            }
        }
        Quest presets = chr.getQuestManager().getQuestById(QuestConstants.CASH_OUTFIT_PRESETS);
        int block = ZeroInfoCashLinkFlag.block(page,
                presets == null ? null : presets.getProperty(ZeroInfoCashLinkFlag.APPLIED_KEY));
        ZeroInfo zi = chr.getZeroInfo();
        zi.setDbcharZeroLinkCashPart(ZeroInfoCashLinkFlag.link(zi.getDbcharZeroLinkCashPart(), cashLink, block, share));

        chr.write(WvsContext.zeroInfo(zi, ZeroInfoFlag.ZeroLinkCashPart.getVal()));
        if (worn) {
            // a linked part shows Alpha's cash item on Beta, an unlinked one her own
            chr.refreshZeroBetaLook();
            chr.write(UserRemote.avatarModified(chr, AvatarModifiedMask.getAvatarLookVal(), (byte) 0));
        }
    }

    private static void swapEquippedItem(Char chr, short newPos, Item item) { // Used for Zero's switching of Cash Equips between Alpha&Beta
        chr.unequipAvatarLookLogic((Equip) item, item.getBagIndex());
        chr.equipAvatarLookLogic((Equip) item, newPos);
    }

    /**
     * @return whether another copy of this item is equipped in a slot other than newPos (the item in newPos is the one
     * being replaced, and the item itself may be moving from one equipped slot to another)
     */
    private static boolean isEquippedElsewhere(Char chr, Item equip, int newPos) {
        for (Item worn : chr.getEquippedInventory().getItems()) {
            if (worn != equip && worn.getItemId() == equip.getItemId()
                    && Math.abs(worn.getBagIndex()) != Math.abs(newPos)) {
                return true;
            }
        }
        return false;
    }

    private static boolean canEquip(Char chr, Item equip, int newPos) {
        var itemId = equip.getItemId();

        if (ItemConstants.isArcaneSymbol(equip.getItemId()) && (isEquippedElsewhere(chr, equip, newPos) || !chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST))) {
            // Only one type of arcane symbol can be equipped at one time.
            chr.boxMessage("You must be 5th job and not already have a symbol of the same type equipped to equip this.");
            chr.dispose();
            return false;
        }

        if (ItemConstants.isAuthenticForceSymbol(equip.getItemId()) && (isEquippedElsewhere(chr, equip, newPos) || !chr.getQuestManager().hasQuestCompleted(QuestConstants.A_DIVINE_POWER))) {
            // Only one type of arcane symbol can be equipped at one time.
            chr.boxMessage("You must have completed 'A divine power' and not already have a symbol of the same type equipped to equip this.");
            chr.dispose();
            return false;
        }

        if (ItemConstants.isGrandSymbol(itemId) && isEquippedElsewhere(chr, equip, newPos)) {
            chr.boxMessage("You already have this Grand Sacred Symbol equipped.");
            chr.dispose();
            return false;
        }

        BodyPart symbolSlot = BodyPart.getByVal(Math.abs(newPos));
        if (ItemConstants.isSymbol(itemId) && symbolSlot != null && SymbolAreas.fitsSlot(itemId, symbolSlot)
                && !SymbolAreas.isSlotOpen(chr.getQuestManager(), itemId, symbolSlot)) {
            chr.boxMessage("That symbol slot isn't open yet.");
            chr.dispose();
            return false;
        }

        int slot = Math.abs(newPos);
        boolean androidSlot = slot >= BodyPart.APBase.getVal() && slot < BodyPart.APEnd.getVal();
        if (equip instanceof Equip && !androidSlot) {
            // level, stat and class requirements (an android's gear is for the android)
            Item leaving = chr.getEquippedInventory().getItemBySlot(newPos);
            String failure = chr.getEquipRequirementFailure((Equip) equip, leaving, newPos);
            if (failure != null) {
                chr.boxMessage(failure);
                chr.dispose();
                return false;
            }
        }

        // a Freestyle Coupon equip is worn by either gender: check it against its own
        boolean zero = JobConstants.isZero(chr.getJob());
        int wearerGender = equip instanceof Equip e && e.isUnisex()
                ? ItemConstants.getGenderFromId(itemId)
                : zero ? zeroWearerGender(newPos)
                : chr.getAvatarData().getCharacterStat().getGender();
        List<Integer> possibleEquipPositions = ItemConstants.getBodyPartArrayFromItem(itemId, wearerGender);
        if (!zero) {
            possibleEquipPositions.removeIf(BodyPart::isZeroBetaCashSlot);
        }

        var bodyPart = BodyPart.getByVal(Math.abs(newPos));
        var equippable = bodyPart != null && bodyPart.matches(equip);
        var secondary = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        var isCash = equip.isCash();

        // Check if shield is allowed with weapon, or weapon is allowed with shield
        var shieldConflict = false;
        if (!isCash && (ItemConstants.isShield(itemId) || (secondary != null && ItemConstants.isWeapon(itemId) && ItemConstants.isShield(secondary.getItemId())))) {
            var weaponType = ItemConstants.isWeapon(itemId)
                    ? ItemConstants.getWeaponType(itemId)
                    : chr.getWeaponType();
            equippable = ItemConstants.canWearShield(weaponType);
            shieldConflict = !equippable;
        }

        var info = ItemData.getEquipInfoById(itemId);
        var unique = info != null && info.isOnlyEquip();

        // a unique item may not be worn twice; the copy in the target slot (it gets swapped out) and the item itself
        // (moving it between slots) don't count
        var alreadyEquippedUniqueItem = unique && isEquippedElsewhere(chr, equip, newPos);
        if (alreadyEquippedUniqueItem) {
            chr.boxMessage(String.format("You can only have one %s equipped.", StringData.getItemStringById(itemId) != null
                    ? StringData.getItemStringById(itemId) : "of this item"));
            chr.dispose();
            return false;
        }

        var canEquip = possibleEquipPositions.contains(Math.abs(newPos)) && equippable && !alreadyEquippedUniqueItem;

        if (!canEquip) {
            chr.getOffenseManager().addOffense(String.format("Invalid position to equip %d! Possible: %s, got %d.",
                    itemId, possibleEquipPositions, newPos));

            if (chr.getUser().getAccountType() != AccountType.Player) {
                chr.chatMessage("Invalid position to equip %d! Possible: %s, got %d.",
                        itemId, possibleEquipPositions, newPos);
            } else if (shieldConflict && possibleEquipPositions.contains(Math.abs(newPos))) {
                // the right slot, but the weapon and the secondary don't go together
                chr.boxMessage(ItemConstants.isShield(itemId)
                        ? "Unable to equip the shield because you are wearing a two-handed weapon."
                        : "Unable to equip this weapon because you are wearing a shield. Take the shield off first.");
            } else {
                chr.boxMessage("That item doesn't go in that slot.");
            }
            chr.dispose();
        }

        return canEquip;
    }

    /** Beta's cash slots take female items, Alpha's male, and the gear both forms share either. */
    static int zeroWearerGender(int pos) {
        int slot = Math.abs(pos);
        if (BodyPart.isZeroBetaCashSlot(slot)) {
            return 1;
        }
        return slot >= BodyPart.BPEnd.getVal() && slot < BodyPart.CBPEnd.getVal() ? 0 : 2;
    }

    /** takenOff: the worn overall or bottom this item comes on for, which goes to takenOffTo */
    private static boolean equipFromEquipToEquipped(Char chr, short newPos, Item item, Item swapItem, Item takenOff,
                                                    short takenOffTo) {
        if (!canEquip(chr, item, newPos)) {
            return true;
        }
        if (takenOff != null && takenOffTo <= 0) {
            chr.chatMessage(ItemConstants.isBottom(item.getItemId())
                    ? "Make room in your Equip inventory to take off your overall first."
                    : "Make room in your Equip inventory to take off your bottom first.");
            chr.dispose();
            return true;
        }

        if (swapItem != null) {
            chr.unequip(swapItem, true);
        }

        chr.equip(item, newPos);
        if (takenOff != null) {
            EquipPresetModule.beforeMove(chr, EQUIP, (short) -takenOff.getBagIndex(), takenOffTo, takenOff, null);
            chr.unequip(takenOff);
            takenOff.setBagIndex(takenOffTo);
        }
        return false;
    }

    /**
     * An overall covers the bottom slot too: putting on a bottom takes off the overall, and putting on an overall
     * takes off the bottom (wearing both used to work, with both items' stats). Every top/bottom slot pair (normal,
     * cash, android) has the bottom right after the top; Beta's are 1505 and 1508.
     *
     * @return the worn overall a bottom takes the place of, or the worn bottom an overall does; null if there is none
     */
    private static Item wornOverallOrBottom(Char chr, Item item, short newPos) {
        int pos = Math.abs(newPos);
        int gap = BodyPart.isZeroBetaCashSlot(pos) ? BodyPart.ZeroBottom.getVal() - BodyPart.ZeroTop.getVal() : 1;
        if (ItemConstants.isBottom(item.getItemId())) {
            Item top = chr.getEquippedInventory().getItemBySlot(pos - gap);
            return top != null && ItemConstants.isOverall(top.getItemId()) ? top : null;
        }
        if (ItemConstants.isOverall(item.getItemId())) {
            Item bottom = chr.getEquippedInventory().getItemBySlot(pos + gap);
            return bottom != null && ItemConstants.isBottom(bottom.getItemId()) ? bottom : null;
        }
        return null;
    }

    private static boolean equipFromEquippedToEquip(Char chr, short oldPos, InvType invTypeTo, Item item, Item swapItem) {
        if (invTypeTo.isEquipType() && swapItem != null) {
            if (!canEquip(chr, swapItem, oldPos)) {
                return true;
            }

            chr.unequip(item, true);
            chr.equip(swapItem, oldPos);
        } else {
            chr.unequip(item);
        }
        return false;
    }

    /** Where an item the character drops lands: the floor below them, or null when there's none. */
    private static Position landing(Char chr) {
        Field field = chr.getField();
        Position at = chr.getPosition();
        if (field == null || at == null) {
            return null;
        }
        int x = at.getX();
        Foothold fh = field.findFootHoldBelow(new Position(x, at.getY() - GameConstants.DROP_HEIGHT));
        return fh == null ? null : new Position(x, fh.getYFromX(x));
    }

    /**
     * Heroic refuses player drops, except an item the field takes where it lands: a boss altar's summon item or an
     * item reactor's key. Equipped items are never dropped directly.
     */
    private static void dropItem(Client c, Char chr, short oldPos, short newPos, int quantity, Inventory inventoryFrom, Item item) {
        Field field = chr.getField();

        if ((field.getInfo().getFieldLimit() & FieldOption.DropLimit.getVal()) > 0) {
            chr.dispose();
            return;
        }
        if (oldPos < 0 || (quantity <= 0 && item.getInvType().isStackable(item.getItemId()))) {
            // equipped items have to be unequipped first (dropping them skipped the unequip, keeping their stats),
            // and a quantity of 0 or less made empty or negative ground items
            chr.dispose();
            return;
        }
        if (item instanceof Equip eq && eq.hasAttribute(net.swordie.ms.client.character.items.EquipAttribute.Locked)) {
            chr.chatMessage("This item is sealed by an Item Guard and can't be dropped.");
            chr.dispose();
            return;
        }

        var dropPos = landing(chr);
        if (dropPos == null) {
            // nowhere for it to land (e.g. past the end of a platform): the item used to be deleted
            chr.dispose();
            return;
        }

        boolean isInBag = item.isInBag();
        boolean fullDrop;
        Drop drop;
        if (!item.getInvType().isStackable(item.getItemId()) || quantity >= item.getQuantity()
                || ItemConstants.isThrowingStar(item.getItemId()) || ItemConstants.isBullet(item.getItemId())) {
            // Whole item is dropped (equip/stackable items with all their quantity)
            fullDrop = true;
            inventoryFrom.removeItem(item, true);
            item = item.deepCopy();
            item.drop();
            drop = new Drop(-1, item);
        } else {
            // Part of the stack is dropped
            fullDrop = false;
            Item dropItem = item.deepCopy();
            dropItem.setQuantity(quantity);
            item.removeQuantity(quantity);
            drop = new Drop(-1, dropItem);
        }
        // before the drop is on the field, where it can be picked up right away
        drop.setCanBePickedUpByPet(false);
        drop.setDropper(chr);
        if (HeroicRules.keepsDropsOwned(HeroicRules.type(chr))) {
            drop.setOwnerID(chr.getId());
        }
        if (fullDrop) {
            c.write(WvsContext.inventoryOperation(true, false, isInBag ? BagRemove : Remove,
                    oldPos, newPos, 0, item));
        } else {
            c.write(WvsContext.inventoryOperation(true, false, isInBag ? UpdateBagQuantity : UpdateQuantity,
                    oldPos, newPos, 0, item));
        }
        c.write(LoginPackets.userCommonIdPair(chr));
        chr.getField().drop(drop, chr.getPosition(), dropPos);

        Events.onItemDropped(chr, item, quantity, dropPos, drop);
    }

    @Handler(op = InHeader.USER_GATHER_ITEM_REQUEST)
    public static void handleUserGatherItemRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        InvType invType = InvType.getInvTypeByVal(inPacket.decodeByte());
        if (invType == null) {
            chr.dispose();
            return;
        }
        Inventory inv = chr.getInventoryByType(invType);
        // QoL: gathering also merges partial stacks of the same item
        chr.mergeStacks(invType);
        List<Item> items = inv.getItems().stream().filter(i -> !i.isInBag()).sorted(Comparator.comparingInt(Item::getBagIndex)).collect(Collectors.toList());
        List<ItemOperation> itemOps = new ArrayList<>();
        for (Item item : items) {
            if (item.isPositionLocked()) {
                continue;
            }
            var newPos = inv.getFirstOpenSlot();
            var oldPos = item.getBagIndex();
            if (newPos >= oldPos) {
                continue;
            }
            item.setBagIndex(newPos);
            ItemOperation itemOp = new ItemOperation();
            itemOp.type = Move;
            itemOp.item = item;
            itemOp.newPos = (short) newPos;
            itemOp.pos = (short) oldPos;
            itemOps.add(itemOp);
        }

        chr.write(WvsContext.inventoryOperation(true, false, itemOps));
        chr.write(WvsContext.gatherItemResult(invType.getVal()));
        chr.dispose();
    }

    @Handler(op = InHeader.USER_ITEM_POSITION_LOCK_REQUEST)
    public static void handleUserItemPositionLockRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        int invType = inPacket.decodeInt();
        int slot = inPacket.decodeInt();
        boolean lock = inPacket.decodeByte() != 0;
        ItemPositionLock.request(chr, invType, slot, lock).forEach(chr::write);
        chr.dispose();
    }

    @Handler(op = InHeader.USER_SORT_ITEM_REQUEST)
    public static void handleUserSortItemRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        InvType invType = InvType.getInvTypeByVal(inPacket.decodeByte());
        if (invType == null) {
            chr.dispose();
            return;
        }
        Inventory inv = chr.getInventoryByType(invType);
        List<Item> tabItems = inv.getItems().stream().filter(i -> !i.isInBag()).collect(Collectors.toList());
        List<Item> items = tabItems.stream().filter(i -> !i.isPositionLocked()).sorted(Comparator.comparingInt(Item::getItemId)).collect(Collectors.toList());
        List<Integer> slots = ItemPositionLock.sortSlots(tabItems, items.size());
        List<ItemOperation> itemOps = new ArrayList<>();
        List<Tuple<Integer, Integer>> moveTuple = new ArrayList<>();
        for (Item item : items) {
            int newPos = slots.get(items.indexOf(item));
            var oldPos = item.getBagIndex();


            if (newPos == oldPos || moveTuple.contains(new Tuple<>(oldPos, newPos))) { // yes,  oldPos, newPos
                continue; // Ignore items that would not change position
            }
            moveTuple.add(new Tuple<>(newPos, oldPos));

            Item newPosItem = inv.getItemBySlot(newPos);
            if (newPosItem != null) {
                newPosItem.setBagIndex(oldPos);
            }

            item.setBagIndex(newPos);

            ItemOperation itemOp = new ItemOperation();
            itemOp.type = Move;
            itemOp.item = item;
            itemOp.newPos = (short) newPos;
            itemOp.pos = (short) oldPos;
            itemOps.add(itemOp);
        }

        chr.write(WvsContext.inventoryOperation(true, false, itemOps));
        chr.write(WvsContext.sortItemResult(invType.getVal()));
        chr.dispose();
    }

    /** 272 bag window Gather (In 330): tick, tab, bag index (0-based, Item.getBagItemIndex of the bag). */
    @Handler(op = InHeader.BAG_GATHER_ITEM_REQUEST)
    public static void handleBagGatherItemRequest(Char chr, InPacket inPacket) {
        handleBagRequest(chr, inPacket, false);
    }

    /** 272 bag window Sort (In 331): same layout as In 330. */
    @Handler(op = InHeader.BAG_SORT_ITEM_REQUEST)
    public static void handleBagSortItemRequest(Char chr, InPacket inPacket) {
        handleBagRequest(chr, inPacket, true);
    }

    private static void handleBagRequest(Char chr, InPacket inPacket, boolean sort) {
        inPacket.decodeInt(); // tick
        InvType invType = InvType.getInvTypeByVal(inPacket.decodeByte());
        int bagItemIndex = inPacket.decodeInt();
        if (invType == null || chr.getInventoryByType(invType) == null) {
            chr.dispose();
            return;
        }
        var ops = sort ? BagItemModule.sortBag(chr, invType, bagItemIndex) : BagItemModule.gatherBag(chr, invType, bagItemIndex);
        chr.write(WvsContext.inventoryOperation(true, false, ops));
        chr.write(sort ? WvsContext.sortItemResult(invType.getVal()) : WvsContext.gatherItemResult(invType.getVal()));
        chr.dispose();
    }

    @Handler(op = InHeader.USER_POP_OR_PUSH_BAG_ITEM_TO_INVEN)
    public static void handleUserPopOrPushBagItemToInven(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        var changeTypeVal = inPacket.decodeInt(); // 0, 1, 2, 3
        BagItemInventoryOperation changeType = BagItemInventoryOperation.getByVal(changeTypeVal);
        // 0  AddToBagItem
        // 1  RemoveFromBagItem
        // 2  AddToBagItemFirstSlot -> InventoryOp 5
        // 3  RemoveFromBagItem First Slot
        var inventoryType = inPacket.decodeByte();
        InvType invType = InvType.getInvTypeByVal(inventoryType);
        Inventory inv = invType == null ? null : chr.getInventoryByType(invType);

        var bagPos = -1;
        var invenPos = -1;
        if (changeType != BagItemInventoryOperation.AddToBagFirstPos) {
            bagPos = inPacket.decodeInt(); // BagItem Identifier & Position
        }
        if (changeType != BagItemInventoryOperation.RemoveFromBagFirstPos) {
            invenPos = inPacket.decodeShort(); // invenPos
        }
        if (changeType == null || inv == null) {
            chr.dispose();
            return;
        }

        switch (changeType) {
            case AddToBag:
            case AddToBagFirstPos:
                Item item = inv.getItemBySlot(invenPos);
                if (item == null) {
                    break;
                }

                if (changeType == BagItemInventoryOperation.AddToBagFirstPos) { // Add To Bag First Pos
                    var lastBagItemOpened = chr.getLastBagItemIndexOpened();
                    if (lastBagItemOpened == -1) {
                        break;
                    }

                    bagPos = BagItemModule.getFirstFreeSlotInBagItem(chr, invType, lastBagItemOpened);
                }

                if (moveItemToBagItem(chr, item, invType, bagPos, invenPos)) {
                    return;
                }
                break;
            case RemoveFromBag:
            case RemoveFromBagFirstPos:
                item = inv.getItemBySlot(bagPos);
                if (item == null) {
                    break;
                }

                if (changeType == BagItemInventoryOperation.RemoveFromBagFirstPos) {
                    invenPos = inv.getFirstOpenSlot();
                }

                moveItemFromBagItem(chr, item, invType, bagPos, invenPos);
                break;
        }
        chr.dispose();
    }

    /** Whether the slot is one of the tab's own slots (1 to its size), where a bag item can go back to. */
    private static boolean isTabSlot(Inventory inv, int pos) {
        return pos >= 1 && pos <= inv.getSlots();
    }

    private static void moveItemFromBagItem(Char chr, Item item, InvType invType, int bagPos, int invPos) {
        Inventory inv = chr.getInventoryByType(invType);
        Item bag = BagItemModule.bagAt(chr, invType, bagPos);
        if (bag == null || !item.isInBag() || !isTabSlot(inv, invPos) || inv.isFull()) {
            return;
        }
        int bagItemIndex = bag.getBagItemIndex();

        Item toItem = inv.getItemBySlot(invPos);
        if (toItem != null && ItemConstants.isBagItem(toItem.getItemId())) {
            return;
        }
        if (toItem != null) {
            toItem.setBagItemIndex(bagItemIndex);
            toItem.setBagIndex(bagPos);
        }
        item.setBagItemIndex(-1); // No BagItem
        item.setBagIndex(invPos); // place at position

        chr.write(WvsContext.inventoryOperation(true, false, UpdateBagPos, (short) invPos, (short) bagPos, 0, item));
    }

    /** @return whether the item moved: its inventory operation then answers the request on its own, as on GMS */
    private static boolean moveItemToBagItem(Char chr, Item item, InvType invType, int bagPos, int invPos) {
        Inventory inv = chr.getInventoryByType(invType);
        if (!item.isNotInBag() || !isTabSlot(inv, invPos) || ItemConstants.isBagItem(item.getItemId())) {
            return false;
        }
        Item bagItemOwner = BagItemModule.bagAt(chr, invType, bagPos);
        if (bagItemOwner == null) {
            return false;
        }
        int bagItemIndex = bagItemOwner.getBagItemIndex();

        if (BagItemModule.isBagItemFull(chr, bagItemOwner)) {
            return false;
        }

        Item toItem = inv.getItemBySlot(bagPos);
        if (toItem != null) {
            toItem.setBagItemIndex(-1);
            toItem.setBagIndex(invPos);
        }
        item.setBagItemIndex(bagItemIndex); // place in BagItem
        item.setBagIndex(bagPos); // place at position

        chr.write(WvsContext.inventoryOperation(true, false, UpdateBagPos, (short) invPos, (short) bagPos, (short) bagPos, item));
        return true;
    }

    @Handler(op = InHeader.USER_BAG_TO_BAG_ITEM)
    public static void handleUserBagToBagItem(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // tick
        int fromBagPos = inPacket.decodeInt();
        int toBagPos = inPacket.decodeInt();
        int invTypeVal = inPacket.decodeInt();
        InvType it = InvType.getInvTypeByVal(invTypeVal);

        moveItemInBag(chr, fromBagPos, toBagPos, it);
        chr.dispose();
    }

    /** Moves a bag item to another bag slot, swapping with the item there; refused unless both slots are in the character's bags. */
    public static void moveItemInBag(Char chr, int fromBagPos, int toBagPos, InvType it) {
        Item fromBag = BagItemModule.bagAt(chr, it, fromBagPos);
        Item toBag = BagItemModule.bagAt(chr, it, toBagPos);
        if (fromBag == null || toBag == null) {
            return;
        }
        Item fromItem = chr.getInventoryByType(it).getItemBySlot(fromBagPos);
        if (fromItem == null || !fromItem.isInBag()) {
            return;
        }
        Item toItem = chr.getInventoryByType(it).getItemBySlot(toBagPos);
        if (toItem == null && toBag != fromBag && BagItemModule.isBagItemFull(chr, toBag)) {
            return;
        }

        fromItem.setBagIndex(toBagPos);
        fromItem.setBagItemIndex(toBag.getBagItemIndex());

        if (toItem != null) {
            toItem.setBagIndex(fromBagPos);
            toItem.setBagItemIndex(fromBag.getBagItemIndex());
        }

        chr.write(WvsContext.inventoryOperation(true, false, BagToBag, (short) fromBagPos, (short) toBagPos, 0, fromItem));
    }
}
