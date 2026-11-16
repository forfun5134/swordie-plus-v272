package net.swordie.ms.client.character;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.World;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.CharacterBossClearDao;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;

/** Character-owned Heroic boss entries/clears. Interactive keeps AccountBossCooldown. */
public final class CharacterBossClears {
    private static final CharacterBossClearDao DAO=new CharacterBossClearDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private CharacterBossClears(){}
    public static boolean isHeroic(Char chr){return chr.getWorld()!=null && chr.getWorld().isReboot();}
    private static boolean enabled(FeatureValues settings){return settings.on(ServerFeatures.Feature.BOSS_COOLDOWNS);}
    private static boolean enabled(Char chr){return enabled(ServerFeatures.forCharacter(chr));}
    public static long nextReset(BossCooldown boss){return boss.nextResetMillis(ResetClock.millis());}
    private static String period(BossCooldown boss,long now){
        var day=ResetClock.dayOf(now);
        return boss.getLimit()+":"+switch(boss.getLimit()){
            case DAILY->day;case WEEKLY->day.with(TemporalAdjusters.previousOrSame(DayOfWeek.THURSDAY));case MONTHLY->day.withDayOfMonth(1);
        };
    }
    public static boolean isAvailable(Char chr,BossCooldown boss){
        var settings=ServerFeatures.forCharacter(chr);
        if(!enabled(settings))return true;
        if(!isHeroic(chr))return !chr.getAccount().isOnBossCooldown(boss,settings);
        return blockedUntil(chr,boss)<=ResetClock.millis();
    }
    public static long blockedUntil(Char chr,BossCooldown boss){
        if(!enabled(chr))return 0;
        if(!isHeroic(chr)){
            var cd=chr.getAccount().getBossCooldown(boss);return cd==null || cd.getNextEntryTime()==null?0:cd.getNextEntryTime().toMillis();
        }
        try(var c=HikariCPDataSource.getConnection()){return DAO.blockedUntil(c,chr.getId(),boss.getGroup());}
        catch(SQLException e){throw new IllegalStateException("Boss availability could not be loaded; retry after reconnecting",e);}
    }
    public static int remainingMinutes(Char chr,BossCooldown boss){
        long millis=Math.max(0,blockedUntil(chr,boss)-ResetClock.millis());return (int)Math.min(Integer.MAX_VALUE,(millis+59_999)/60_000);
    }
    private static void owner(Connection c,int character,int world,int user)throws SQLException{
        try(var s=c.prepareStatement("SELECT ch.userid FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND a.worldid=? AND ch.userid=a.userid FOR UPDATE")){
            s.setInt(1,character);s.setInt(2,world);
            try(var r=s.executeQuery()){if(!r.next() || user>0 && r.getInt(1)!=user)throw new SQLException("Boss character ownership mismatch");}
        }
    }
    private static void commit(int character,EconomicTransaction.Work work){
        var outcome=TX.execute("boss:"+character,UUID.randomUUID().toString(),work);
        if(outcome!=EconomicTransaction.Outcome.COMMITTED)throw new IllegalStateException("Boss record could not be confirmed; availability remains database-authoritative");
    }
    public static void recordEntry(Char chr,BossCooldown boss){
        var settings=ServerFeatures.forCharacter(chr);
        int minutes=BossConstants.entryCooldownMinutes();
        if(!enabled(settings) || chr.isBossPractice() || minutes<=0)return;
        if(!isHeroic(chr)){chr.getAccount().setBossCooldown(boss,false,settings);return;}
        int world=chr.getWorld().getWorldId().getVal();
        commit(chr.getId(),c->{owner(c,chr.getId(),world,chr.getUserId());DAO.entry(c,chr.getId(),boss.getGroup(),Math.addExact(ResetClock.millis(),minutes*60_000L));});
    }
    public static boolean recordClear(Char chr,BossCooldown boss){
        var settings=ServerFeatures.forCharacter(chr);
        if(!enabled(settings) || chr.isBossPractice())return false;
        if(!isHeroic(chr)){boolean available=!chr.getAccount().isOnBossCooldown(boss,settings);chr.getAccount().setBossCooldown(boss,true,settings);return available;}
        return record(chr.getId(),chr.getWorld().getWorldId().getVal(),chr.getUserId(),boss);
    }
    /** Only a trusted instance participant identity may reach this overload after a disconnect. */
    public static boolean recordOfflineClear(int character,World world,BossCooldown boss){
        if(world==null || !world.isReboot())return false;
        if(!enabled(ServerFeatures.forWorld(world.getWorldId().getVal())))return false;
        return record(character,world.getWorldId().getVal(),0,boss);
    }
    private static boolean record(int character,int world,int user,BossCooldown boss){
        long now=ResetClock.millis();boolean[] inserted={false};
        commit(character,c->{owner(c,character,world,user);inserted[0]=DAO.record(c,character,boss.getGroup(),period(boss,now),boss.nextResetMillis(now));});
        return inserted[0];
    }
    public static void resetAll(Char chr){
        if(!isHeroic(chr)){chr.getAccount().getBossCooldowns().clear();return;}
        commit(chr.getId(),c->{owner(c,chr.getId(),chr.getWorld().getWorldId().getVal(),chr.getUserId());DAO.reset(c,chr.getId());});
    }
}
