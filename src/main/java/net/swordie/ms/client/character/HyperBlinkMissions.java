package net.swordie.ms.client.character;

import net.swordie.ms.client.character.events.TeraBlinkRun;
import net.swordie.ms.client.character.events.TeraBlinkSummons;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.ForcedMobStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.modules.EliteFieldModule;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/**
 * The fights of World Inside the Hat's last missions, as GMS v272 runs them: Spiegelmann's monsters come in waves of 20
 * that fill back up, and at the 25th kill the rest go and the Elite Monster or the Elite Boss comes; Worlds Beyond's
 * door needs his Ignore Defense buff to break.
 */
public final class HyperBlinkMissions {

    public static final int ELITE_MONSTER_QUEST = 102444;
    public static final int ELITE_BOSS_QUEST = 102447;
    public static final int DOOR_QUEST = 102448;
    /** [Hyper Blink] (Lv. 100) Once More into the Hunt!: waves until the character reaches the level (Quest.wz demand) */
    public static final int LEVEL_HUNT_QUEST = 102438;
    static final int LEVEL_HUNT_GOAL = 100;
    private static final String SUCCESS_KEY = "success";
    /** from the hunt's level 100 to the mission window closed and the mission complete */
    private static final long LEVEL_HUNT_DONE_MS = 1270;
    static final int SLIME = 9834328;
    static final int ORANGE_MUSHROOM = 9834329;
    static final int BLACK_KNIGHT = 9834330;
    /** The Black Knight's entry as GMS v272 sends it: an elite of type 2, grade 0. */
    static final int BOSS_ELITE_TYPE = 2;
    static final int BOSS_ELITE_GRADE = 0;
    static final int[][] BOSS_ELITE_SKILLS = {{102, 12}, {136, 12}};
    static final int DOOR = 9834332;
    static final String ENTER_TAG = "2023teraBlink_";
    static final int WAVE_SIZE = 20;
    /** resources/data/hyper-blink-mobs.tsv: the row of every wave monster at a level */
    static final int ANY_WAVE_MONSTER = 0;
    static final int KILLS_FOR_ELITE = 25;
    private static final long FIRST_WAVE_MS = 3000;
    private static final long REFILL_MS = 2200;
    private static final long BOSS_DELAY_MS = 5800;
    static final int SPAWN_MIN_X = -600;
    static final int SPAWN_STEPS = 13;
    static final int SPAWN_STEP_X = 100;
    static final int GROUND_Y = 2;
    static final int DOOR_X = 400;
    static final String BOSS_BGM = "Bgm36.img/RoyalGuard";
    private static final int ELITE_BOSS_BOX = 2433834;
    static final int ELITE_BOSS_BOX_HOURS = 24;
    static final int GUIDE_UI = 1561;
    static final int MISSION_UI = 1562;
    static final int MISSION_UI_X = 30;
    static final int MISSION_UI_Y = 150;
    private static final int DOOR_HELP_SKILL = 80003565;
    private static final String DOOR_HIT_KEY = "95";
    private static final String HELP_OFFERED = "1";
    private static final String HELP_GIVEN = "2";
    private static final String MET = "1";
    private static final String DOOR_KEY = "door";
    private static final String REWARD_KEY = "reward";
    private static final String FINAL_KEY = "final";
    private static final String ELITE_MOB_KEY = "eliteMob";
    private static final String ELITE_BOSS_KEY = "eliteBoss";
    private static final int SPIEGELMANN = 9063173;
    private static final int POPUP_MS = 3000;
    static final String DOOR_HELP_POPUP = "Is the door locked tight?\r\nTry talking to me!\r\nI think I can help you.";
    static final String DOOR_OPEN_POPUP = "Great job! The door has finally opened!\r\nPress the up arrow key at the portal\r\nand move to the outside world!";
    private static final int HAT_EFFECT = 5010321;
    private static final int HAT_CHAIR = 3019187;
    static final String ALL_DONE = "You've completed every mission for [Hyper Blink] World Inside the Hat!";

    /** Each wave mission and the record key its end sets: once set, its waves don't come back. */
    private static final Map<Integer, String> WAVE_MET_KEYS = Map.of(LEVEL_HUNT_QUEST, SUCCESS_KEY,
            ELITE_MONSTER_QUEST, ELITE_MOB_KEY, ELITE_BOSS_QUEST, ELITE_BOSS_KEY);

    private static final Map<Field, Waves> WAVES = new ConcurrentHashMap<>();
    private static final Logger log = LogManager.getLogger();

    /** How many monsters stand at once, how many kills call the elite and how often the wave fills up. */
    record WaveRules(int size, int eliteAfter, long refillMs) {
        static final WaveRules V272 = new WaveRules(WAVE_SIZE, KILLS_FOR_ELITE, REFILL_MS);

        /** @return the waves as a run's view of the summons sets them */
        static WaveRules of(TeraBlinkSummons summons) {
            return new WaveRules(summons.size(), summons.eliteAfter(), summons.respawnMs());
        }
    }

    /** @return the waves of the run whose rules govern the character's hat, else v272's */
    static WaveRules waveRules(Char chr) {
        return rulesOf(runSummons(chr));
    }

    private static WaveRules rulesOf(Optional<TeraBlinkSummons> run) {
        return run.map(WaveRules::of).orElse(WaveRules.V272);
    }

    /** @return the summons of the run whose rules govern the character's hat; empty for v272's hat */
    private static Optional<TeraBlinkSummons> runSummons(Char chr) {
        return chr == null ? Optional.empty() : TeraBlinkRun.governing(chr).map(TeraBlinkRun::summons);
    }

    static final class Waves {
        final int questId;
        final WaveRules rules;
        final Set<Mob> alive = ConcurrentHashMap.newKeySet();
        int kills;
        ScheduledFuture<?> refill;

        Waves(int questId) {
            this(questId, WaveRules.V272);
        }

        Waves(int questId, WaveRules rules) {
            this.questId = questId;
            this.rules = rules;
        }
    }

    private HyperBlinkMissions() {
    }

    /** A fight mission accepted in the hat: the waves start a moment later, the door at once. */
    public static void start(Char chr, int questId) {
        Field field = chr.getField();
        if (field == null || !HyperBlink.inHat(chr)) {
            return;
        }
        openMission(chr);
        if (questId == DOOR_QUEST) {
            spawnDoor(field, runSummons(chr));
        } else if (WAVE_MET_KEYS.containsKey(questId)) {
            startWaves(field, questId, waveRules(chr));
        }
    }

    /** Back in the hat, a new instance each visit: the fight mission under way gets its door or its waves again. */
    public static void resume(Char chr) {
        if (HyperBlink.inHat(chr)) {
            resume(chr, chr.getField(), runSummons(chr));
        }
    }

    /** Brings back nothing the field already has, and nothing for a mission already met. */
    static void resume(Char chr, Field field, Optional<TeraBlinkSummons> run) {
        QuestManager qm = chr.getQuestManager();
        ScriptManagerImpl sm = chr.getScriptManager();
        if (qm.hasQuestInProgress(DOOR_QUEST)) {
            String door = sm.getQRValue(DOOR_QUEST, DOOR_KEY);
            if ((door == null || door.isEmpty()) && !hasDoor(field)) {
                openMission(chr);
                spawnDoor(field, run);
                if (HELP_OFFERED.equals(sm.getQRValue(DOOR_QUEST, DOOR_HIT_KEY))) {
                    EventManager.addEvent(() -> offerHelpAgain(chr, field), FIRST_WAVE_MS);
                }
            }
            return;
        }
        if (WAVES.containsKey(field)) {
            return;
        }
        for (Map.Entry<Integer, String> mission : WAVE_MET_KEYS.entrySet()) {
            int questId = mission.getKey();
            if (!qm.hasQuestInProgress(questId) || MET.equals(sm.getQRValue(questId, mission.getValue()))
                    || (questId == LEVEL_HUNT_QUEST && chr.getLevel() >= LEVEL_HUNT_GOAL)) {
                continue;
            }
            openMission(chr);
            startWaves(field, questId, rulesOf(run));
            return;
        }
    }

    private static void offerHelpAgain(Char chr, Field field) {
        if (chr.getField() == field) {
            chr.write(UserLocal.addPopupSay(SPIEGELMANN, POPUP_MS, DOOR_HELP_POPUP, "", false));
        }
    }

    private static void openMission(Char chr) {
        chr.write(FieldPacket.openUI(MISSION_UI));
        chr.write(FieldPacket.uiWindowPosition(MISSION_UI, MISSION_UI_X, MISSION_UI_Y));
    }

    private static void startWaves(Field field, int questId, WaveRules rules) {
        Waves waves = begin(field, questId, rules);
        waves.refill = EventManager.addFixedRateEvent(() -> refill(field, waves), FIRST_WAVE_MS,
                waves.rules.refillMs());
    }

    /** The door at the run's HP while a run governs the hat; v272's keeps its game data (Mob.wz 9834332). */
    private static void spawnDoor(Field field, Optional<TeraBlinkSummons> run) {
        Mob door = MobData.getMobDeepCopyById(DOOR);
        if (door == null) {
            log.error("Worlds Beyond door {} not found for field {}", DOOR, field.getId());
            return;
        }
        run.ifPresent(summons -> summons.door(door));
        place(field, door, new Position(DOOR_X, GROUND_Y));
        field.spawnLife(door, null);
    }

    private static boolean hasDoor(Field field) {
        return field.getMobs().stream().anyMatch(m -> m.getTemplateId() == DOOR && m.getHp() > 0);
    }

    /** @return the field's waves, or null */
    static Waves waves(Field field) {
        return WAVES.get(field);
    }

    /** The field's waves from now on: an earlier mission's stop. */
    static Waves begin(Field field, int questId, WaveRules rules) {
        Waves waves = new Waves(questId, rules);
        Waves old = WAVES.put(field, waves);
        if (old != null) {
            stop(field, old);
        }
        return waves;
    }

    static void refill(Field field, Waves waves) {
        if (WAVES.get(field) != waves || field.getChars().isEmpty()) {
            stop(field, waves);
            return;
        }
        waves.alive.removeIf(m -> m.getField() != field || m.getHp() <= 0);
        for (int i = waves.alive.size(); i < waves.rules.size(); i++) {
            int template = ThreadLocalRandom.current().nextBoolean() ? SLIME : ORANGE_MUSHROOM;
            Mob mob = spawn(field, template, spawnX(ThreadLocalRandom.current().nextInt(SPAWN_STEPS)), ownerLevel(field));
            if (mob != null) {
                waves.alive.add(mob);
            }
        }
    }

    record HatStats(int level, int template, long hp, long mp, long exp, int pad, int mad, int pdr, int mdr, int acc,
                    int eva, long pushed, int speed) {
    }

    private static final Supplier<List<HatStats>> HAT_STATS = DataTable.cached("hyper-blink-mobs", t -> {
        List<HatStats> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new HatStats(r.i("level"), r.i("template"), r.l("hp"), r.l("mp"), r.l("exp"), r.i("pad"),
                    r.i("mad"), r.i("pdr"), r.i("mdr"), r.i("acc"), r.i("eva"), r.l("pushed"), r.i("speed")));
        }
        return List.copyOf(rows);
    });

    /** The monster's own row at the level, else the wave row at the highest level not above it (or the lowest row). */
    static HatStats statsFor(int template, int level) {
        HatStats wave = null;
        HatStats lowest = null;
        for (HatStats s : HAT_STATS.get()) {
            if (s.template() == template && s.level() == level) {
                return s;
            }
            if (s.template() != ANY_WAVE_MONSTER) {
                continue;
            }
            if (lowest == null || s.level() < lowest.level()) {
                lowest = s;
            }
            if (s.level() <= level && (wave == null || s.level() > wave.level())) {
                wave = s;
            }
        }
        return wave != null ? wave : lowest;
    }

    /**
     * The hat's monsters at the character's level, as GMS v272 spawns them. A positive speed is only sent in an elite's
     * stat block, so the Black Knight keeps its own speed.
     */
    static void scale(Mob mob, int level) {
        HatStats s = statsFor(mob.getTemplateId(), level);
        if (s == null) {
            return;
        }
        ForcedMobStat fms = mob.getForcedMobStat();
        fms.setLevel(level);
        fms.setMaxHP(s.hp());
        fms.setMaxMP(s.mp());
        fms.setExp(s.exp());
        fms.setPad(s.pad());
        fms.setMad(s.mad());
        fms.setPdr(s.pdr());
        fms.setMdr(s.mdr());
        fms.setAcc(s.acc());
        fms.setEva(s.eva());
        fms.setPushed(s.pushed());
        if (s.speed() <= 0) {
            fms.setSpeed(s.speed());
        }
        mob.setHp(s.hp());
        mob.setMp(s.mp());
    }

    private static int ownerLevel(Field field) {
        List<Char> chars = field.getChars();
        return chars.isEmpty() ? 0 : chars.get(0).getLevel();
    }

    static int spawnX(int step) {
        return SPAWN_MIN_X + step * SPAWN_STEP_X;
    }

    private static Mob spawn(Field field, int template, int x, int level) {
        Mob mob = MobData.getMobDeepCopyById(template);
        if (mob == null) {
            return null;
        }
        if (level > 0) {
            scale(mob, level);
        }
        place(field, mob, new Position(x, GROUND_Y));
        field.spawnLife(mob, null);
        return mob;
    }

    private static void place(Field field, Mob mob, Position pos) {
        mob.setEnterTag(ENTER_TAG);
        mob.setNotRespawnable(true);
        mob.setField(field);
        mob.setPosition(pos.deepCopy());
        mob.setPrevPos(pos.deepCopy());
        mob.setHomePosition(pos.deepCopy());
        Foothold fh = field.findFootHoldBelow(pos);
        mob.setCurFoodhold(fh);
        mob.setHomeFoothold(fh);
    }

    static void stop(Field field, Waves waves) {
        if (waves.refill != null) {
            waves.refill.cancel(false);
        }
        WAVES.remove(field, waves);
    }

    /** A monster died in the hat: the waves count it; the Elite Monster, the Elite Boss and the door meet their missions. */
    public static boolean onMobDeath(Mob mob) {
        Field field = mob.getField();
        if (field == null || field.getId() != HyperBlink.FIELD) {
            return false;
        }
        Waves waves = WAVES.get(field);
        if (waves != null && waves.alive.remove(mob)) {
            if (countKill(waves)) {
                endWaves(field, waves, mob);
            }
            return true;
        }
        Char chr = owner(field, mob);
        if (chr == null) {
            return true;
        }
        if (mob.getTemplateId() == BLACK_KNIGHT) {
            field.broadcastPacket(FieldPacket.eliteBossBgmEnd());
            met(chr, ELITE_BOSS_QUEST, ELITE_BOSS_KEY);
            dropForOwner(field, chr, mob, ELITE_BOSS_BOX);
        } else if (mob.getEliteType() == 1) {
            met(chr, ELITE_MONSTER_QUEST, ELITE_MOB_KEY);
        } else if (mob.getTemplateId() == DOOR && chr.getQuestManager().hasQuestInProgress(DOOR_QUEST)) {
            chr.getScriptManager().setQRValue(DOOR_QUEST, DOOR_KEY, "1");
            chr.write(UserLocal.addPopupSay(SPIEGELMANN, POPUP_MS, DOOR_OPEN_POPUP, "", true));
        }
        return true;
    }

    /** One more kill; true for the kill that calls the Elite Monster or the Elite Boss, so it comes once. */
    static boolean countKill(Waves waves) {
        synchronized (waves) {
            waves.kills++;
            return waves.questId != LEVEL_HUNT_QUEST && waves.kills == waves.rules.eliteAfter();
        }
    }

    /** GMS keeps step=1 when the elite falls; the end script sets step=done. */
    private static void met(Char chr, int questId, String key) {
        if (!chr.getQuestManager().hasQuestInProgress(questId)) {
            return;
        }
        chr.getScriptManager().setQRValue(questId, key, MET);
        HyperBlink.notice(chr, questId);
    }

    /**
     * The hunt mission's level reached: the waves are taken away at once, and a moment later the mission window closes
     * and the mission completes (step=done, success=1) with Spiegelmann's notice.
     */
    public static void onLevelUp(Char chr, int level) {
        if (level < LEVEL_HUNT_GOAL || !chr.getQuestManager().hasQuestInProgress(LEVEL_HUNT_QUEST)) {
            return;
        }
        Field field = chr.getField();
        Waves waves = field == null ? null : WAVES.get(field);
        if (waves != null && waves.questId == LEVEL_HUNT_QUEST) {
            clearWaves(field, waves);
        }
        EventManager.addEvent(() -> completeLevelHunt(chr), LEVEL_HUNT_DONE_MS);
    }

    private static synchronized void completeLevelHunt(Char chr) {
        if (!chr.getQuestManager().hasQuestInProgress(LEVEL_HUNT_QUEST)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        chr.write(FieldPacket.closeUI(MISSION_UI));
        sm.setQRValue(LEVEL_HUNT_QUEST, HyperBlink.STEP_KEY, HyperBlink.STEP_DONE);
        sm.setQRValue(LEVEL_HUNT_QUEST, SUCCESS_KEY, "1");
        chr.getQuestManager().completeQuest(LEVEL_HUNT_QUEST);
        HyperBlink.notice(chr, LEVEL_HUNT_QUEST);
    }

    private static void clearWaves(Field field, Waves waves) {
        stop(field, waves);
        for (Mob mob : new ArrayList<>(waves.alive)) {
            field.removeLife(mob.getObjectId());
            field.broadcastPacket(MobPool.leaveFieldCleared(mob.getObjectId()));
        }
        waves.alive.clear();
    }

    private static void endWaves(Field field, Waves waves, Mob last) {
        clearWaves(field, waves);
        if (waves.questId == ELITE_MONSTER_QUEST) {
            Mob elite = EliteFieldModule.eliteVersion(field, last);
            if (elite != null) {
                elite.setEnterTag(ENTER_TAG);
                field.spawnLife(elite, null);
            }
            return;
        }
        field.broadcastPacket(FieldPacket.eliteBossBgm(BOSS_BGM));
        Position at = last.getPosition().deepCopy();
        EventManager.addEvent(() -> spawnEliteBoss(field, at), BOSS_DELAY_MS);
    }

    private static void spawnEliteBoss(Field field, Position at) {
        if (field.getChars().isEmpty()) {
            return;
        }
        Mob boss = MobData.getMobDeepCopyById(BLACK_KNIGHT);
        if (boss == null) {
            return;
        }
        scale(boss, ownerLevel(field));
        place(field, boss, at);
        boss.setEliteType(BOSS_ELITE_TYPE);
        boss.setEliteGrade(BOSS_ELITE_GRADE);
        for (int[] skill : BOSS_ELITE_SKILLS) {
            boss.addEliteSkill(skill[0], skill[1]);
        }
        field.spawnLife(boss, null);
    }

    private static Char owner(Field field, Mob mob) {
        Char chr = mob.getMostDamageChar();
        if (chr != null) {
            return chr;
        }
        List<Char> chars = field.getChars();
        return chars.isEmpty() ? null : chars.get(0);
    }

    private static void dropForOwner(Field field, Char chr, Mob mob, int itemId) {
        Item box = ItemData.getItemDeepCopy(itemId);
        if (box == null) {
            log.error("Elite Boss box {} for {} not found", itemId, chr.getId());
            return;
        }
        dropEliteBossBox(field, chr, mob.getPosition(), box);
    }

    /**
     * The Elite Boss's box lands for its owner to pick up, though it can't be traded, and lasts 24 hours from the drop
     * (Spiegelmann: "can only be used in the 24 hours after receiving").
     */
    static Drop dropEliteBossBox(Field field, Char chr, Position at, Item box) {
        box.setDateExpire(FileTime.fromDate(LocalDateTime.now().plusHours(ELITE_BOSS_BOX_HOURS)));
        Drop drop = new Drop(-1, box);
        drop.setOwnerID(chr.getId());
        drop.setCanBePickedUpByPet(true);
        field.drop(drop, at, at, true);
        return drop;
    }

    /**
     * The door's first hit: Spiegelmann offers his help (record 95=1 and his pop-up). Record key 95 is GMS's 95% mark,
     * but at the door's PDRate 130 a character without Ignore Defense does 1 damage a hit and never reaches it.
     */
    public static void onMobHp(Mob mob) {
        if (mob.getTemplateId() != DOOR || mob.getField() == null || mob.getHp() <= 0
                || mob.getHp() >= mob.getMaxHp()) {
            return;
        }
        Char chr = owner(mob.getField(), mob);
        if (chr == null || !chr.getQuestManager().hasQuestInProgress(DOOR_QUEST)) {
            return;
        }
        ScriptManagerImpl sm = chr.getScriptManager();
        String hit = sm.getQRValue(DOOR_QUEST, DOOR_HIT_KEY);
        if (hit != null && !hit.isEmpty()) {
            return;
        }
        sm.setQRValue(DOOR_QUEST, DOOR_HIT_KEY, HELP_OFFERED);
        chr.write(UserLocal.addPopupSay(SPIEGELMANN, POPUP_MS, DOOR_HELP_POPUP, "", false));
    }

    /** Spiegelmann's help with the door: his Ignore Defense buff (record 95=2). */
    public static void doorHelp(Char chr) {
        SkillBuffs.giveIndieBuff(chr, DOOR_HELP_SKILL, 1);
        chr.getScriptManager().setQRValue(DOOR_QUEST, DOOR_HIT_KEY, HELP_GIVEN);
    }

    /** Through the opened door: the necklace and the buff go, the hat's last rewards come and every mission is done. */
    public static boolean finish(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        if (!chr.getQuestManager().hasQuestInProgress(DOOR_QUEST) || !"1".equals(sm.getQRValue(DOOR_QUEST, DOOR_KEY))) {
            return false;
        }
        chr.write(FieldPacket.closeUI(GUIDE_UI));
        takeNecklace(chr);
        chr.getTemporaryStatManager().removeStatsBySkill(DOOR_HELP_SKILL);
        sm.setQRValue(DOOR_QUEST, REWARD_KEY, "1");
        sm.giveItem(HAT_EFFECT, 1);
        sm.giveItem(HAT_CHAIR, 1);
        sm.setQRValue(DOOR_QUEST, DOOR_KEY, "2");
        sm.setQRValue(DOOR_QUEST, FINAL_KEY, "1");
        chr.getQuestManager().completeQuest(DOOR_QUEST);
        chr.write(WvsContext.message(net.swordie.ms.connection.packet.model.MessagePacket.systemMessage(ALL_DONE)));
        return true;
    }

    private static void takeNecklace(Char chr) {
        for (InvType type : new InvType[]{InvType.EQUIPPED, InvType.EQUIP}) {
            Item item = chr.getInventoryByType(type).getItemByItemID(HyperBlink.ORDINARY_NECKLACE);
            if (item != null) {
                chr.consumeItemFull(item);
                return;
            }
        }
    }
}
