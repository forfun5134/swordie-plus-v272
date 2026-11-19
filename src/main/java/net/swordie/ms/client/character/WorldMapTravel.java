package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.item.ItemHandlerModule;
import net.swordie.ms.handlers.user.ClientRecordHandler;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.WorldMapTravelDao;
import java.sql.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** GMS v260+ World Map travel for Heroic; legacy Interactive handlers keep their behavior. */
public final class WorldMapTravel {
    public enum Entitlement { PREMIUM, FREE, COOLDOWN }
    public enum TravelResult { MOVED, COOLDOWN, INVALID_DESTINATION, RETRY }
    public enum RentalResult { PURCHASED, INVALID_OFFER, INSUFFICIENT_MESOS, RETRY }
    private static final long FREE_COOLDOWN=300_000;
    private static final Set<Integer> LEGACY_ROCKS=Set.of(5040004,5040009,5040015);
    private static final DateTimeFormatter FORMAT=DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
    private static final int TRAVEL_QUEST=1953;
    static final String MOVE_NOTICE="You will be teleported to %s.";
    private static final WorldMapTravelDao DAO=new WorldMapTravelDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private WorldMapTravel() {}

    public static Entitlement eligibility(boolean rental,boolean rock,long nextFreeAt,long now) {
        return rental || rock?Entitlement.PREMIUM:now>=nextFreeAt?Entitlement.FREE:Entitlement.COOLDOWN;
    }
    static boolean hasValidRock(Char chr,long now) {
        return chr.getCashInventory().getItems().stream().anyMatch(i->i.getQuantity()>0 && LEGACY_ROCKS.contains(i.getItemId())
                && i.getDateExpire()!=null && (i.getDateExpire().isMaxTime() || i.getDateExpire().toMillis()>now));
    }
    public static long rentalPrice(int minutes) {
        return switch(minutes){case 1440->5_200_000L;case 10080->25_000_000L;case 44640->100_000_000L;default->-1;};
    }
    static long extendedUntil(long now,long current,int minutes) {
        return Math.addExact(Math.max(now,current),Math.multiplyExact((long)minutes,60_000));
    }
    private static boolean heroic(Char chr) {
        return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot() && chr.getAccount()!=null
                && chr.getId()>0 && chr.getUserId()>0 && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal();
    }
    private static void owner(Connection c,Char chr) throws SQLException {
        try(var s=c.prepareStatement("SELECT cs.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata JOIN characterstats cs ON cs.id=ad.characterstat WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.worldid=? AND a.id=? AND cs.id=? FOR UPDATE")) {
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getWorldId());s.setInt(5,chr.getAccount().getId());s.setInt(6,chr.getAvatarData().getCharacterStat().getId());
            try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Travel character ownership mismatch");}
        }
    }
    private static String scope(Char chr){return "travel:"+chr.getId();}
    private static String operation(){return UUID.randomUUID().toString();}
    private static void quarantine(Char chr) {
        CharacterMutation.quarantine(chr);
        if(chr.getClient()!=null)chr.getClient().close();
    }
    static WorldMapTravelDao.State reconcile(WorldMapTravelDao.State state,int persistedField) {
        if(state.pendingFreeAt()==0)return state;
        long next=persistedField==state.toField()?state.pendingFreeAt():state.nextFreeAt();
        return new WorldMapTravelDao.State(state.rentalUntil(),next,0,0,0);
    }
    private static long legacyDate(Char chr,String key) {
        var quest=chr.getQuestManager().getQuestById(TRAVEL_QUEST);
        if(quest==null)return 0;
        try{return LocalDateTime.parse(quest.getProperty(key),FORMAT).atZone(ResetClock.zone()).toInstant().toEpochMilli();}
        catch(RuntimeException e){return 0;}
    }
    private static WorldMapTravelDao.State load(Connection c,Char chr) throws SQLException {
        var state=DAO.read(c,chr.getId());
        if(state.rentalUntil()==0 && state.nextFreeAt()==0 && state.pendingFreeAt()==0)
            state=new WorldMapTravelDao.State(legacyDate(chr,"time"),legacyDate(chr,"can"),0,0,0);
        return state;
    }
    private static void project(Char chr,WorldMapTravelDao.State state) {
        long now=ResetClock.millis();
        long can=state.rentalUntil()>now || hasValidRock(chr,now)?now:Math.max(now,state.nextFreeAt());
        ClientRecordHandler.setQuestEx(chr,TRAVEL_QUEST,travelRecord(can,state.rentalUntil()));
    }
    /** QuestEx 1953 as GMS writes it: the next free move, and the rental's end only while one was bought. */
    static String travelRecord(long can,long rentalUntil) {
        String record="can="+FORMAT.format(Instant.ofEpochMilli(can).atZone(ResetClock.zone()));
        return rentalUntil>0?record+";time="+FORMAT.format(Instant.ofEpochMilli(rentalUntil).atZone(ResetClock.zone())):record;
    }
    /** GMS's line before a World Map move ("You will be teleported to Nameless Town."). */
    public static void noticeMove(Char chr,int mapId) {
        String name=StringData.getMapNameById(mapId);
        if(name!=null)chr.write(WvsContext.message(MessagePacket.systemMessage(String.format(MOVE_NOTICE,name))));
    }
    public static RentalResult purchaseRental(Char chr,int minutes) {
        long price=rentalPrice(minutes);
        if(!heroic(chr) || price<0)return RentalResult.INVALID_OFFER;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);
            if(chr.getMoney()<price)return RentalResult.INSUFFICIENT_MESOS;
            long afterMoney=chr.getMoney()-price;
            WorldMapTravelDao.State[] after={null};
            var result=TX.execute(scope(chr),operation(),c->{
                owner(c,chr);var before=load(c,chr);
                long until=extendedUntil(ResetClock.millis(),before.rentalUntil(),minutes);
                after[0]=new WorldMapTravelDao.State(until,before.nextFreeAt(),before.fromField(),before.toField(),before.pendingFreeAt());
                DAO.save(c,chr.getId(),after[0]);
                if(EconomicTransaction.update(c,"UPDATE characterstats SET money=? WHERE id=?",afterMoney,chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing travel wallet");
            });
            if(result==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return RentalResult.RETRY;}
            if(result!=EconomicTransaction.Outcome.COMMITTED)return RentalResult.RETRY;
            chr.getAvatarData().getCharacterStat().setMoney(afterMoney);
            project(chr,after[0]);chr.write(WvsContext.statChanged(chr, Map.of(Stat.money,afterMoney),false));
            return RentalResult.PURCHASED;
        }catch(RuntimeException e){return RentalResult.RETRY;}
        finally{CharacterMutation.LOCK.unlock();}
    }
    /** Called after character restoration; resolves a crash between travel reservation and completion. */
    public static void sync(Char chr) {
        if(!heroic(chr))return;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);
            WorldMapTravelDao.State[] state={null};
            var outcome=TX.execute(scope(chr),operation(),c->{owner(c,chr);state[0]=reconcile(load(c,chr),chr.getFieldID());DAO.save(c,chr.getId(),state[0]);});
            if(outcome==EconomicTransaction.Outcome.COMMITTED)project(chr,state[0]);
            else if(outcome==EconomicTransaction.Outcome.UNKNOWN)quarantine(chr);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static TravelResult travel(Char chr,int mapId) {
        if(!heroic(chr) || chr.getHP()<=0 || chr.getField()==null || chr.getField().getInstance()!=null || mapId==chr.getFieldID())return TravelResult.INVALID_DESTINATION;
        synchronized(chr) {
            // Map/quest validation and actual warp must stay outside the economic lock.
            if(ItemHandlerModule.teleportRockDestination(chr,mapId)==null)return TravelResult.INVALID_DESTINATION;
            WorldMapTravelDao.State[] reserved={null};Entitlement[] entitlement={null};
            CharacterMutation.LOCK.lock();
            try {
                CharacterMutation.requireMutable(chr);
                var outcome=TX.execute(scope(chr),operation(),c->{
                    owner(c,chr);var state=load(c,chr);long now=ResetClock.millis();
                    if(state.pendingFreeAt()!=0)throw new SQLException("Travel already pending");
                    entitlement[0]=eligibility(state.rentalUntil()>now,hasValidRock(chr,now),state.nextFreeAt(),now);
                    if(entitlement[0]==Entitlement.COOLDOWN)return;
                    reserved[0]=entitlement[0]==Entitlement.FREE?new WorldMapTravelDao.State(state.rentalUntil(),state.nextFreeAt(),chr.getFieldID(),mapId,now+FREE_COOLDOWN):state;
                    DAO.save(c,chr.getId(),reserved[0]);
                });
                if(outcome==EconomicTransaction.Outcome.UNKNOWN)quarantine(chr);
                if(outcome!=EconomicTransaction.Outcome.COMMITTED)return TravelResult.RETRY;
                if(entitlement[0]==Entitlement.COOLDOWN)return TravelResult.COOLDOWN;
            }finally{CharacterMutation.LOCK.unlock();}
            boolean moved=false;
            try {noticeMove(chr,mapId);moved=ItemHandlerModule.teleportRockToField(chr,mapId);}
            finally {
                boolean success=moved || chr.getFieldID()==mapId;
                CharacterMutation.LOCK.lock();
                try {
                    WorldMapTravelDao.State[] after={null};
                    var outcome=TX.execute(scope(chr),operation(),c->{
                        owner(c,chr);var state=DAO.read(c,chr.getId());
                        after[0]=success && state.pendingFreeAt()!=0
                                ?new WorldMapTravelDao.State(state.rentalUntil(),Math.addExact(ResetClock.millis(),FREE_COOLDOWN),0,0,0)
                                :reconcile(state,success?mapId:state.fromField());
                        DAO.save(c,chr.getId(),after[0]);
                        if(success && EconomicTransaction.update(c,"UPDATE characterstats SET posMap=? WHERE id=?",chr.getFieldID(),chr.getAvatarData().getCharacterStat().getId())!=1)throw new SQLException("Missing travel position");
                    });
                    if(outcome==EconomicTransaction.Outcome.COMMITTED)project(chr,after[0]);
                    else quarantine(chr); // reconnect resolves the reservation using the durable position
                }finally{CharacterMutation.LOCK.unlock();}
            }
            return moved?TravelResult.MOVED:TravelResult.INVALID_DESTINATION;
        }
    }
}
