package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.jwzlib.*;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.V271MatrixTransactionDao;
import java.lang.ref.WeakReference;
import java.sql.SQLException;
import java.util.*;
import java.util.concurrent.ScheduledFuture;
import java.util.regex.Pattern;

/** Owned special cores are independent of the single equipped core. All cache access uses the mutation lock. */
public final class V271SpecialNodes {
    public record Owned(int coreId, long expiresAt, boolean active) {}
    record Definition(VCoreInfo effect, int days, int preCooldown, boolean purchasable) {}
    private static final Map<Integer,Definition> definitions=new HashMap<>();
    private static final long DAY=86_400_000L;
    private static final Pattern EQUIP_COOLDOWN=Pattern.compile("Cooldown of ([0-9]+) seconds once equipped");
    private static int registrationCost;
    public static final class State {
        final Map<Integer,Owned> nodes;
        ScheduledFuture<?> expiry;
        State(Map<Integer,Owned> nodes){this.nodes=Map.copyOf(nodes);}
    }
    private V271SpecialNodes() {}
    static void configure(WzObject<?,?> top) {
        definitions.clear();
        registrationCost=integer(top.getChild("info").getChild("registerSpecialCorevPoint"),0);
        for(Object obj:top.getChild("vSkill").getChild("CoreData")) {
            var node=(WzObject<?,?>)obj;
            if(integer(node.getChild("type"),-1)!=2)continue;
            var option=node.getChild("spCoreOption");if(option==null)continue;
            var condition=option.getChild("cond");var effect=option.getChild("effect");
            if(condition==null || effect==null)continue;
            int id=Integer.parseInt(node.getName());var info=new VCoreInfo();info.setIconID(id);info.setMaxLevel(1);
            info.setSkillID(integer(effect.getChild("skill_id"),0));info.setSlv(integer(effect.getChild("skill_level"),1));
            info.setType(string(condition.getChild("type")));info.setEffectType(string(effect.getChild("type")));
            info.setCooltime(integer(condition.getChild("cooltime"),0));info.setCount(integer(condition.getChild("count"),0));
            info.setValidTime(integer(condition.getChild("validtime"),integer(condition.getChild("validTime"),0)));
            info.setProp(number(condition.getChild("prob")));info.setHealR(integer(effect.getChild("heal_percent"),0));
            info.setReduceR(integer(effect.getChild("reducePercent"),0));
            boolean allJobs=false;var jobs=node.getChild("job");
            if(jobs!=null)for(Object job:jobs)if("all".equals(job.toString()))allJobs=true;
            boolean ordinary=allJobs && integer(node.getChild("Wz2_DisabledHide"),0)==0
                    && integer(node.getChild("Wz2_notExtended"),0)==0 && node.getChild("Wz2_DisabledDate")==null;
            int preCooldown=integer(condition.getChild("preCooltime"),0);
            if(preCooldown==0)preCooldown=equipCooldown(string(node.getChild("desc")));
            definitions.put(id,new Definition(info,integer(node.getChild("expireAfter"),0),preCooldown,ordinary));
        }
    }
    private static int equipCooldown(String desc){
        var found=EQUIP_COOLDOWN.matcher(desc);
        return found.find()?Integer.parseInt(found.group(1))*1000:0;
    }
    private static String string(WzObject<?,?> value){return value==null?"":value.toString();}
    private static int integer(WzObject<?,?> value,int fallback){return value instanceof WzProperty<?> p?p.getIntValue():fallback;}
    private static double number(WzObject<?,?> value){return value==null?0:Double.parseDouble(value.toString());}
    static Definition definition(int id){V271Matrix.core(id);return definitions.get(id);}
    static int registrationCost(){V271Matrix.core(30000000);return registrationCost;}
    public static boolean isEffect(int skillId){
        V271Matrix.core(30000000);return definitions.values().stream().anyMatch(d->d.effect().getSkillID()==skillId);
    }
    /** Native 140EF00A0: ceil(floor minutes to now+30d from max(expiry,now) * .0011). */
    static int extensionCost(long expiry,long now){
        long minutes=(Math.addExact(now,30*DAY)-Math.max(expiry,now))/60_000;
        return minutes<60?0:Math.toIntExact((minutes*11+9999)/10000);
    }
    static long extensionExpiry(long now){return Math.addExact(now,30*DAY);}
    public static Map<Integer,Owned> owned(Char chr){
        if(!V271MatrixTransactions.heroic(chr))return Map.of();
        CharacterMutation.LOCK.lock();
        try{
            State state=chr.getMatrixSpecialState();
            if(state==null){
                try(var c=HikariCPDataSource.getConnection()){
                    publish(chr,new V271MatrixTransactionDao().specials(c,chr.getId()));state=chr.getMatrixSpecialState();
                }catch(SQLException e){CharacterMutation.quarantine(chr);throw new IllegalStateException("Cannot load Special Node ownership",e);}
            }
            return state.nodes;
        }finally{CharacterMutation.LOCK.unlock();}
    }
    static void publish(Char chr,Map<Integer,Owned> nodes){
        var previous=chr.getMatrixSpecialState();chr.setMatrixSpecialState(new State(nodes));
        if(previous!=null && previous.expiry!=null)previous.expiry.cancel(false);
        long expiry=nodes.values().stream().filter(Owned::active).mapToLong(Owned::expiresAt).min().orElse(Long.MAX_VALUE);
        if(chr.getClient()!=null && expiry!=Long.MAX_VALUE){
            var weak=new WeakReference<>(chr);
            chr.getMatrixSpecialState().expiry=EventManager.addEvent(()->{
                Char current=weak.get();if(current!=null){V271MatrixTransactions.expireSpecial(current,ResetClock.millis());current.write(V271Matrix.update(current));V271Matrix.syncSpecialSkill(current,true);}
                return null;
            },Math.max(1,expiry-ResetClock.millis()));
        }
    }
    static void reload(Char chr){
        CharacterMutation.LOCK.lock();try{var old=chr.getMatrixSpecialState();chr.setMatrixSpecialState(null);if(old!=null && old.expiry!=null)old.expiry.cancel(false);owned(chr);}finally{CharacterMutation.LOCK.unlock();}
    }
    public static void onEnter(Char chr){
        if(!V271MatrixTransactions.heroic(chr) || !chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST))return;
        reload(chr);V271MatrixTransactions.expireSpecial(chr,ResetClock.millis());
    }
    public static void stop(Char chr){
        if(!V271MatrixTransactions.heroic(chr))return;
        CharacterMutation.LOCK.lock();try{var state=chr.getMatrixSpecialState();if(state!=null && state.expiry!=null)state.expiry.cancel(false);}finally{CharacterMutation.LOCK.unlock();}
    }
    public static VCoreInfo active(Char chr){
        if(!chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST))return null;
        CharacterMutation.LOCK.lock();
        try{
            V271MatrixTransactions.expireSpecial(chr,ResetClock.millis());
            for(var owned:owned(chr).values())if(owned.active() && owned.expiresAt()>ResetClock.millis()){
                var def=definition(owned.coreId());if(def!=null && def.purchasable())return def.effect();
            }
            return null;
        }finally{CharacterMutation.LOCK.unlock();}
    }
}
