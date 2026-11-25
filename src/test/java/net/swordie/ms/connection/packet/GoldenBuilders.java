package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.ItemCollectionModule;
import net.swordie.ms.client.character.items.ItemCoolTimes;
import net.swordie.ms.client.character.hexa.HexaSkill;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarModifiedType;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.commerce.vessel.Vessel;
import net.swordie.ms.client.character.commerce.voyage.VoyageInfoType;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobPatternDriver;
import net.swordie.ms.client.character.info.ExpIncreaseInfo;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.EliteState;
import net.swordie.ms.enums.ProgressMessageColourType;
import net.swordie.ms.enums.ProgressMessageFontType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.util.Position;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.StylishKillType;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.enums.RuneType;
import net.swordie.ms.connection.packet.field.FieldBuffRulePacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.ScenePacket;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumMap;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Packet builders the golden rows name; a row's typed arguments (i:int, s:text, b:flag) arrive as the list. */
public final class GoldenBuilders {

    private static final Map<String, Function<List<Object>, OutPacket>> BUILDERS = Map.ofEntries(
            Map.entry("progressMessageFont", a -> UserPacket.progressMessageFont(ProgressMessageFontType.getByVal(num(a, 0)), num(a, 1),
                    ProgressMessageColourType.getByVal(num(a, 2)), num(a, 3), str(a, 4))),
            Map.entry("screenMessage", a -> WvsContext.screenMessage(str(a, 0))),
            Map.entry("noticeMsg", a -> UserLocal.noticeMsg(str(a, 0), flag(a, 1), flag(a, 2))),
            Map.entry("setMaplePoints", a -> WvsContext.setMaplePoints(num(a, 0))),
            Map.entry("itemCollectionList", a -> ItemCollectionModule.listPacket()),
            Map.entry("loginAccountId", a -> Login.loginAccountId(num(a, 0))),
            Map.entry("securityPacketCodeAttach", a -> Login.sendSecurityCodePacketAttach()),
            Map.entry("monsterBookSetCard", a -> WvsContext.monsterBookSetCard(num(a, 0))),
            Map.entry("mapleRelayBlockField", a -> FieldPacket.mapleRelayBlockField(flag(a, 0))),
            Map.entry("weatherEffectNotice", a -> WvsContext.weatherEffectNotice(num(a, 0), str(a, 1), num(a, 2))),
            Map.entry("deathPenalty", a -> WvsContext.deathPenalty(flag(a, 0), num(a, 1), num(a, 2), num(a, 3), num(a, 4))),
            Map.entry("deathPenaltyCleared", a -> WvsContext.deathPenaltyCleared()),
            Map.entry("channelTenMinuteTick", a -> WvsContext.channelTenMinuteTick()),
            Map.entry("setItemCoolTime", a -> WvsContext.setItemCoolTime(ItemCoolTimes.Mode.valueOf(str(a, 0)), num(a, 1))),
            Map.entry("serverTime", a -> WvsContext.serverTime(FileTime.fromEpochMillis(FileTime.fromClientFileTime(Long.parseUnsignedLong(str(a, 0), 16))))),
            Map.entry("hexaSkillUpdate", a -> HexaPacket.skillUpdate(List.of(new HexaSkill(num(a, 0), num(a, 1))), flag(a, 2))),
            Map.entry("cacheResetTick", a -> WvsContext.cacheResetTick()),
            Map.entry("clientStateCheck", a -> WvsContext.clientStateCheck()),
            Map.entry("linkedSkillOwnInfo", a -> WvsContext.linkedSkillOwnInfo(num(a, 0), num(a, 1), num(a, 2), num(a, 3))),
            Map.entry("guildAttendMapInfo", a -> WvsContext.guildAttendMapInfo()),
            Map.entry("familiarModifyResult", a -> UserLocal.familiarModifyResult(FamiliarModifiedType.valueOf(str(a, 0)), num(a, 1))),
            Map.entry("skillUseResult", a -> WvsContext.skillUseResult(flag(a, 0), num(a, 1))),
            Map.entry("monsterCollectionResult", a -> WvsContext.monsterCollectionResult(MonsterCollectionResultType.valueOf(str(a, 0)), null, a.stream().skip(1).mapToInt(v -> (Integer) v).toArray())),
            Map.entry("monsterCollectionItems", a -> {
                List<Tuple<Integer, Integer>> items = new ArrayList<>();
                for (int i = 1; i + 1 < a.size(); i += 2) {
                    items.add(new Tuple<>(num(a, i), num(a, i + 1)));
                }
                return WvsContext.monsterCollectionResult(MonsterCollectionResultType.valueOf(str(a, 0)), items);
            }),
            Map.entry("violetCubeUse",a -> UserLocal.violetCubeUse(num(a, 0))),
            Map.entry("setMobAdvMark", a -> UserLocal.setMobAdvMark(num(a, 0), num(a, 1), num(a, 2))),
            Map.entry("clearMobAdvMarks", a -> UserLocal.clearMobAdvMarks(num(a, 0))),
            Map.entry("userBonusAttackRequest", a -> UserLocal.userBonusAttackRequest(num(a, 0))),
            Map.entry("runeStoneSkillAck", a -> FieldPacket.runeStoneSkillAck(Arrays.stream(RuneType.values()).filter(r -> r.getVal() == num(a, 0)).findFirst().orElseThrow())),
            Map.entry("runeActSuccess", a -> FieldPacket.runeActSuccess()),
            Map.entry("eliteState", a -> FieldPacket.eliteState(Arrays.stream(EliteState.values()).filter(e -> e.getVal() == num(a, 0)).findFirst().orElseThrow(), false, null, null, null, true)),
            Map.entry("physicalWorldAttach", a -> Login.setPhysicalWorldAttach(str(a, 0))),
            Map.entry("npcPlayAction", a -> NpcPool.npcSetSpecialAction(num(a, 0), str(a, 1), 0, false)),
            Map.entry("pauseClock", a -> FieldPacket.clock(ClockPacket.pauseTimer(flag(a, 0), num(a, 1)))),
            Map.entry("playExclSound", a -> UserPacket.effect(Effect.playExclSoundWithDownBGM(str(a, 0), num(a, 1)))),
            Map.entry("skillUseEffect", a -> UserPacket.effect(Effect.skillUse(num(a, 0), num(a, 1), num(a, 2), 0))),
            Map.entry("mobPatternQueue", a -> mobPatternQueue(num(a, 0), num(a, 1))),
            Map.entry("mobPercentAndMax", a -> MobPool.percentAndMax(num(a, 0), num(a, 1), num(a, 2))),
            Map.entry("mobHpIndicator", a -> MobPool.hpIndicator(num(a, 0), num(a, 1))),
            Map.entry("eventTagStateInit", a -> MapLoadable.eventTagStateInit()),
            Map.entry("protectedTickReply", a -> new OutPacket(OutHeader.PROTECTED_TICK_REPLY)),
            Map.entry("itemUseUnlock", a -> UserLocal.itemUseUnlock()),
            Map.entry("bonusExpRateCleared", a -> WvsContext.bonusExpRateCleared(num(a, 0), flag(a, 1))),
            Map.entry("eventSwitchOff", a -> FieldPacket.eventSwitchOff(num(a, 0))),
            Map.entry("zodiacEventOff", a -> FieldPacket.zodiacEventOff(num(a, 0))),
            Map.entry("spineSceneEnd", a -> FieldPacket.fieldEffect(FieldEffect.spineSceneEnd(str(a, 0), num(a, 1), num(a, 2)))),
            Map.entry("keyedLayerOn", a -> FieldPacket.fieldEffect(FieldEffect.keyedLayerOn(str(a, 0), num(a, 1), num(a, 2), num(a, 3), num(a, 4), str(a, 5)))),
            Map.entry("keyedLayerOff", a -> FieldPacket.fieldEffect(FieldEffect.keyedLayerOff(str(a, 0), num(a, 1)))),
            Map.entry("fieldBuffRule", a -> FieldBuffRulePacket.rule(flag(a, 0))),
            Map.entry("fieldBuffRuleAckResult", a -> FieldBuffRulePacket.ackResult()),
            Map.entry("statChanged", a -> statChanged(a)),
            Map.entry("voyageVessel", a -> WvsContext.updateVoyageInfo(VoyageInfoType.UpdateVesselInfo_2, vessel(a),
                    false, 0, wireTime(num(a, 3), num(a, 4)))),
            Map.entry("remoteResetTemporaryStat", a -> remoteReset(a)),
            Map.entry("npcEnterField", a -> NpcPool.npcEnterField(npc(a))),
            Map.entry("npcChangeController", a -> NpcPool.npcChangeController(npc(a), flag(a, 8))),
            Map.entry("npcControllerIdOnly", a -> NpcPool.npcChangeController(npcWithId(num(a, 0)), flag(a, 1), true)),
            Map.entry("inventoryOp", a -> inventoryOp(a)),
            Map.entry("inventoryEquipMove", a -> inventoryEquipMove(a)),
            Map.entry("temporaryStatSet", a -> tempStatSet(a)),
            Map.entry("temporaryStatReset", a -> tempStatReset(a)),
            Map.entry("temporaryStatResetAtPoint", a -> tempStatReset(a.subList(1, a.size()), num(a, 0))),
            Map.entry("statChangePoint", a -> WvsContext.statChangePoint(new Char(), (byte) num(a, 0))),
            Map.entry("setPhysicalWorldId", a -> Login.setPhysicalWorldId(num(a, 0), num(a, 1))),
            Map.entry("cashShopEntryPeriod", a -> CCashShop.entryPeriod()),
            Map.entry("cashShopEventList", a -> CCashShop.eventList()),
            Map.entry("cashShopPopupNotices", a -> CCashShop.popupNotices()),
            Map.entry("hexaMatrixInformation", a -> HexaPacket.matrixInformation()),
            Map.entry("stackOverTimeSkillResult", a -> UserLocal.stackOverTimeSkillResult(num(a, 0))),
            Map.entry("enchantEffect", a -> UserRemote.enchantEffect(num(a, 0), flag(a, 1))),
            Map.entry("npcNotice", a -> NpcNoticePacket.show(new NpcNoticePacket.Notice(num(a, 0), str(a, 1), num(a, 2), str(a, 3), num(a, 4), flag(a, 5)))),
            Map.entry("statChangedAtPoint", a -> statChangedAtPoint(a)),
            Map.entry("inGameDirection", a -> UserLocal.inGameDirectionEvent(directionEvent(a))),
            Map.entry("messageSystem", a -> WvsContext.message(MessagePacket.systemMessage(str(a, 0)))),
            Map.entry("messageQuestEx", a -> WvsContext.message(MessagePacket.questRecordExMessage(num(a, 0), str(a, 1)))),
            Map.entry("messageWorldShare", a -> WvsContext.message(MessagePacket.worldShareRecordMessage(num(a, 0), str(a, 1)))),
            Map.entry("messageCollection", a -> WvsContext.message(MessagePacket.collectionRecordMessage(num(a, 0), str(a, 1)))),
            Map.entry("messageIncSp", a -> WvsContext.message(MessagePacket.incSpMessage((short) num(a, 0), (byte) num(a, 1)))),
            Map.entry("messageGiveBuff", a -> WvsContext.message(MessagePacket.giveBuffMessage(num(a, 0)))),
            Map.entry("messageQuestStarted", a -> WvsContext.message(MessagePacket.questRecordMessage(startedQuest(num(a, 0), str(a, 1))))),
            Map.entry("messageIncExp", a -> WvsContext.message(MessagePacket.incExpMessage(expGain(flag(a, 0), num(a, 1))))),
            Map.entry("messageComboKill", a -> WvsContext.message(MessagePacket.stylishKillMessage(StylishKillType.COMBO, num(a, 0), num(a, 1), num(a, 2))))
    );

    private GoldenBuilders() {
    }

    public static boolean has(String key) {
        return BUILDERS.containsKey(key);
    }

    public static OutPacket build(String key, List<Object> args) {
        Function<List<Object>, OutPacket> builder = BUILDERS.get(key);
        if (builder == null) {
            throw new IllegalArgumentException("no golden builder named " + key);
        }
        return builder.apply(args);
    }

    /** MobPatternDriver.queue is private and takes a Mob: reached by reflection with a mob that only has an object id. */
    private static OutPacket mobPatternQueue(int objectId, int patternId) {
        try {
            Mob mob = mock(Mob.class);
            when(mob.getObjectId()).thenReturn(objectId);
            Method queue = MobPatternDriver.class.getDeclaredMethod("queue", Mob.class, int.class);
            queue.setAccessible(true);
            return (OutPacket) queue.invoke(null, mob, patternId);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** a FILETIME as its two wire ints, first and second */
    private static FileTime wireTime(int first, int second) {
        FileTime time = new FileTime(second, first);
        time.setConvertedForClient(true);
        return time;
    }

    private static Vessel vessel(List<Object> a) {
        Vessel v = new Vessel() {
            @Override
            public int getMaxEnergy() {
                return 100;
            }
        };
        v.setLevel(num(a, 0));
        v.setExp(num(a, 1));
        v.setEnergy(num(a, 2));
        return v;
    }

    private static OutPacket statChanged(List<Object> a) {
        Map<Stat, Object> stats = new EnumMap<>(Stat.class);
        for (int i = 1; i + 1 < a.size(); i += 2) {
            Stat stat = Stat.valueOf(str(a, i));
            int value = num(a, i + 1);
            stats.put(stat, switch (stat) {
                case skin -> (byte) value;
                case str, dex, inte, luk, ap, fatigue, job -> (short) value;
                case exp, money -> (long) value;
                default -> value;
            });
        }
        return WvsContext.statChanged(new Char(), stats, flag(a, 0));
    }

    private static InGameDirectionEvent directionEvent(List<Object> a) {
        return switch (str(a, 0)) {
            case "forcedAction" -> InGameDirectionEvent.forcedAction(num(a, 1), num(a, 2));
            case "clear" -> InGameDirectionEvent.clearForcedAction();
            case "delay" -> InGameDirectionEvent.delay(num(a, 1));
            case "forcedInput" -> InGameDirectionEvent.forcedInput(num(a, 1));
            case "cameraZoom" -> InGameDirectionEvent.cameraZoom(num(a, 1), num(a, 2), num(a, 3), new Position(num(a, 4), num(a, 5)));
            case "vanshee" -> InGameDirectionEvent.vansheeMode(flag(a, 1));
            case "avatarLook" -> InGameDirectionEvent.avatarLookSet(new int[]{num(a, 1)});
            case "face" -> InGameDirectionEvent.face(str(a, 1), num(a, 2));
            case "forcedMove" -> InGameDirectionEvent.forcedMove(flag(a, 1), num(a, 2));
            case "forcedFlip" -> InGameDirectionEvent.forcedFlip(flag(a, 1));
            default -> throw new IllegalArgumentException("no direction event " + a.get(0));
        };
    }

    private static OutPacket inventoryOp(List<Object> a) {
        InvType invType = InvType.valueOf(str(a, 2));
        Item item = new Item(num(a, 4), num(a, 3), 0, FileTime.fromType(FileTime.Type.MAX_TIME), invType, false, Item.Type.ITEM);
        item.setQuantity(num(a, 5));
        return WvsContext.inventoryOperation(flag(a, 0), false, InventoryOperation.valueOf(str(a, 1)), (short) num(a, 3), (short) 0, 0, item);
    }

    private static OutPacket inventoryEquipMove(List<Object> a) {
        Item item = new Item(1000000, num(a, 2), 0, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.EQUIPPED, flag(a, 3), Item.Type.EQUIP);
        if (a.size() > 4) {
            return WvsContext.inventoryOperation(InventoryOperation.Move, (short) num(a, 1), (short) num(a, 2), item, (byte) num(a, 4));
        }
        return WvsContext.inventoryOperation(flag(a, 0), false, InventoryOperation.Move, (short) num(a, 1), (short) num(a, 2), 0, item);
    }

    private static Npc npcWithId(int objectId) {
        Npc npc = new Npc(0);
        npc.setObjectId(objectId);
        return npc;
    }

    private static Npc npc(List<Object> a) {
        Npc npc = new Npc(num(a, 1));
        npc.setObjectId(num(a, 0));
        npc.setPosition(new Position(num(a, 2), num(a, 3)));
        npc.setFh(num(a, 4));
        npc.setRx0(num(a, 5));
        npc.setRx1(num(a, 6));
        npc.setFlip(flag(a, 7));
        return npc;
    }

    /** A character whose next stat change point is the given one. */
    private static Char atStatChangePoint(int point) {
        Char chr = mock(Char.class);
        when(chr.nextStatChangePoint()).thenReturn((byte) point);
        return chr;
    }

    /** Stat, n, r, t, then optionally the stat change point a moving stat carries. */
    private static OutPacket tempStatSet(List<Object> a) {
        TemporaryStatManager tsm = new TemporaryStatManager(atStatChangePoint(a.size() > 4 ? num(a, 4) : 0));
        tsm.putCharacterStatValue(CharacterTemporaryStat.valueOf(str(a, 0)), new Option(num(a, 1), num(a, 2), num(a, 3)), true);
        return WvsContext.temporaryStatSet(tsm);
    }

    private static OutPacket statChangedAtPoint(List<Object> a) {
        Map<Stat, Object> stats = new EnumMap<>(Stat.class);
        for (int i = 2; i + 1 < a.size(); i += 2) {
            Stat stat = Stat.valueOf(str(a, i));
            stats.put(stat, switch (stat) {
                case str, dex, inte, luk, ap -> (short) num(a, i + 1);
                default -> num(a, i + 1);
            });
        }
        return WvsContext.statChanged(new Char(), stats, flag(a, 0), (byte) num(a, 1));
    }

    private static final CharacterTemporaryStat[] HELD_BEFORE = {CharacterTemporaryStat.RabbitStack,
            CharacterTemporaryStat.Translucence, CharacterTemporaryStat.Stun, CharacterTemporaryStat.Weakness};

    /** The first argument is how many other stats the character still holds; the rest are the removed ones. */
    private static OutPacket tempStatReset(List<Object> a) {
        return tempStatReset(a, 0);
    }

    private static OutPacket tempStatReset(List<Object> a, int statChangePoint) {
        TemporaryStatManager tsm = new TemporaryStatManager(atStatChangePoint(statChangePoint));
        for (int i = 1; i < a.size(); i++) {
            tsm.getRemovedStats().put(CharacterTemporaryStat.valueOf(str(a, i)), new ArrayList<>(List.of(new Option())));
        }
        for (int i = 0; i < num(a, 0); i++) {
            tsm.getCurrentStats().put(HELD_BEFORE[i], new ArrayList<>(List.of(new Option())));
        }
        return WvsContext.temporaryStatReset(tsm, false);
    }

    private static OutPacket remoteReset(List<Object> a) {
        Map<CharacterTemporaryStat, List<Option>> removed = new EnumMap<>(CharacterTemporaryStat.class);
        for (int i = 1; i < a.size(); i++) {
            removed.put(CharacterTemporaryStat.valueOf(str(a, i)), List.of());
        }
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(tsm.getRemovedStats()).thenReturn(removed);
        return UserRemote.resetTemporaryStat(num(a, 0), tsm);
    }

    private static Quest startedQuest(int key, String value) {
        Quest quest = new Quest(key, QuestStatus.Started);
        quest.setQrValue(value);
        return quest;
    }

    private static ExpIncreaseInfo expGain(boolean lastHit, int exp) {
        ExpIncreaseInfo info = new ExpIncreaseInfo();
        info.setLastHit(lastHit);
        info.setIncEXP(exp);
        return info;
    }

    private static int num(List<Object> a, int i) {
        return (Integer) a.get(i);
    }

    private static String str(List<Object> a, int i) {
        return (String) a.get(i);
    }

    private static boolean flag(List<Object> a, int i) {
        return (Boolean) a.get(i);
    }
}
