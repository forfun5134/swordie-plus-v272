package net.swordie.ms.client.character;

import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.client.character.info.ExpIncreaseInfo;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import java.sql.*;
import java.util.*;

/** Detached fixed-EXP projection for Arcane rewards (level 200+). No packets, hooks or live mutations. */
public final class ArcaneExperience {
    private ArcaneExperience() {}
    public record Plan(int oldLevel,int level,long exp,int ap,int sp,Map<Integer,Integer> extendedSp,
                       int str,int dex,int inte,int luk,int maxHp,int maxMp,boolean burningEnded) {
        public Plan {extendedSp=Map.copyOf(extendedSp);}
    }
    public static Plan prepare(Char chr,long amount) {
        var cs=chr.getAvatarData().getCharacterStat();int old=cs.getLevel(),level=old;
        if(old<200 || old>GameConstants.MAX_CHAR_LEVEL || amount<0)throw new IllegalArgumentException("Arcane EXP requires level 200+ and a nonnegative amount");
        long exp=Math.addExact(cs.getExp(),amount);
        int ap=cs.getAp(),sp=cs.getSp(),str=cs.getStr(),dex=cs.getDex(),inte=cs.getInt(),luk=cs.getLuk(),hp=cs.getMaxHp(),mp=cs.getMaxMp();
        Map<Integer,Integer> extended=new LinkedHashMap<>();
        if(cs.getExtendSP()!=null)for(var set:cs.getExtendSP().getSpSet())extended.put((int)set.getJobLevel(),set.getSp());
        var burn=new CharacterStat(false);burn.setJob(cs.getJob());burn.setBurningType(cs.getBurningType());burn.setBurningStartLevel(cs.getBurningStartLevel());
        burn.setBurningEnded(cs.isBurningEnded() || chr.getQuestManager()!=null && RebirthModule.isReborn(chr));
        int[] growth=GameConstants.getHpMpPerLevel(cs.getJob());
        while(level<GameConstants.MAX_CHAR_LEVEL) {
            long required=GameConstants.charExp[level];
            if(required<=0)throw new IllegalStateException("Missing EXP curve at "+level);
            if(exp<required)break;
            exp-=required;int next=level+1;
            int target=next+BurningModule.getExtraLevels(chr,burn,next);
            while(level<target) {
                level++;ap=Math.addExact(ap,5);
                if(JobConstants.isZero(cs.getJob())) {
                    hp=(int)Math.min(GameConstants.MAX_HP_MP,(long)hp+500);
                    int points=(level%10)%3==0?6:3;
                    for(int pool:new int[]{1,2})if(extended.containsKey(pool))extended.put(pool,Math.addExact(extended.get(pool),points));
                } else {
                    hp=(int)Math.min(GameConstants.MAX_HP_MP,(long)hp+growth[0]);
                    if(!JobConstants.isNoManaJob(cs.getJob()))mp=(int)Math.min(GameConstants.MAX_HP_MP,(long)mp+growth[1]);
                    // Match the existing post-200 job handlers, including retained legacy classes.
                    if(!JobConstants.isBeginnerJob(cs.getJob())) {
                        if(JobConstants.isExtendSpJob(cs.getJob())) {
                            int reached=JobConstants.getJobLevel(cs.getJob());
                            extended.replaceAll((pool,value)->pool>=1 && pool<=reached && value>0?Math.min(value,chr.getUsableSpForJobLevel(pool)):value);
                        } else if(sp>0)sp=Math.min(sp,chr.getUsableSpForJobLevel(0));
                    }
                    if(JobConstants.isBeastTamer(cs.getJob()) && level%10==0)sp=Math.addExact(sp,40);
                    if(JobConstants.isYeti(cs.getJob()))sp=0;
                }
            }
        }
        if(level>=GameConstants.MAX_CHAR_LEVEL)exp=0;
        if(level>old && AutoAbilityModule.isOn(chr) && ap>0) {
            BaseStat main=JobConstants.getMainStatByJob(cs.getJob());
            if(JobConstants.isXenon(cs.getJob()))main=dex>str?BaseStat.dex:BaseStat.str;
            if(JobConstants.isXenon(cs.getJob()) && luk>(main==BaseStat.dex?dex:str))main=BaseStat.luk;
            if(main==null)main=BaseStat.str;
            int current=switch(main){case dex->dex;case inte->inte;case luk->luk;case mhp->hp;default->str;};
            int taken=Math.min(ap,Math.max(0,main==BaseStat.mhp?(GameConstants.MAX_HP_MP-hp)/20:Short.MAX_VALUE-current));
            ap-=taken;
            switch(main){case dex->dex+=taken;case inte->inte+=taken;case luk->luk+=taken;case mhp->hp+=taken*20;default->str+=taken;}
        }
        return new Plan(old,level,exp,ap,sp,extended,str,dex,inte,luk,hp,mp,burn.isBurningEnded());
    }
    static void write(Connection c,Char chr,Plan p)throws SQLException {
        var cs=chr.getAvatarData().getCharacterStat();
        if(EconomicTransaction.update(c,"UPDATE characterstats SET level=?,exp=?,ap=?,sp=?,str=?,dex=?,inte=?,luk=?,maxHp=?,maxMp=?,burningEnded=?,burningType=?,burningStartLevel=? WHERE id=?",
                p.level(),p.exp(),p.ap(),p.sp(),p.str(),p.dex(),p.inte(),p.luk(),p.maxHp(),p.maxMp(),p.burningEnded(),cs.getBurningType(),cs.getBurningStartLevel(),cs.getId())!=1)throw new SQLException("Missing Arcane character stats");
        if(p.level()>p.oldLevel())EconomicTransaction.update(c,"UPDATE characterstats SET hp=?,mp=?,lastLevelObtainedTime=? WHERE id=?",p.maxHp(),p.maxMp(),FileTimeConverter.toDbColumn(FileTime.fromEpochMillis(ResetClock.millis())),cs.getId());
        for(var entry:p.extendedSp().entrySet())if(EconomicTransaction.update(c,"UPDATE spset SET sp=? WHERE extendSP_id=? AND jobLevel=?",entry.getValue(),cs.getExtendSP().getId(),entry.getKey())!=1)throw new SQLException("Missing Arcane SP pool");
        TeraBlinkRun.storedWith(c,chr); // its stats hold the given mission EXP
    }
    static void publish(Char chr,Plan p,long amount){
        var cs=chr.getAvatarData().getCharacterStat();
        chr.setStat(Stat.level,p.level());cs.setExp(p.exp());cs.setAp(p.ap());cs.setSp(p.sp());cs.setStr(p.str());cs.setDex(p.dex());cs.setInt(p.inte());cs.setLuk(p.luk());
        cs.setMaxHp(p.maxHp());cs.setMaxMp(p.maxMp());cs.setBurningEnded(p.burningEnded());
        p.extendedSp().forEach((pool,points)->cs.getExtendSP().setSpToJobLevel(pool,points));
        Map<Stat,Object> stats=new HashMap<>();stats.put(Stat.exp,p.exp());
        if(p.level()>p.oldLevel()){
            chr.setStat(Stat.hp,p.maxHp());cs.setMp(p.maxMp());cs.setLastLevelObtainedTime(FileTime.fromEpochMillis(ResetClock.millis()));
            for(var stat:List.of(Stat.level,Stat.mhp,Stat.mmp,Stat.hp,Stat.mp))stats.put(stat,chr.getStat(stat));
            for(var stat:List.of(Stat.ap,Stat.str,Stat.dex,Stat.inte,Stat.luk))stats.put(stat,(short)chr.getStat(stat));
            stats.put(Stat.sp,JobConstants.isExtendSpJob(chr.getJob())?cs.getExtendSP():cs.getSp());
        }
        chr.write(WvsContext.statChanged(chr, stats));
        var info=new ExpIncreaseInfo();info.setIncEXP(amount);info.setLastHit(true);chr.write(WvsContext.message(MessagePacket.incExpMessage(info)));
        if(p.level()>p.oldLevel()){
            if(chr.getField()!=null)chr.getField().broadcastPacket(UserRemote.effect(chr.getId(),Effect.levelUpEffect()),chr);
            if(chr.getClient()!=null){
                chr.giveLinkSkillToAccount();HeroicPassives.syncAndSend(chr);chr.updateExpRate();
                chr.onExperienceLevelUp(p.oldLevel(),p.level());
            }
        }
    }
}
