package net.swordie.ms.client.character.items;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.scripts.ScriptType;

import java.util.Map;
import java.util.regex.Pattern;

/**
 * Coupons that name an item script the server doesn't have and whose rewards aren't items (so they aren't in
 * item-box-rewards.tsv): told apart by their name. Beauty coupons open the free style picker, slot coupons do what
 * they can, and coupons for features this server doesn't have say so instead of "This item can't be used right now".
 */
public final class CouponFallbacks {

    private static final org.apache.logging.log4j.Logger log = org.apache.logging.log4j.LogManager.getLogger();

    private static final Pattern NOT_BEAUTY = Pattern.compile("(?i)chair|damage skin|skill skin|\\bSS\\b|skin slot");
    private static final Pattern HAIR = Pattern.compile("(?i)\\bhair\\b|hairstyle|new look|beauty|salon");
    private static final Pattern DYE = Pattern.compile("(?i)\\bdye\\b|hair colou?r");
    private static final Pattern FACE = Pattern.compile("(?i)\\bface\\b|plastic surgery");
    private static final Pattern LENS = Pattern.compile("(?i)\\beye\\b|\\blens\\b|cosmetic lens");
    private static final Pattern SKIN = Pattern.compile("(?i)\\bskin\\b");

    /** What isn't on this server, by name: the message the player gets for each. */
    private static final Map<Pattern, String> UNSUPPORTED = Map.of(
            Pattern.compile("(?i)background|select theme|login theme"),
            "Backgrounds and character select themes aren't available on this server.",
            Pattern.compile("(?i)chat emoticon"),
            "Chat emoticons aren't available on this server.",
            Pattern.compile("(?i)atmospheric effect|word bubble|label ring|chat ring"),
            "That effect isn't available on this server.",
            Pattern.compile("(?i)monster life|\\bfarm\\b"),
            "Monster Life isn't available on this server.",
            Pattern.compile("(?i)final form|kaiser"),
            "Kaiser's Final Form colours can't be changed on this server.",
            Pattern.compile("(?i)meso market"),
            "The Meso Market isn't available on this server.");

    private CouponFallbacks() {
    }

    /** @return whether the coupon was one of these (used, or the player was told why not) */
    public static boolean handle(Char chr, Item item) {
        String name = StringData.getItemStringById(item.getItemId());
        if (name == null) {
            return false;
        }
        if (name.matches("(?i).*pendant slot.*")) {
            // PendantSlotModule opens the second pendant slot for good at every login
            return tell(chr, "Your second pendant slot is already open for good.");
        }
        if (name.matches("(?i).*character slot.*")) {
            var user = chr.getUser();
            if (user == null || user.getCharacterSlots() >= ServerConstants.MAX_CHARACTERS) {
                return tell(chr, "Your login already has the most character slots it can have.");
            }
            chr.consumeItem(item, 1);
            user.setCharacterSlots(user.getCharacterSlots() + 1);
            return tell(chr, String.format("You now have %d character slots.", user.getCharacterSlots()));
        }
        if (name.matches("(?i).*damage skin (slot|storage).*")) {
            return tell(chr, "Damage Skin Storage already has every slot it can have here.");
        }
        for (var e : UNSUPPORTED.entrySet()) {
            if (e.getKey().matcher(name).find()) {
                return tell(chr, e.getValue());
            }
        }
        String part = beautyPart(name);
        if (part != null) {
            if (chr.getScriptManager().getLastActiveScriptType() != ScriptType.None || chr.isTalkingToNpc()) {
                return tell(chr, "Finish your current conversation before using a beauty coupon.");
            }
            // styling is free on this server (@style): the coupon opens the style picker and is kept
            chr.getScriptManager().startScript(BeautyModule.SPEAKER, BeautyModule.SCRIPT, ScriptType.Npc,
                    Map.<String, Object>of("start_on", part));
            chr.dispose();
            return true;
        }
        if (name.matches("(?i).*\\b(coupon|voucher|selector)\\b.*")) {
            // what's left gives something this client's data no longer has (a retired android, pet or outfit) or
            // only worked during its event: say so plainly, and log it so the ones players use can be added
            log.info(String.format("[Coupon] %s used unsupported coupon %d (%s)", chr.getName(), item.getItemId(), name));
            return tell(chr, "This coupon isn't supported on this server.");
        }
        return false;
    }

    /** The style picker's part for a beauty coupon's name ("Master Flora Hair Coupon": hair), else null. */
    static String beautyPart(String name) {
        if (NOT_BEAUTY.matcher(name).find()) {
            return null;
        }
        if (DYE.matcher(name).find()) {
            return "dye";
        }
        if (LENS.matcher(name).find()) {
            return "lens";
        }
        if (FACE.matcher(name).find()) {
            return "face";
        }
        if (SKIN.matcher(name).find()) {
            return "skin";
        }
        if (HAIR.matcher(name).find()) {
            return "hair";
        }
        return null;
    }

    private static boolean tell(Char chr, String message) {
        chr.chatMessage(message);
        chr.dispose();
        return true;
    }
}
