package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.WorldType;
import java.util.List;

/** Sourced GMS offers and an explicitly selected custom economy. All prices are mesos. */
public final class HeroicCubeShop {
    public static final int MAX_PACKS = 1000;
    public record Offer(int itemId, int packSize, long price) {}
    private static final List<Offer> OFFICIAL = List.of(new Offer(5062028,1,12_000_000),
            new Offer(5062029,1,22_000_000));
    private static final List<Offer> CUSTOM = List.of(new Offer(2710033,1,1_500_000),
            new Offer(2710029,1,6_000_000),new Offer(2710030,1,15_000_000),
            new Offer(5062028,1,25_000_000),new Offer(5062029,1,40_000_000));
    private static final List<Offer> INTERACTIVE = java.util.stream.Stream.concat(CUSTOM.stream(),
            java.util.stream.Stream.of(new Offer(5062505,1,65_000_000),new Offer(5062506,1,65_000_000))).toList();
    private HeroicCubeShop() {}
    public static List<Offer> offers(WorldType type, boolean custom) {
        return type != WorldType.Reboot ? INTERACTIVE : custom ? CUSTOM : OFFICIAL;
    }
    /** Interactive worlds always sell the custom stock; a Heroic world by its setting heroic_custom_cube_prices. */
    public static boolean isCustom(Char chr) {
        return HeroicRules.type(chr) != WorldType.Reboot
                || ServerFeatures.forCharacter(chr).on(ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES);
    }
    /** @param settings the character's world's settings, as the caller read them */
    public static boolean isCustom(Char chr,FeatureValues settings) {
        return HeroicRules.type(chr) != WorldType.Reboot || settings.on(ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES);
    }
    public static List<Offer> offers(Char chr) { return offers(HeroicRules.type(chr),isCustom(chr)); }
    private static Offer offer(Char chr,int itemId,boolean custom) {
        return offers(HeroicRules.type(chr),custom).stream().filter(o->o.itemId()==itemId).findFirst().orElse(null);
    }
    /** -1 means closed, invalid quantity or an item outside current stock. */
    public static long quote(Char chr,int itemId,int packs) {
        return quote(chr,itemId,packs,ServerFeatures.forCharacter(chr));
    }
    /** @param settings the character's world's settings: the shop switch and the stock come from this one read */
    static long quote(Char chr,int itemId,int packs,FeatureValues settings) {
        if (!MenuModule.isHeroicCubeShopOn(chr,settings) || packs<1 || packs>MAX_PACKS) return -1;
        boolean custom=isCustom(chr,settings);
        Offer offer=offer(chr,itemId,custom);
        if (offer==null || (long)offer.packSize()*packs>Integer.MAX_VALUE) return -1;
        long total=Math.multiplyExact(offer.price(),packs);
        int discount=custom ? packs>=100?20:packs>=50?15:packs>=10?10:0 : 0;
        return total*(100-discount)/100;
    }
    public static boolean buy(Char chr,int itemId,int packs) {
        return buy(chr,itemId,packs,quote(chr,itemId,packs));
    }
    /** Scripts pass their displayed quote; a changed price requires a new confirmation. */
    public static boolean buy(Char chr,int itemId,int packs,long quotedPrice) {
        synchronized(chr) {
            FeatureValues settings=ServerFeatures.forCharacter(chr);
            long cost=quote(chr,itemId,packs,settings);
            if (cost<0 || cost!=quotedPrice || chr.getMoney()<cost) return false;
            Offer offer=offer(chr,itemId,isCustom(chr,settings));
            int quantity=Math.multiplyExact(offer.packSize(),packs);
            if (ItemData.getItemInfoByID(itemId)==null || !chr.canHold(itemId,quantity)) return false;
            Item item=ItemData.getItemDeepCopy(itemId);
            if (item==null) return false;
            item.setQuantity(quantity);
            // Normal inventory insertion checks space again and throws before insertion when full.
            chr.addItemToInventory(item);
            chr.deductMoney(cost,ProgressionLog.Sink.SHOPS);
            return true;
        }
    }
}
