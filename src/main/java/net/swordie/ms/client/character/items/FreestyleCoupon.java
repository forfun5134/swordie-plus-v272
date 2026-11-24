package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;

/**
 * Freestyle Coupon (Cash 5503000): takes the gender restriction off a piece of equipment, which then shows
 * "[Unisex]" after its name.
 * <p>
 * The client double-clicks the coupon, picks the equip and confirms "Do you want to use 1 Freestyle Coupon to remove
 * the gender restrictions for ...?". The request (USER_CONSUME_CASH_ITEM_USE_REQUEST, after the coupon) is
 * {@code int inventory, int slot, int item} (6, 3, 1051002 for a Cat Suit in the Decoration inventory).
 * The equip keeps the mark in its item state (bit 26, {@link Equip#STATE_UNISEX}); with it the client shows
 * "Cat Suit (F)[Unisex]", Gender Shared and "Gender Restrictions Removed (Freestyle Coupon Applied)", and lets either
 * gender wear it.
 * <p>
 * {@link #use} works out the result and changes only the equip; {@link #sendUseResult} replies.
 */
public final class FreestyleCoupon {

    public static final int COUPON = 5503000;

    /** Bytes the request carries after the coupon: inventory, slot, item. */
    public static final int TARGET_SIZE = 12;

    private static final int UNISEX_GENDER = 2;

    public enum Refusal {
        NO_ITEM, NOT_EQUIP, ALREADY_UNISEX;

        public String message() {
            return switch (this) {
                case NO_ITEM -> "That item is no longer in your inventory.";
                case NOT_EQUIP -> "The Freestyle Coupon only works on equipment.";
                case ALREADY_UNISEX -> "That item can already be worn by anyone.";
            };
        }
    }

    public record UseResult(Refusal refusal, Equip equip) {
        public boolean isApplied() {
            return refusal == null;
        }
    }

    private FreestyleCoupon() {
    }

    public static boolean isCoupon(int itemId) {
        return itemId == COUPON;
    }

    /** Makes the item at {@code slot} of inventory {@code invType} (it must be {@code targetId}) unisex. */
    public static UseResult use(Char chr, int invType, int slot, int targetId) {
        InvType type = InvType.getInvTypeByVal(invType);
        Inventory inventory = type == null || type == InvType.EQUIPPED ? null : chr.getInventoryByType(type);
        Item target = inventory == null ? null : inventory.getItemBySlot(slot);
        return apply(target, targetId);
    }

    /** Makes {@code target} unisex when it is the equip the client named. */
    static UseResult apply(Item target, int targetId) {
        if (target == null || target.getItemId() != targetId) {
            return new UseResult(Refusal.NO_ITEM, null);
        }
        if (!(target instanceof Equip equip)) {
            return new UseResult(Refusal.NOT_EQUIP, null);
        }
        if (equip.isUnisex() || ItemConstants.getGenderFromId(targetId) == UNISEX_GENDER) {
            return new UseResult(Refusal.ALREADY_UNISEX, null);
        }
        equip.setUnisex(true);
        return new UseResult(null, equip);
    }

    /** Takes the coupon and shows the equip with its new mark, or says why nothing happened. */
    public static void sendUseResult(Char chr, Item coupon, UseResult result) {
        if (result.isApplied()) {
            chr.consumeItem(coupon);
            result.equip().updateToChar(chr);
        } else {
            chr.chatMessage(result.refusal().message());
        }
        chr.dispose();
    }
}
