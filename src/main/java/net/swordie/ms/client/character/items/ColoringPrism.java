package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.Util;

import java.util.HashMap;
import java.util.Map;

/**
 * Coloring Prisms (Item.wz Cash/0578.img): recolour a cash equip in the Decoration inventory. Found on client v271.5
 * (docs/coloring-prism.md). Contributed by irohn (from GitLab).
 * <p>
 * The request (USER_CONSUME_CASH_ITEM_USE_REQUEST, after the prism) is {@code int Decoration slot, int item}, then for
 * the Premium prism the two colours the window picked. The equip keeps them (client equip +0x22E / +0x232, read by its
 * tooltip label and the avatar), and the avatar look carries them per body part for other players.
 * <p>
 * {@link #use} works out the result and changes only the equip; {@link #sendUseResult} replies.
 */
public final class ColoringPrism {

    /** Premium Coloring Prism: the colours chosen in the window. */
    public static final int PREMIUM = 5782000;
    /** Prism Color Restore: back to the item's own colours. */
    public static final int RESTORE = 5782001;
    /** Regular Coloring Prism: random colours. */
    public static final int REGULAR = 5782002;
    /** Coloring Prism Pro: the colours chosen in the window, like Premium. */
    public static final int PRO = 5782003;

    /** Bytes the chosen colours take in the request (two ints). */
    public static final int CHOSEN_COLOURS_SIZE = 8;
    /** Colour slots in an avatar look (body parts 0-65; client AvatarLook +0x249, 0x210 bytes). */
    public static final int LOOK_SLOTS = 66;
    /** A cash equip's position is its body part plus this. */
    private static final int CASH_POSITION_BASE = 100;

    // A colour as the client packs it (window 0x1444E1B80): tag << 28 | hue << 16 | b1 << 8 | b0, hue 0-359,
    // b1 and b0 the window's two 0-100 sliders; tag 1 = the first colour, 2 = the second.
    private static final int TAG_SHIFT = 28, HUE_SHIFT = 16, B1_SHIFT = 8;
    private static final int FIRST_TAG = 1, SECOND_TAG = 2;
    private static final int HUE_COUNT = 360, SLIDER_MAX = 100;

    /** A prism's two colours; 0 and 0 = none. */
    public record Colours(int first, int second) {
        public static final Colours NONE = new Colours(0, 0);

        public boolean isSet() {
            return first != 0 || second != 0;
        }
    }

    public enum Refusal {
        NOT_PRISM, NO_ITEM, NOT_CASH_EQUIP;

        public String message() {
            return switch (this) {
                case NOT_PRISM -> "That prism can't be used here.";
                case NO_ITEM -> "That item is no longer in your Decoration inventory.";
                case NOT_CASH_EQUIP -> "Coloring Prisms only colour cash equips.";
            };
        }
    }

    /** What {@link #use} did: a refusal, or the equip and its new colours. */
    public record UseResult(Refusal refusal, Equip equip, Colours colours) {
        static UseResult refused(Refusal refusal) {
            return new UseResult(refusal, null, Colours.NONE);
        }

        public boolean isApplied() {
            return refusal == null;
        }
    }

    private ColoringPrism() {
    }

    public static boolean isColoringPrism(int itemId) {
        return itemId == PREMIUM || itemId == RESTORE || itemId == REGULAR || itemId == PRO;
    }

    /** Whether this prism's request carries the colours chosen in the window. */
    public static boolean sendsColours(int prismId) {
        return prismId == PREMIUM || prismId == PRO;
    }

    /**
     * Colours the equip at {@code decorationSlot} (it must be {@code targetId}): {@code chosen} for Premium/Pro (random
     * when the request had none), random for Regular, none for Restore.
     */
    public static UseResult use(Char chr, int prismId, int decorationSlot, int targetId, Colours chosen) {
        if (!isColoringPrism(prismId)) {
            return UseResult.refused(Refusal.NOT_PRISM);
        }
        Item target = chr.getInventoryByType(InvType.DEC).getItemBySlot(decorationSlot);
        if (target == null || target.getItemId() != targetId) {
            return UseResult.refused(Refusal.NO_ITEM);
        }
        if (!(target instanceof Equip equip) || !equip.isCash()) {
            return UseResult.refused(Refusal.NOT_CASH_EQUIP);
        }
        Colours colours = switch (prismId) {
            case RESTORE -> Colours.NONE;
            case REGULAR -> randomColours();
            default -> chosen != null ? chosen : randomColours();
        };
        equip.setPrismColours(colours);
        return new UseResult(null, equip, colours);
    }

    /** Takes the prism and shows the equip's new colours, or says why nothing happened. */
    public static void sendUseResult(Char chr, Item prism, UseResult result) {
        if (result.isApplied()) {
            chr.consumeItem(prism);
            result.equip().updateToChar(chr);
        } else {
            chr.chatMessage(result.refusal().message());
        }
        chr.dispose();
    }

    static Colours randomColours() {
        return new Colours(randomColour(FIRST_TAG), randomColour(SECOND_TAG));
    }

    /** A colour with a random hue and full sliders, as a Regular prism gives. */
    static int randomColour(int tag) {
        return pack(tag, Util.getRandom(1, HUE_COUNT - 1), SLIDER_MAX, SLIDER_MAX);
    }

    static int pack(int tag, int hue, int b1, int b0) {
        return tag << TAG_SHIFT | hue << HUE_SHIFT | b1 << B1_SHIFT | b0;
    }

    // ---- the avatar look ----

    /** The look slot of an equipped item at {@code position}, or -1 when it can't carry Prism colours. */
    static int lookSlot(int position) {
        int part = Math.abs(position) - CASH_POSITION_BASE;
        return part >= 0 && part < LOOK_SLOTS ? part : -1;
    }

    /** The equipped cash items' colours by look slot, for {@link net.swordie.ms.client.character.avatar.AvatarLook}. */
    public static Map<Integer, Colours> lookColours(Char chr) {
        Map<Integer, Colours> res = new HashMap<>();
        for (Item item : chr.getEquippedInventory().getItems()) {
            if (item instanceof Equip equip && equip.isCash() && equip.getPrismColours().isSet()) {
                int slot = lookSlot(item.getBagIndex());
                if (slot >= 0) {
                    res.put(slot, equip.getPrismColours());
                }
            }
        }
        return res;
    }

    /** Puts the equipped items' colours on the character's look (equip changes, field entry). */
    public static void refreshLook(Char chr) {
        chr.getAvatarData().getAvatarLook().setPrismColours(lookColours(chr));
    }
}
