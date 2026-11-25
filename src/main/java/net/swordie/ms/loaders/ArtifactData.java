package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;

/**
 * Union (Legion) Artifact data from Etc.wz/Artifact.img: costs, the crystals' required artifact levels, the slot
 * stages' AP costs, the stat skills, the common missions, the boss hunt missions (huntMission: a boss's clear
 * monster and its rank's reward, maxCount a week) and the special missions with the quest condition each checks.
 * Read on first use.
 */
public class ArtifactData {

    private static final Logger log = LogManager.getLogger(ArtifactData.class);

    /** Per artifact level (index = level - 1): {max points held, EXP to the next level, artifact AP} */
    public static final int[][] LEVELS = {
            {10100, 2500, 1}, {10200, 2550, 2}, {10300, 2600, 3}, {10400, 2650, 4}, {10500, 2700, 6},
            {10600, 2750, 7}, {10700, 2800, 8}, {10800, 2850, 9}, {10900, 2900, 10}, {11000, 2950, 12},
            {11100, 3000, 13}, {11200, 3050, 14}, {11300, 3100, 15}, {11400, 3150, 16}, {11500, 3200, 18},
            {11600, 3250, 19}, {11700, 3300, 20}, {11800, 3350, 21}, {11900, 3400, 22}, {12000, 3450, 24},
            {12100, 3500, 25}, {12200, 3550, 26}, {12300, 3600, 27}, {12400, 3700, 28}, {12500, 3800, 30},
            {12600, 3900, 31}, {12700, 4000, 32}, {12800, 4500, 33}, {12900, 5000, 34}, {13000, 5500, 36},
            {13200, 6000, 37}, {13400, 6500, 38}, {13600, 7000, 39}, {13800, 7500, 40}, {14000, 8000, 42},
            {14200, 8500, 43}, {14400, 9000, 44}, {14600, 9500, 45}, {14800, 10000, 46}, {15000, 12000, 48},
            {15200, 14000, 49}, {15400, 16000, 50}, {15600, 18000, 51}, {15800, 20000, 52}, {16000, 22000, 54},
            {16200, 24000, 55}, {16400, 26000, 56}, {16600, 28000, 57}, {16800, 30000, 58}, {17000, 50000, 60},
            {17300, 55000, 61}, {17600, 60000, 62}, {17900, 65000, 63}, {18200, 70000, 64}, {18500, 100000, 66},
            {18800, 110000, 67}, {19100, 120000, 68}, {19400, 130000, 69}, {19700, 200000, 70}, {20000, 0, 72},
    };

    public static class Mission {
        public String name = "";
        public String type = "";
        public int point;
        public int exp;
        public int value;
    }


    private static int extendPeriodHours = 720;
    private static int extendPoint = 1000;
    private static int changePoint = 500;
    private static int resetPoint = 500;
    private static int maxSlotLevel = 5;
    private static final List<Integer> crystalReqLevels = new ArrayList<>();
    private static final Map<Integer, Integer> slotEnforcePoints = new HashMap<>(); // slot stage -> AP
    private static final List<Integer> statSkills = new ArrayList<>();
    private static final List<Mission> commonMissions = new ArrayList<>();
    /** huntMission: clear monster -> {mission index, artifact EXP, artifact points} (by its rank's reward) */
    private static final Map<Integer, int[]> huntMissions = new HashMap<>();
    private static int huntMaxCount = 3;
    /** specialMission on the boss clear record: clear monster -> {mission index, artifact EXP, artifact points} */
    private static final Map<Integer, int[]> firstClearMissions = new HashMap<>();
    public static final int BOSS_CLEAR_QUEST = 39392;
    private static final Map<Integer, int[]> huntRewards = new HashMap<>(); // mission index -> {EXP, points}
    private static final Map<Integer, Integer> clearRecords = new HashMap<>(); // clear monster -> its boss clear record
    public static final String QREX_INT_VALUE = "qrexIntValue";
    public static final String SET_QUEST_COMPLETE = "setQuestComplete";
    private static final Map<Integer,SpecialMission> specialMissions=new TreeMap<>();
    private static final Map<Integer,List<SpecialMission>> specialByQuest=new HashMap<>();
    private static final Map<Integer,List<SpecialMission>> specialByBoss=new HashMap<>();
    /** A single verified v271 condition. Unknown forms are retained for diagnostics, never eligible. */
    public record SpecialMission(int id,String type,int questId,String key,String comparison,int value,
                                 int itemId,String symbolType,int exp,int points,String expression,boolean supported,boolean disabled) {
        public boolean compares(int actual) {
            return supported && switch(comparison){case "equal_to"->actual==value;case "greater_than_or_equal_to"->actual>=value;default->false;};
        }
        public boolean bossRecord(){return "qrexIntValue".equals(type) && Set.of(39389,39390,39392,65468,65848).contains(questId) && key.matches("[0-9]{7}");}
    }
    private static boolean loaded;

    /** At server start: read lazily, the first login after a restart waited for it. */
    public static void preload() {
        ensureLoaded();
    }

    private static synchronized void ensureLoaded() {
        if (loaded) {
            return;
        }
        loaded = true;
        try {
            WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("Artifact.img");
            if (root == null) {
                log.warn("Etc.wz has no Artifact.img: Union Artifacts are off");
                return;
            }
            loadFromWz(root);
        } catch (Exception e) {
            log.error("Could not read Artifact.img", e);
        }
    }

    static synchronized void loadFromWz(WzObject<?, ?> root) {
        crystalReqLevels.clear();slotEnforcePoints.clear();statSkills.clear();commonMissions.clear();huntMissions.clear();huntRewards.clear();clearRecords.clear();firstClearMissions.clear();
        specialMissions.clear();specialByQuest.clear();specialByBoss.clear();
        WzObject<?, ?> info = root.getChildByPath("artifact/info");
        if (info != null) {
            extendPeriodHours = intOf(info.getChild("extendPeriod"), extendPeriodHours);
            extendPoint = intOf(info.getChild("extendPoint"), extendPoint);
            changePoint = intOf(info.getChild("changePoint"), changePoint);
            resetPoint = intOf(info.getChild("resetPoint"), resetPoint);
            maxSlotLevel = intOf(info.getChild("maxSlotLevel"), maxSlotLevel);
        }
        WzObject<?, ?> artifacts = root.getChildByPath("artifact/artifacts");
        if (artifacts != null) {
            for (int i = 0; artifacts.getChild(String.valueOf(i)) != null; i++) {
                crystalReqLevels.add(intOf(artifacts.getChild(String.valueOf(i)).getChild("reqLv"), 0));
            }
        }
        WzObject<?, ?> slot = root.getChildByPath("artifact/slot");
        if (slot != null) {
            for (WzObject<?, ?> stage : slot) {
                slotEnforcePoints.put(Integer.parseInt(stage.getName()), intOf(stage.getChild("enforceSlotPoint"), 0));
            }
        }
        WzObject<?, ?> stat = root.getChildByPath("artifact/stat");
        if (stat != null) {
            for (int i = 0; stat.getChild(String.valueOf(i)) != null; i++) {
                statSkills.add(intOf(stat.getChild(String.valueOf(i)).getChild("skillCode"), 0));
            }
        }
        WzObject<?, ?> common = root.getChild("commonMission");
        if (common != null) {
            for (int i = 0; common.getChild(String.valueOf(i)) != null; i++) {
                WzObject<?, ?> node = common.getChild(String.valueOf(i));
                Mission m = new Mission();
                m.name = stringOf(node.getChild("name"));
                m.type = stringOf(node.getChild("type"));
                m.point = intOf(node.getChild("artifactPoint"), 0);
                m.exp = intOf(node.getChild("artifactExp"), 0);
                m.value = intOf(node.getChildByPath("check/value"), 0);
                commonMissions.add(m);
            }
        }
        WzObject<?, ?> hunt = root.getChild("huntMission");
        if (hunt != null) {
            huntMaxCount = intOf(hunt.getChild("maxCount"), huntMaxCount);
            WzObject<?, ?> rewards = hunt.getChild("rankReward");
            WzObject<?, ?> list = hunt.getChild("mission");
            if (list != null) {
                for (WzObject<?, ?> node : list) {
                    int mob = intOf(node.getChild("mobID"), 0);
                    String rank = String.valueOf(intOf(node.getChild("rank"), 0));
                    WzObject<?, ?> reward = rewards == null ? null : rewards.getChild(rank);
                    if (mob > 0 && reward != null && intOf(node.getChild("disabled"), 0) == 0) {
                        huntMissions.put(mob, new int[]{Integer.parseInt(node.getName()),
                                intOf(reward.getChild("artifactExp"), 0), intOf(reward.getChild("artifactPoint"), 0)});
                        huntRewards.put(Integer.parseInt(node.getName()), new int[]{intOf(reward.getChild("artifactExp"), 0),
                                intOf(reward.getChild("artifactPoint"), 0)});
                    }
                }
            }
        }
        WzObject<?, ?> special = root.getChild("specialMission");
        if (special != null) {
            for (WzObject<?, ?> node : special) {
                if (!node.getName().matches("[0-9]+")) {
                    continue;
                }
                var mission=readSpecial(node);specialMissions.put(mission.id(),mission);
                if(QREX_INT_VALUE.equals(mission.type()) && mission.key().matches("[0-9]+"))clearRecords.put(Integer.parseInt(mission.key()),mission.questId());
                if(!mission.supported())continue;
                if(mission.questId()>0)specialByQuest.computeIfAbsent(mission.questId(),k->new ArrayList<>()).add(mission);
                if(mission.bossRecord()){
                    int mob=Integer.parseInt(mission.key());specialByBoss.computeIfAbsent(mob,k->new ArrayList<>()).add(mission);
                    if(mission.questId()==BOSS_CLEAR_QUEST)firstClearMissions.putIfAbsent(mob,new int[]{mission.id(),mission.exp(),mission.points()});
                }
            }
        }
        log.info(String.format("Loaded %d artifact crystals, %d stats, %d common, %d boss hunt and %d first-clear "
                        + "missions", crystalReqLevels.size(), statSkills.size(), commonMissions.size(),
                huntMissions.size(), firstClearMissions.size()));
        loaded=true;
    }
    private static SpecialMission readSpecial(WzObject<?,?> node){
        int id=Integer.parseInt(node.getName()),quest=0,value=0,item=0;
        String type=stringOf(node.getChild("type")),key="",comparison="",symbol="";
        boolean disabled=intOf(node.getChild("disabled"),0)!=0,supported=false;
        StringJoiner expression=new StringJoiner(",",type+"(",")");
        var check=node.getChild("check");Set<String> fields=new HashSet<>();
        if(check!=null)for(var child:check){fields.add(child.getName());expression.add(child.getName()+"="+stringOf(child));}
        try {
            if(check!=null){
                quest=intOf(check.getChild("quest"),0);key=stringOf(check.getChild("key"));comparison=stringOf(check.getChild("compareType"));
                value=intOf(check.getChild("value"),0);item=intOf(check.getChild("itemID"),0);symbol=stringOf(check.getChild("type"));
                supported=switch(type){
                    case "setQuestComplete" -> fields.equals(Set.of("quest")) && quest>0;
                    case "qrexIntValue" -> fields.equals(Set.of("quest","key","compareType","value")) && quest>0 && !key.isBlank()
                            && value>0 && Set.of("equal_to","greater_than_or_equal_to").contains(comparison);
                    case "symbolLevelUp" -> fields.equals(Set.of("type","itemID","value")) && item>0 && value>0 && Set.of("arc","aut").contains(symbol);
                    case "monsterCollectionCount" -> fields.equals(Set.of("count")) && intOf(check.getChild("count"),0)>0;
                    default -> false;
                };
                if(type.equals("monsterCollectionCount"))value=intOf(check.getChild("count"),0);
                // A nested condition cannot be mistaken for a known scalar field.
                for(var child:check)if(child.getChildren()!=null && !child.getChildren().isEmpty())supported=false;
            }
        }catch(RuntimeException invalid){supported=false;}
        int exp=intOf(node.getChild("artifactExp"),0),points=intOf(node.getChild("artifactPoint"),0);
        supported=supported && !disabled && exp>=0 && points>=0;
        String serialized=disabled?"DISABLED":expression.toString();
        if(!supported && !disabled)log.error("Unsupported Artifact predicate at specialMission/{}: {}",id,serialized);
        return new SpecialMission(id,type,quest,key,comparison,value,item,symbol,exp,points,serialized,supported,disabled);
    }
    public static Map<Integer,SpecialMission> getSpecialMissions(){ensureLoaded();return Collections.unmodifiableMap(specialMissions);}
    public static SpecialMission getSpecialMission(int id){ensureLoaded();return specialMissions.get(id);}
    /** @return {artifact EXP, artifact points} of the boss hunt mission with this index, or null */
    public static int[] getHuntReward(int mission){ensureLoaded();return huntRewards.get(mission);}
    /** @return the quest record whose key is this monster's id when the special missions track its first clear, or 0 */
    public static int getClearRecord(int mobId){ensureLoaded();return clearRecords.getOrDefault(mobId,0);}
    public static List<SpecialMission> getSpecialMissionsForQuest(int quest){ensureLoaded();return List.copyOf(specialByQuest.getOrDefault(quest,List.of()));}
    public static List<SpecialMission> getBossSpecialMissions(int mob){ensureLoaded();return List.copyOf(specialByBoss.getOrDefault(mob,List.of()));}
    public static boolean isReady() {
        ensureLoaded();
        return crystalReqLevels.size()==9 && statSkills.size()==16 && commonMissions.size()==8
                && extendPeriodHours==720 && extendPoint==1000 && changePoint==500 && resetPoint==500 && maxSlotLevel==5;
    }

    private static int intOf(WzObject<?, ?> node, int def) {
        return node instanceof WzProperty<?> prop ? prop.getIntValue() : def;
    }

    private static String stringOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop && prop.getValue() != null ? prop.getValue().toString() : "";
    }

    public static int getExtendPeriodHours() {
        ensureLoaded();
        return extendPeriodHours;
    }

    public static int getExtendPoint() {
        ensureLoaded();
        return extendPoint;
    }

    public static int getChangePoint() {
        ensureLoaded();
        return changePoint;
    }

    public static int getResetPoint() {
        ensureLoaded();
        return resetPoint;
    }

    public static int getMaxSlotLevel() {
        ensureLoaded();
        return maxSlotLevel;
    }

    /** @return the artifact level each crystal needs, by crystal index */
    public static List<Integer> getCrystalReqLevels() {
        ensureLoaded();
        return crystalReqLevels;
    }

    /** @return the AP it takes to bring a crystal to the given level (2-5) */
    public static int getEnforcePoint(int level) {
        ensureLoaded();
        return slotEnforcePoints.getOrDefault(level - 1, 0);
    }

    public static List<Integer> getStatSkills() {
        ensureLoaded();
        return statSkills;
    }

    /** @return {mission index, artifact EXP, artifact points} of the boss hunt mission for this clear monster, or null */
    public static int[] getHuntMission(int mobId) {
        ensureLoaded();
        return huntMissions.get(mobId);
    }

    public static int getHuntMaxCount() {
        ensureLoaded();
        return huntMaxCount;
    }

    public static List<Mission> getCommonMissions() {
        ensureLoaded();
        return commonMissions;
    }
}
