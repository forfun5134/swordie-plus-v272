package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.life.ShopModule;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.*;
import java.sql.*;
import java.time.DayOfWeek;
import java.util.*;
import java.util.function.Supplier;

/** Collector accounting (GMS rule in every world), exact item consumption and known-commit money publication. */
public final class PowerCrystalSales {
    public enum Kind { DAILY,WEEKLY,MONTHLY,UNKNOWN }
    public enum Result { SOLD,REPLACED,LIMIT_REACHED,INVALID_ITEM,MESO_CAP,RETRY }
    public record Quote(boolean allowed,long mesos,boolean replacement){}
    public record BulkResult(int sold,long mesos,boolean retry){}
    private record Definition(int item,Kind kind){}
    private static final int WEEKLY=14,WORLD=180;
    private static final String WEEKLY_VALUE_SEPARATOR="|";
    private static final Quote DENIED=new Quote(false,0,false);
    private static final PowerCrystalSaleDao DAO=new PowerCrystalSaleDao();
    private static final ItemDao ITEMS=new ItemDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final Supplier<Map<Integer,Definition>> KINDS=DataTable.cached("heroic-crystal-kinds",table->{
        Map<Integer,Definition> map=new HashMap<>();
        for(var row:table.rows()){
            var definition=new Definition(row.i("item_id"),Kind.valueOf(row.str("kind")));
            if(row.str("source_key").isBlank() || map.put(row.i("boss_id"),definition)!=null)throw new IllegalArgumentException("Invalid crystal metadata");
        }
        return Map.copyOf(map);
    });
    private PowerCrystalSales(){}
    public static Kind kind(Item item){
        if(item==null || item.getPowerCrystalInfo()==null)return Kind.UNKNOWN;
        var definition=KINDS.get().get(item.getPowerCrystalInfo().getBossId());
        return definition!=null && definition.item()==item.getItemId()?definition.kind():Kind.UNKNOWN;
    }
    static Quote evaluate(Kind kind,long price,int worldSold,List<Long> weekly){
        if(kind==Kind.UNKNOWN || price<=0)return DENIED;
        if(kind==Kind.WEEKLY && weekly.size()>=WEEKLY){
            long least=Collections.min(weekly);return price>least?new Quote(true,price-least,true):DENIED;
        }
        return worldSold<WORLD?new Quote(true,price,false):DENIED;
    }
    private static boolean eligible(Char chr){return chr!=null && chr.getWorld()!=null && chr.getAccount()!=null && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();}
    private static boolean owned(Char chr,Item item){
        return item!=null && item.getId()>0 && item.getQuantity()==1 && item.getInvType()==InvType.ETC
                && item.getInventory()==chr.getEtcInventory() && chr.getEtcInventory().getItems().stream().anyMatch(i->i==item)
                && item.getDateExpire()!=null && (item.getDateExpire().isMaxTime() || item.getDateExpire().toMillis()>ResetClock.millis());
    }
    private static String week(){return ResetClock.weekStart(DayOfWeek.THURSDAY).toString();}
    private static PowerCrystalSaleDao.State state(Connection c,Char chr,String week)throws SQLException{return DAO.read(c,chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),week);}
    private static Quote evaluate(Item item,Char chr,PowerCrystalSaleDao.State state){
        return evaluate(kind(item),ShopModule.getPowerCrystalCollectorPrice(chr,item),state.worldSold(),state.weeklies().stream().map(PowerCrystalSaleDao.Weekly::value).toList());
    }
    public static Quote quote(Char chr,Item item){
        CharacterMutation.LOCK.lock();
        try{
            if(!eligible(chr) || !owned(chr,item) || kind(item)==Kind.UNKNOWN)return DENIED;
            try(var c=HikariCPDataSource.getConnection()){
                if(DAO.sold(c,item.getId()))return DENIED;
                var quote=evaluate(item,chr,state(c,chr,week()));return quote.allowed() && quote.mesos()<=GameConstants.MAX_MONEY-chr.getMoney()?quote:DENIED;
            }catch(SQLException e){return DENIED;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static int remainingWorld(Char chr){return remaining(chr,false);}
    public static int remainingWeekly(Char chr){return remaining(chr,true);}
    public static void sync(Char chr){
        if(!eligible(chr))return;
        CharacterMutation.LOCK.lock();
        try(var c=HikariCPDataSource.getConnection()){
            CharacterMutation.requireMutable(chr);String week=week();project(chr,state(c,chr,week),week);
        }catch(SQLException e){throw new IllegalStateException("Collector allowance could not be loaded",e);}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static int remaining(Char chr,boolean weekly){
        if(!eligible(chr))return 0;
        try(var c=HikariCPDataSource.getConnection()){
            var state=state(c,chr,week());return Math.max(0,weekly?WEEKLY-state.weeklies().size():WORLD-state.worldSold());
        }catch(SQLException e){return 0;}
    }
    private static final class Rejected extends RuntimeException{final Result result;Rejected(Result result){this.result=result;}}
    private static void reject(Result result){throw new Rejected(result);}
    private static void owner(Connection c,Char chr)throws SQLException{
        try(var s=c.prepareStatement("SELECT cs.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata JOIN characterstats cs ON cs.id=ad.characterstat WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.worldid=? AND a.id=? AND cs.id=? AND ch.etcinventory=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());s.setInt(5,chr.getAccount().getId());s.setInt(6,chr.getAvatarData().getCharacterStat().getId());s.setLong(7,chr.getEtcInventory().getId());
            try(var r=s.executeQuery()){if(!r.next())reject(Result.INVALID_ITEM);}
        }
    }
    public static Result sell(Char chr,Item item){return sell(chr,item,TX);}
    /** Each sale commits independently; the short batch lock makes its reported total exact. No dialog waits here. */
    public static BulkResult sellAll(Char chr){
        CharacterMutation.LOCK.lock();
        try{
            if(!eligible(chr))return new BulkResult(0,0,false);
            CharacterMutation.requireMutable(chr);
            var candidates=new ArrayList<>(chr.getEtcInventory().getItems());
            candidates.removeIf(i->kind(i)==Kind.UNKNOWN);
            candidates.sort(Comparator.comparingLong((Item i)->ShopModule.getPowerCrystalCollectorPrice(chr,i)).reversed());
            int sold=0;long mesos=0;
            for(Item item:candidates){
                long before=chr.getMoney();var result=sell(chr,item);
                if(result==Result.RETRY)return new BulkResult(sold,mesos,true);
                if(result==Result.SOLD || result==Result.REPLACED){sold++;mesos=Math.addExact(mesos,chr.getMoney()-before);}
            }
            return new BulkResult(sold,mesos,false);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    static Result sell(Char chr,Item item,EconomicTransaction transactions){
        CharacterMutation.LOCK.lock();
        try{
            if(!eligible(chr) || !owned(chr,item) || kind(item)==Kind.UNKNOWN)return Result.INVALID_ITEM;
            CharacterMutation.requireMutable(chr);
            Quote[] quoted={null};long[] afterMoney={0};PowerCrystalSaleDao.State[] after={null};String week=week();
            var writes=new ArrayList<QueryHolder<Item>>();var removed=new ArrayList<Item>();
            var outcome=transactions.execute("crystals:"+chr.getUserId()+":"+chr.getAccount().getWorldId(),"sell:"+item.getId(),c->{
                owner(c,chr);if(DAO.sold(c,item.getId()))reject(Result.INVALID_ITEM);
                var before=state(c,chr,week);long fullValue=ShopModule.getPowerCrystalCollectorPrice(chr,item);
                var q=evaluate(kind(item),fullValue,before.worldSold(),before.weeklies().stream().map(PowerCrystalSaleDao.Weekly::value).toList());if(!q.allowed())reject(Result.LIMIT_REACHED);
                if(q.mesos()>GameConstants.MAX_MONEY-chr.getMoney())reject(Result.MESO_CAP);
                quoted[0]=q;afterMoney[0]=Math.addExact(chr.getMoney(),q.mesos());
                // A newly picked-up crystal is included in this transaction; persisted crystals must still be owned.
                if(!item.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? AND itemid=? AND bossid=? AND quantity=1 FOR UPDATE")){
                    s.setLong(1,item.getId());s.setLong(2,chr.getEtcInventory().getId());s.setInt(3,item.getItemId());s.setInt(4,item.getPowerCrystalInfo().getBossId());
                    try(var r=s.executeQuery()){if(!r.next())reject(Result.INVALID_ITEM);}
                }
                for(var dirty:chr.getEtcInventory().getItems())if(!dirty.isClean()){
                    var write=ITEMS.snapshotForTransaction(dirty);write.captureHash();
                    if(!write.isClean() && EconomicTransaction.update(c,write.getQuery(),write.getArgs())!=1)throw new SQLException("Crystal inventory snapshot failed");writes.add(write);
                }
                for(var old:chr.getRemovedItems())if(old.getInvType()==InvType.ETC){
                    if(!old.isInit())EconomicTransaction.update(c,"DELETE FROM items WHERE id=?",old.getId());removed.add(old);
                }
                if(EconomicTransaction.update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND quantity=1",item.getId(),chr.getEtcInventory().getId())!=1)reject(Result.INVALID_ITEM);
                DAO.record(c,chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),week,kind(item).name(),item.getId(),fullValue,q.mesos(),q.replacement(),before);
                if(EconomicTransaction.update(c,"UPDATE characterstats SET money=? WHERE id=?",afterMoney[0],chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing crystal wallet");
                after[0]=state(c,chr,week);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.INVALID_ITEM;
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{
                chr.getAvatarData().getCharacterStat().setMoney(afterMoney[0]);
                for(var q:writes)if(!q.isClean() && q.getElement()!=item){q.getElement().setInit(false);q.getElement().setForceSaveNextFlush(false);q.setLastSavedHash();}
                chr.getRemovedItems().removeAll(removed);chr.consumeItemFull(item,false,true);
                project(chr,after[0],week);chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,afterMoney[0]),false));
                return quoted[0].replacement()?Result.REPLACED:Result.SOLD;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    private static void project(Char chr,PowerCrystalSaleDao.State state,String week){
        var q=chr.getQuestManager().getOrCreateQuestById(QuestConstants.POWER_CRYSTAL_QUEST);
        q.setQrValue("count="+Math.max(0,WORLD-state.worldSold())+";max="+WORLD+";type=2");
        var weekly=chr.getQuestManager().getOrCreateQuestById(QuestConstants.POWER_CRYSTAL_CHAR_QUEST);
        weekly.setQrValue("max="+WEEKLY+";data="+String.join(WEEKLY_VALUE_SEPARATOR,state.weeklies().stream().map(w->String.valueOf(w.value())).toList()));
        chr.getQuestManager().setHiddenRecord(89999998,"week="+week+";sold="+state.weeklies().size());
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(weekly)));
    }
    public static void tell(Char chr,Result result){
        if(result==Result.SOLD || result==Result.REPLACED)return;
        chr.chatMessage(switch(result){case LIMIT_REACHED->"This crystal exceeds your current Collector allowance. A higher-value weekly crystal can replace a previous sale.";case MESO_CAP->"Make room for the mesos, then sell this crystal again.";case INVALID_ITEM->"This crystal is no longer available or its boss information is unsupported.";default->"The sale could not be confirmed. Reconnect before trying again.";});
    }
}
