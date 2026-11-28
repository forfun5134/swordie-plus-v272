package net.swordie.ms.client.guild;

import net.swordie.ms.client.jobs.common.GuildSkillHandler;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.world.WorldType;
import java.util.*;

/** Active v271 definitions; client world predicates and WZ evidence are recorded in validation/heroic-v271-guilds.md. */
public final class HeroicGuildRules {
    public record Definition(int skillId, int maxLevel, int requiredGuildLevel,
                             Map<Integer,Integer> prerequisites, Map<BaseStat,Integer> maxLevelStats) {
        public Definition { prerequisites=Map.copyOf(prerequisites); maxLevelStats=Map.copyOf(maxLevelStats); }
    }
    private static final Map<Integer,Definition> HEROIC=build(true), INTERACTIVE=build(false);
    private HeroicGuildRules() {}
    private static void add(Map<Integer,Definition> into,int id,int cap,int level,Map<Integer,Integer> req,Map<BaseStat,Integer> stats) {
        into.put(id,new Definition(id,cap,level,req,stats));
    }
    private static Map<BaseStat,Integer> attack(int value) { return Map.of(BaseStat.pad,value,BaseStat.mad,value); }
    private static Map<Integer,Definition> build(boolean heroic) {
        var m=new LinkedHashMap<Integer,Definition>();
        add(m,91000008,1,10,Map.of(),Map.of(BaseStat.shopDiscountR,4));
        add(m,91000011,1,1,Map.of(),Map.of(BaseStat.mesoG,8));
        add(m,91000015,1,20,Map.of(),Map.of(BaseStat.deathPenaltyDurationDecR,30));
        add(m,91000026,1,1,Map.of(),Map.of(BaseStat.pad,30,BaseStat.mad,30,BaseStat.dmgReduce,10));
        add(m,91000027,1,1,Map.of(),Map.of()); // conditional monster EXP, existing GuildModule calculation
        add(m,91000029,1,10,Map.of(),Map.of(BaseStat.nbd,12));
        add(m,91000033,1,20,Map.of(),Map.of(BaseStat.str,40,BaseStat.dex,40,BaseStat.inte,40,BaseStat.luk,40,BaseStat.mhp,2000));
        add(m,91001016,1,5,Map.of(),Map.of()); // movement
        add(m,GuildSkillHandler.SHARENIAN_DEMON_MOUNT,1,30,Map.of(),Map.of());
        for(int id=91001022;id<=91001025;id++)add(m,id,15,0,Map.of(),Map.of()); // active Noblesse effects
        if(heroic) {
            add(m,91000016,1,5,Map.of(),Map.of(BaseStat.arc,30)); // plus 25 Star Force, computed separately
            add(m,91000017,1,25,Map.of(91000029,1),attack(15));
            add(m,91000042,1,5,Map.of(),attack(10));
            add(m,91000044,1,15,Map.of(),attack(13));
        } else {
            add(m,91000012,1,15,Map.of(),Map.of());
            add(m,91000014,1,25,Map.of(),Map.of());
            add(m,91000028,1,5,Map.of(),attack(6));
            add(m,91000030,1,15,Map.of(),attack(4));
            add(m,91000034,1,25,Map.of(91000029,1),attack(5));
            add(m,91000035,1,5,Map.of(),Map.of(BaseStat.arc,30)); // plus 15 Star Force
        }
        return Collections.unmodifiableMap(m);
    }
    public static Map<Integer,Definition> definitions(WorldType type) { return type==WorldType.Reboot?HEROIC:INTERACTIVE; }
    /** Interactive's pre-existing legacy behavior remains untouched. */
    public static boolean allows(WorldType type,int id,int level) {
        if(type!=WorldType.Reboot)return true;
        Definition d=HEROIC.get(id);return d!=null && level>0 && level<=d.maxLevel();
    }
    public static boolean canLearn(WorldType type,Guild guild,int id,int level) {
        if(type!=WorldType.Reboot)return true;
        if(!allows(type,id,level))return false;
        Definition d=HEROIC.get(id);if(guild.getLevel()<d.requiredGuildLevel())return false;
        for(var req:d.prerequisites().entrySet()) {
            GuildSkill s=guild.getSkillById(req.getKey());
            if(s==null || !allows(type,s.getSkillID(),s.getLevel()) || s.getLevel()<req.getValue())return false;
        }
        return true;
    }
    /** The Noblesse reset's two timers (GuildModule), sent in Heroic guild data as GMS does. */
    public static boolean isResetTimer(int id) { return id==GuildModule.NOBLESSE_USE_COOLDOWN_SKILL || id==GuildModule.NOBLESSE_RESET_COOLDOWN_SKILL; }
    public static Map<Integer,GuildSkill> visibleSkills(WorldType type,Map<Integer,GuildSkill> skills) {
        if(type!=WorldType.Reboot)return skills;
        var visible=new LinkedHashMap<Integer,GuildSkill>();
        skills.forEach((id,s)->{if(allows(type,id,s.getLevel())||isResetTimer(id))visible.put(id,s);});return visible;
    }
}
