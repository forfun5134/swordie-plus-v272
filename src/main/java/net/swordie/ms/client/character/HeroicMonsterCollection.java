package net.swordie.ms.client.character;

import net.swordie.ms.client.character.achievement.MapleAchievements;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.constants.ServerRates;
import net.swordie.ms.client.character.items.Item;
import net.swordie.orm.connection.HikariCPDataSource;
import java.sql.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntUnaryOperator;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** World-account collection proof and claims. Ordinary account saves never write this authority. */
public final class HeroicMonsterCollection {
    public enum Result { CLAIMED,ALREADY_CLAIMED,INCOMPLETE,FULL_INVENTORY,INELIGIBLE,STARTED,NO_SLOTS,NOT_READY,DAILY_LIMIT,RETRY }
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private HeroicMonsterCollection(){}
    private static boolean valid(Char chr){return RewardPointWallet.heroic(chr) && chr.getAccount()!=null && chr.getUserId()>0
            && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal() && chr.getAccount().getMonsterCollection()!=null && chr.getAccount().getMonsterCollection().getId()>0;}
    private static int account(Char chr){return chr.getAccount().getId();}
    private static String scope(Char chr){return "collection:"+account(chr);}
    private static long scalar(Connection c,String sql,Object...args)throws SQLException{return ArcaneRewards.scalar(c,sql,args);}
    private static long dailyClaims(Connection c,Char chr,String day)throws SQLException {
        return scalar(c,"SELECT COALESCE(SUM(claims),0) FROM heroic_collection_daily_rewards WHERE user_id=? AND game_day=?",chr.getUserId(),day);
    }
    private static boolean owner(Connection c,Char chr)throws SQLException {
        return scalar(c,"SELECT COUNT(*) FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND a.monstercollectionid=? FOR UPDATE",
                chr.getId(),chr.getUserId(),account(chr),chr.getAccount().getWorldId(),chr.getAccount().getMonsterCollection().getId())==1;
    }
    private static void initialize(Connection c,Char chr)throws SQLException {
        int account=account(chr),collection=chr.getAccount().getMonsterCollection().getId();
        update(c,"INSERT INTO heroic_collection_accounts(account_id,collection_id,world_id) VALUES(?,?,?) ON DUPLICATE KEY UPDATE account_id=account_id",account,collection,chr.getAccount().getWorldId());
        if(scalar(c,"SELECT COUNT(*) FROM heroic_collection_accounts WHERE account_id=? AND collection_id=? AND world_id=?",account,collection,chr.getAccount().getWorldId())!=1)throw new SQLException("Collection identity changed");
        if(scalar(c,"SELECT imported FROM heroic_collection_accounts WHERE account_id=?",account)==1)return;
        try(var s=c.prepareStatement("SELECT DISTINCT mobid FROM monster_collection_mobs WHERE collectionid=?")){
            s.setInt(1,collection);try(var r=s.executeQuery()){while(r.next())if(HeroicMonsterCollectionCatalog.contains(r.getInt(1)))update(c,"INSERT IGNORE INTO heroic_collection_mobs(account_id,mob_id) VALUES(?,?)",account,r.getInt(1));}
        }
        try(var s=c.prepareStatement("SELECT region,session,groupid FROM monster_collection_rewards WHERE collectionid=?")){
            s.setInt(1,collection);try(var r=s.executeQuery()){while(r.next()){
                var reward=HeroicMonsterCollectionCatalog.get(r.getInt(1),r.getInt(2),r.getInt(3));
                if(reward!=null)update(c,"INSERT IGNORE INTO heroic_collection_claims(account_id,region,page,group_id,item_id,quantity,claimed_at) VALUES(?,?,?,?,?,?,?)",account,reward.region(),reward.page(),reward.group(),reward.item(),reward.quantity(),ResetClock.millis());
            }}
        }
        // Only legacy rows explicitly owned by this collection, with an exact row/slot/time, can be imported.
        try(var s=c.prepareStatement("SELECT collectionkey,monsterkey,position,endDate FROM monster_collection_explorations WHERE collectionid=? ORDER BY id")){
            s.setInt(1,collection);try(var r=s.executeQuery()){while(r.next()){
                int key=r.getInt(1),slot=r.getInt(3);var row=HeroicMonsterCollectionCatalog.get(key/10000,key%10000/100,key%100);
                var end=r.getTimestamp(4);
                if(row!=null && row.minutes()>0 && row.tier()>=0 && row.tier()<=3 && slot>=20 && slot<=24 && end!=null
                        && (row.region()+":"+row.page()+":"+row.group()+":0").equals(r.getString(2)))
                    update(c,"INSERT IGNORE INTO heroic_collection_runs(account_id,slot,run_id,region,page,group_id,ends_at,minutes,tier) VALUES(?,?,?,?,?,?,?,?,?)",account,slot,UUID.randomUUID().toString(),row.region(),row.page(),row.group(),end.getTime(),row.minutes(),row.tier());
            }}
        }
        update(c,"UPDATE heroic_collection_accounts SET imported=TRUE WHERE account_id=?",account);
    }
    private static Set<Integer> mobs(Connection c,Char chr)throws SQLException {
        Set<Integer> ids=new HashSet<>();try(var s=c.prepareStatement("SELECT mob_id FROM heroic_collection_mobs WHERE account_id=?")){
            s.setInt(1,account(chr));try(var r=s.executeQuery()){while(r.next())ids.add(r.getInt(1));}
        }return ids;
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    /** Called from the existing trusted monster-death registration hook; no client request can add progress. */
    public static boolean register(Char chr,int mob){
        if(!valid(chr) || !HeroicMonsterCollectionCatalog.contains(mob))return false;
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return false;boolean[] accepted={false};
            var out=TX.execute(scope(chr),UUID.randomUUID().toString(),c->{
                if(!owner(c,chr))return;initialize(c,chr);update(c,"INSERT IGNORE INTO heroic_collection_mobs(account_id,mob_id) VALUES(?,?)",account(chr),mob);accepted[0]=true;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return false;}
            if(out!=EconomicTransaction.Outcome.COMMITTED || !accepted[0])return false;
            refresh(chr,mob);return true;
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static Result claim(Char chr,int type,int region,int page,int group,int slot){return claim(chr,type,region,page,group,slot,TX);}
    static Result claim(Char chr,int type,int region,int page,int group,int slot,EconomicTransaction tx){
        if(!valid(chr) || type!=0 && type!=1 && type!=4)return Result.INELIGIBLE;
        var reward=HeroicMonsterCollectionCatalog.get(region,page,type==1?-1:group);if(reward==null)return Result.INELIGIBLE;
        if(type==4)return claimExploration(chr,region,page,group,slot,tx);
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;CharacterMutation.requireMutable(chr);
            Result[] answer={Result.RETRY};HeroicItemReward[] grant={null};
            var out=tx.execute(scope(chr),UUID.randomUUID().toString(),c->{
                if(!owner(c,chr)){answer[0]=Result.INELIGIBLE;return;}initialize(c,chr);
                if(scalar(c,"SELECT COUNT(*) FROM heroic_collection_claims WHERE account_id=? AND region=? AND page=? AND group_id=?",account(chr),region,page,reward.group())>0){answer[0]=Result.ALREADY_CLAIMED;return;}
                if(reward.required().isEmpty() || !mobs(c,chr).containsAll(reward.required())){answer[0]=Result.INCOMPLETE;return;}
                grant[0]=HeroicItemReward.prepare(chr,reward.item(),reward.quantity(),reward.period());
                if(grant[0]==null){answer[0]=Result.FULL_INVENTORY;return;}
                grant[0].write(c);
                update(c,"INSERT INTO heroic_collection_claims(account_id,region,page,group_id,item_id,quantity,claimed_at) VALUES(?,?,?,?,?,?,?)",account(chr),region,page,reward.group(),reward.item(),reward.quantity(),ResetClock.millis());answer[0]=Result.CLAIMED;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{if(answer[0]==Result.CLAIMED)grant[0].publish();if(answer[0]==Result.CLAIMED || answer[0]==Result.ALREADY_CLAIMED)refresh(chr,-1);
                if(answer[0]==Result.CLAIMED)rewarded(chr,MonsterCollectionResultType.CollectionCompletionRewardSuccess,List.of(new HeroicItemReward.Grant(reward.item(),reward.quantity(),reward.period())));return answer[0];}
            catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static Result start(Char chr,int region,int page,int group){
        var row=HeroicMonsterCollectionCatalog.get(region,page,group);
        if(!valid(chr) || row==null || group<0 || row.minutes()<=0 || row.tier()<0 || row.tier()>3)return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            if(chr.getLevel()<200)return Result.INELIGIBLE; // v271 exploration tab: 144967807 / StringPool 0x3a02.
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;Result[] answer={Result.RETRY};
            var out=TX.execute(scope(chr),UUID.randomUUID().toString(),c->{
                if(!owner(c,chr)){answer[0]=Result.INELIGIBLE;return;}initialize(c,chr);var collected=mobs(c,chr);
                if(row.required().isEmpty() || !collected.containsAll(row.required())){answer[0]=Result.INCOMPLETE;return;}
                if(scalar(c,"SELECT COUNT(*) FROM heroic_collection_runs WHERE account_id=? AND region=? AND page=? AND group_id=?",account(chr),region,page,group)>0){answer[0]=Result.ALREADY_CLAIMED;return;}
                int count=collected.size(),slots=count>=600?5:count>=300?4:count>=150?3:2,slot=20;
                while(slot<20+slots && scalar(c,"SELECT COUNT(*) FROM heroic_collection_runs WHERE account_id=? AND slot=?",account(chr),slot)>0)slot++;
                if(slot==20+slots){answer[0]=Result.NO_SLOTS;return;}
                update(c,"INSERT INTO heroic_collection_runs(account_id,slot,run_id,region,page,group_id,ends_at,minutes,tier) VALUES(?,?,?,?,?,?,?,?,?)",account(chr),slot,UUID.randomUUID().toString(),region,page,group,ResetClock.millis()+row.minutes()*60_000L,row.minutes(),row.tier());answer[0]=Result.STARTED;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;if(answer[0]==Result.STARTED)refresh(chr,-1);return answer[0];
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static HeroicCollectionRewards.Bundle reserveRoll(Connection c,Char chr,String key,int tier,long boxSerial)throws SQLException {
        try(var s=c.prepareStatement("SELECT payload FROM heroic_collection_rolls WHERE account_id=? AND source_key=? FOR UPDATE")){
            s.setInt(1,account(chr));s.setString(2,key);try(var r=s.executeQuery()){if(r.next())return HeroicCollectionRewards.decode(r.getString(1));}
        }
        var bundle=HeroicCollectionRewards.roll(tier,boxSerial>0,ServerRates.get(ServerRates.Rate.MESO));
        update(c,"INSERT INTO heroic_collection_rolls(account_id,source_key,box_serial,payload) VALUES(?,?,?,?)",account(chr),key,boxSerial,HeroicCollectionRewards.encode(bundle));return bundle;
    }
    private static Result claimExploration(Char chr,int region,int page,int group,int position,EconomicTransaction tx){
        int slot=position>=0 && position<5?20+position:position;if(slot<20 || slot>24)return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            if(chr.getLevel()<200)return Result.INELIGIBLE;
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;CharacterMutation.requireMutable(chr);
            Result[] answer={Result.RETRY};HeroicCollectionDelivery[] delivery={null};int[] duration={0};
            var out=tx.execute(scope(chr),UUID.randomUUID().toString(),c->{
                if(!owner(c,chr)){answer[0]=Result.INELIGIBLE;return;}initialize(c,chr);
                try(var s=c.prepareStatement("SELECT run_id,ends_at,minutes,tier FROM heroic_collection_runs WHERE account_id=? AND slot=? AND region=? AND page=? AND group_id=? FOR UPDATE")){
                    s.setInt(1,account(chr));s.setInt(2,slot);s.setInt(3,region);s.setInt(4,page);s.setInt(5,group);
                    try(var r=s.executeQuery()){
                        if(!r.next()){answer[0]=Result.INELIGIBLE;return;}if(r.getLong(2)>ResetClock.millis()){answer[0]=Result.NOT_READY;return;}
                        String day=ResetClock.today("yyyyMMdd");
                        // Lock the login account's shared allowance, including claims from another world.
                        update(c,"INSERT INTO heroic_collection_daily_rewards(user_id,game_day) VALUES(?,?) ON DUPLICATE KEY UPDATE user_id=user_id",chr.getUserId(),day);
                        if(scalar(c,"SELECT claims FROM heroic_collection_daily_rewards WHERE user_id=? AND game_day=? FOR UPDATE",chr.getUserId(),day)>=10){answer[0]=Result.DAILY_LIMIT;return;}
                        String key="explore:"+r.getString(1);duration[0]=r.getInt(3);
                        var bundle=reserveRoll(c,chr,key,r.getInt(4),0);delivery[0]=HeroicCollectionDelivery.prepare(chr,bundle,null);
                        if(delivery[0]==null){answer[0]=Result.FULL_INVENTORY;return;}
                        delivery[0].write(c);update(c,"UPDATE heroic_collection_rolls SET claimed=TRUE WHERE account_id=? AND source_key=?",account(chr),key);
                        if(update(c,"UPDATE heroic_collection_daily_rewards SET claims=claims+1 WHERE user_id=? AND game_day=? AND claims<10",chr.getUserId(),day)!=1)throw new SQLException("Exploration daily allowance changed");
                        if(update(c,"DELETE FROM heroic_collection_runs WHERE account_id=? AND slot=? AND run_id=?",account(chr),slot,r.getString(1))!=1)throw new SQLException("Exploration changed");answer[0]=Result.CLAIMED;
                    }
                }
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{if(answer[0]==Result.CLAIMED){delivery[0].publish(false);refresh(chr,-1);MapleAchievements.onExplorationDone(chr,duration[0]);
                    rewarded(chr,MonsterCollectionResultType.ExplorationBoxSuccess,delivery[0].grants());}else if(answer[0]==Result.DAILY_LIMIT)refresh(chr,-1);return answer[0];}
            catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static boolean handlesBox(Char chr,int item){return RewardPointWallet.heroic(chr) && item>=2434929 && item<=2434932;}
    public static boolean handlesBloom(Char chr,int item){return RewardPointWallet.heroic(chr) && HeroicMonsterblooms.get(item)!=null;}
    public static Result openBloom(Char chr,int slot,int tick){
        return openBloom(chr,slot,tick,TX,ThreadLocalRandom.current()::nextInt);
    }
    private static final int VICTORIA_MONSTERBLOOM=2434943,BLOOMS_AT_ONCE=100;
    public static boolean opensManyAtOnce(int item){return item==VICTORIA_MONSTERBLOOM;}
    /** stop is null when every one was opened. */
    public record BloomRun(int opened,int added,Result stop){}
    /** Opens up to count Monsterblooms of the slot one by one while it still holds itemId, each a whole openBloom; the first failure stops the run. */
    public static BloomRun openBlooms(Char chr,int slot,int itemId,int count){
        var random=ThreadLocalRandom.current();
        int before=chr.getAccount().getMonsterCollection().getMobs().size(),opened=0;Result stop=null;
        for(int i=0;i<Math.min(count,BLOOMS_AT_ONCE);i++){
            var result=openBloom(chr,slot,itemId,random.nextInt(),TX,random::nextInt,false);
            if(result!=Result.CLAIMED){stop=result;break;}
            opened++;
        }
        return new BloomRun(opened,chr.getAccount().getMonsterCollection().getMobs().size()-before,stop);
    }
    static Result openBloom(Char chr,int slot,int tick,EconomicTransaction tx,IntUnaryOperator random){
        return openBloom(chr,slot,0,tick,tx,random,true);
    }
    /** expectedItem 0 opens whatever bloom the slot holds. */
    private static Result openBloom(Char chr,int slot,int expectedItem,int tick,EconomicTransaction tx,IntUnaryOperator random,boolean announce){
        if(!valid(chr))return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;
            var item=chr.getConsumeInventory().getItemBySlot(slot);
            if(item==null || expectedItem!=0 && item.getItemId()!=expectedItem || !handlesBloom(chr,item.getItemId()) || item.getId()<=0 || item.getQuantity()<1 || !item.isNotInBag()
                    || !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=ResetClock.millis())return Result.INELIGIBLE;
            var profile=HeroicMonsterblooms.get(item.getItemId());Result[] answer={Result.RETRY};int[] captured={0};boolean[] duplicate={false};
            List<HeroicItemReward> grants=new ArrayList<>();List<net.swordie.ms.client.character.quest.Quest> quests=new ArrayList<>();
            var out=tx.execute(scope(chr),"bloom:"+item.getId()+":"+Integer.toUnsignedString(tick),c->{
                if(!owner(c,chr) || scalar(c,"SELECT COUNT(*) FROM characters WHERE id=? AND consumeinventory=? FOR UPDATE",chr.getId(),chr.getConsumeInventory().getId())!=1
                        || !item.isInit() && scalar(c,"SELECT COUNT(*) FROM items WHERE id=? AND inventoryid=? AND itemid=? FOR UPDATE",item.getId(),chr.getConsumeInventory().getId(),item.getItemId())!=1){answer[0]=Result.INELIGIBLE;return;}
                initialize(c,chr);
                update(c,"INSERT IGNORE INTO heroic_collection_box_states(item_serial,account_id) VALUES(?,?)",item.getId(),account(chr));
                if(scalar(c,"SELECT COUNT(*) FROM heroic_collection_box_states WHERE item_serial=? AND account_id=? FOR UPDATE",item.getId(),account(chr))!=1){answer[0]=Result.INELIGIBLE;return;}
                String key="bloom:"+item.getId()+":"+scalar(c,"SELECT sequence_number FROM heroic_collection_box_states WHERE item_serial=?",item.getId());
                String roll=null;
                try(var s=c.prepareStatement("SELECT payload FROM heroic_collection_rolls WHERE account_id=? AND source_key=? FOR UPDATE")){
                    s.setInt(1,account(chr));s.setString(2,key);try(var r=s.executeQuery()){if(r.next())roll=r.getString(1);}
                }
                if(roll==null){
                    roll=profile.boxChance()>0 && random.applyAsInt(100)<profile.boxChance()?"box:2434932":"mob:"+profile.mobs().get(random.applyAsInt(profile.mobs().size()));
                    update(c,"INSERT INTO heroic_collection_rolls(account_id,source_key,box_serial,payload) VALUES(?,?,?,?)",account(chr),key,item.getId(),roll);
                }
                boolean box=roll.equals("box:2434932");
                if(!box){
                    if(!roll.startsWith("mob:"))throw new SQLException("Invalid saved bloom result");
                    captured[0]=Integer.parseInt(roll.substring(4));if(!profile.mobs().contains(captured[0]))throw new SQLException("Bloom result outside profile");
                    duplicate[0]=mobs(c,chr).contains(captured[0]);
                    if(duplicate[0] && !profile.consumeDuplicate()){answer[0]=Result.ALREADY_CLAIMED;return;}
                }
                var prepared=HeroicItemReward.prepareAll(chr,box?List.of(new HeroicItemReward.Grant(2434932,1,0)):List.of(),item);
                if(prepared==null){answer[0]=Result.FULL_INVENTORY;return;}grants.addAll(prepared);
                for(var grant:grants)grant.write(c);
                if(!box)update(c,"INSERT IGNORE INTO heroic_collection_mobs(account_id,mob_id) VALUES(?,?)",account(chr),captured[0]);
                if(item.getItemId()==2434971)completeBloomTutorial(c,chr,quests);
                update(c,"UPDATE heroic_collection_rolls SET claimed=TRUE WHERE account_id=? AND source_key=?",account(chr),key);
                update(c,"UPDATE heroic_collection_box_states SET sequence_number=sequence_number+1 WHERE item_serial=?",item.getId());answer[0]=Result.CLAIMED;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.ALREADY_CLAIMED;
            if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                if(answer[0]==Result.CLAIMED){
                    grants.forEach(HeroicItemReward::publish);
                    for(var quest:quests){quest.setLastSavedHash();chr.getQuestManager().getQuests().put(quest.getQRKey(),quest);chr.write(WvsContext.message(quest.getQRKey()==18822?MessagePacket.questRecordExMessage(quest):MessagePacket.questRecordMessage(quest)));}
                    refresh(chr,captured[0]>0?captured[0]:-1);
                    String name=captured[0]>0?StringData.getMobStringById(captured[0]):null;
                    if(announce)chr.chatMessage(captured[0]==0?"You received a Substantial Exploration Box.":(name==null?"The rolled monster":name)+(duplicate[0]?" was already collected. One Monsterbloom was used.":" was added to your Monster Collection."));
                }
                return answer[0];
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    /** Quest7269 has no completion reward in v271; preserve its existing Poison Flower completion atomically. */
    private static void completeBloomTutorial(Connection c,Char chr,List<net.swordie.ms.client.character.quest.Quest> quests)throws SQLException {
        var manager=chr.getQuestManager();var old=manager.getQuestById(7269);
        if(old==null || old.getStatus()!=QuestStatus.Started)return;
        if(scalar(c,"SELECT COUNT(*) FROM characters WHERE id=? AND questmanager=? FOR UPDATE",chr.getId(),manager.getId())!=1)throw new SQLException("Bloom quest owner mismatch");
        var record=new Quest(18822,QuestStatus.Started);
        var previous=manager.getQuestById(18822);
        var values=new LinkedHashMap<String,String>();
        if(previous!=null){record.setQrValue(previous.getCustomQrValue());record.convertQRValueToProperties();values.putAll(record.getProperties());values.putAll(previous.getProperties());}
        values.put("q7269","register");record.replaceProperties(values);
        var completed=new Quest(7269,QuestStatus.Completed);completed.setCompletedTime(FileTime.fromEpochMillis(ResetClock.millis()));
        quests.add(record);quests.add(completed);
        for(var quest:quests)new net.swordie.orm.dao.BeginnerRewardClaimDao().completeQuest(c,manager.getId(),quest);
    }
    public static Result openBox(Char chr,int slot,int tick){return openBox(chr,slot,tick,TX);}
    static Result openBox(Char chr,int slot,int tick,EconomicTransaction tx){
        if(!valid(chr) || slot<=0)return Result.INELIGIBLE;CharacterMutation.LOCK.lock();
        try{
            if(CharacterMutation.isQuarantined(chr))return Result.RETRY;CharacterMutation.requireMutable(chr);
            Item box=chr.getConsumeInventory().getItemBySlot(slot);
            if(box==null || !handlesBox(chr,box.getItemId()) || box.getId()<=0 || box.getQuantity()<1 || !box.isNotInBag()
                    || !box.getDateExpire().isMaxTime() && box.getDateExpire().toMillis()<=ResetClock.millis())return Result.INELIGIBLE;
            Result[] answer={Result.RETRY};HeroicCollectionDelivery[] delivery={null};
            var out=tx.execute(scope(chr),"box:"+box.getId()+":"+Integer.toUnsignedString(tick),c->{
                if(!owner(c,chr) || scalar(c,"SELECT COUNT(*) FROM characters WHERE id=? AND consumeinventory=? FOR UPDATE",chr.getId(),chr.getConsumeInventory().getId())!=1
                        || !box.isInit() && scalar(c,"SELECT COUNT(*) FROM items WHERE id=? AND inventoryid=? AND itemid=? FOR UPDATE",box.getId(),chr.getConsumeInventory().getId(),box.getItemId())!=1){answer[0]=Result.INELIGIBLE;return;}
                update(c,"INSERT IGNORE INTO heroic_collection_box_states(item_serial,account_id) VALUES(?,?)",box.getId(),account(chr));
                if(scalar(c,"SELECT COUNT(*) FROM heroic_collection_box_states WHERE item_serial=? AND account_id=? FOR UPDATE",box.getId(),account(chr))!=1){answer[0]=Result.INELIGIBLE;return;}
                long sequence=scalar(c,"SELECT sequence_number FROM heroic_collection_box_states WHERE item_serial=?",box.getId());String key="box:"+box.getId()+":"+sequence;
                var bundle=reserveRoll(c,chr,key,box.getItemId()-2434929,box.getId());delivery[0]=HeroicCollectionDelivery.prepare(chr,bundle,box);
                if(delivery[0]==null){answer[0]=Result.FULL_INVENTORY;return;}
                delivery[0].write(c);update(c,"UPDATE heroic_collection_rolls SET claimed=TRUE WHERE account_id=? AND source_key=?",account(chr),key);
                update(c,"UPDATE heroic_collection_box_states SET sequence_number=sequence_number+1 WHERE item_serial=?",box.getId());answer[0]=Result.CLAIMED;
            });
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(out==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.ALREADY_CLAIMED;if(out!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{if(answer[0]==Result.CLAIMED)delivery[0].publish();return answer[0];}catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    /** A window claim's answer: the result listing every item given, then each item's gain effect. */
    private static void rewarded(Char chr,MonsterCollectionResultType type,List<HeroicItemReward.Grant> grants){
        List<Tuple<Integer,Integer>> items=new ArrayList<>();grants.forEach(g->items.add(new Tuple<>(g.item(),g.quantity())));
        chr.write(WvsContext.monsterCollectionResult(type,items));
        items.forEach(i->chr.write(UserPacket.effect(Effect.gainQuestItem(i.getLeft(),i.getRight()))));
    }
    public static void tell(Char chr,Result result){
        var type=switch(result){
            case CLAIMED->MonsterCollectionResultType.CollectionCompletionRewardSuccess;
            case STARTED->MonsterCollectionResultType.ExploreBegin;
            case ALREADY_CLAIMED->MonsterCollectionResultType.AlreadyClaimedReward;
            case INCOMPLETE->MonsterCollectionResultType.CompleteCollectionBeforeClaim;
            case FULL_INVENTORY->MonsterCollectionResultType.FullInventory;
            case NO_SLOTS->MonsterCollectionResultType.NotEnoughExplorationSlots;
            case DAILY_LIMIT->MonsterCollectionResultType.ExplorationRewardLimit;
            default->MonsterCollectionResultType.TryAgainInAMoment;
        };
        chr.write(WvsContext.monsterCollectionResult(type,null));
        if(result==Result.FULL_INVENTORY)chr.chatMessage("Make room for all rewards and mesos, then try again. Your reward has been kept.");chr.dispose();
    }
    public static void sync(Char chr){sync(chr,true);}
    /** Prepare the model before SET_FIELD encodes its exploration records; no packets during hydration. */
    public static void hydrate(Char chr){sync(chr,false);}
    private static void sync(Char chr,boolean send){
        if(!valid(chr))return;CharacterMutation.LOCK.lock();
        try{if(CharacterMutation.isQuarantined(chr))return;boolean[] owned={false};
            var out=TX.execute(scope(chr),UUID.randomUUID().toString(),c->{if(owner(c,chr)){initialize(c,chr);owned[0]=true;}});
            if(out==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return;}
            if(out==EconomicTransaction.Outcome.COMMITTED && owned[0])refresh(chr,-1,send);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static void refresh(Char chr,int changedMob){refresh(chr,changedMob,true);}
    private static void refresh(Char chr,int changedMob,boolean send){
        try(var c=HikariCPDataSource.getConnection()){
            if(!owner(c,chr))throw new SQLException("Collection owner changed");var ids=mobs(c,chr);var mc=chr.getAccount().getMonsterCollection();
            mc.setMobs(ids);mc.setHeroicAuthority(true);
            if(send){
                // v271 140857940 reads WorldShareRecord762, not CollectionRecord: date=yyyyMMdd;count=used.
                String day=ResetClock.today("yyyyMMdd");
                chr.write(WvsContext.message(MessagePacket.worldShareRecordMessage(762,"date="+day+";count="+dailyClaims(c,chr,day))));
            }
            for(var page:HeroicMonsterCollectionCatalog.all())if(send && page.group()==-1 && (changedMob<0 || page.required().contains(changedMob))){
                var bits=new char[192];Arrays.fill(bits,'0');
                for(var cell:page.cells())if(cell.type()!=8 && ids.contains(cell.mob()))Arrays.fill(bits,cell.position()*3,cell.position()*3+3,'1');
                var value=new StringBuilder(page.page()+"=");for(int i=0;i<6;i++)value.append(String.format("%08x",Long.parseLong(new String(bits,i*32,32),2)));
                chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(100000+page.region()*100+page.page(),value.toString())));
            }
            Map<Integer,StringJoiner> records=new LinkedHashMap<>();
            try(var s=c.prepareStatement("SELECT region,page,group_id FROM heroic_collection_claims WHERE account_id=?")){
                s.setInt(1,account(chr));try(var r=s.executeQuery()){while(r.next()){
                    var reward=HeroicMonsterCollectionCatalog.get(r.getInt(1),r.getInt(2),r.getInt(3));
                    if(reward!=null)records.computeIfAbsent(reward.record(),id->new StringJoiner(";")).add(reward.property()+"=1");
                }}
            }
            if(send)records.forEach((id,value)->chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(id,value.toString()))));
            Map<Integer,MonsterCollectionExploration> active=new HashMap<>();
            try(var s=c.prepareStatement("SELECT slot,region,page,group_id,ends_at FROM heroic_collection_runs WHERE account_id=?")){
                s.setInt(1,account(chr));try(var r=s.executeQuery()){while(r.next()){
                    var exploration=new MonsterCollectionExploration(mc,r.getInt(2)*10000+r.getInt(3)*100+r.getInt(4),FileTime.fromEpochMillis(r.getLong(5)));
                    exploration.setPosition(r.getInt(1));exploration.setMonsterKey(r.getInt(2)+":"+r.getInt(3)+":"+r.getInt(4)+":0");active.put(r.getInt(1),exploration);
                }}
            }
            mc.setMonsterCollectionExplorations(new HashSet<>(active.values()));
            for(int slot=20;send && slot<25;slot++){
                var exploration=active.get(slot);chr.write(WvsContext.message(MessagePacket.collectionRecordMessage(slot,exploration==null?"mobKey=;end=;state=0":exploration.getValue(true))));
            }
            c.rollback();
        }catch(SQLException|RuntimeException e){quarantine(chr);throw new IllegalStateException("Collection refresh failed; reconnect required",e);}
    }
}
