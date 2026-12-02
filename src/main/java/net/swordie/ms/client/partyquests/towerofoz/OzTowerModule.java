package net.swordie.ms.client.partyquests.towerofoz;

import net.swordie.ms.client.character.union.ArtifactMissionService;

import net.swordie.ms.Server;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.minigames.EagleHunt;
import net.swordie.ms.client.party.Party;
import net.swordie.ms.client.rankings.RankingModule;
import net.swordie.ms.client.rankings.RankingResult;
import net.swordie.ms.client.rankings.RankingType;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.CUIHandler;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.World;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;

import net.swordie.ms.util.ResetClock;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Created on 04/07/2021.
 *
 * @author Asura
 */
public class OzTowerModule {

    /** The Tower of Oz area: the lobby and every floor. */
    public static boolean isOzArea(int fieldId) {
        return fieldId == OzConstants.OZ_LOBBY || FieldConstants.isTowerOfOzField(fieldId);
    }

    /** Leaving the tower for another map ends its timer window, as GMS's state 3 does at the end of a run. */
    public static void onFieldLeave(Char chr, int fromFieldId, int toFieldId) {
        if (isOzArea(fromFieldId) && !isOzArea(toFieldId)) {
            chr.write(CUIHandler.towerOfOzEnd());
        } else if (chr.getInstance() != null && FieldConstants.isTowerOfOzField(fromFieldId)
                && FieldConstants.isTowerOfOzField(toFieldId) && getFloorByFieldId(fromFieldId) != getFloorByFieldId(toFieldId)) {
            chr.write(runClock(chr.getInstance(), true));
            endFloorTimer(chr);
        }
    }

    private static final DateTimeFormatter FLOOR_KILLS_DATE = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

    /**
     * A floor's start, before its event/start: the kill record (42101) goes back to 0 and takes the start time, each
     * sent only when it changes, then the floor timer record (42029) starts.
     */
    public static void startFloor(Char chr) {
        var kills = record(chr, QuestConstants.TOWER_OF_OZ_FLOOR_KILLS);
        String start = kills.getProperty("dt");
        if (kills.getIntProperty("kc") != 0) {
            writeFloorKills(chr, 0, start);
        }
        String now = ResetClock.wallTime(System.currentTimeMillis()).format(FLOOR_KILLS_DATE);
        if (!now.equals(start)) {
            writeFloorKills(chr, 0, now);
        }
        writeFloorTimer(chr, OzConstants.FLOOR_TIMER_START_MS);
    }

    /** A kill on a counting floor, also after it is cleared: the kill record (42101) counts it as the floor does. */
    public static void recordFloorKill(Char chr, int count) {
        var kills = record(chr, QuestConstants.TOWER_OF_OZ_FLOOR_KILLS);
        writeFloorKills(chr, kills.getIntProperty("kc") + count, kills.getProperty("dt"));
    }

    private static void writeFloorKills(Char chr, int kills, String start) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_FLOOR_KILLS);
        var values = new LinkedHashMap<String, String>();
        values.put("kc", String.valueOf(kills));
        for (String key : List.of("isClear", "kc2", "kc3", "kc4")) {
            values.put(key, String.valueOf(q.getIntProperty(key)));
        }
        values.put("dt", start == null ? "" : start);
        q.replaceProperties(values);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    private static void writeFloorTimer(Char chr, int timeMS) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_FLOOR_TIMER);
        var values = new LinkedHashMap<String, String>();
        values.put("type", String.valueOf(OzConstants.FLOOR_TIMER_TYPE));
        values.put("time", String.valueOf(timeMS));
        q.replaceProperties(values);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** GMS ends a started floor timer with a type-0 TIMER_INFO and the record at 0; a rest floor has none to end. */
    public static void endFloorTimer(Char chr) {
        if (record(chr, QuestConstants.TOWER_OF_OZ_FLOOR_TIMER).getIntProperty("time") == 0) {
            return;
        }
        chr.write(CUIHandler.towerOfOzFloorTimerEnd());
        writeFloorTimer(chr, 0);
    }

    /**
     * The run's clock on entering a floor. A rest floor stops it at its whole seconds, which become the run's new
     * full time, and shows them as a window that does not count.
     */
    public static void sendFloorClock(Char chr, Instance instance) {
        if (FieldConstants.isTowerOfOzRestField(chr.getFieldID())) {
            int seconds = (int) (instance.getRemainingTime() / 1000);
            instance.pauseTimerAt(seconds);
            instance.addProperty(OzConstants.MAX_TIME, seconds);
            chr.write(CUIHandler.towerOfOzEnd());
            updateOzTimer(chr);
            chr.write(CUIHandler.towerOfOzIdle(seconds * 1000));
        } else {
            chr.write(runClock(instance, instance.isTimerPaused()));
        }
    }

    /**
     * USER_TIMER_REQ, which the client sends every second while the window counts down and once when it builds the
     * window; a rest floor answers its stopped clock as idle, as GMS does on floor 15.
     */
    public static void answerTimerRequest(Char chr) {
        int fieldId = chr.getFieldID();
        Instance instance = chr.getInstance();
        if (fieldId == OzConstants.OZ_LOBBY) {
            updateOzTimer(chr);
        } else if (instance != null && FieldConstants.isTowerOfOzRestField(fieldId)) {
            chr.write(CUIHandler.towerOfOzIdle(maxSeconds(instance) * 1000));
        } else if (instance != null && FieldConstants.isTowerOfOzField(fieldId)) {
            chr.write(runClock(instance, instance.isTimerPaused()));
        }
    }

    /** The run's clock to everyone in it, after its time changed. */
    public static void broadcastRunClock(Instance instance) {
        instance.broadcast(runClock(instance, instance.isTimerPaused()));
    }

    /** 14F FPS room entry, before the direction lock (GMS): the mission record emptied and the room's own clock. */
    public static void startFpsClock(Char chr) {
        Instance instance = chr.getInstance();
        if (instance == null) {
            return;
        }
        chr.getScriptManager().setQRValue(EagleHunt.MISSION_QR, "");
        if (!(instance.getProperty(OzConstants.F14_STAGE_END) instanceof Long)) {
            long limit = TimeUnit.SECONDS.toMillis(chr.getField().getInfo().getTimeLimit());
            instance.addProperty(OzConstants.F14_STAGE_END, System.currentTimeMillis() + limit);
            instance.addProperty(OzConstants.F14_MISSES, 0);
        }
        chr.write(FieldPacket.clock(ClockPacket.secondsClock(fpsSecondsLeft(instance))));
    }

    /** 14F FPS room after the direction lock (GMS): the start effect, Alicia's message and the exit marker. */
    public static void showFpsStart(Char chr) {
        chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(OzConstants.F14_START_EFFECT, 0)));
        chr.write(FieldPacket.fieldEffect(FieldEffect.floatingUI(OzConstants.F14_MSG_EFFECT, OzConstants.F14_MSG_UI, true)));
        chr.write(FieldPacket.fieldEffect(FieldEffect.floatingUI(OzConstants.F14_EXIT_EFFECT, OzConstants.F14_EXIT_UI, true)));
    }

    /**
     * A 14F shot that hit no bat hits the barrier (GMS): a light shake and Alicia's warning; from the fourth miss on,
     * the room's clock and the run's clock both lose time.
     */
    public static void onFpsMiss(Char chr) {
        Instance instance = chr.getInstance();
        Field field = chr.getField();
        if (instance == null || field.getId() != OzConstants.F14_FPS_FIELD || hasClearedThisFloor(instance, field.getId())) {
            return;
        }
        int misses = (instance.getProperty(OzConstants.F14_MISSES) instanceof Integer n ? n : 0) + 1;
        instance.addProperty(OzConstants.F14_MISSES, misses);
        boolean damaged = misses > OzConstants.F14_FREE_MISSES;
        if (damaged) {
            instance.cutRemainingTime(TimeUnit.SECONDS.toMillis(OzConstants.F14_MISS_TOWER_PENALTY_S));
            broadcastRunClock(instance);
            long end = instance.getProperty(OzConstants.F14_STAGE_END) instanceof Long e ? e : System.currentTimeMillis();
            instance.addProperty(OzConstants.F14_STAGE_END, end - TimeUnit.SECONDS.toMillis(OzConstants.F14_MISS_STAGE_PENALTY_S));
            field.broadcastPacket(FieldPacket.clock(ClockPacket.secondsClock(fpsSecondsLeft(instance))));
        }
        field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.tremble(false, OzConstants.F14_TREMBLE_DELAY_MS)));
        chr.getScriptManager().setQRValue(QuestConstants.TOWER_OF_OZ_MISSED_SHOTS, OzConstants.F14_MISS_KEY, String.valueOf(misses));
        String line;
        String notice;
        if (damaged) {
            int cut = (misses - OzConstants.F14_FREE_MISSES) * OzConstants.F14_MISS_TOWER_PENALTY_S;
            int left = (int) (Math.max(0L, instance.getRemainingTime()) / 1000);
            line = String.format(OzConstants.F14_DAMAGE_LINE, OzConstants.F14_MISS_STAGE_PENALTY_S, OzConstants.F14_MISS_TOWER_PENALTY_S);
            notice = String.format(OzConstants.F14_DAMAGE_NOTICE, misses, cut, left);
        } else {
            line = OzConstants.F14_MISS_LINE;
            notice = String.format(OzConstants.F14_MISS_NOTICE, misses, OzConstants.F14_FREE_MISSES);
        }
        field.broadcastPacket(UserPacket.scriptProgressMessage(line));
        field.broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia, notice, OzConstants.EVENT_NOTICE_MS));
    }

    private static int fpsSecondsLeft(Instance instance) {
        long end = instance.getProperty(OzConstants.F14_STAGE_END) instanceof Long e ? e : System.currentTimeMillis();
        return (int) Math.max(0, Math.ceil((end - System.currentTimeMillis()) / 1000.0));
    }

    private static int maxSeconds(Instance instance) {
        return instance.getProperty(OzConstants.MAX_TIME) instanceof Integer max ? max : OzConstants.START_TIME;
    }

    private static OutPacket runClock(Instance instance, boolean paused) {
        return CUIHandler.towerOfOzUpdate(paused, (int) instance.getRemainingTime(), maxSeconds(instance) * 1000);
    }

    /**
     * GMS's lobby entry: direction mode off, on with the UI shown and no skip key, a cleared blind, the scene end and
     * off again. No skill bar reset, stand-alone mode or skip window, which the script scene lock would add.
     */
    public static List<OutPacket> lobbyEntryPackets() {
        return List.of(
                UserLocal.setInGameDirectionMode(false, true, false),
                UserLocal.inGameDirectionMode(new InGameDirectionMode(true, false, false, true, "")),
                FieldPacket.fieldEffect(FieldEffect.blind(0, 0, 0, 0, 0, 0)),
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneEnd()),
                UserLocal.setInGameDirectionMode(false, true, false));
    }

    public static void enterLobby(Char chr) {
        lobbyEntryPackets().forEach(chr::write);
        updateOzTimer(chr);
        endFloorTimer(chr);
        giveOzRewards(chr);
    }

    /**
     * The client only drops its timer windows when the UI goes into direction mode, and only rebuilds the Oz one on a
     * 992 map when it comes out, so a mode on/off pair after SET_FIELD of the new map takes the window away.
     */
    public static void onFieldEntered(Char chr, int fromFieldId, int toFieldId) {
        if (isOzArea(fromFieldId) && !isOzArea(toFieldId)) {
            chr.write(UserLocal.setInGameDirectionMode(true, false, false));
            chr.write(UserLocal.setInGameDirectionMode(false, false, false));
        }
        if (getFloorOfMainField(toFieldId) == OzKingSlimes.FLOOR && chr.getInstance() != null) {
            OzKingSlimes.start(chr.getInstance(), chr.getField());
        }
    }

    private static final CharDao chrDao = (CharDao) SworDaoFactory.getByClass(Char.class);

    /**
     * A Tower of Oz record (42000-42003). These are quest records only, with no quest in Quest.wz, so they are made
     * here when missing instead of going through the quest data.
     */
    public static net.swordie.ms.client.character.quest.Quest record(Char chr, int recordId) {
        var qm = chr.getQuestManager();
        var q = qm.getQuestById(recordId);
        if (q == null) {
            q = net.swordie.ms.loaders.QuestData.createQuestFromId(recordId);
            var existing = qm.getQuests().putIfAbsent(recordId, q);
            if (existing != null) {
                q = existing;
            }
        }
        return q;
    }

    // Helper Method
    public static int getFloorByFieldId(int fieldId) {
        return (fieldId % 100_000) / OzConstants.FLOOR_FIELD_STEP;
    }

    /** a floor's kill counter line, "Slimes: 1/300" (GMS SCRIPT_PROGRESS_MESSAGE) */
    public static String counterLine(String counter, int count, int goal) {
        return String.format("%s: %d/%d", counter, count, goal);
    }

    public static int getFieldByFloor(int floor) {
        return OzConstants.OZ_LOBBY + floor * OzConstants.FLOOR_FIELD_STEP;
    }

    /** the floor whose main map this is, else 0 (the lobby, sub-maps, other fields) */
    public static int getFloorOfMainField(int fieldId) {
        int floor = getFloorByFieldId(fieldId);
        return floor > 0 && getFieldByFloor(floor) == fieldId ? floor : 0;
    }

    public static void clearStage(Instance instance, Char chr) {
        clearStage(instance, chr, true);
    }

    public static void clearStage(Instance instance, Char chr, boolean clearEffect) {
        var fieldId = chr.getFieldID();
        var curFloor = getFloorByFieldId(fieldId);

        if (!hasClearedThisFloor(instance, fieldId)) {
            ArtifactMissionService.onFloorCleared(chr, true, curFloor);
            instance.addProperty(OzConstants.UNLOCKED_FLOOR, curFloor + 1); // Unlocked next stage
            clearKillAndDamageInfo(instance);
            if (clearEffect) {
                instance.broadcast(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("monsterPark/clearF", 0))); // broadcast 'clear' effect
            }
        }
    }

    public static void clearKillAndDamageInfo(Instance instance) {
        instance.addProperty(OzConstants.DAMAGE_DEALT, 0L); // reset dmg dealt
        instance.addProperty(OzConstants.KILL_COUNT, 0); // reset kill count
    }

    public static boolean hasClearedThisFloor(Instance instance, int fieldId) {
        var unlockedFloor = (int) instance.getProperty(OzConstants.UNLOCKED_FLOOR);
        var curFloor = getFloorByFieldId(fieldId);
        return unlockedFloor > curFloor;
    }

    public static void saveOzInfoOntoQR(Instance instance, int chrId) {
        // online in the world the run was in (it may not be Bera)
        World world = Server.getInstance().getWorldById(instance.getWorldId());
        var chr = world == null ? null : world.getCharByID(chrId);
        var isOnline = chr != null;
        if (!isOnline) {
            chr = chrDao.getById(chrId); // if char is offline. extract from db and save once quest values have been set
        }

        if (chr == null) {
            return;
        }

        var qOzClears = record(chr, QuestConstants.TOWER_OF_OZ_DAILY_CLEARS);
        var qOzRewards = record(chr, QuestConstants.TOWER_OF_OZ_REWARD);

        var floorReached = (int) instance.getProperty(OzConstants.CURRENT_FLOOR);
        var duration = (int) (instance.getTotalInstanceDuration() / 1000);
        var ozPoints = OzConstants.getOzPointsByFloor(floorReached, chr.getTotalStat(BaseStat.ozBoostR));
        var exp = OzConstants.getExpByFloor(floorReached);
        var rewardItemId = OzConstants.getRewardItemByFloor(floorReached);
        var rewardItemQuantity = 1;

        qOzClears.setProperty("tf", qOzClears.getIntProperty("tf") + floorReached);

        qOzRewards.setProperty("f", floorReached);
        qOzRewards.setProperty("t", duration);
        qOzRewards.setProperty("points", ozPoints);
        qOzRewards.setProperty("exp", exp);
        qOzRewards.setProperty("reward", rewardItemId);
        qOzRewards.setProperty("reward_q", rewardItemQuantity);

        if (!isOnline) {
            chrDao.saveOrUpdate(chr);
        }
    }

    public static void saveOzRanking(Instance instance) {
        var names = instance.getChars().stream().map(Char::getName).collect(Collectors.toList());
        var floorReached = (int) instance.getProperty(OzConstants.CURRENT_FLOOR);
        var duration = (int) (instance.getTotalInstanceDuration() / 1000);
        var display = new ArrayList<String>();
        display.add("Floor: " + floorReached);
        display.addAll(names);
        RankingModule.add(new RankingResult(RankingType.Oz, floorReached, duration, display));
    }

    // Give Oz Rewards and show UI if the Quest properties are filled (AKA someone finished Oz and has yet to collect their rewards)
    public static void giveOzRewards(Char chr) {
        var qOzRewards = record(chr, QuestConstants.TOWER_OF_OZ_REWARD);

        // is quest is empty. Nothing to reward -> do not show UI
        if (!qOzRewards.hasProperty("f")) {
            return;
        }

        // Get Info from QR
        var floorReached = qOzRewards.getIntProperty("f");
        var duration = qOzRewards.getIntProperty("t");
        var ozPoints = qOzRewards.getIntProperty("points");
        var exp = qOzRewards.getIntProperty("exp");
        var rewardItemId = qOzRewards.getIntProperty("reward");
        var rewardItemQuantity = qOzRewards.getIntProperty("reward_q");

        if (!chr.canHold(rewardItemId, rewardItemQuantity)) {
            chr.chatMessage("Your Oz rewards are waiting for you. Make some room in your inventory and reenter the map.");
            return;
        }

        // Add Reward Item
        chr.addItemToInventory(rewardItemId, rewardItemQuantity);

        // Add Oz Points
        var qOzPoints = record(chr, QuestConstants.OZ_POINTS);
        qOzPoints.setProperty("point", qOzPoints.getIntProperty("point") + ozPoints);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(qOzPoints)));

        // clear properties -> rewards have been given.
        qOzRewards.resetRecord("");

        chr.write(WvsContext.towerResultUIOpen(floorReached, duration, ozPoints, exp, rewardItemId, rewardItemQuantity));
    }

    public static int getTimeByInstance(Char partyLeader, Party party) {
        return (int) party.getPartyMembersInField(partyLeader).stream().mapToInt(OzTowerModule::getTimeByChr).average().orElse(OzConstants.START_TIME);
    }

    public static int getTimeByChr(Char chr) {
        var time = OzConstants.START_TIME;

        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        q.convertQRValueToProperties();
        var properties = q.getProperties();
        for (var entry : properties.entrySet()) {
            var key = entry.getKey();

            if (!key.startsWith("slot")) {
                continue;
            }

            var value = Integer.parseInt(entry.getValue());

            if (value > 0) {
                var ozPill = OzPillType.getByVal(value);
                if (ozPill == null) {
                    continue;
                }

                time += ozPill.getTimeExtension();
            }
        }

        return time;
    }

    public static void clearPillsForInstance(Instance instance) {
        instance.getChars().forEach(OzTowerModule::clearPillsForChr);
    }

    public static void clearPillsForChr(Char chr) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        q.convertQRValueToProperties();
        var properties = q.getProperties();
        for (var entry : properties.entrySet()) {
            var key = entry.getKey();
            var value = entry.getValue();

            if (Integer.parseInt(value) >= 0) {
                q.setProperty(key, 0);
            }
        }
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /**
     * Use pill slot and return if success.
     *
     * @param chr
     * @param itemId
     * @return
     */
    public static boolean usePill(Char chr, int itemId) {
        if (chr.getInstance() != null || chr.getFieldID() != OzConstants.OZ_LOBBY) {
            return false;
        }

        var freePillSlots = getFreePillSlots(chr);
        if (freePillSlots <= 0) {
            return false;
        }

        var ozPill = OzConstants.PILLS.getOrDefault(itemId, null);
        if (ozPill == null) {
            return false;
        }

        var key = getFirstFreePillSlot(chr);
        if (key.equals("")) {
            return false;
        }

        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);

        q.setProperty(key, ozPill.getVal());
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));

        updateOzTimer(chr);
        return true;
    }

    /** The Tower of Oz timer window outside a run: the time the next run gets, pills included. */
    public static void updateOzTimer(Char chr) {
        chr.write(CUIHandler.towerOfOzIdle(getTimeByChr(chr) * 1000));
    }

    /**
     * Returns the amount of unlocked pill slots for the character.
     *
     * @param chr
     * @return
     */
    public static int getUnlockedPillSlots(Char chr) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        q.convertQRValueToProperties();
        var properties = q.getProperties();
        return (int) properties.entrySet().stream().filter(entry -> entry.getKey().startsWith("slot") && !entry.getValue().equals("-1")).count();
    }

    public static int getFreePillSlots(Char chr) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        q.convertQRValueToProperties();
        var properties = q.getProperties();
        return (int) properties.entrySet().stream().filter(entry -> entry.getKey().startsWith("slot") && entry.getValue().equals("0")).count();
    }

    private static String getFirstFreePillSlot(Char chr) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        for (var i = 1; i <= OzConstants.MAX_PILL_SLOTS; i++) {
            var key = "slot" + i;

            if (q.hasProperty(key)) {
                var val = q.getIntProperty(key);
                if (val == 0) {
                    return key;
                }
            }
        }
        return "";
    }

    public static int getNextUnlockPillSlot(Char chr) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        for (var i = 1; i <= OzConstants.MAX_PILL_SLOTS; i++) {
            var key = "slot" + i;

            if (!q.hasProperty(key)) {
                return i;
            }
            var val = q.getIntProperty(key);

            if (val == -1) {
                return i;
            }
        }
        return -1;
    }

    public static void unlockPillSlot(Char chr, int slotNumber) {
        var q = record(chr, QuestConstants.TOWER_OF_OZ_PILL_SLOT);
        q.setProperty("slot"+slotNumber, 0);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    public static void increaseOzPoints(Char chr, int inc) {
        deductOzPoints(chr, -inc);
    }

    public static void deductOzPoints(Char chr, int deductable) {
        var q = record(chr, QuestConstants.OZ_POINTS);
        var curOzPoints = q.getIntProperty("point");
        q.setProperty("point", curOzPoints - deductable);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    public static int getOzPoints(Char chr) {
        var q = record(chr, QuestConstants.OZ_POINTS);
        return q.getIntProperty("point");
    }

    public static int getCompletedFloors(Char chr) {
        var qOzClears = record(chr, QuestConstants.TOWER_OF_OZ_DAILY_CLEARS);
        return Math.min(200, qOzClears.getIntProperty("tf"));
    }

    // F2
    public static void showSealBreakerCard(Instance instance, String colour, String displayColour, int number) {
        instance.broadcast(UserPacket.effect(Effect.avatarOriented("Effect/OnUserEff.img/aquarisTower/cardChange/" + displayColour)));
        instance.broadcast(UserPacket.effect(Effect.avatarOrientedRepeat("Effect/OnUserEff.img/aquarisTower/card/" + colour + "/" + number, 0, 1)));

        var msg = "Card Obtained: ";
        switch (displayColour) {
            case "v":
                msg += "Violet";
                break;
            case "r":
                msg += "Red " + number;
                break;
            case "g":
                msg += "Green " + number;
                break;
            case "b":
                msg += "Blue " + number;
                break;
            case "y":
                msg += "Yellow " + number;
                break;
        }

        instance.chatMessage(msg);
    }

    public static void hideSealBreakerCard(Instance instance) {
        instance.broadcast(UserPacket.effect(Effect.avatarOriented("Effect/OnUserEff.img/aquarisTower/success")));
        instance.broadcast(UserPacket.effect(Effect.avatarOrientedRepeat("", 0, 1)));
    }

    public synchronized static void randomiseSeals(Char chr) {
        var instance = chr.getInstance();
        if (instance == null || instance.hasProperty("F6_Inited")) {
            return;
        }
        instance.addProperty("F6_Inited", true);

        var reactors = chr.getField().getReactors();
        for (var reactor : reactors) {
            if (reactor.getTemplateId() >= 9260004 && reactor.getTemplateId() <= 9260007) { // hardcode-ok
                reactor.setState((byte) Util.getRandomInclUpperBound(0, 6));
                instance.broadcast(ReactorPool.reactorChangeState(reactor, (short) 0, (byte) 0));
            }
        }

    }

    // F33
    public synchronized static void randomisePointers(Char chr) {
        var instance = chr.getInstance();
        if (instance == null || instance.hasProperty("F33_Inited")) {
            return;
        }
        instance.addProperty("F33_Inited", true);

        var reactors = chr.getField().getReactors();
        for (var reactor : reactors) {
            if (reactor.getTemplateId() == OzConstants.DIRECTION_SIGN) {
                // 0 = Left
                // 1 = Up
                // 2 = Right
                // 3 = Down
                reactor.setState((byte) Util.getRandom(0, 4));
                instance.broadcast(ReactorPool.reactorChangeState(reactor, (short) 0, (byte) 0));
            }
        }
    }

    // F36
    public static void displayF36Pattern(Instance instance, String pattern) {
        List<Tuple<String, String>> mobs = new ArrayList<>();
        for (var c : pattern.toCharArray()) {
            switch (c) {
                case '1':
                    mobs.add(new Tuple<>("Mushroom", "Map/Effect2.img/aquaris/36F_1"));
                    break;
                case '2':
                    mobs.add(new Tuple<>("Snail", "Map/Effect2.img/aquaris/36F_2"));
                    break;
                case '3':
                    mobs.add(new Tuple<>("Pig", "Map/Effect2.img/aquaris/36F_3"));
                    break;
                case '4':
                    mobs.add(new Tuple<>("Slime", "Map/Effect2.img/aquaris/36F_4"));
                    break;
            }
        }

        var delay = 0; // ms
        var show_duration = 1000;
        for (var t : mobs) {
            var mob = t.getLeft();
            var pic = t.getRight();
            EventManager.addEvent(() -> {
                instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Secreta, mob, show_duration));
                instance.broadcast(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(pic, 0)));
            }, delay, TimeUnit.MILLISECONDS);

            delay += show_duration + 500;
        }
    }

    // F38
    public static int selectRandomF38Mob(Instance instance) {
        var mobList = new ArrayList<Tuple<Integer, String>>() {{
            add(new Tuple<>(OzConstants.PEACH_MONKEY, "Map/Effect2.img/aquaris/38F_1"));
            add(new Tuple<>(OzConstants.GRIZZLY, "Map/Effect2.img/aquaris/38F_2"));
            add(new Tuple<>(OzConstants.PANDA, "Map/Effect2.img/aquaris/38F_3"));
        }};

        var randMob = Util.getRandomFromCollection(mobList);

        instance.broadcast(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(randMob.getRight(), 0)));

        return randMob.getLeft();
    }
}
