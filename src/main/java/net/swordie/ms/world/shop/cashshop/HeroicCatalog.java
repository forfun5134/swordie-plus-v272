package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicUtilityShop;
import net.swordie.ms.client.character.RewardPointShop;
import net.swordie.ms.client.character.challenger.ChallengerPass;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.HeroicRules;

import java.util.List;

/**
 * What a Heroic world's Cash Shop sells: the offers the client's own data lists for the world (it leaves the rest out
 * by itself), less those no route here delivers. The shop hides those, and a direct request for any of them fails.
 */
public final class HeroicCatalog {
    private static final int PACKAGE_ITEM_PREFIX = 9;
    private static final int ITEM_PREFIX_DIVISOR = 1_000_000;

    private HeroicCatalog() {
    }

    /** The client's data offers the row in the character's world now (gameWorld, termStart, termEnd, or server override). */
    public static boolean offered(Char chr, CommodityItem ci) {
        if (ci == null || chr.getWorld() == null) {
            return false;
        }
        CashShop.CommodityOverride override = ChallengerPass.cashShopOverride(chr, ci.getSn());
        if (override != null && override.onSale() != null) {
            return override.onSale();
        }
        return ci.isSoldIn(chr.getWorld().getWorldId().getVal(), ResetClock.millis());
    }

    /** Offers the client shows in the character's Heroic world that nothing here delivers. */
    public static List<Integer> hiddenOffers(Char chr) {
        if (chr == null || chr.getWorld() == null || !chr.getWorld().isReboot()) {
            return List.of();
        }
        return EtcData.getCommodityItems().stream().filter(ci -> offered(chr, ci) && !delivered(chr, ci))
                .map(CommodityItem::getSn).sorted().toList();
    }

    private static boolean delivered(Char chr, CommodityItem ci) {
        int sn = ci.getSn();
        if (RewardPointShop.isRewardPointSerial(sn)) {
            return RewardPointShop.offer(sn) != null;
        }
        if (HeroicUtilityShop.isMesoSerial(sn)) {
            return HeroicUtilityShop.offer(sn) != null;
        }
        if (ci.getItemId() / ITEM_PREFIX_DIVISOR == PACKAGE_ITEM_PREFIX) {
            return true;
        }
        return HeroicRules.allowsNxPurchase(chr.getWorld().getWorldType(), ci.getItemId());
    }
}
