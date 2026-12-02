package net.swordie.ms.world.field.instance.instancehelper.pq;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.minigames.EagleHunt;
import net.swordie.ms.client.partyquests.towerofoz.OzTowerModule;
import net.swordie.ms.connection.packet.ReactorPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.OzConstants;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.drop.DropInfo;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.HeroicRules;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.instance.Instance;

import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Created on 03/07/2021.
 *
 * @author Asura
 */
public class TowerOfOzInstanceHelper extends PartyQuestInstanceHelper {
    private static final org.apache.logging.log4j.Logger log =
            org.apache.logging.log4j.LogManager.getLogger(TowerOfOzInstanceHelper.class);
    private static final int TURTLE_EGG_DROPS = 7;
    private static final int TURTLE_EGG_CHANCE = 4000;
    private static final int TURTLE_EGG_MIN = 2;
    private static final int TURTLE_EGG_MAX = 4;
    private static final int BALANCE_SHIFT_PROP = 5;
    private static final int DARK_ENERGY_NOTICE_MS = 2000;
    private static final int WRONG_MONSTER_NOTICE_MS = 1000;
    private static final Rect F42_HARP_ZONE = new Rect(1081, -628, 2510, -35);
    private static final Rect F42_DUAL_BEETLE_ZONE = new Rect(-171, -388, 338, -88);
    private static final Rect F42_BEETLE_ZONE = new Rect(-768, 450, 2041, 452);
    // the monsters a floor counts: name (also the "done" property) and the kill count property
    private static final Map<Integer, Tuple<String, String>> F37_COUNTED = Map.of(
            OzConstants.MEERKAT, new Tuple<>("Meerkat", OzConstants.F37_MEERKAT_KILLS),
            OzConstants.KIYO, new Tuple<>("Kiyo", OzConstants.F37_KIYO_KILLS),
            OzConstants.SAND_RAT, new Tuple<>("Sand Rat", OzConstants.F37_SAND_RAT_KILLS),
            OzConstants.SCORPION, new Tuple<>("Scorpion", OzConstants.F37_SCORPION_KILLS));
    private static final Map<Integer, Tuple<String, String>> F42_COUNTED = Map.of(
            OzConstants.BEETLE, new Tuple<>("Beetle", OzConstants.F42_BEETLE_KILLS),
            OzConstants.DUAL_BEETLE, new Tuple<>("Dual Beetle", OzConstants.F42_DUAL_BEETLE_KILLS),
            OzConstants.HARP, new Tuple<>("Harp", OzConstants.F42_HARP_KILLS),
            OzConstants.BLOOD_HARP, new Tuple<>("Blood Harp", OzConstants.F42_BLOOD_HARP_KILLS));

    /** A kill of one of the floor's counted monsters, up to the floor's number; the floor hears the count. */
    private static void countFloorKill(Instance instance, int templateId, Map<Integer, Tuple<String, String>> counted,
                                       int required) {
        Tuple<String, String> mob = counted.get(templateId);
        if (mob == null || instance.hasProperty(mob.getLeft())) {
            return;
        }
        int killCount = (int) instance.getProperty(mob.getRight()) + 1;
        instance.addProperty(mob.getRight(), killCount);
        instance.broadcast(UserPacket.scriptProgressMessage(
                String.format("%s killed: %d/%d", mob.getLeft(), killCount, required)));
        if (killCount >= required) {
            instance.addProperty(mob.getLeft(), true);
        }
    }

    @Override
    public void onMobDamaged(Char attacker, Mob mob, long damage, long oldHp, long newHp) {

        var field = mob.getField();
        var fieldId = field.getId();
        var templateId = mob.getTemplateId();
        var instance = attacker.getInstance();

        if (fieldId == OzConstants.F14_FPS_FIELD) {
            onFpsMobDamaged(attacker, field, instance, newHp);
            return;
        }
        boolean killed = newHp <= 0;
        switch (OzTowerModule.getFloorOfMainField(fieldId)) {
            case 1 -> onSlimeFloorHit(attacker, instance, fieldId, templateId, killed);
            case 2 -> {
                if (killed) {
                    dropItem(field, mob, OzConstants.F2_CARD_BREAKER_ITEM_ID);
                }
            }
            case 3 -> {
                if (killed) {
                    dropTurtleEggs(field, mob, templateId);
                }
            }
            case 4 -> {
                if (killed) {
                    onBalanceFloorKill(attacker, instance, fieldId);
                }
            }
            case 6 -> {
                if (killed) {
                    onKingSlimeFloorKill(attacker, instance, fieldId, templateId);
                }
            }
            case 8 -> {
                if (killed) {
                    countKill(instance, attacker, fieldId, OzConstants.F8_COUNTER, OzConstants.F8_KILL_COUNT);
                }
            }
            case 10 -> {
                if (killed && templateId == OzConstants.GIANT_SPIDER_TEMPLATE_ID) {
                    OzTowerModule.clearStage(instance, attacker);
                }
            }
            case 11 -> {
                if (killed) {
                    countKill(instance, attacker, fieldId, OzConstants.F11_COUNTER, OzConstants.F11_KILL_COUNT);
                }
            }
            case 13 -> {
                // Upon clearing this stage with meteors. Stop the meteor rain
                if (killed && countKill(instance, attacker, fieldId, OzConstants.F13_COUNTER, OzConstants.F13_KILL_COUNT)) {
                    attacker.getScriptManager().stopFieldEvents();
                }
            }
            case 16 -> {
                if (killed) {
                    countKill(instance, attacker, fieldId, OzConstants.F16_COUNTER, OzConstants.F16_KILL_COUNT);
                }
            }
            case 20 -> {
                if (killed && templateId == OzConstants.TIN_WOODMAN) {
                    OzTowerModule.clearStage(instance, attacker);
                }
            }
            case 21 -> {
                if (killed) {
                    onFoxFloorKill(attacker, field, instance, templateId);
                }
            }
            case 26 -> {
                if (killed) {
                    dropItem(field, mob, OzConstants.ORANGE_SLIME_LIQUID);
                    countKill(instance, attacker, fieldId, OzConstants.F26_KILL_COUNT);
                }
            }
            case 28 -> {
                if (killed) {
                    onBellamoaFloorKill(attacker, instance, fieldId, templateId);
                }
            }
            case 29 -> {
                if (killed) {
                    dropItem(field, mob, OzConstants.RED_SAND_POWDER);
                }
            }
            case 30 -> {
                if (killed && templateId == OzConstants.COWARDLY_LION) {
                    OzTowerModule.clearStage(instance, attacker);
                }
            }
            case 31 -> {
                if (killed && (templateId == OzConstants.BLUE_INSECTIVORE_SLIME || templateId == OzConstants.YELLOW_INSECTIVORE_SLIME)
                        && !countKill(instance, attacker, fieldId, OzConstants.F31_KILL_COUNT)
                        && Util.succeedProp(OzConstants.FAIRY_SPAWN_PROP)) {
                    for (var pos : OzConstants.FAIRY_SPAWN_POS_LIST) {
                        field.spawnMob(OzConstants.FAIRY, pos.getX(), pos.getY(), false, OzConstants.FAIRY_HP);
                    }
                }
            }
            case 34 -> {
                if (killed) {
                    dropItem(field, mob, templateId == OzConstants.PURPLE_CURLY_COW ? OzConstants.PURPLE_LEATHER : OzConstants.YELLOW_LEATHER);
                }
            }
            case 37 -> {
                if (killed && !OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
                    onDesertFloorKill(attacker, field, mob, instance, templateId);
                }
            }
            case 38 -> {
                if (killed) {
                    onDarknessFloorKill(attacker, instance, fieldId, templateId);
                }
            }
            case 40 -> {
                if (killed && templateId == OzConstants.SCARECROW) {
                    OzTowerModule.clearStage(instance, attacker);
                }
            }
            case 42 -> {
                if (killed && !OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
                    onBeetleFloorKill(attacker, field, mob, instance, templateId);
                }
            }
            case 46 -> {
                if (killed) {
                    countKill(instance, attacker, fieldId, OzConstants.F46_KILL_COUNT);
                }
            }
            case 50 -> {
                if (killed && templateId == OzConstants.DOROTHY) {
                    if (HeroicRules.type(attacker).isHeroic()) {
                        OzTowerModule.clearStage(instance, attacker);
                    }

                    // Upon clearing this stage with meteors. Stop the meteor rain
                    attacker.getScriptManager().stopFieldEvents();
                }
            }
            default -> {
            }
        }
    }

    private static void dropItem(Field field, Mob mob, int itemId) {
        var drop = new Drop(-1, ItemData.getItemDeepCopy(itemId));
        field.drop(drop, mob.getPosition(), mob.getPosition(), true);
    }

    /**
     * One more kill toward the floor's count; the floor hears it until it is cleared, and reaching the count clears it.
     *
     * @return whether this kill reached the count
     */
    private static boolean countKill(Instance instance, Char attacker, int fieldId, int required) {
        return countKill(instance, attacker, fieldId, OzConstants.KILLS_COUNTER, required, false);
    }

    /**
     * as above, with the floor's own counter name (GMS "Volcano Bugs: 1/100"); GMS also counts every kill in the kill
     * record and repeats the floor's clear line on each kill from the clearing one on
     */
    private static boolean countKill(Instance instance, Char attacker, int fieldId, String counter, int required) {
        return countKill(instance, attacker, fieldId, counter, required, true);
    }

    private static boolean countKill(Instance instance, Char attacker, int fieldId, String counter, int required,
                                     boolean gmsRecord) {
        boolean clearedBefore = OzTowerModule.hasClearedThisFloor(instance, fieldId);
        var killCount = (int) instance.getProperty(OzConstants.KILL_COUNT);
        killCount++;
        instance.addProperty(OzConstants.KILL_COUNT, killCount);
        if (gmsRecord) {
            instance.getChars().forEach(chr -> OzTowerModule.recordFloorKill(chr, 1));
        }

        if (!clearedBefore) {
            instance.broadcast(UserPacket.scriptProgressMessage(OzTowerModule.counterLine(counter, killCount, required)));
        }
        if (gmsRecord && (clearedBefore || killCount >= required)) {
            broadcastClearLine(instance, fieldId);
        }

        if (killCount >= required) {
            OzTowerModule.clearStage(instance, attacker);
            return true;
        }
        return false;
    }

    /** the floor's clear line: a system line on 6F/11F, Alicia's notice on 8F/13F, which GMS sends with forced 0 */
    private static void broadcastClearLine(Instance instance, int fieldId) {
        switch (OzTowerModule.getFloorOfMainField(fieldId)) {
            case 6, 11 -> instance.broadcast(WvsContext.message(MessagePacket.systemMessage(OzConstants.KILL_FLOOR_CLEAR_LINE)));
            case 8 -> instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia,
                    OzConstants.F8_CLEAR_NOTICE, OzConstants.FLOOR_NOTICE_MS, false));
            case 13 -> instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia,
                    OzConstants.F13_CLEAR_NOTICE, OzConstants.FLOOR_NOTICE_MS, false));
            default -> {
            }
        }
    }

    /** 1F: 100 Ancient Slimes or the Ancient King Slime (GMS) */
    private static void onSlimeFloorHit(Char attacker, Instance instance, int fieldId, int templateId, boolean killed) {
        if (!killed || OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
            return;
        }
        if (templateId == OzConstants.ANCIENT_KING_SLIME) {
            instance.broadcast(UserPacket.scriptProgressMessage("Ancient King Slime Eliminated 1/1"));
            clearFloor(instance, attacker, "Great! Now you can help me with the next floor!");
            return;
        }
        var slimeKills = (int) instance.getProperty(OzConstants.KILL_COUNT) + 1;
        instance.addProperty(OzConstants.KILL_COUNT, slimeKills);
        instance.broadcast(UserPacket.scriptProgressMessage(
                String.format("Ancient Slimes Eliminated: %d/%d", slimeKills, OzConstants.F1_KILL_COUNT)));
        if (slimeKills >= OzConstants.F1_KILL_COUNT) {
            clearFloor(instance, attacker, "Great! Now you can help me with the next floor!");
        }
    }

    /** 3F: each turtle drops its eggs */
    private static void dropTurtleEggs(Field field, Mob mob, int templateId) {
        var dropItem = templateId == OzConstants.ANCIENT_BLUE_TURTLE ? OzConstants.F3_ANCIENT_BLUE_TURTLE_EGG : OzConstants.F3_ANCIENT_ORANGE_TURTLE_EGG;
        var dropInfos = new HashSet<DropInfo>();
        for (var i = 0; i < TURTLE_EGG_DROPS; i++) {
            var di = new DropInfo(dropItem, TURTLE_EGG_CHANCE, TURTLE_EGG_MIN, TURTLE_EGG_MAX);
            dropInfos.add(di);
        }
        field.drop(dropInfos, mob.getPosition(), 0);
    }

    /** 4F: kills on the side the tower leans away from bring it back into balance */
    private static void onBalanceFloorKill(Char attacker, Instance instance, int fieldId) {
        var isRightSide = ((String) instance.getProperty(OzConstants.F4_CUR_SIDE)).equalsIgnoreCase("Right");
        var curBalancePoints = (int) instance.getProperty(OzConstants.F4_BALANCE_POINTS);
        var newBalancePoints = 0;
        if (OzConstants.F4_RIGHT_SIDE_RECT.hasPositionInside(attacker.getPosition()) && !isRightSide // Attacking on Right side & Leaning Left
            || !OzConstants.F4_RIGHT_SIDE_RECT.hasPositionInside(attacker.getPosition()) && isRightSide) { // Attacking on Left side & Leaning Right
            // Gain Balance Points
            newBalancePoints = curBalancePoints + OzConstants.F4_BALANCE_POINTS_PER_MOB;
        } else {
            // Deduct Balance Points
            newBalancePoints = curBalancePoints - OzConstants.F4_BALANCE_POINTS_PER_MOB;
        }

        newBalancePoints = Math.max(0, Math.min(newBalancePoints, OzConstants.F4_BALANCE_POINTS_REQ));
        instance.addProperty(OzConstants.F4_BALANCE_POINTS, newBalancePoints);

        if (!OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
            var msg = String.format("Balance Points: %d/%d", newBalancePoints, OzConstants.F4_BALANCE_POINTS_REQ);
            instance.broadcast(UserPacket.scriptProgressMessage(msg));
        }

        if (newBalancePoints >= OzConstants.F4_BALANCE_POINTS_REQ) {
            clearFloor(instance, attacker, "Everything is stable now. You can continue to the next floor.");

        } else if (Util.succeedProp(BALANCE_SHIFT_PROP)) {
            var curSide = isRightSide ? "right" : "left";
            var newSide = isRightSide ? "Left" : "Right";
            instance.addProperty(OzConstants.F4_CUR_SIDE, newSide);
            instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia,
                    "The tower is losing its balance. Eliminate monsters on the " + curSide + ".", OzConstants.FLOOR_NOTICE_MS));
        }
    }

    /**
     * 6F: a slime counts once, a King Slime 30 times; the count shows while it is at most the goal, so the King Slime
     * kill that passes 300 shows none (GMS 289 -> 319). The King Slimes come from OzKingSlimes.
     */
    private static void onKingSlimeFloorKill(Char attacker, Instance instance, int fieldId, int templateId) {
        boolean king = templateId == OzConstants.KING_SLIME;
        int count = king ? OzConstants.KING_SLIME_MULTIPLIER : 1;
        instance.getChars().forEach(chr -> OzTowerModule.recordFloorKill(chr, count));
        if (OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
            broadcastClearLine(instance, fieldId);
            return;
        }
        var killCount = (int) instance.getProperty(OzConstants.KILL_COUNT) + count;
        instance.addProperty(OzConstants.KILL_COUNT, killCount);

        if (killCount <= OzConstants.F6_KILL_COUNT) {
            instance.broadcast(UserPacket.scriptProgressMessage(OzTowerModule.counterLine(
                    king ? OzConstants.F6_KING_COUNTER : OzConstants.F6_COUNTER, killCount, OzConstants.F6_KILL_COUNT)));
        }
        if (killCount >= OzConstants.F6_KILL_COUNT) {
            broadcastClearLine(instance, fieldId);
            OzTowerModule.clearStage(instance, attacker);
        }
    }

    /** 21F: Eliza clears the floor; a fox can bring her out once */
    private static void onFoxFloorKill(Char attacker, Field field, Instance instance, int templateId) {
        if (templateId == OzConstants.ELIZA) {
            OzTowerModule.clearStage(instance, attacker);
        } else {
            // Killed Small Foxes
            if (!instance.hasProperty("F21_Eliza") && Util.succeedProp(OzConstants.ELIZA_SPAWN_PROP)) {
                var fh = field.getRandomWalkableFoothold();
                var pos = fh.getRandomPositionFromEdges(50);

                field.spawnMob(OzConstants.ELIZA, pos.getX(), pos.getY(), false, OzConstants.ELIZA_HP);
                instance.chatMessage("Eliza has spawned!");
                instance.addProperty("F21_Eliza", true);
            }
        }
    }

    /** 28F: enough Bellamoas and enough Pleads */
    private static void onBellamoaFloorKill(Char attacker, Instance instance, int fieldId, int templateId) {
        var isBellamoa = templateId == OzConstants.BELLAMOA;
        var killCountBellamoa = (int) instance.getProperty(OzConstants.F28_KILL_COUNT_BELLAMOA);
        var killCountPlead = (int) instance.getProperty(OzConstants.F28_KILL_COUNT_PLEAD);
        if (isBellamoa) {
            killCountBellamoa++;
        } else {
            killCountPlead++;
        }
        instance.addProperty(OzConstants.F28_KILL_COUNT_BELLAMOA, killCountBellamoa);
        instance.addProperty(OzConstants.F28_KILL_COUNT_PLEAD, killCountPlead);

        if (!OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
            var msg = String.format("%s killed: %d/%d", isBellamoa ? "Bellamoa" : "Plead", isBellamoa ? killCountBellamoa : killCountPlead, OzConstants.F28_KILL_COUNT);
            instance.broadcast(UserPacket.scriptProgressMessage(msg));
        }

        if (killCountBellamoa >= OzConstants.F28_KILL_COUNT && killCountPlead >= OzConstants.F28_KILL_COUNT) {
            OzTowerModule.clearStage(instance, attacker);
        }
    }

    /** 37F: enough of each desert monster; each one comes back somewhere on the map */
    private static void onDesertFloorKill(Char attacker, Field field, Mob mob, Instance instance, int templateId) {
        countFloorKill(instance, templateId, F37_COUNTED, OzConstants.F37_KILL_COUNT);

        if (instance.hasProperty("Meerkat") && instance.hasProperty("Kiyo")
                && instance.hasProperty("Sand Rat") && instance.hasProperty("Scorpion")) {
            OzTowerModule.clearStage(instance, attacker);
        }

        field.spawnMob(mob.getTemplateId(), field.getRandomWalkableFoothold().getRandomPosition());
    }

    /** 38F: only the monster the Dark Energy asks for takes it down; which one can change with each kill */
    private static void onDarknessFloorKill(Char attacker, Instance instance, int fieldId, int templateId) {
        var currentMob = instance.getProperty(OzConstants.F38_CUR_MOB);
        if (currentMob == null || OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
            return;
        }

        if (templateId == (int) currentMob) {
            var curDarkness = (int) instance.getProperty(OzConstants.F38_CUR_DARKNESS);
            curDarkness -= OzConstants.DARKNESS_DEC_PER_MOB;
            instance.addProperty(OzConstants.F38_CUR_DARKNESS, curDarkness);

            instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.FatWarriorwithBeard, String.format("Dark Energy: %d", curDarkness), DARK_ENERGY_NOTICE_MS));

            if (curDarkness <= 0) {
                OzTowerModule.clearStage(instance, attacker);
                return;
            }

        } else {
            instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.FatWarriorwithBeard, "Eliminating the wrong monsters won't clear out the Dark Energy.", WRONG_MONSTER_NOTICE_MS));
        }

        if (Util.succeedProp(OzConstants.F38_SWITCH_MOB_PROP)) {
            instance.addProperty(OzConstants.F38_CUR_MOB, OzTowerModule.selectRandomF38Mob(instance));
        }
    }

    /** 42F: enough of each beetle and harp; each one comes back in its own part of the map */
    private static void onBeetleFloorKill(Char attacker, Field field, Mob mob, Instance instance, int templateId) {
        countFloorKill(instance, templateId, F42_COUNTED, OzConstants.F42_KILL_COUNT);

        if (mob.getTemplateId() == OzConstants.HARP || mob.getTemplateId() == OzConstants.BLOOD_HARP) {
            field.spawnMob(mob.getTemplateId(), Util.getRandomFromCollection(field.getNonWallFootholdsWithinRect(F42_HARP_ZONE)).getRandomPosition());
        } else if (mob.getTemplateId() == OzConstants.DUAL_BEETLE) {
            field.spawnMob(mob.getTemplateId(), Util.getRandomFromCollection(field.getNonWallFootholdsWithinRect(F42_DUAL_BEETLE_ZONE)).getRandomPosition());
        } else {
            field.spawnMob(mob.getTemplateId(), Util.getRandomFromCollection(field.getNonWallFootholdsWithinRect(F42_BEETLE_ZONE)).getRandomPosition());

        }

        if (instance.hasProperty("Beetle") && instance.hasProperty("Dual Beetle")
                && instance.hasProperty("Harp") && instance.hasProperty("Blood Harp")) {
            OzTowerModule.clearStage(instance, attacker);
        }
    }

    /**
     * 14F FPS room: the last bat ends the mission (GMS: the success record, clearF and the clear sound), then everyone
     * goes to the clear room, whose exit portal leads to 15F.
     */
    private void onFpsMobDamaged(Char attacker, Field field, Instance instance, long newHp) {
        if (newHp > 0 || field.getMobs().size() > 1 || OzTowerModule.hasClearedThisFloor(instance, field.getId())) {
            return; // the dying mob is still counted
        }
        for (Char chr : field.getChars()) {
            chr.getScriptManager().setQRValue(EagleHunt.MISSION_QR, OzConstants.F14_MISSION_SUCCESS);
        }
        OzTowerModule.clearStage(instance, attacker);
        field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.playSound(OzConstants.F14_CLEAR_SOUND,
                OzConstants.F14_CLEAR_SOUND_VOLUME)));
        addTimer(EventManager.addEvent(() -> {
            for (Char chr : new ArrayList<>(field.getChars())) {
                chr.setGun(null);
                chr.warp(OzConstants.F14_CLEAR_FIELD);
            }
        }, OzConstants.F14_CLEAR_WARP_MS, TimeUnit.MILLISECONDS));
    }

    /** 13F from event/start: GMS's five waves, each one's mobs first and then Alicia's notice for it. */
    public void startFloor13Waves(Field field) {
        long delay = 0;
        for (int i = 0; i < OzConstants.F13_WAVES.size(); i++) {
            var wave = OzConstants.F13_WAVES.get(i);
            if (i == 0) {
                spawnFloor13Wave(field, wave);
            } else {
                addTimer(EventManager.addEvent(() -> spawnFloor13Wave(field, wave), delay, TimeUnit.MILLISECONDS));
            }
            delay += i == 0 ? OzConstants.F13_FIRST_WAVE_GAP_MS : OzConstants.F13_WAVE_INTERVAL_MS;
        }
    }

    private static void spawnFloor13Wave(Field field, OzConstants.OzWave wave) {
        var instance = field.getInstance();
        if (instance == null || OzTowerModule.hasClearedThisFloor(instance, field.getId())) {
            return;
        }
        var ground = field.getNonWallFootholdsWithinRect(OzConstants.F13_SPAWN_ZONE);
        if (ground.isEmpty()) {
            log.error("Oz 13F: no ground footholds in the wave zone of field {}", field.getId());
            return;
        }
        wave.mobs().forEach((templateId, count) -> {
            for (int n = 0; n < count; n++) {
                field.spawnMob(templateId, Util.getRandomFromCollection(ground).getRandomPosition());
            }
        });
        if (wave.notice() != null) {
            field.broadcastPacket(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia, wave.notice(),
                    OzConstants.F13_WAVE_NOTICE_MS, false));
        }
    }

    /** clears the floor with Alicia's line for it */
    private static void clearFloor(Instance instance, Char chr, String text) {
        instance.broadcast(WvsContext.weatherEffectNotice(WeatherEffNoticeType.Oz_Alicia, text, OzConstants.FLOOR_NOTICE_MS));
        OzTowerModule.clearStage(instance, chr);
    }

    @Override
    public void onItemLooted(Char chr, Item item, int quantity) {
        var field = chr.getField();
        var itemId = item.getItemId();
        var instance = chr.getInstance();

        switch (itemId) {
            // Undersea Tower of Oz : Undersea 3F
            case OzConstants.F3_ANCIENT_BLUE_TURTLE_EGG:
            case OzConstants.F3_ANCIENT_ORANGE_TURTLE_EGG:
                if (OzTowerModule.hasClearedThisFloor(instance, chr.getFieldID())) {
                    break;
                }

                var curEggs = (int) instance.getProperty(OzConstants.F3_EGG_PROP);
                instance.addProperty(OzConstants.F3_EGG_PROP, curEggs + quantity);

                var msg = String.format("Ancient Turtle Eggs: %d/%d", curEggs + quantity, OzConstants.F3_EGG);
                instance.broadcast(UserPacket.scriptProgressMessage(msg));

                if (curEggs + quantity >= OzConstants.F3_EGG) {
                    clearFloor(instance, chr, String.format("You've collected %d Ancient Turtle Eggs. Time for the next floor.", OzConstants.F3_EGG));
                }
                break;

            // Undersea Tower of Oz : Undersea 29F
            case OzConstants.RED_SAND_POWDER:
                if (OzTowerModule.hasClearedThisFloor(instance, chr.getFieldID())) {
                    break;
                }

                var curPowder = (int) instance.getProperty(OzConstants.ITEMS_LOOTED);
                curPowder += quantity;

                if (curPowder >= 10) {
                    // Drop 1 Red Sand Crystal
                    var drop = new Drop(-1, ItemData.getItemDeepCopy(OzConstants.RED_SAND_CRYSTAL));
                    var pos = new Position(-530, -505);
                    field.drop(drop, pos, pos, true);

                    msg = "You have collected 10 Red Sand Power. A Red Sand Crystal has been created!";
                    instance.broadcast(UserPacket.scriptProgressMessage(msg));

                    curPowder = curPowder % 10;
                }

                instance.addProperty(OzConstants.ITEMS_LOOTED, curPowder);
                break;

            case OzConstants.PURPLE_LEATHER:
                if (OzTowerModule.hasClearedThisFloor(instance, chr.getFieldID())) {
                    return;
                }

                var curLeather = (int) instance.getProperty(OzConstants.ITEMS_LOOTED);
                curLeather += quantity;

                msg = String.format("Collected %d/%d Purple Leather.", curLeather, OzConstants.F34_ITEMS_LOOTED);
                instance.broadcast(UserPacket.scriptProgressMessage(msg));

                instance.addProperty(OzConstants.ITEMS_LOOTED, curLeather);

                if (curLeather >= OzConstants.F34_ITEMS_LOOTED) {
                    OzTowerModule.clearStage(instance, chr);
                }
                break;
        }
    }

    @Override
    public void onItemDropped(Char chr, Item item, int quantity, Position position, Drop drop) {
        var field = chr.getField();
        var fieldId = field.getId();
        var itemId = item.getItemId();
        var instance = chr.getInstance();

        switch (itemId) {
            case OzConstants.RED_SAND_CRYSTAL:
                if (OzTowerModule.getFloorOfMainField(fieldId) == 29) {
                    if (OzConstants.F29_DROP_RECT.hasPositionInside(position)) {
                        var req = (int) instance.getProperty(OzConstants.F29_CRYSTAL_REQ);
                        if (quantity >= req) {
                            addTimer(EventManager.addEvent(() -> {
                                field.removeLife(drop);

                                OzTowerModule.clearStage(instance, chr);
                            }, 2, TimeUnit.SECONDS));
                        } else {
                            var msg = String.format("You need to drop %d Red Sand Crystals!", req);
                            instance.broadcast(UserPacket.scriptProgressMessage(msg));
                        }
                    }
                }
                break;

            case OzConstants.COUNTERCLOCKWISE_LABYRINTH_KEY:
            case OzConstants.CLOCKWISE_LABYRINTH_KEY:
                if (OzTowerModule.getFloorOfMainField(fieldId) == 33) {
                    addTimer(EventManager.addEvent(() -> {
                        var reactor = field.getReactorsInRect(position.getRectAround(OzConstants.F33_RECT)).get(0);
                        var isClockwise = itemId == OzConstants.CLOCKWISE_LABYRINTH_KEY;
                        var curState = reactor.getState();
                        var newState =
                                isClockwise
                                        ? curState == 3 ? 0 : curState + 1
                                        : curState == 0 ? 3 : curState - 1;
                        reactor.setState((byte) newState);
                        instance.broadcast(ReactorPool.reactorChangeState(reactor, (short) 0, (byte) 0));
                        field.removeLife(drop);
                    }, 2, TimeUnit.SECONDS));

                }
                break;
        }
    }

    @Override
    public void onMobFixedMoveDirUpdate(Mob mob) {
        var fieldId = mob.getField().getId();
        var instance = mob.getField().getInstance();

        switch (OzTowerModule.getFloorOfMainField(fieldId)) {
            // Undersea Tower of Oz : Undersea 13F
            case 13:

                if (OzTowerModule.hasClearedThisFloor(instance, fieldId)) {
                    return;
                }

                var curRockHits = (int) instance.getProperty(OzConstants.F13_ROCK_HITS);
                curRockHits++;
                instance.addProperty(OzConstants.F13_ROCK_HITS, curRockHits);

                if (curRockHits >= OzConstants.F13_MAX_ROCK_HITS) {
                    // If Rock hits is 5, clears Oz and warps everyone out.
                    instance.clear();
                }
                break;
        }
    }

    @Override
    public void onMobSkill(Mob mob, MobSkillInfo msi, MobSkillID msId) {
        var templateId = mob.getTemplateId();
        var skillId = msi.getSkillId();
        var slv = msi.getLevel();
        Rect rect = null;
        if (msi.getLt() != null) {
            rect = mob.getRectAround(new Rect(msi.getLt(), msi.getRb()));
            if (mob.isFlip()) {
                rect.horizontalFlipAround(mob.getPosition().getX());
            }
        }

        switch (templateId) {
            case OzConstants.FAIRY:
                if (msId.equals(MobSkillID.Poison) && slv == 17 && rect != null) {
                    rect = mob.getRectAround(new Rect(-400, -200, 400, 300));
                    var mobs = new ArrayList<>(mob.getField().getMobsInRect(rect));
                    Option o = new Option();
                    o.nOption = 1;
                    o.rOption = MobSkillID.Invincible.getVal(); // TODO -> Get Shield that causes 'MISS'
                    o.slv = 4;
                    o.tOption = 10; // 10 seconds

                    for (var affected : mobs) {
                        if (affected.getTemplateId() == OzConstants.FAIRY) {
                            continue;
                        }

                        affected.getTemporaryStat().addMobSkillOptionsAndBroadCast(MobStat.Invincible, o);
                    }

                }
                break;
        }
    }

    @Override
    public void onPortalTeleportRequest(Char chr, Portal portal) {
        var field = chr.getField();
        var fieldId = field.getId();
        var instance = chr.getInstance();

        switch (OzTowerModule.getFloorOfMainField(fieldId)) {
            case 4: // 4F
                var teleportPos = Util.randBoolean() ? new Position(1418, -595) : new Position(-415, -598);
                chr.write(FieldPacket.teleport(teleportPos, chr));
                chr.write(WvsContext.exclRequest2()); // clears info for if user falls in portal next time. a sort of ack that the user is out of the teleporting portal
                break;
            case 22: // 22F
                chr.write(FieldPacket.teleport(new Position(-1580, 41), chr));
                chr.write(WvsContext.exclRequest2()); // clears info for if user falls in portal next time. a sort of ack that the user is out of the teleporting portal
                break;
        }
    }

    @Override
    public void onInstanceCleared(Instance instance) {
        // If Oz, save important information and put it in QR value on each character
        for (var chrId : new HashSet<>(instance.getCharIds())) {
            OzTowerModule.saveOzInfoOntoQR(instance, chrId);
        }
        OzTowerModule.saveOzRanking(instance);
    }

    @Override
    protected List<Integer> getPartyQuestItems() {
        return new ArrayList<>();
    }
}
