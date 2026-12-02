package net.swordie.ms.loaders;

import net.swordie.ms.client.character.ExplorationBox;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionClearQuest;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionGroup;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionMob;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionRegion;
import net.swordie.ms.loaders.containerclasses.mobcollection.MobCollectionSession;
import net.swordie.ms.util.Loader;
import net.swordie.ms.util.Saver;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * @author Sjonnie
 * Created on 7/23/2018.
 */
public class MonsterCollectionData {
    private static final Logger log = LogManager.getLogger();

    /** Bit set in a registered mob's key when it is the elite version of the mob that is registered. */
    public static final int ELITE_KEY_FLAG = 1 << 30;

    private static final int DEFAULT_REWARD_COUNT = 1;
    private static final int DEFAULT_EXPLORATION_MINUTES = 60;

    private static Map<Integer, MobCollectionRegion> mobCollectionRegions = new HashMap<>();
    private static Map<Integer, List<MonsterCollectionMobInfo>> monsterInfo = new HashMap<>();

    private static List<WzObject<?, ?>> numberedChildren(WzObject<?, ?> node) {
        var children = new ArrayList<WzObject<?, ?>>();
        if (node == null) {
            return children;
        }
        for (WzObject<?, ?> child : node) {
            if (Util.isNumber(child.getName())) {
                children.add(child);
            }
        }
        children.sort(Comparator.comparingInt(c -> Integer.parseInt(c.getName())));
        return children;
    }

    private static int intOf(WzObject<?, ?> node, String child, int def) {
        var value = node == null ? null : node.getChild(child);
        return value == null ? def : ((WzProperty) value).getIntValue();
    }

    /** @return the key a registered mob is stored under: its template id, with the elite flag for an elite slot */
    public static int mobKey(int templateId, boolean elite) {
        return elite ? templateId | ELITE_KEY_FLAG : templateId;
    }

    private static void loadMobCollectionFromWz() {
        mobCollectionRegions.clear();
        monsterInfo.clear();
        var wzFile = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz");
        var mobCollectionImg = wzFile.getChild("mobCollection.img");

        for (WzObject<?, ?> regionNode : numberedChildren(mobCollectionImg)) {
            var region = new MobCollectionRegion();
            region.setRegionId(Integer.parseInt(regionNode.getName()));

            var infoNode = regionNode.getChild("info");
            region.setRecordId(intOf(infoNode, "recordID", 0));
            region.setRewardId(intOf(infoNode, "rewardID", 0));
            region.setRewardCount(intOf(infoNode, "count", DEFAULT_REWARD_COUNT));

            var clearQuestMainNode = infoNode == null ? null : infoNode.getChild("clearQuest");
            for (WzObject<?, ?> clearQuestNode : numberedChildren(clearQuestMainNode)) {
                var clearQuest = new MobCollectionClearQuest();
                clearQuest.setClearCount(intOf(clearQuestNode, "clearCount", 0));
                clearQuest.setRecordId(intOf(clearQuestNode, "recordID", 0));
                clearQuest.setRewardId(intOf(clearQuestNode, "rewardID", 0));
                region.addClearQuest(clearQuest);
            }

            for (WzObject<?, ?> sessionMainNode : numberedChildren(regionNode)) {
                var session = new MobCollectionSession();
                session.setSessionId(Integer.parseInt(sessionMainNode.getName()));
                region.addSession(session);

                var sessionInfo = sessionMainNode.getChild("info");
                session.setRecordId(intOf(sessionInfo, "recordID", 0));
                session.setRewardId(intOf(sessionInfo, "rewardID", 0));
                session.setRewardCount(intOf(sessionInfo, "rewardCount", DEFAULT_REWARD_COUNT));

                for (WzObject<?, ?> groupMainNode : numberedChildren(sessionMainNode.getChild("group"))) {
                    var group = new MobCollectionGroup();
                    group.setGroupId(Integer.parseInt(groupMainNode.getName()));
                    session.addGroup(group);

                    group.setRecordId(intOf(groupMainNode, "recordID", 0));
                    group.setRewardId(intOf(groupMainNode, "rewardID", 0));
                    group.setRewardCount(intOf(groupMainNode, "count", DEFAULT_REWARD_COUNT));
                    group.setExplorationCycle(intOf(groupMainNode, "exploraionCycle", DEFAULT_EXPLORATION_MINUTES));
                    group.setExplorationReward(intOf(groupMainNode, "exploraionReward", 0));

                    for (WzObject<?, ?> mobMainNode : numberedChildren(groupMainNode.getChild("mob"))) {
                        registerSlot(region.getRegionId(), session.getSessionId(), group,
                                intOf(mobMainNode, "id", 0), intOf(mobMainNode, "type", MobCollectionMob.TYPE_NORMAL),
                                Integer.parseInt(mobMainNode.getName()));
                    }
                }
            }

            mobCollectionRegions.put(region.getRegionId(), region);
        }
    }

    private static void registerSlot(int regionId, int sessionId, MobCollectionGroup group, int mobTemplateId,
                                     int mobType, int regionPosition) {
        var groupPosition = group.getMobSlots().size();
        group.addMob(mobTemplateId, mobType, regionPosition);
        if (mobType == MobCollectionMob.TYPE_PLACEHOLDER) {
            return;
        }
        var key = mobKey(mobTemplateId, mobType == MobCollectionMob.TYPE_ELITE);
        monsterInfo.computeIfAbsent(key, k -> new ArrayList<>()).add(new MonsterCollectionMobInfo(mobTemplateId,
                regionId, sessionId, group.getGroupId(), groupPosition, regionPosition, mobType));
    }

    @Saver(varName = "mobCollectionRegions")
    private static void saveMobCollections(File file) {
        try (RandomAccessFile raf = new RandomAccessFile(file, IOHelper.READ_WRITE_MODE)) {
            raf.setLength(0);
            var mc = mobCollectionRegions;
            raf.writeInt(mc.size());
            for (var region : mc.values()) {
                raf.writeInt(region.getRegionId());
                raf.writeInt(region.getRecordId());
                raf.writeInt(region.getRewardId());
                raf.writeInt(region.getRewardCount());

                raf.writeInt(region.getMobCollectionClearQuests().size());
                for (var clearQuest : region.getMobCollectionClearQuests()) {
                    raf.writeInt(clearQuest.getClearCount());
                    raf.writeInt(clearQuest.getRecordId());
                    raf.writeInt(clearQuest.getRewardId());
                }

                raf.writeInt(region.getMobCollectionSessions().size());
                for (var session : region.getMobCollectionSessions().values()) {
                    raf.writeInt(session.getSessionId());
                    raf.writeInt(session.getRecordId());
                    raf.writeInt(session.getRewardId());
                    raf.writeInt(session.getRewardCount());

                    raf.writeInt(session.getMobCollectionGroups().size());
                    for (var group : session.getMobCollectionGroups().values()) {
                        raf.writeInt(group.getGroupId());
                        raf.writeInt(group.getRecordId());
                        raf.writeInt(group.getRewardId());
                        raf.writeInt(group.getRewardCount());
                        raf.writeInt(group.getExplorationCycle());
                        raf.writeInt(group.getExplorationReward());

                        raf.writeInt(group.getMobSlots().size());
                        for (var mob : group.getMobSlots()) {
                            raf.writeInt(mob.getMobTemplateId());
                            raf.writeInt(mob.getRegionPosition());
                            raf.writeInt(mob.getType());
                        }
                    }
                }
            }
        } catch (IOException e) {
            log.error("MonsterCollectionData.saveMobCollections", e);
        }
    }

    @Loader(varName = "mobCollectionRegions")
    public static void loadMobCollectionFromFile(File file, boolean exists) {
        if (!exists) {
            loadMobCollectionFromWz();
            saveMobCollections(file);
            return;
        }
        mobCollectionRegions.clear();
        monsterInfo.clear();
        try (RandomAccessFile raf = new RandomAccessFile(file, IOHelper.READ_MODE)) {
            var regionSize = raf.readInt();
            for (int i = 0; i < regionSize; i++) {
                var region = new MobCollectionRegion();
                region.setRegionId(raf.readInt());
                region.setRecordId(raf.readInt());
                region.setRewardId(raf.readInt());
                region.setRewardCount(raf.readInt());

                var clearQuestSize = raf.readInt();
                for (int j = 0; j < clearQuestSize; j++) {
                    var clearQuest = new MobCollectionClearQuest();
                    clearQuest.setClearCount(raf.readInt());
                    clearQuest.setRecordId(raf.readInt());
                    clearQuest.setRewardId(raf.readInt());
                    region.addClearQuest(clearQuest);
                }

                var sessionSize = raf.readInt();
                for (int k = 0; k < sessionSize; k++) {
                    var session = new MobCollectionSession();
                    session.setSessionId(raf.readInt());
                    session.setRecordId(raf.readInt());
                    session.setRewardId(raf.readInt());
                    session.setRewardCount(raf.readInt());
                    region.addSession(session);

                    var groupSize = raf.readInt();
                    for (int l = 0; l < groupSize; l++) {
                        var group = new MobCollectionGroup();
                        group.setGroupId(raf.readInt());
                        group.setRecordId(raf.readInt());
                        group.setRewardId(raf.readInt());
                        group.setRewardCount(raf.readInt());
                        group.setExplorationCycle(raf.readInt());
                        group.setExplorationReward(raf.readInt());
                        session.addGroup(group);

                        var mobSize = raf.readInt();
                        for (int m = 0; m < mobSize; m++) {
                            var mobTemplateId = raf.readInt();
                            var regionPosition = raf.readInt();
                            var mobType = raf.readInt();
                            registerSlot(region.getRegionId(), session.getSessionId(), group, mobTemplateId, mobType,
                                    regionPosition);
                        }
                    }
                }
                mobCollectionRegions.put(region.getRegionId(), region);
            }
        } catch (IOException e) {
            log.error("MonsterCollectionData.loadMobCollectionFromFile", e);
        }
    }

    /** @return the first Monster Collection slot of this mob key (see {@link #mobKey}), or null if it has none */
    public static MonsterCollectionMobInfo getMobInfoByID(int key) {
        var slots = monsterInfo.get(key);
        return slots == null || slots.isEmpty() ? null : slots.get(0);
    }

    /** @return every slot, across regions and sessions, that this mob key fills */
    public static List<MonsterCollectionMobInfo> getMobSlots(int key) {
        return monsterInfo.getOrDefault(key, List.of());
    }

    public static int getRequiredMobs(int region, int session, int group) {
        return getGroup(region, session, group).getMobCount();
    }

    private static MobCollectionSession getSession(int region, int session) {
        return mobCollectionRegions.get(region).getSession(session);
    }

    private static MobCollectionGroup getGroup(int region, int session, int group) {
        return getSession(region, session).gerGroup(group);
    }

    public static void main(String[] args) {
        loadMobCollectionFromWz();
        saveMobCollections(new File(ServerConstants.DAT_DIR + "/mobCollectionRegions.dat"));
    }

    /** @return the quest-ex record that lists a session's claimed groups */
    public static int getSessionRecordId(int region, int session) {
        return getSession(region, session).getRecordId();
    }

    public static int getExplorationMinutes(int region, int session, int groupId) {
        var group = getGroup(region, session, groupId);
        return group.getExplorationCycle();
    }

    /** @return the Exploration Box a finished exploration of this group gives (Etc.wz exploraionReward 0-3) */
    public static int getExplorationBox(int region, int session, int groupId) {
        return ExplorationBox.forTier(getGroup(region, session, groupId).getExplorationReward());
    }

    public static Set<Integer> getGroupIds(int region, int session) {
        return getSession(region, session).getMobCollectionGroups().keySet();
    }

    /** The page's own reward next to its rows: item id and count. */
    public static Tuple<Integer, Integer> getSessionReward(int region, int session) {
        var s = getSession(region, session);
        return new Tuple<>(s.getRewardId(), s.getRewardCount());
    }

    public static boolean hasSession(int region, int session) {
        var r = mobCollectionRegions.get(region);
        return r != null && r.getSession(session) != null;
    }

    public static Tuple<Integer, Integer> getReward(int region, int session, int groupId) {
        var group = getGroup(region, session, groupId);
        return group.getRewardInfo();
    }
}
