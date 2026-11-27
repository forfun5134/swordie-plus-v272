package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.enums.FieldType;
import net.swordie.ms.enums.customscripts.CustomFieldClearScript;
import net.swordie.ms.enums.customscripts.CustomPortalScript;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.life.npc.PlacedNpcTemplate;
import net.swordie.ms.life.npc.RemovedNpcTemplate;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.loaders.containerclasses.monsterdefense.MonsterDefenseInfo;
import net.swordie.ms.loaders.containerclasses.monsterdefense.MonsterDefenseMobGenInfo;
import net.swordie.ms.loaders.containerclasses.monsterdefense.MonsterDefenseWaveInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.*;
import net.swordie.orm.dao.PlacedNpcTemplateDao;
import net.swordie.orm.dao.RemovedNpcTemplateDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Created on 12/21/2017.
 */
public class FieldData {

    private static final String FIELDS_FILE = ServerConstants.DAT_DIR + "/fields.dat";
    /** How far above a floor a spawn point may sit and still be settled onto it (a real client falls the whole way). */
    private static final int NPC_SETTLE_MAX_DROP = MobGen.SETTLE_MAX_DROP;
    private static Map<Integer, FieldInfo> fields = new java.util.concurrent.ConcurrentHashMap<>(); // filled lazily by many threads at once
    private static volatile Map<Integer, Integer> fieldOffsets;
    private static List<Integer> worldMapFields = new ArrayList<>();
    private static final Logger log = LogManager.getLogger(FieldData.class);
    private static final Set<Integer> MISSING_FIELDS_LOGGED = ConcurrentHashMap.newKeySet();
    private static final StackWalker CALLER_WALKER = StackWalker.getInstance();
    private static final Set<String> LOADER_CLASSES = Set.of(FieldData.class.getName(), "net.swordie.ms.world.Channel");
    private static final int CALLER_FRAMES_SHOWN = 3;
    private static final int COPIES_PER_BASE = 10;
    private static final Supplier<Set<Integer>> COPY_BASES =
            DataTable.cached("field-copies", t -> t.rows().stream().map(r -> r.i("map")).collect(Collectors.toSet()));

    public static void main(String[] args) {
        generateDatFiles();
    }

    public static Map<Integer, FieldInfo> getFields() {
        return fields;
    }

    public static List<Integer> getWorldMapFields() {
        return worldMapFields;
    }

    public static FieldInfo getFieldInfoById(int id) {
        int own = ownOrBaseId(id);
        FieldInfo field = getFields().get(own);
        if (field == null) {
            field = getFieldFromFile(own);
        }
        return field;
    }

    /**
     * GMS numbers the private copies of some maps base + n (993236802, 993236808 for 993236800) and Map.wz holds only
     * the base: an id with no map of its own in a ten that starts at a map of resources/data/field-copies.tsv is that map.
     */
    public static int ownOrBaseId(int id) {
        int base = id - id % COPIES_PER_BASE;
        if (base == id || !COPY_BASES.get().contains(base) || getFields().containsKey(id) || offsets().containsKey(id)) {
            return id;
        }
        return base;
    }

    private static Map<Integer, Integer> offsets() {
        if (fieldOffsets == null) {
            synchronized (FieldData.class) { // loaded once; the map is shown only when it's complete
                if (fieldOffsets == null) {
                    Map<Integer, Integer> loadedOffsets = new HashMap<>();
                    IOHelper.loadOffsets(loadedOffsets, FIELDS_FILE);
                    fieldOffsets = loadedOffsets;
                }
            }
        }
        return fieldOffsets;
    }

    private static void saveFields(String file) {
        int tableSize = getFields().size() * 8 + 4; // 4 for id, 4 for offset pos, single 4 for size
        fieldOffsets = new HashMap<>();
        try (RandomAccessFile os = new RandomAccessFile(file, IOHelper.READ_WRITE_MODE)) {
            os.seek(tableSize);
            for (FieldInfo field : getFields().values()) {
                int curPos = (int) os.getFilePointer();
                fieldOffsets.put(field.getId(), curPos);

                os.writeInt(field.getId());
                os.writeInt(field.getFieldType().getVal());
                os.writeBoolean(field.isTown());
                os.writeBoolean(field.isSwim());
                os.writeLong(field.getFieldLimit());
                os.writeInt(field.getReturnMap());
                os.writeInt(field.getForcedReturn());
                os.writeDouble(field.getMobRate());
                os.writeBoolean(field.isFly());
                os.writeUTF(field.getOnFirstUserEnter());
                os.writeUTF(field.getOnUserEnter());
                os.writeUTF(field.getFieldScript());
                os.writeBoolean(field.isReactorShuffle());
                os.writeBoolean(field.isExpeditionOnly());
                os.writeBoolean(field.isPartyOnly());
                os.writeBoolean(field.isNeedSkillForFly());
                os.writeInt(field.getFixedMobCapacity());
                os.writeInt(field.getCreateMobInterval());
                os.writeInt(field.getTimeOut());
                os.writeInt(field.getTimeLimit());
                os.writeInt(field.getLvLimit());
                os.writeInt(field.getQrLimit());
                os.writeInt(field.getLvForceMove());
                os.writeInt(field.getConsumeItemCoolTime());
                os.writeInt(field.getLink());
                os.writeInt(field.getBossMobID());
                os.writeInt(field.getVrTop());
                os.writeInt(field.getVrLeft());
                os.writeInt(field.getVrBottom());
                os.writeInt(field.getVrRight());
                os.writeInt(field.getBarrier());
                os.writeInt(field.getBarrierArc());
                os.writeInt(field.getBarrierAut());
                os.writeShort(field.getFootholds().size());
                for (Foothold fh : field.getFootholds().values()) {
                    os.writeInt(fh.getId());
                    os.writeInt(fh.getLayerId());
                    os.writeInt(fh.getGroupId());
                    os.writeInt(fh.getX1());
                    os.writeInt(fh.getY1());
                    os.writeInt(fh.getX2());
                    os.writeInt(fh.getY2());
                    os.writeInt(fh.getNext());
                    os.writeInt(fh.getPrev());
                    os.writeInt(fh.getForce());
                    os.writeBoolean(fh.isForbidFallDown());
                    os.writeBoolean(fh.cantGo());
                }
                os.writeShort(field.getPortals().size());
                for (Portal p : field.getPortals()) {
                    os.writeInt(p.getId());
                    os.writeInt(p.getType().getVal());
                    os.writeUTF(p.getName());
                    os.writeInt(p.getTargetMapId());
                    os.writeUTF(p.getTargetPortalName());
                    os.writeInt(p.getX());
                    os.writeInt(p.getY());
                    os.writeInt(p.getHorizontalImpact());
                    os.writeInt(p.getVerticalImpact());
                    os.writeUTF(p.getScript());
                    os.writeBoolean(p.isOnlyOnce());
                    os.writeInt(p.getDelay());
                    os.writeBoolean(p.getEnabled());
                }
                os.writeShort(field.getLifes().size());
                for (Life l : field.getLifes().values()) {
                    os.writeUTF(l.getLifeType());
                    os.writeInt(l.getTemplateId());
                    os.writeInt(l.getX());
                    os.writeInt(l.getY());
                    os.writeInt(l.getMobTime());
                    os.writeBoolean(l.isFlip());
                    os.writeBoolean(l.isHide());
                    os.writeInt(l.getFh());
                    os.writeInt(l.getCy());
                    os.writeInt(l.getRx0());
                    os.writeInt(l.getRx1());
                    os.writeUTF(l.getLimitedName());
                    os.writeBoolean(l.isUseDay());
                    os.writeBoolean(l.isUseNight());
                    os.writeBoolean(l.isHold());
                    os.writeBoolean(l.isNoFoothold());
                    os.writeBoolean(l.isDummy());
                    os.writeBoolean(l.isSpine());
                    os.writeBoolean(l.isMobTimeOnDie());
                    os.writeInt(l.getRegenStart());
                    os.writeInt(l.getMobAliveReq());
                    if ("r".equalsIgnoreCase(l.getLifeType())) {
                        // the reactor's name in the map (scripts and the client use it) and its respawn time
                        Reactor r = l instanceof Reactor ? (Reactor) l : null;
                        os.writeUTF(r == null || r.getName() == null ? "" : r.getName());
                        os.writeInt(r == null ? 0 : r.getReactorTime());
                    }
                }
                os.writeShort(field.getDirectionInfo().size());
                for (Map.Entry<Integer, List<String>> direction : field.getDirectionInfo().entrySet()) {
                    os.writeInt(direction.getKey());
                    os.writeShort(direction.getValue().size());
                    for (String directionInfo : direction.getValue()) {
                        os.writeUTF(directionInfo);
                    }
                }
                os.writeShort(field.getAreaControl().size());
                for (var name : field.getAreaControl()) {
                    os.writeUTF(name);
                }

                var hasMonsterDefense = field.getMonsterDefenseInfo() != null;
                os.writeBoolean(hasMonsterDefense);
                if (hasMonsterDefense) {
                    field.getMonsterDefenseInfo().write(os);
                }
            }
            IOHelper.writeOffsetTable(fieldOffsets, os);
        } catch (IOException e) {
            log.error("FieldData.saveFields", e);
        }
    }

    private static void loadFieldInfoFromWz() {
        String wzDir = ServerConstants.WZ_DIR + "/Map002.wz";
        WzFile wzFile = new WzFile(wzDir);
        WzObject<?, ?> mainDir = wzFile.getChild("Map");
        String[] maps = new String[]{"Map0", "Map1", "Map2", "Map3", "Map4", "Map5", "Map6", "Map7", "Map8", "Map9"};
        for (String mapRegion : maps) {
            for (Object mapObj : mainDir.getChild(mapRegion)) {
                WzObject<?, ?> map = (WzObject<?, ?>) mapObj;
                int id = Integer.parseInt(map.getName().replace(".img", ""));
                FieldInfo field = new FieldInfo(id);
                // info
                WzObject<?, ?> infoNode = map.getChild("info");
                field.setTown(((WzProperty<?>) infoNode.getChild("town", 0)).getIntValue() != 0);
                field.setSwim(((WzProperty<?>) infoNode.getChild("swim", 0)).getIntValue() != 0);
                field.setFly(((WzProperty<?>) infoNode.getChild("fly", 0)).getIntValue() != 0);
                field.setReactorShuffle(((WzProperty<?>) infoNode.getChild("reactorShuffle", 0)).getIntValue() != 0);
                field.setExpeditionOnly(((WzProperty<?>) infoNode.getChild("expeditionOnly", 0)).getIntValue() != 0);
                field.setPartyOnly(((WzProperty<?>) infoNode.getChild("partyOnly", 0)).getIntValue() != 0);
                field.setNeedSkillForFly(((WzProperty<?>) infoNode.getChild(0, "needSkillForFly", "isNeedSkillForFly")).getIntValue() != 0);

                field.setReturnMap(((WzProperty<?>) infoNode.getChild("returnMap", 0)).getIntValue());
                field.setForcedReturn(((WzProperty<?>) infoNode.getChild("forcedReturn", 0)).getIntValue());
                field.setFixedMobCapacity(((WzProperty<?>) infoNode.getChild("fixedMobCapacity", 0)).getIntValue());
                field.setCreateMobInterval(((WzProperty<?>) infoNode.getChild("createMobInterval", 0)).getIntValue());
                field.setTimeOut(((WzProperty<?>) infoNode.getChild("timeOut", 0)).getIntValue());
                field.setTimeLimit(((WzProperty<?>) infoNode.getChild("timeLimit", 0)).getIntValue());
                field.setLvLimit(((WzProperty<?>) infoNode.getChild("lvLimit", 0)).getIntValue());
                field.setQrLimit(((WzProperty<?>) infoNode.getChild("qrLimit", 0)).getIntValue());
                field.setLvForceMove(((WzProperty<?>) infoNode.getChild("lvForceMove", 0)).getIntValue());
                field.setConsumeItemCoolTime(((WzProperty<?>) infoNode.getChild("consumeItemCoolTime", 0)).getIntValue());
                field.setLink(((WzProperty<String>) infoNode.getChild("link", 0)).getIntValue());
                field.setBossMobID(((WzProperty<?>) infoNode.getChild("bossMobID", 0)).getIntValue());
                field.setVrTop(((WzProperty<?>) infoNode.getChild("VRTop", 0)).getIntValue());
                field.setVrLeft(((WzProperty<?>) infoNode.getChild("VRLeft", 0)).getIntValue());
                field.setVrBottom(((WzProperty<?>) infoNode.getChild("VRBottom", 0)).getIntValue());
                field.setVrRight(((WzProperty<?>) infoNode.getChild("VRRight", 0)).getIntValue());
                field.setBarrier(((WzProperty<?>) infoNode.getChild("barrier", 0)).getIntValue());
                field.setBarrierArc(((WzProperty<?>) infoNode.getChild("barrierArc", 0)).getIntValue());
                field.setBarrierAut(((WzProperty<?>) infoNode.getChild("barrierAut", 0)).getIntValue());
                field.setFieldLimit(((WzProperty<?>) infoNode.getChild("fieldLimit", 0)).getIntValue());
                field.setMobRate(((Number) ((WzProperty<?>) infoNode.getChild("mobRate", 0)).getValue()).floatValue());
                field.setOnFirstUserEnter(((WzProperty<String>) infoNode.getChild("onFirstUserEnter", "")).getValue());
                field.setOnUserEnter(((WzProperty<String>) infoNode.getChild("onUserEnter", "")).getValue());
                field.setFieldScript(((WzProperty<String>) infoNode.getChild("fieldScript", "")).getValue());
                WzProperty<?> fieldTypeProp = ((WzProperty<?>) infoNode.getChild("fieldType", -1));
                FieldType fieldType = null;
                if (fieldTypeProp.getPropertyType().isInteger()) {
                    fieldType = FieldType.getByVal(((WzProperty<?>) fieldTypeProp).getIntValue());
                }
                if (fieldType == null) {
                    fieldType = FieldType.DEFAULT;
                }
                field.setFieldType(fieldType);

                // mosnterDefense
                WzObject<?, ?> monsterDefenseNode = map.getChild("monsterDefense");
                if (monsterDefenseNode != null) {
                    var defenseInfo = new MonsterDefenseInfo();

                    var mobGenPosNode = monsterDefenseNode.getChild("mobGenPos");
                    if (mobGenPosNode != null) {
                        for (WzObject<?, ?> mobGenPosNodeChild : mobGenPosNode) {
                            var idString = mobGenPosNodeChild.getName();
                            if (!Util.isNumber(idString)) {
                                continue;
                            }
                            var mobGenId = Integer.parseInt(idString);

                            var monsterDefenseMobGenInfo = new MonsterDefenseMobGenInfo();
                            monsterDefenseMobGenInfo.setId(mobGenId);
                            monsterDefenseMobGenInfo.setLeft(((WzProperty) mobGenPosNodeChild.getChild("left", 0)).getIntValue() == 1);
                            monsterDefenseMobGenInfo.setX(((WzProperty) mobGenPosNodeChild.getChild("x", 0)).getIntValue());
                            monsterDefenseMobGenInfo.setY(((WzProperty) mobGenPosNodeChild.getChild("y", 0)).getIntValue());

                            defenseInfo.getMobGens().put(mobGenId, monsterDefenseMobGenInfo);
                        }
                    }

                    var waveNode = monsterDefenseNode.getChild("wave");
                    if (waveNode != null) {
                        for (WzObject<?, ?> waveInfoNodes : waveNode) {
                            var waveNumberString = waveInfoNodes.getName();
                            if (!Util.isNumber(waveNumberString)) {
                                continue;
                            }
                            var waveNumber = Integer.parseInt(waveNumberString);

                            var waveInfoList = new ArrayList<MonsterDefenseWaveInfo>();
                            for (WzObject<?, ?> waveInfoNode : waveInfoNodes) {
                                var waveInfo = new MonsterDefenseWaveInfo();
                                waveInfo.setMobGenId(((WzProperty) waveInfoNode.getChild("genPos", 0)).getIntValue());
                                if (waveInfo.getMobGenId() == 0) {
                                    waveInfo.setMobGenId(((WzProperty) waveInfoNode.getChild("mobGen", 0)).getIntValue());
                                }
                                waveInfo.setMobId(((WzProperty) waveInfoNode.getChild("mobID", 0)).getIntValue());
                                waveInfo.setWaveAfter(((WzProperty) waveInfoNode.getChild("waveAfter", 0)).getIntValue());

                                waveInfoList.add(waveInfo);
                            }

                            defenseInfo.getWaves().put(waveNumber, waveInfoList);
                        }
                    }

                    defenseInfo.setStartInterval(((WzProperty) monsterDefenseNode.getChild("startInterval", 0)).getIntValue());

                    var delayTimeNode = monsterDefenseNode.getChild("delayTime");
                    if (delayTimeNode != null) {
                        defenseInfo.setCountState(((WzProperty) delayTimeNode.getChild("countState", 0)).getIntValue());
                        defenseInfo.setCreateMobDelay(((WzProperty) delayTimeNode.getChild("createMobDelay", 0)).getIntValue());
                        defenseInfo.setFinishState(((WzProperty) delayTimeNode.getChild("finishState", 0)).getIntValue());
                        defenseInfo.setPlayState(((WzProperty) delayTimeNode.getChild("playState", 0)).getIntValue());
                        defenseInfo.setPrepareState(((WzProperty) delayTimeNode.getChild("prepareState", 0)).getIntValue());
                        defenseInfo.setStopState(((WzProperty) delayTimeNode.getChild("stopState", 0)).getIntValue());
                    }

                    var endCondition = monsterDefenseNode.getChild("endCondition");
                    if (endCondition != null) {
                        defenseInfo.setKillCount(((WzProperty) endCondition.getChild("killCount", 0)).getIntValue());
                        defenseInfo.setPlayTime(((WzProperty) endCondition.getChild("playTime", 0)).getIntValue());
                    }

                    field.setMonsterDefenseInfo(defenseInfo);
                }

                // foothold
                WzObject<?, ?> fhNode = map.getChild("foothold");
                if (fhNode != null) {
                    for (WzObject<?, ?> layerIdNode : fhNode) {
                        int layerId = Integer.parseInt(layerIdNode.getName());
                        for (WzObject<?, ?> groupIdNode : layerIdNode) {
                            int groupId = Integer.parseInt(groupIdNode.getName());
                            for (WzObject<?, ?> idNode : groupIdNode) {
                                int fhId = Integer.parseInt(idNode.getName());
                                Foothold fh = new Foothold(fhId, layerId, groupId);
                                fh.setX1(((WzProperty<?>) idNode.getChild("x1", 0)).getIntValue());
                                fh.setY1(((WzProperty<?>) idNode.getChild("y1", 0)).getIntValue());
                                fh.setX2(((WzProperty<?>) idNode.getChild("x2", 0)).getIntValue());
                                fh.setY2(((WzProperty<?>) idNode.getChild("y2", 0)).getIntValue());
                                fh.setNext(((WzProperty<?>) idNode.getChild("next", 0)).getIntValue());
                                fh.setPrev(((WzProperty<?>) idNode.getChild("prev", 0)).getIntValue());
                                fh.setForce(((WzProperty<?>) idNode.getChild("force", 0)).getIntValue());
                                fh.setForbidFallDown(((WzProperty<?>) idNode.getChild("forbidFallDown", 0)).getIntValue() != 0);
                                fh.setCantGo(((WzProperty<?>) idNode.getChild("cantGo", 0)).getIntValue() != 0);
                                field.addFoothold(fh);
                            }
                        }
                    }
                }

                // portal
                WzObject<?, ?> portalNode = map.getChild("portal");
                if (portalNode != null) {
                    for (WzObject<?, ?> idNode : portalNode) {
                        int portalId = Integer.parseInt(idNode.getName());
                        Portal portal = new Portal(portalId);
                        int pt = ((WzProperty<?>) idNode.getChild("pt", 0)).getIntValue();
                        PortalType portalType = PortalType.getTypeByInt(pt);
                        if (portalType == null) {
                            log.warn(String.format("Unknown portal type %d (map %d, portal %d)", pt, field.getId(), portalId));
                            portalType = PortalType.PortalInvisible;
                        }
                        portal.setType(portalType);
                        portal.setName(((WzProperty<String>) idNode.getChild("pn", "")).getValue());
                        portal.setTargetMapId(((WzProperty<?>) idNode.getChild("tm", 0)).getIntValue());
                        portal.setTargetPortalName(((WzProperty<String>) idNode.getChild("tn", "")).getValue());
                        portal.setX(((WzProperty<?>) idNode.getChild("x", 0)).getIntValue());
                        portal.setY(((WzProperty<?>) idNode.getChild("y", 0)).getIntValue());
                        portal.setHorizontalImpact(((WzProperty<?>) idNode.getChild("horizontalImpact", 0)).getIntValue());
                        portal.setVerticalImpact(((WzProperty<?>) idNode.getChild("verticalImpact", 0)).getIntValue());
                        portal.setScript(((WzProperty<String>) idNode.getChild("script", "")).getValue());
                        portal.setOnlyOnce(((WzProperty<?>) idNode.getChild("onlyOnce", 0)).getIntValue() != 0);
                        portal.setDelay(((WzProperty<?>) idNode.getChild("delay", 0)).getIntValue());
                        portal.setEnabled(portal.getType() != PortalType.PortalChangable && portal.getType() != PortalType.PortalChangableInvisible);
                        CustomPortalScript.applyCustomScript(portal, field.getId(), portalId);

                        field.addPortal(portal);
                    }
                }

                // life
                WzObject<?, ?> mainLifeNode = map.getChild("life");
                if (mainLifeNode != null) {
                    Set<WzObject<?, ?>> lifeNodes = new HashSet<>();
                    if (mainLifeNode.hasChild("isCategory")) {
                        for (WzObject subLifeNode : mainLifeNode) {
                            if (!subLifeNode.getName().equalsIgnoreCase("isCategory")) {
                                lifeNodes.add(subLifeNode);
                            }
                        }
                    } else {
                        lifeNodes.add(mainLifeNode);
                    }
                    for (WzObject<?, ?> lifeNode : lifeNodes) {
                        for (WzObject<?, ?> idNode : lifeNode) {
                            if (!idNode.hasChild("type")) {
                                continue;
                            }

                            Life life = new Life(0);
                            life.setLifeType(((WzProperty<String>) idNode.getChild("type")).getValue());
                            life.setTemplateId(((WzProperty<?>) idNode.getChild("id", 0)).getIntValue());
                            life.setX(((WzProperty<?>) idNode.getChild("x", 0)).getIntValue());
                            life.setY(((WzProperty<?>) idNode.getChild("y", 0)).getIntValue());
                            life.setMobTime(((WzProperty<?>) idNode.getChild("mobTime", 0)).getIntValue());
                            life.setFlip(((WzProperty<?>) idNode.getChild("f", 0)).getIntValue() != 0);
                            life.setHide(((WzProperty<?>) idNode.getChild("hide", 0)).getIntValue() != 0);
                            life.setFh(((WzProperty<?>) idNode.getChild("fh", 0)).getIntValue());
                            life.setCy(((WzProperty<?>) idNode.getChild("cy", 0)).getIntValue());
                            life.setRx0(((WzProperty<?>) idNode.getChild("rx0", 0)).getIntValue());
                            life.setRx1(((WzProperty<?>) idNode.getChild("rx1", 0)).getIntValue());
                            life.setLimitedName(((WzProperty<String>) idNode.getChild("", "limitedname", "limitedName")).getValue());
                            life.setUseDay(((WzProperty<?>) idNode.getChild("useDay", 0)).getIntValue() != 0);
                            life.setUseNight(((WzProperty<?>) idNode.getChild("useNight", 0)).getIntValue() != 0);
                            life.setHold(((WzProperty<?>) idNode.getChild("hold", 0)).getIntValue() != 0);
                            life.setNoFoothold(((WzProperty<?>) idNode.getChild("nofoothold", 0)).getIntValue() != 0);
                            life.setDummy(((WzProperty<?>) idNode.getChild("dummy", 0)).getIntValue() != 0);
                            life.setSpine(((WzProperty<?>) idNode.getChild("spine", 0)).getIntValue() != 0);
                            life.setMobTimeOnDie(((WzProperty<?>) idNode.getChild("mobTimeOnDie", 0)).getIntValue() != 0);
                            life.setRegenStart(((WzProperty<?>) idNode.getChild("regenStart", 0)).getIntValue());
                            life.setMobAliveReq(((WzProperty<?>) idNode.getChild("mobAliveReq", 0)).getIntValue());

                            field.addLife(life);
                        }
                    }
                }

                // reactor
                WzObject<?, ?> reactorNode = map.getChild("reactor");
                if (reactorNode != null) {
                    for (WzObject<?, ?> reactorIdNode : reactorNode) {
                        Reactor reactor = new Reactor(0);

                        reactor.setLifeType("r");
                        reactor.setTemplateId(((WzProperty<?>) reactorIdNode.getChild("id", 0)).getIntValue());
                        reactor.setX(((WzProperty<?>) reactorIdNode.getChild("x", 0)).getIntValue());
                        reactor.setY(((WzProperty<?>) reactorIdNode.getChild("y", 0)).getIntValue());
                        reactor.setReactorTime(((WzProperty<?>) reactorIdNode.getChild("reactorTime", 0)).getIntValue());
                        reactor.setFlip(((WzProperty<?>) reactorIdNode.getChild("f", 0)).getIntValue() != 0);
                        reactor.setName(((WzProperty<String>) reactorIdNode.getChild("name", "")).getValue());
                        reactor.setPhantomForest(((WzProperty<?>) reactorIdNode.getChild("phantomForest", 0)).getIntValue() != 0);

                        field.addLife(reactor);
                    }
                }

                // direction
                WzObject<?, ?> directionInfoNode = map.getChild("directionInfo");
                if (directionInfoNode != null) {
                    for (WzObject<?, ?> idNode : directionInfoNode) {
                        if (idNode.hasChild("EventQ")) {
                            List<String> directionInfo = new ArrayList<>();
                            for (Object eventObj : idNode.getChild("EventQ")) {
                                WzObject<?, ?> event = (WzObject<?, ?>) eventObj;
                                directionInfo.add(((WzProperty<String>) event).getValue());
                            }
                            field.addDirectionInfo(Integer.parseInt(idNode.getName()), directionInfo);
                        }
                    }
                }

                // areaControl
                WzObject<?, ?> areaCtrlNode = map.getChild("areaCtrl");
                if (areaCtrlNode != null) {
                    for (WzObject<?, ?> nameNode : areaCtrlNode) {
                        field.addAreaControl(nameNode.getName());
                    }
                }

                getFields().put(field.getId(), field);
                map.clear();
            }
        }
    }

    /**
     * Fields with info/link (6850 of them, e.g. Chaos Zakum 280030001, Hilla 262030303 and most event/instance maps)
     * only have their own info: like the client, take the footholds, portals, life, reactors and the rest from the
     * linked field.
     */
    private static void mergeLinkedFields() {
        int merged = 0;
        for (FieldInfo fi : getFields().values()) {
            FieldInfo src = fi;
            for (int depth = 0; depth < 5 && src.getLink() > 0 && src.getLink() != src.getId(); depth++) {
                FieldInfo next = getFields().get(src.getLink());
                if (next == null) {
                    break;
                }
                src = next;
            }
            if (src == fi) {
                continue;
            }
            if (fi.getFootholds().isEmpty()) {
                src.getFootholds().values().forEach(fi::addFoothold);
            }
            if (fi.getPortals().isEmpty()) {
                for (Portal p : src.getPortals()) {
                    Portal copy = p.deepCopy();
                    CustomPortalScript.applyCustomScript(copy, fi.getId(), copy.getId());
                    fi.addPortal(copy);
                }
            }
            if (fi.getLifes().isEmpty()) {
                src.getLifes().values().forEach(fi::addLife);
            }
            if (fi.getAreaControl().isEmpty()) {
                src.getAreaControl().forEach(fi::addAreaControl);
            }
            if (fi.getDirectionInfo().isEmpty()) {
                fi.getDirectionInfo().putAll(src.getDirectionInfo());
            }
            if (fi.getVrTop() == 0 && fi.getVrLeft() == 0 && fi.getVrBottom() == 0 && fi.getVrRight() == 0) {
                fi.setVrTop(src.getVrTop());
                fi.setVrLeft(src.getVrLeft());
                fi.setVrBottom(src.getVrBottom());
                fi.setVrRight(src.getVrRight());
            }
            merged++;
        }
        log.info(String.format("Took the map data of %d linked fields from the fields they link to.", merged));
    }

    private static void loadCustomNpcs() {
        PlacedNpcTemplateDao templateDao = (PlacedNpcTemplateDao) SworDaoFactory.getByClass(PlacedNpcTemplate.class);
        List<PlacedNpcTemplate> templates = templateDao.getAll();
        log.info("Loading {} placed NPC templates from database...", templates.size());
        for (PlacedNpcTemplate template : templates) {
            int mapId = template.getMapid();
            FieldInfo field = getFields().get(mapId);
            if (field == null) {
                log.warn("Cannot add placed NPC template {} - field {} not found", template.getId(), mapId);
                continue;
            }
            Life life = new Life(template.getNpcid());
            life.setLifeType("n");
            life.setTemplateId(template.getNpcid());
            life.setX(template.getX());
            life.setY(template.getY());
            life.setCy(template.getCy());
            life.setRx0(template.getRx0());
            life.setRx1(template.getRx1());
            life.setFh(template.getFh());
            life.setPosition(new Position(template.getX(), template.getY()));
            field.addLife(life);
            log.debug("Added placed NPC template {} (NPC ID: {}) to field {}", template.getId(), template.getNpcid(), mapId);
        }
        log.info("Loaded {} placed NPC templates into fields", templates.size());
    }

    private static void removeConfiguredNpcs() {
        RemovedNpcTemplateDao templateDao = (RemovedNpcTemplateDao) SworDaoFactory.getByClass(RemovedNpcTemplate.class);
        List<RemovedNpcTemplate> templates = templateDao.getAll();
        log.info("Loading {} removed NPC templates from database...", templates.size());
        
        Map<Integer, Set<Integer>> removalsByMap = new HashMap<>();
        for (RemovedNpcTemplate template : templates) {
            removalsByMap.computeIfAbsent(template.getMapid(), k -> new HashSet<>()).add(template.getNpcid());
        }
        
        int totalRemoved = 0;
        
        for (Map.Entry<Integer, Set<Integer>> entry : removalsByMap.entrySet()) {
            int mapId = entry.getKey();
            Set<Integer> npcIdsToRemove = entry.getValue();
            
            FieldInfo field = getFields().get(mapId);
            if (field == null) {
                log.warn("Cannot remove NPCs {} from map {} - field not found", npcIdsToRemove, mapId);
                continue;
            }
            
            var lifes = field.getLifes();
            var iterator = lifes.entrySet().iterator();
            while (iterator.hasNext()) {
                var lifeEntry = iterator.next();
                Life life = lifeEntry.getValue();
                
                if ("n".equalsIgnoreCase(life.getLifeType()) && 
                    npcIdsToRemove.contains(life.getTemplateId())) {
                    iterator.remove();
                    totalRemoved++;
                    log.info("Removed NPC {} from map {}", life.getTemplateId(), mapId);
                }
            }
        }
        
        log.info("Total NPCs removed by database configuration: {}", totalRemoved);
    }

    private static FieldInfo getFieldFromFile(int id) {
        Integer offset = offsets().get(id);
        if (offset == null) {
            return null;
        }
        FieldInfo field = null;
        try (RandomAccessFile raf = new RandomAccessFile(FIELDS_FILE, IOHelper.READ_MODE)) {
            raf.seek(offset);
            field = new FieldInfo(raf.readInt());
            field.setFieldType(FieldType.getByVal(raf.readInt()));
            field.setTown(raf.readBoolean());
            field.setSwim(raf.readBoolean());
            field.setFieldLimit(raf.readLong());
            field.setReturnMap(raf.readInt());
            field.setForcedReturn(raf.readInt());
            field.setMobRate(raf.readDouble());
            field.setFly(raf.readBoolean());
            field.setOnFirstUserEnter(raf.readUTF());
            field.setOnUserEnter(raf.readUTF());
            field.setFieldScript(raf.readUTF());
            field.setReactorShuffle(raf.readBoolean());
            field.setExpeditionOnly(raf.readBoolean());
            field.setPartyOnly(raf.readBoolean());
            field.setNeedSkillForFly(raf.readBoolean());
            field.setFixedMobCapacity(raf.readInt());
            field.setCreateMobInterval(raf.readInt());
            field.setTimeOut(raf.readInt());
            field.setTimeLimit(raf.readInt());
            field.setLvLimit(raf.readInt());
            field.setQrLimit(raf.readInt());
            field.setLvForceMove(raf.readInt());
            field.setConsumeItemCoolTime(raf.readInt());
            field.setLink(raf.readInt());
            field.setBossMobID(raf.readInt());
            field.setVrTop(raf.readInt());
            field.setVrLeft(raf.readInt());
            field.setVrBottom(raf.readInt());
            field.setVrRight(raf.readInt());
            field.setBarrier(raf.readInt());
            field.setBarrierArc(raf.readInt());
            field.setBarrierAut(raf.readInt());

            int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE;
            int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE;

            short fhSize = raf.readShort();
            for (int j = 0; j < fhSize; j++) {
                Foothold fh = new Foothold(
                        raf.readInt(), raf.readInt(), raf.readInt()
                );
                fh.setX1(raf.readInt());
                fh.setY1(raf.readInt());
                fh.setX2(raf.readInt());
                fh.setY2(raf.readInt());
                fh.setNext(raf.readInt());
                fh.setPrev(raf.readInt());
                fh.setForce(raf.readInt());
                fh.setForbidFallDown(raf.readBoolean());
                fh.setCantGo(raf.readBoolean());
                field.addFoothold(fh);

                if (fh.getX1() < minX) {
                    minX = fh.getX1();
                }
                if (fh.getY1() < minY) {
                    minY = fh.getY1();
                }
                if (fh.getX2() > maxX) {
                    maxX = fh.getX2();
                }
                if (fh.getY2() > maxY) {
                    maxY = fh.getY2();
                }

            }

            short portalSize = raf.readShort();
            for (int j = 0; j < portalSize; j++) {
                Portal p = new Portal(raf.readInt());
                p.setType(PortalType.getTypeByInt(raf.readInt()));
                p.setName(raf.readUTF());
                p.setTargetMapId(raf.readInt());
                p.setTargetPortalName(raf.readUTF());
                p.setX(raf.readInt());
                p.setY(raf.readInt());
                p.setHorizontalImpact(raf.readInt());
                p.setVerticalImpact(raf.readInt());
                p.setScript(raf.readUTF());
                p.setOnlyOnce(raf.readBoolean());
                p.setDelay(raf.readInt());
                p.setEnabled(raf.readBoolean());
                field.addPortal(p);
            }
            short lifeSize = raf.readShort();
            for (int j = 0; j < lifeSize; j++) {
                Life l = new Life(0);
                l.setLifeType(raf.readUTF());
                l.setTemplateId(raf.readInt());
                l.setX(raf.readInt());
                l.setY(raf.readInt());
                l.setHomePosition(new Position(l.getX(), l.getY()));
                l.setMobTime(raf.readInt());
                l.setFlip(raf.readBoolean());
                l.setHide(raf.readBoolean());
                l.setFh(raf.readInt());
                l.setCy(raf.readInt());
                l.setRx0(raf.readInt());
                l.setRx1(raf.readInt());
                l.setLimitedName(raf.readUTF());
                l.setUseDay(raf.readBoolean());
                l.setUseNight(raf.readBoolean());
                l.setHold(raf.readBoolean());
                l.setNoFoothold(raf.readBoolean());
                l.setDummy(raf.readBoolean());
                l.setSpine(raf.readBoolean());
                l.setMobTimeOnDie(raf.readBoolean());
                l.setRegenStart(raf.readInt());
                l.setMobAliveReq(raf.readInt());
                String reactorName = "";
                int reactorTime = 0;
                if ("r".equalsIgnoreCase(l.getLifeType())) {
                    reactorName = raf.readUTF();
                    reactorTime = raf.readInt();
                }
                if ("m".equalsIgnoreCase(l.getLifeType())) {
                    MobGen mobGen = l.createMobGenFromLife();
                    if (mobGen != null) {
                        field.addLife(mobGen);
                    } else {
                        log.error(String.format("Could not find mobgen! Field id = %d, MobGen id = %d", field.getId(), l.getTemplateId()));
                    }
                } else if ("n".equalsIgnoreCase(l.getLifeType())) {
                    Npc npc = l.createNpcFromLife();
                    if (npc != null) {
                        // an NPC spawn point can sit above its platform (3003551 in 450007170 hovers 70 px above fh 10): settle it onto
                        // the floor under its spawn point, the same first fall a real client takes for mobs
                        var npcFh = field.getFootholdById(l.getFh());
                        boolean fhCovers = npcFh != null && l.getX() >= Math.min(npcFh.getX1(), npcFh.getX2())
                                && l.getX() <= Math.max(npcFh.getX1(), npcFh.getX2());
                        if (!fhCovers) {
                            npcFh = field.findFootHoldBelow(new Position(l.getX(), l.getY()), NPC_SETTLE_MAX_DROP);
                        }
                        if (npcFh != null) {
                            int groundY = npcFh.getYFromX(l.getX());
                            if (groundY > l.getY() && groundY - l.getY() <= NPC_SETTLE_MAX_DROP) {
                                npc.setY(groundY);
                                npc.setPosition(new Position(l.getX(), groundY));
                                npc.setHomePosition(new Position(l.getX(), groundY));
                            }
                        }
                        field.addLife(npc);
                    } else {
                        log.error(String.format("Could not find npc! Field id = %d, Npc id = %d", field.getId(), l.getTemplateId()));
                    }
                } else if ("r".equalsIgnoreCase(l.getLifeType())) {
                    Reactor reactor = l.createReactorFromLife();
                    if (reactor != null) {
                        reactor.setName(reactorName);
                        reactor.setReactorTime(reactorTime);
                        field.addLife(reactor);
                    }
                } else {
                    field.addLife(l);
                }
            }
            short directionSize = raf.readShort();
            for (int j = 0; j < directionSize; j++) {
                int key = raf.readInt();
                List<String> directions = new ArrayList<>();
                short directionsSize = raf.readShort();
                for (int k = 0; k < directionsSize; k++) {
                    directions.add(raf.readUTF());
                }
                field.addDirectionInfo(key, directions);
            }

            // Area Control
            short size = raf.readShort();
            for (int i = 0; i < size; i++) {
                field.addAreaControl(raf.readUTF());
            }

            // MonsterDefense
            var hasMonsterDefense = raf.readBoolean();
            if (hasMonsterDefense) {
                var monsterDefenseInfo = new MonsterDefenseInfo();
                monsterDefenseInfo.read(raf);
                field.setMonsterDefenseInfo(monsterDefenseInfo);
            }


            if (field.getVrLeft() == 0 && field.getVrRight() == 0) {
                // no vr info available
                field.setVrLeft(minX);
                field.setVrTop(minY - 1000);
                field.setVrRight(maxX);
                field.setVrBottom(maxY);
            }
            field.setFieldClearScript(CustomFieldClearScript.byFieldId(field.getId()));
            var mobGens = field.getMobGens();
            if (minX <= maxX && minY <= maxY) {
                field.setMobCapacity(maxX - minX, maxY - minY);
            } else {
                field.setMobCapacity(0, 0); // no footholds
            }

            int avgLv = 0;
            for (var mobGenLife : mobGens) {
                var mobGen = (MobGen) mobGenLife;
                avgLv += mobGen.getMob().getForcedMobStat().getLevel();
            }
            if (mobGens.size() > 0) {
                avgLv /= mobGens.size();
                field.setAverageMobLevel(avgLv);
            }

            getFields().put(field.getId(), field);
        } catch (IOException e) {
            log.error("FieldData.getFieldFromFile", e);
        }
        return field;
    }

    private static void loadWorldMapFromWz() {
        String wzDir = ServerConstants.WZ_DIR + "/Map.wz";
        WzFile file = new WzFile(wzDir);
        WzObject<?, ?> worldMap = file.getChild("WorldMap");
        for (WzObject<?, ?> map : worldMap) {
            WzObject<?, ?> mapList = map.getChild("MapList");
            if (mapList != null) {
                for (WzObject<?, ?> node : mapList) {
                    WzObject<?, ?> mapNo = node.getChild("mapNo");
                    for (WzObject<?, ?> val : mapNo) {
                        WzProperty<?> prop = (WzProperty<?>) val;
                        int fieldId = prop.getIntValue();
                        if (!worldMapFields.contains(fieldId)) {
                            worldMapFields.add(fieldId);
                        }
                    }
                }
            }
        }
    }

    private static void saveWorldMap(String dir) {
        File file = new File(dir);
        try (DataOutputStream dataOutputStream = new DataOutputStream(new FileOutputStream(file))) {
            dataOutputStream.writeInt(worldMapFields.size());
            for (int fieldId : worldMapFields) {
                dataOutputStream.writeInt(fieldId);
            }
        } catch (IOException e) {
            log.error("FieldData.saveWorldMap", e);
        }
    }

    public static void loadWorldMap() {
        long start = System.currentTimeMillis();
        try (DataInputStream dataInputStream = new DataInputStream(new FileInputStream(ServerConstants.DAT_DIR + "/worldMap.dat"))) {
            int size = dataInputStream.readInt();
            for (int i = 0; i < size; i++) {
                worldMapFields.add(dataInputStream.readInt());
            }
        } catch (IOException e) {
            log.error("FieldData.loadWorldMap", e);
        }
        log.info(String.format("Loaded world map fields from data file in %dms.", System.currentTimeMillis() - start));
    }

    public static void generateDatFiles() {
        log.info("Started generating field data.");
        long start = System.currentTimeMillis();
        loadFieldInfoFromWz();
        mergeLinkedFields();
        loadCustomNpcs();
        removeConfiguredNpcs();
        saveFields(FIELDS_FILE);
        loadWorldMapFromWz();
        saveWorldMap(ServerConstants.DAT_DIR + "/worldMap.dat");
        log.info(String.format("Completed generating field data in %dms.", System.currentTimeMillis() - start));
    }

    public static Field getFieldCopyById(int id) {
        return getFieldCopyById(id, false);
    }

    public static Field getFieldCopyById(int id, boolean isChannelField) {
        if (id == FieldConstants.UNKNOWN_FIELD_ID) {
            id = FieldConstants.HENESYS_FIELD_ID;
        }

        FieldInfo field = getFieldInfoById(id);
        if (field == null) {
            if (MISSING_FIELDS_LOGGED.add(id)) {
                log.error("Could not find field " + id + " (asked by " + askedBy() + ")");
            } else {
                log.debug("Could not find field " + id);
            }
            return null;
        }

        return field.toField(isChannelField);
    }



    /** The script running on this thread, else the first frames outside the field loaders. */
    static String askedBy() {
        String script = ScriptManagerImpl.runningScriptFile();
        String frames = CALLER_WALKER.walk(s -> s
                .filter(f -> !LOADER_CLASSES.contains(f.getClassName()))
                .limit(CALLER_FRAMES_SHOWN)
                .map(StackWalker.StackFrame::toString)
                .collect(Collectors.joining(" < ")));
        return script == null ? frames : "script " + script + ", " + frames;
    }

    public static void clear() {
        getFields().clear();
        if (fieldOffsets != null) {
            fieldOffsets = null;
        }
    }

}
