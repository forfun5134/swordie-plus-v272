package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.*;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.Stat;
import java.sql.*;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** One detached inventory projection, including box consumption and optional meso overflow leaves. */
final class HeroicCollectionDelivery {
    private final Char chr;private final List<HeroicItemReward> plans;private final List<HeroicItemReward.Grant> grants;private final long money,gained;private final boolean changesMoney;
    private HeroicCollectionDelivery(Char chr,List<HeroicItemReward> plans,List<HeroicItemReward.Grant> grants,long money,boolean changesMoney){
        this.chr=chr;this.plans=plans;this.grants=List.copyOf(grants);this.money=money;this.gained=money-chr.getMoney();this.changesMoney=changesMoney;
    }
    static HeroicCollectionDelivery prepare(Char chr,HeroicCollectionRewards.Bundle bundle,Item box){
        long money=Math.addExact(chr.getMoney(),bundle.mesos());if(money<0)return null;
        var items=new ArrayList<HeroicItemReward.Grant>();bundle.items().forEach(i->items.add(new HeroicItemReward.Grant(i.item(),i.quantity(),0)));
        var settings=ServerFeatures.forCharacter(chr);long keep=GoldenLeafModule.keepMesos(settings);
        boolean leavesOn=settings.on(ServerFeatures.Feature.GOLDEN_LEAVES);
        if(bundle.mesos()>0 && leavesOn && money-keep>=GoldenLeafModule.LEAF_MESOS){
            long leaves=(money-keep)/GoldenLeafModule.LEAF_MESOS;
            if(leaves>Integer.MAX_VALUE)return null;items.add(new HeroicItemReward.Grant(GoldenLeafModule.LEAF,(int)leaves,0));money-=leaves*GoldenLeafModule.LEAF_MESOS;
        }
        if(money>GameConstants.MAX_MONEY)return null;var plans=HeroicItemReward.prepareAll(chr,items,box);
        return plans==null?null:new HeroicCollectionDelivery(chr,plans,items,money,bundle.mesos()>0);
    }
    void write(Connection c)throws SQLException {
        for(var plan:plans)plan.write(c);
        if(changesMoney && update(c,"UPDATE characterstats cs JOIN avatardata av ON av.characterstat=cs.id JOIN characters ch ON ch.avatardata=av.id SET cs.money=? WHERE cs.id=? AND ch.id=? AND ch.userid=?",money,chr.getAvatarData().getCharacterStat().getId(),chr.getId(),chr.getUserId())!=1)throw new SQLException("Collection meso owner mismatch");
    }
    List<HeroicItemReward.Grant> grants(){return grants;}
    void publish(){publish(true);}
    /** @param receipts false when the caller shows the items itself (the collection window's result) */
    void publish(boolean receipts){
        for(var plan:plans)plan.publish();
        if(changesMoney){chr.getAvatarData().getCharacterStat().setMoney(money);chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,money),false));}
        if(receipts)grants.forEach(grant->HeroicItemReward.receipt(chr,grant.item(),grant.quantity()));
        if(changesMoney && gained>0)chr.chatMessage(ChatType.GameDesc,String.format(Locale.ROOT,"You've gained mesos: %,d.",gained));
    }
}
