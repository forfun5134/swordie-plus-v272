package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import java.util.*;

/** Permanent consumable offers from Nexon's v212 Travel Bag catalog; other stock is not enabled. */
public final class MapleTourShop {
    public enum Result { PURCHASED, INVALID_OFFER, INELIGIBLE, INSUFFICIENT_COINS, NO_SPACE, RETRY }
    private static final Map<Integer,Integer> PRICES = Map.of(2000019,1,4001832,5);
    private static final EconomicTransaction TX = new EconomicTransaction(HikariCPDataSource::getConnection);
    private MapleTourShop() {}
    public static int price(int itemId) { return PRICES.getOrDefault(itemId,0); }
    public static Result buy(Char chr,int itemId) { return buy(chr,itemId,TX); }
    static Result buy(Char chr,int itemId,EconomicTransaction tx) {
        int cost=price(itemId);if(cost==0)return Result.INVALID_OFFER;
        if(!RewardPointWallet.heroic(chr) || chr.getAccount()==null || chr.getUserId()<=0
                || chr.getAccount().getWorldId()!=chr.getWorld().getWorldId().getVal()
                || chr.getField()==null || chr.getFieldID()!=MapleTour.LOBBY)return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try {
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;
            Map<Item,Integer> coins=new LinkedHashMap<>();int remaining=cost;long now=ResetClock.millis();
            for(var item:chr.getEtcInventory().getItems()) {
                if(item.getItemId()!=MapleTour.COIN || !item.isNotInBag() || item.getQuantity()<=0
                        || item.getDateExpire()==null || !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=now)continue;
                int take=Math.min(remaining,item.getQuantity());coins.put(item,take);remaining-=take;if(remaining==0)break;
            }
            if(remaining>0)return Result.INSUFFICIENT_COINS;
            var rewards=HeroicItemReward.prepareExchange(chr,List.of(new HeroicItemReward.Grant(itemId,100,0)),coins);
            if(rewards==null)return Result.NO_SPACE;
            boolean[] purchased={false},conflict={false};
            var outcome=tx.execute("tour-shop:"+chr.getId(),UUID.randomUUID().toString(),c->{
                try {
                if(ArcaneRewards.scalar(c,"SELECT COUNT(*) FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? FOR UPDATE",
                        chr.getId(),chr.getUserId(),chr.getAccount().getId(),chr.getAccount().getWorldId())!=1)throw new HeroicItemReward.InventoryConflict("Character owner changed");
                for(var item:coins.keySet()) {
                    if(!item.isInit() && ArcaneRewards.scalar(c,"SELECT COUNT(*) FROM items WHERE id=? AND inventoryid=? AND itemid=? AND quantity=? FOR UPDATE",
                            item.getId(),chr.getEtcInventory().getId(),MapleTour.COIN,item.getLastSavedQuantity())!=1)throw new HeroicItemReward.InventoryConflict("Tour coin changed");
                }
                for(var reward:rewards)reward.write(c);
                purchased[0]=true;
                } catch(HeroicItemReward.InventoryConflict e) {conflict[0]=true;throw e;}
            });
            if(conflict[0] || outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED || !purchased[0])return Result.RETRY;
            try {
                for(var reward:rewards)reward.publish();
                // Inventory updates and the NPC dialogue do not create chat receipts.
                // Announce only this committed exchange, never the resulting stack totals.
                String coinName=Objects.toString(StringData.getItemStringById(MapleTour.COIN),"Maple Tour Coin");
                String rewardName=Objects.toString(StringData.getItemStringById(itemId),"Maple Tour reward");
                chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've spent items: %s. (%d)",coinName,cost));
                chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained items: %s. (%d)",rewardName,100));
                return Result.PURCHASED;
            }
            catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        } finally {CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();
    }
}
