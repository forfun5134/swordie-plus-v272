package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.ArtifactMissionType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.util.*;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.AccountArtifactStateDao;
import org.apache.logging.log4j.*;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.*;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** World-account Legion Artifact, in every world type. Character records and account crystals are projections only. */
public final class AccountArtifactService {
    public enum Kind {EXTEND_ONE,EXTEND_ALL,CHANGE_STATS,RESET_LEVELS,LEVEL_UP}
    public enum Result {APPLIED,INELIGIBLE,INSUFFICIENT_POINTS,RETRY}
    /** quotedCost: the points the client's dialog showed for an extension (0: no quote); more is never charged. */
    public record Mutation(Kind kind,int crystalId,List<Integer> skillIds,int quotedCost){
        public Mutation {skillIds=skillIds==null?List.of():List.copyOf(skillIds);}
        public Mutation(Kind kind,int crystalId,List<Integer> skillIds){this(kind,crystalId,skillIds,0);}
    }
    /** A mission a committed transaction paid, for the client's mission notice. */
    record Done(ArtifactMissionType type,int mission,int exp,int points,boolean reduced){}
    public static final int ARTIFACT_RECORD=503392;
    public static final int DATA_RECORD=503155;
    public static final int COMMON_RECORD=503144;
    // Native 140097330 maps boss groups 0/10 to these records, 100 missions per record.
    private static final int HUNT_RECORD=503153,HUNT_EXTRA_RECORD=503382,HUNT_EXTRA_GROUP=10,MISSIONS_PER_RECORD=100;
    private static final Logger log=LogManager.getLogger();
    private static final AccountArtifactStateDao DAO=new AccountArtifactStateDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private static final long DURATION=30L*86400000;
    private static final long MINUTE_MS=60_000L;
    private static final long MAX_EXTENSION_MINUTES=DURATION/MINUTE_MS;
    private AccountArtifactService(){}
    public static boolean heroic(Char chr){return chr!=null && chr.getWorld()!=null && chr.getWorld().isReboot();}
    private static boolean valid(Char chr){return chr!=null && chr.getWorld()!=null && chr.getAccount()!=null && chr.getAccount().getId()>0 && chr.getUserId()>0
            && chr.getAccount().getWorldId()==chr.getWorld().getWorldId().getVal() && UnionArtifactModule.isOpen(chr) && ArtifactData.isReady();}
    static boolean available(Char chr){return valid(chr);}
    public static String weekKey(){return ResetClock.weekStart(DayOfWeek.THURSDAY).toString();}
    /** Native 1411FA000/080: whole-minute difference, ceil(hours), then ceil(points/10)*10. Extend All prices this way. */
    static int extensionPrice(long expires,long now){
        long target=Math.addExact(now,DURATION);
        if(expires>=target)return 0;
        long minutes=Math.min(MAX_EXTENSION_MINUTES,minutesShort(expires,now));
        if(minutes<=0)return 0;
        long hours=(minutes+59)/60;
        return (int)(((hours*1000+7199)/7200)*10);
    }
    /** One crystal: the client refuses one extended within the last hour (1411FA130), and so does the server. */
    public static int extensionCost(long expires,long now){
        return minutesShort(expires,now)<=60?0:extensionPrice(expires,now);
    }
    private static long minutesShort(long expires,long now){
        long target=Math.addExact(now,DURATION);
        return Math.floorDiv(target,MINUTE_MS)-Math.floorDiv(expires,MINUTE_MS);
    }
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result r){result=r;}}
    private static void reject(Result r){throw new Rejected(r);}
    /** Heroic characters whose commit is unknown are quarantined and disconnected; other worlds log it. */
    static void quarantine(Char chr,Throwable cause){
        if(!heroic(chr)){log.error("Artifact change for character {} could not be confirmed",chr.getId(),cause);return;}
        CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();
    }
    /** Heroic callers stop on an unconfirmed Artifact write; other worlds go on without it. */
    static void failed(Char chr,String what){
        if(heroic(chr))throw new IllegalStateException(what);
        log.error("{} for character {}",what,chr.getId());
    }
    /** The Heroic mutation lock, for Heroic characters only; @return whether it was taken */
    static boolean lock(Char chr){
        boolean held=CharacterMutation.lock(heroic(chr));
        try{if(held)CharacterMutation.requireMutable(chr);}catch(RuntimeException e){CharacterMutation.unlock(held);throw e;}
        return held;
    }
    private interface Work {void apply(Connection c,AccountArtifactState state)throws SQLException;}
    private static Result execute(Char chr,EconomicTransaction tx,Work work){
        if(!valid(chr))return Result.INELIGIBLE;
        var settings=ServerFeatures.forAccount(chr.getAccount());
        boolean held=lock(chr);
        try {
            AccountArtifactState[] states=new AccountArtifactState[2];
            var outcome=tx.execute("artifact:"+chr.getAccount().getId(),UUID.randomUUID().toString(),c->{
                var state=DAO.initialize(c,chr,settings);states[0]=state;work.apply(c,state);states[1]=DAO.loadForUpdate(c,chr.getAccount().getId());
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr,null);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try {publish(chr,states[0],states[1],List.of());return Result.APPLIED;}catch(RuntimeException e){quarantine(chr,e);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.unlock(held);}
    }
    public static AccountArtifactState snapshot(Char chr){
        if(!valid(chr))throw new IllegalStateException("Artifact is unavailable for this character");
        var settings=ServerFeatures.forAccount(chr.getAccount());
        boolean held=CharacterMutation.lock(heroic(chr));
        try(var c=HikariCPDataSource.getConnection()){
            c.setAutoCommit(false);
            update(c,"INSERT INTO heroic_economic_locks(scope_key) VALUES(?) ON DUPLICATE KEY UPDATE scope_key=scope_key","artifact:"+chr.getAccount().getId());
            var state=DAO.initialize(c,chr,settings);c.commit();return state;
        }catch(SQLException e){throw new IllegalStateException("Artifact state could not be loaded",e);}finally{CharacterMutation.unlock(held);}
    }
    public static Result mutate(Char chr,Mutation mutation){return mutate(chr,mutation,TX);}
    static Result mutate(Char chr,Mutation m,EconomicTransaction tx){
        if(m==null || m.kind()==null || m.kind()!=Kind.CHANGE_STATS && !m.skillIds().isEmpty())return Result.INELIGIBLE;
        return execute(chr,tx,(c,state)->{
            var crystals=new TreeMap<>(state.crystals());var cr=crystals.get(m.crystalId());int cost=0;
            long now=ResetClock.millis();
            switch(m.kind()){
                case LEVEL_UP -> {
                    if(cr==null || cr.level()>=ArtifactData.getMaxSlotLevel())reject(Result.INELIGIBLE);
                    if(state.freeAp()<ArtifactData.getEnforcePoint(cr.level()+1))reject(Result.INSUFFICIENT_POINTS);
                    crystals.put(cr.id(),cr.withLevel(cr.level()+1));
                }
                case CHANGE_STATS -> {
                    if(cr==null || m.skillIds().size()!=3 || new HashSet<>(m.skillIds()).size()!=3 || !ArtifactData.getStatSkills().containsAll(m.skillIds()))reject(Result.INELIGIBLE);
                    cost=ArtifactData.getChangePoint();crystals.put(cr.id(),cr.withSkills(m.skillIds()));
                }
                case RESET_LEVELS -> {cost=ArtifactData.getResetPoint();crystals.replaceAll((id,value)->value.withLevel(1));}
                case EXTEND_ONE -> {
                    if(cr==null || (cost=extensionCost(cr.expiresAt(),now))==0)reject(Result.INELIGIBLE);
                    crystals.put(cr.id(),cr.withExpiry(now+DURATION));
                }
                case EXTEND_ALL -> {
                    // the client (144EFF0D1) only offers it while a crystal is more than an hour short
                    if(state.crystals().values().stream().allMatch(v->extensionCost(v.expiresAt(),now)==0))reject(Result.INELIGIBLE);
                    for(var value:state.crystals().values()){
                        int price=extensionPrice(value.expiresAt(),now);if(price==0)continue;
                        cost=Math.addExact(cost,price);crystals.put(value.id(),value.withExpiry(now+DURATION));
                    }
                }
            }
            if(m.quotedCost()>0 && cost>m.quotedCost())reject(Result.INELIGIBLE);
            if(cost>state.points())reject(Result.INSUFFICIENT_POINTS);
            DAO.save(c,chr.getAccount().getId(),copy(state,state.level(),state.exp(),state.points()-cost,crystals,state.attendanceDay(),state.attendance(),state.mobCount()));
        });
    }
    private static AccountArtifactState copy(AccountArtifactState s,int level,int exp,int points,Map<Integer,AccountArtifactState.Crystal> crystals,String day,int attendance,int mobs){
        return new AccountArtifactState(s.revision()+1,level,exp,points,s.freeAp(),s.missionProgress(),crystals,s.weekKey(),day,attendance,mobs);
    }
    /** Caller owns the account scope transaction. The receipt and reward are inseparable. */
    public static boolean award(Connection c,Char chr,String key,int exp,int points)throws SQLException {
        if(c.getAutoCommit())throw new SQLException("Artifact awards require a caller-owned transaction");
        if(!valid(chr) || key==null || key.isBlank() || key.length()>160 || exp<0 || points<0 || !DAO.owner(c,chr))throw new SQLException("Invalid Artifact award");
        return award(c,chr.getAccount().getId(),chr.getId(),key,exp,points);
    }
    private static boolean award(Connection c,int id,int character,String key,int exp,int points)throws SQLException {
        var state=DAO.loadForUpdate(c,id);
        if(update(c,"INSERT IGNORE INTO heroic_artifact_receipts(account_id,receipt_key,character_id,earned_exp,earned_points,earned_at) VALUES(?,?,?,?,?,?)",id,key,character,exp,points,ResetClock.millis())==0)return false;
        int level=state.level();long totalExp=(long)state.exp()+exp;
        while(level<ArtifactData.LEVELS.length && totalExp>=ArtifactData.LEVELS[level-1][1]){totalExp-=ArtifactData.LEVELS[level-1][1];level++;}
        if(level==ArtifactData.LEVELS.length)totalExp=0;
        int balance=(int)Math.min(ArtifactData.LEVELS[level-1][0],(long)state.points()+points);
        var crystals=new TreeMap<>(state.crystals());
        for(int i=0;i<ArtifactData.getCrystalReqLevels().size();i++)if(level>=ArtifactData.getCrystalReqLevels().get(i) && !crystals.containsKey(i))
            crystals.put(i,new AccountArtifactState.Crystal(i,1,ArtifactData.getStatSkills().subList(0,3),ResetClock.millis()+DURATION));
        DAO.save(c,id,copy(state,level,(int)totalExp,balance,crystals,state.attendanceDay(),state.attendance(),state.mobCount()));return true;
    }
    /** Artifact EXP and points from outside the missions, each grant under its own receipt. */
    static Result grant(Char chr,int exp,int points){
        if(exp<0 || points<0)return Result.INELIGIBLE;
        return execute(chr,TX,(c,state)->{if(!award(c,chr,"grant:"+UUID.randomUUID(),exp,points))reject(Result.INELIGIBLE);});
    }
    /** Artifact Booster (5681074): Normal Mission Artifact EXP x2 in the world it's used in, for 4 weekly resets. */
    public enum Booster {APPLIED,NO_ARTIFACT,LEVEL_TOO_HIGH,AT_MAXIMUM,RESET_TIME,RETRY}
    public static final int BOOSTER_ITEM=5681074;
    public static final int BOOSTER_QUEST=503149;
    static final int BOOSTER_MAX_LEVEL=60;
    static final int BOOSTER_WEEKS=4;
    static final int BOOSTER_MAX_WEEKS=52;
    private static final int DAYS_PER_WEEK=7;
    private static final int RESET_HOUR=23;
    private static final int RESET_MINUTE=30;
    /** From the item's text: below Artifact Level 60, extended 4 weeks at a time up to 52, not in the half hour before the reset. */
    public static Booster useBooster(Char chr){
        if(!valid(chr) || !chr.getQuestManager().hasQuestCompleted(BOOSTER_QUEST))return Booster.NO_ARTIFACT;
        var now=ResetClock.now();
        if(now.getDayOfWeek()==DayOfWeek.WEDNESDAY && (now.getHour()>RESET_HOUR || now.getHour()==RESET_HOUR && now.getMinute()>=RESET_MINUTE))return Booster.RESET_TIME;
        Booster[] refused={null};
        Result r=execute(chr,TX,(c,state)->{
            if(state.level()>=BOOSTER_MAX_LEVEL){refused[0]=Booster.LEVEL_TOO_HIGH;reject(Result.INELIGIBLE);}
            int id=chr.getAccount().getId();String week=weekKey();
            int thisWeek=(int)LocalDate.parse(week).toEpochDay();
            int until=DAO.boosterUntil(c,id);boolean active=until>thisWeek;
            int next=(active?until:thisWeek)+BOOSTER_WEEKS*DAYS_PER_WEEK;
            if(next>thisWeek+BOOSTER_MAX_WEEKS*DAYS_PER_WEEK){refused[0]=Booster.AT_MAXIMUM;reject(Result.INELIGIBLE);}
            DAO.setBoosterUntil(c,id,next);
            // missions done this week before the booster was on are paid their bonus now
            int done=active?0:DAO.normalMissionExp(c,id,week);
            if(done>0)award(c,id,chr.getId(),"booster:"+week,done,0);
        });
        if(refused[0]!=null)return refused[0];
        return r==Result.APPLIED?Booster.APPLIED:Booster.RETRY;
    }
    /** A Normal Mission's EXP, doubled while a booster is on for that week. */
    private static int boosted(Connection c,int id,String week,int exp)throws SQLException {
        return exp>0 && DAO.boosterUntil(c,id)>LocalDate.parse(week).toEpochDay()?exp*2:exp;
    }
    /** Before SET_FIELD: the character data then carries the account's records, so nothing is sent. */
    public static void hydrate(Char chr){
        if(!valid(chr) || CharacterMutation.isQuarantined(chr))return;
        boolean held=CharacterMutation.lock(heroic(chr));
        try {
            var state=snapshot(chr);
            projectWeekly(chr,state,false);ArtifactMissionService.project(chr,false);projectLevel(chr,state,false);projectCrystals(chr,state);
        }catch(RuntimeException e){log.error("Artifact records of character {} could not be loaded",chr.getId(),e);}
        finally{CharacterMutation.unlock(held);}
    }
    public static void onLogin(Char chr){
        if(!valid(chr))return;
        chr.write(UnionArtifactPacket.information());
        attend(chr);
        boolean held=lock(chr);
        try{UnionArtifactModule.applyStatSkills(chr);}finally{CharacterMutation.unlock(held);}
        ArtifactMissionService.reconcile(chr);
    }
    public static void onNewDay(Char chr){
        if(valid(chr))attend(chr);
    }
    private static void attend(Char chr){
        Result result=execute(chr,TX,(c,state)->{
            String day=ResetClock.today().toString();
            if(!day.equals(state.attendanceDay())){
                int attendance=Math.min(7,state.attendance()+1);
                DAO.save(c,chr.getAccount().getId(),copy(state,state.level(),state.exp(),state.points(),state.crystals(),day,attendance,state.mobCount()));
                awardCommon(c,chr,state.weekKey(),"weeklyAttendance",attendance);
            }
        });
        if(result==Result.RETRY)failed(chr,"Artifact attendance could not be confirmed");
    }
    /** Internal gameplay events only. Keys originate on the server, never in a packet. */
    public static Result recordProgress(Char chr,String kind,String eventKey,int delta){
        if(!"mobKill".equals(kind) || eventKey==null || eventKey.isBlank() || eventKey.length()>160 || delta<=0 || delta>20000)return Result.INELIGIBLE;
        return execute(chr,TX,(c,state)->{
            int id=chr.getAccount().getId();if(state.mobCount()>=20000)reject(Result.INELIGIBLE);
            if(update(c,"INSERT IGNORE INTO heroic_artifact_events(account_id,kind,event_key,recorded_at) VALUES(?,?,?,?)",id,kind,eventKey,ResetClock.millis())==0)reject(Result.INELIGIBLE);
            int count=Math.min(20000,state.mobCount()+delta);
            DAO.save(c,id,copy(state,state.level(),state.exp(),state.points(),state.crystals(),state.attendanceDay(),state.attendance(),count));
            awardCommon(c,chr,state.weekKey(),kind,count);
        });
    }
    private static void awardCommon(Connection c,Char chr,String week,String type,int count)throws SQLException {
        var missions=ArtifactData.getCommonMissions();
        for(int i=0;i<missions.size();i++){
            var mission=missions.get(i);if(!type.equals(mission.type) || count<mission.value)continue;
            if(award(c,chr,"common:"+week+":"+i,boosted(c,chr.getAccount().getId(),week,mission.exp),mission.point))
                update(c,"INSERT INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,?,'common',?,2)",chr.getAccount().getId(),week,String.valueOf(i));
        }
    }
    /** Successful clear hook only; repeated lower clears cannot crowd out higher weekly rewards. */
    public static Result recordBossClear(Char chr,int mobId){
        if(!knownBoss(mobId) || chr==null || chr.isBossPractice())return Result.INELIGIBLE;
        return execute(chr,TX,(c,state)->{
            if(!recordBoss(c,chr.getAccount().getId(),chr.getId(),state,mobId))reject(Result.INELIGIBLE);
        });
    }
    private static boolean knownBoss(int mob){return ArtifactData.getHuntMission(mob)!=null || !ArtifactData.getBossSpecialMissions(mob).isEmpty();}
    private static boolean recordBoss(Connection c,int id,int character,AccountArtifactState state,int mob)throws SQLException {
        boolean changed=false;
        for(var mission:ArtifactData.getBossSpecialMissions(mob)){
            changed|=update(c,"INSERT IGNORE INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,'LIFETIME','qrex',?,1)",id,mission.questId()+":"+mission.key())>0;
            changed|=update(c,"INSERT IGNORE INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,'LIFETIME','special',?,1)",id,String.valueOf(mission.id()))>0;
        }
        var hunt=ArtifactData.getHuntMission(mob);int delta=0;
        if(hunt!=null){
            if(hunt[1]!=hunt[2])throw new SQLException("Unsupported unequal Artifact boss rewards");
            int before=DAO.topBossTotal(c,id,state.weekKey());
            if(update(c,"INSERT IGNORE INTO heroic_artifact_progress(account_id,period_key,kind,progress_key,value) VALUES(?,?,'boss',?,?)",id,state.weekKey(),String.valueOf(hunt[0]),hunt[1])>0){
                changed=true;delta=DAO.topBossTotal(c,id,state.weekKey())-before;
                if(delta>0)award(c,id,character,"boss:"+state.weekKey()+":"+hunt[0],boosted(c,id,state.weekKey(),delta),delta);
            }
        }
        if(changed && delta==0)DAO.save(c,id,copy(state,state.level(),state.exp(),state.points(),state.crystals(),state.attendanceDay(),state.attendance(),state.mobCount()));
        return changed;
    }
    /** Called before rewards (Heroic: Mob.die(true); other worlds: the kill); membership includes disconnected admitted participants. */
    public static void recordBossDefeat(Mob mob,World world,Instance fieldInstance){
        int credited=BossConstants.clearCreditMob(mob.getTemplateId(),mob.getField()==null?0:mob.getField().getId());
        if(world==null || !ArtifactData.isReady() || !knownBoss(credited))return;
        var online=new HashSet<>(mob.getDamageDone().keySet());var instances=new HashSet<Instance>();
        if(fieldInstance!=null)instances.add(fieldInstance);
        for(var chr:online)if(chr.getInstance()!=null)instances.add(chr.getInstance());
        Set<Integer> all=new HashSet<>(),practice=new HashSet<>();
        for(var instance:instances){online.addAll(instance.getChars());all.addAll(instance.getCharIds());for(int id:instance.getCharIds())if(instance.wasBossPracticeParticipant(id))practice.add(id);}
        for(var chr:online){
            all.remove(chr.getId());if(chr.isBossPractice() || practice.contains(chr.getId()))continue;
            if(chr.getWorld()!=null){if(recordBossClear(chr,credited)==Result.RETRY)failed(chr,"Artifact clear was not confirmed");}
            else offlineBoss(world,chr.getId(),credited);
        }
        for(int id:all)if(!practice.contains(id))offlineBoss(world,id,credited);
    }
    private static void offlineBoss(World world,int character,int mob){
        try{recordOfflineBoss(character,world.getWorldId().getVal(),mob);}
        catch(IllegalStateException e){if(world.isReboot())throw e;log.error("Artifact clear of offline character {} was not recorded",character,e);}
    }
    private static int offlineAccount(Connection c,int character,int world)throws SQLException {
        try(var s=c.prepareStatement("SELECT a.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN heroic_artifact_state h ON h.account_id=a.id WHERE ch.id=? AND ch.userid=a.userid AND a.worldid=? AND h.world_id=a.worldid FOR UPDATE")){
            s.setInt(1,character);s.setInt(2,world);try(var r=s.executeQuery()){return r.next()?r.getInt(1):0;}
        }
    }
    private static void recordOfflineBoss(int character,int world,int mob){
        int account;
        try(var c=HikariCPDataSource.getConnection()){account=offlineAccount(c,character,world);c.rollback();}
        catch(SQLException e){throw new IllegalStateException("Artifact participant could not be read",e);}
        if(account==0)return; // Artifact has not been opened on this account.
        var out=TX.execute("artifact:"+account,UUID.randomUUID().toString(),c->{
            if(offlineAccount(c,character,world)!=account)throw new SQLException("Artifact participant owner changed");
            var state=DAO.loadForUpdate(c,account);
            if(!state.weekKey().equals(weekKey())){
                state=new AccountArtifactState(state.revision()+1,state.level(),state.exp(),state.points(),state.freeAp(),Map.of(),state.crystals(),weekKey(),"",0,0);DAO.save(c,account,state);
            }
            recordBoss(c,account,character,state,mob);
        });
        if(out!=EconomicTransaction.Outcome.COMMITTED)throw new IllegalStateException("Offline Artifact clear was not confirmed");
    }
    /**
     * After a committed change, as GMS: the records that changed (mission states, then 503392), the crystals and their
     * stat skills when they changed, then the gain and one notice per mission paid.
     */
    static void publish(Char chr,AccountArtifactState before,AccountArtifactState after,List<Done> specials){
        boolean held=CharacterMutation.lock(heroic(chr));
        try {
            projectWeekly(chr,after,true);ArtifactMissionService.project(chr,true);projectLevel(chr,after,true);
            projectCrystals(chr,after);
            if(before==null || !before.crystals().equals(after.crystals())){UnionArtifactModule.applyStatSkills(chr);chr.write(UnionArtifactPacket.result(chr));}
            notices(before,after,specials).forEach(chr::write);
        }finally{CharacterMutation.unlock(held);}
    }
    private static void projectWeekly(Char chr,AccountArtifactState state,boolean send){
        String attendanceDate=state.attendanceDay().isEmpty()?"":state.attendanceDay().substring(2).replace('-','/')+"/00/00";
        record(chr,DATA_RECORD,"attendance="+state.attendance()+";mobCount="+state.mobCount()+";week="+state.weekKey()+";day="+state.attendanceDay()+";attendance_lastDate="+attendanceDate,send);
        var common=new StringBuilder();for(int i=0;i<ArtifactData.getCommonMissions().size();i++)common.append(state.missionProgress().getOrDefault(i,0));
        record(chr,COMMON_RECORD,"missionState="+common,send);
        for(int group:new int[]{0,HUNT_EXTRA_GROUP}){
            var states=new StringBuilder("0".repeat(MISSIONS_PER_RECORD));
            state.missionProgress().forEach((key,value)->{if(key<0){int mission=-key-1;if(mission/MISSIONS_PER_RECORD==group)states.setCharAt(mission%MISSIONS_PER_RECORD,'2');}});
            record(chr,group==0?HUNT_RECORD:HUNT_EXTRA_RECORD,"missionState="+states,send);
        }
    }
    private static void projectLevel(Char chr,AccountArtifactState state,boolean send){
        record(chr,ARTIFACT_RECORD,"point="+state.points()+";start=1;level="+state.level()+";exp="+state.exp(),send);
    }
    private static void projectCrystals(Char chr,AccountArtifactState state){
        Map<Integer,UnionArtifact> projected=new TreeMap<>();
        for(var cr:state.crystals().values()){
            var value=new UnionArtifact(cr.id(),cr.skillIds().get(0),cr.skillIds().get(1),cr.skillIds().get(2),FileTime.fromEpochMillis(cr.expiresAt()));value.setLevel(cr.level());projected.put(cr.id(),value);
        }
        chr.getAccount().projectArtifacts(projected);
    }
    /** Sets a quest-ex record; an unchanged one is not sent again. */
    static void record(Char chr,int id,String value,boolean send){
        var quest=chr.getQuestManager().getQuestById(id);
        if(quest==null){quest=new Quest(id,QuestStatus.Started);chr.getQuestManager().getQuests().put(id,quest);}
        else if(value.equals(quest.getCustomQrValue()))return;
        quest.setQrValue(value);
        if(send)chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }
    /** UNION_ARTIFACT_MSG for what the change added (spending says nothing), then UNION_ARTIFACT_QUEST_MSG per mission. */
    static List<OutPacket> notices(AccountArtifactState before,AccountArtifactState after,List<Done> specials){
        List<OutPacket> notices=new ArrayList<>();
        if(before==null || after==null)return notices;
        long exp=totalExp(after)-totalExp(before);int points=after.points()-before.points();
        if(exp>0 || points>0)notices.add(UnionArtifactPacket.gain((int)Math.max(0,exp),Math.max(0,points),after.level()>before.level()?after.level():0));
        for(var done:missionsDone(before,after,specials))notices.add(UnionArtifactPacket.missionDone(done.type(),done.mission(),done.exp(),done.points(),done.reduced()));
        return notices;
    }
    static List<Done> missionsDone(AccountArtifactState before,AccountArtifactState after,List<Done> specials){
        List<Done> done=new ArrayList<>();var missions=ArtifactData.getCommonMissions();
        int hunts=huntTotal(after)-huntTotal(before);
        for(var entry:after.missionProgress().entrySet()){
            int key=entry.getKey();Integer was=before.missionProgress().get(key);
            if(key>=0){
                if(entry.getValue()==2 && (was==null || was!=2) && key<missions.size())done.add(new Done(ArtifactMissionType.COMMON,key,missions.get(key).exp,missions.get(key).point,false));
            }else if(was==null && hunts>0){
                done.add(new Done(ArtifactMissionType.HUNT,-key-1,hunts,hunts,hunts<entry.getValue()));
            }
        }
        done.addAll(specials);
        return done;
    }
    private static int huntTotal(AccountArtifactState state){
        int total=0;for(var entry:state.missionProgress().entrySet())if(entry.getKey()<0)total+=entry.getValue();return total;
    }
    private static long totalExp(AccountArtifactState state){
        long total=state.exp();
        for(int level=1;level<state.level() && level<=ArtifactData.LEVELS.length;level++)total+=ArtifactData.LEVELS[level-1][1];
        return total;
    }
    /** Remove expired passive effects even when persistence is temporarily unavailable. */
    public static void expire(Char chr){
        if(!UnionArtifactModule.isOpen(chr) || !ArtifactData.isReady())return;
        boolean held=CharacterMutation.lock(heroic(chr));
        try {UnionArtifactModule.applyStatSkills(chr);}finally{CharacterMutation.unlock(held);}
    }
    public static void handleRequest(Char chr,InPacket packet){
        int action=-1,index=0,result=2;
        try {
            if(packet.getUnreadAmount()<4)return;
            action=packet.decodeInt();
            // the extensions also send the points the client's dialog quoted: 0 = crystal + quote, 1 = quote
            int size=switch(action){case 0->8;case 1,4,5->4;case 3,6,7,8->0;case 2->16;default->-1;};
            if(size<0 || packet.getUnreadAmount()!=size)return;
            int[] values=new int[size/4];
            for(int i=0;i<values.length;i++)values[i]=packet.decodeInt();
            if(!valid(chr))return;
            if(action==7 || action==8){ArtifactMissionService.reconcile(chr);result=0;return;}
            if(action==5 || action==6){
                var claimed=action==5?ArtifactMissionService.claim(chr,values[0]):ArtifactMissionService.claimAll(chr);
                result=switch(claimed){case GRANTED->0;case ALREADY_CLAIMED->9;case INELIGIBLE->10;case RETRY->1;};return;
            }
            if(action==0 || action==2 || action==4)index=values[0];
            List<Integer> skills=action==2?List.of(values[1],values[2],values[3]):List.of();
            int quote=action==0?values[1]:action==1?values[0]:0;
            if((action==0 || action==1) && quote<=0)return;
            Kind kind=switch(action){case 0->Kind.EXTEND_ONE;case 1->Kind.EXTEND_ALL;case 2->Kind.CHANGE_STATS;case 3->Kind.RESET_LEVELS;case 4->Kind.LEVEL_UP;default->throw new IllegalStateException();};
            var outcome=mutate(chr,new Mutation(kind,index,skills,quote));
            result=outcome==Result.APPLIED?0:outcome==Result.INSUFFICIENT_POINTS?(kind==Kind.LEVEL_UP?6:5):2;
            if(outcome==Result.APPLIED && (kind==Kind.EXTEND_ONE || kind==Kind.EXTEND_ALL)){
                var crystals=snapshot(chr).crystals();
                long expiry=kind==Kind.EXTEND_ONE?crystals.get(index).expiresAt():crystals.values().stream().mapToLong(c->c.expiresAt()).max().orElse(0);
                chr.write(UnionArtifactPacket.extended(kind==Kind.EXTEND_ONE?index:-1,FileTime.fromEpochMillis(expiry)));
            }
        }finally{chr.write(UnionArtifactPacket.update(action,result,index));chr.dispose();}
    }
}
