package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.ProgressMessageColourType;
import net.swordie.ms.enums.ProgressMessageFontType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.ChangeableMobStats;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Foothold;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.TimeUnit;

/**
 * The Blueberry Farm (GMS v272 patch notes, "Blueberry Farm", and a GMS v272 run): Lv. 260-300 only (a Zero needs
 * the end of its story, Act 2); the pass opens the farm for 24 hours; 30 minutes inside; no EXP buff effects and no
 * Multi-Kills; Lv. 280 and above earn what a Lv. 279 character does.
 * <p>
 * Each character harvests its own farm (the map's individualMobPool): 15 waves of Blueberries (50 each for the first
 * five, then 100, then 150), each 2 seconds after the last one is cleared, then the Giant Blueberry. Harvest progress
 * is the share of the 1501 monsters defeated; the Giant brings it to 100% and the character leaves 5 seconds later.
 * Leaving before then keeps the progress for the next entry while the pass is open.
 * <p>
 * The record {@link #RECORD} holds GMS's keys: timeLimit (end of the pass, yyMMddHHmm), wave (0 before the first
 * entry, 17 once done), access (1 while the pass is open), normal and totalKill (Blueberries, and all monsters,
 * defeated), restoreProgress (the UI's %), boss (1 once the Giant fell), rMap (where the pass was used) and
 * enterTimeBefKey (the first entry, yy/MM/dd/HH/mm).
 */
public final class BlueberryFarm {

    private static final Logger log = LogManager.getLogger();

    public static final int FARM = 993300000;
    public static final int ENTRANCE = 993301000;
    public static final int MIHO = 9063600;
    public static final int RECORD = 102990;
    /** Zero's story Act 2 ends with this quest. */
    public static final int ZERO_STORY = QuestConstants.ZERO_LAST_QUEST;
    public static final int MIN_LEVEL = 260;
    public static final int MAX_LEVEL = 300;
    /** Lv. 280 and above earn a Lv. 279 character's EXP. */
    public static final int EXP_LEVEL_CAP = 279;
    public static final long LIMIT_MS = TimeUnit.MINUTES.toMillis(30);
    public static final long ENTRY_WINDOW_MS = TimeUnit.HOURS.toMillis(24);

    public static final int BLUEBERRY = 9834788;
    public static final int GIANT_BLUEBERRY = 9834789;
    /** UI.wz UIWindowEvent3 blueberryFarm: the harvest progress window (#R102990ExrestoreProgress#). */
    public static final int HARVEST_UI = 1810;
    public static final String ENTER_TAG = "blueberryFarm_";
    /** The Giant's kill pays 480 Blueberries' EXP (GMS: 204,498,316,800 against 426,038,160). */
    public static final int GIANT_EXP_RATE = 480;
    /** Blueberries in each wave, 1 to 15; wave 16 is the Giant Blueberry. */
    private static final int[] WAVE_SIZES = {50, 50, 50, 50, 50, 100, 100, 100, 100, 100, 150, 150, 150, 150, 150};
    public static final int BOSS_WAVE = WAVE_SIZES.length + 1;
    public static final int DONE_WAVE = BOSS_WAVE + 1;
    public static final int BLUEBERRIES = killsThrough(WAVE_SIZES.length);
    public static final int TOTAL_MOBS = BLUEBERRIES + 1;
    static final long WAVE_DELAY_MS = 2000;
    static final long EXIT_DELAY_MS = 5000;
    private static final int SPAWN_MIN_X = -850;
    private static final int SPAWN_MAX_X = 850;
    private static final int GROUND_Y = 0;

    static final String TIME_LIMIT = "timeLimit";
    static final String WAVE = "wave";
    static final String ACCESS = "access";
    static final String NORMAL = "normal";
    static final String RETURN_MAP = "rMap";
    static final String TOTAL_KILL = "totalKill";
    static final String PROGRESS = "restoreProgress";
    static final String BOSS = "boss";
    static final String ENTER_TIME = "enterTimeBefKey";
    private static final DateTimeFormatter TIME_LIMIT_FORMAT = DateTimeFormatter.ofPattern("yyMMddHHmm");
    private static final DateTimeFormatter ENTER_TIME_FORMAT = DateTimeFormatter.ofPattern("yy/MM/dd/HH/mm");

    /** GMS: Miho's first Say about the farm, the level range and the Zero rule. */
    public static final String RULES = "Only characters #bLv. 260 or higher and below Lv. 300#k can use\n"
            + "the #bBlueberry Farm#k!\n\n#r* Zero characters can only use it after\n    completing #eStory Chapter 2#n.";
    static final String ENTER_MESSAGE = "No EXP enhancing effects apply while on the Blueberry Farm.";
    static final String CLEAR_MESSAGE = "You helped Miho harvest all the blueberries! You will exit soon.";
    static final String CLEAR_EFFECT = "Effect/BasicEff.img/commonEffect/clear";
    static final String CLEAR_SOUND = "mechaberry/cleard";
    /** GMS sends the clear sound with volume 0 (the client's default). */
    private static final int CLEAR_SOUND_VOLUME = 0;
    private static final int ENTER_MESSAGE_FONT_SIZE = 24;

    /** A character's farm while it is inside: the wave spawned last. */
    private static final class Run {
        final Char chr;
        int spawnedWave;

        Run(Char chr) {
            this.chr = chr;
        }
    }

    private static final Map<Field, Run> RUNS = new ConcurrentHashMap<>();

    private BlueberryFarm() {
    }

    public static boolean isFarm(int fieldId) {
        return fieldId == FARM;
    }

    public static boolean isFarm(Field field) {
        return field != null && isFarm(field.getId());
    }

    /** The level whose EXP a kill gives: the character's, at most 279, while in the farm. */
    public static int expLevel(int level, boolean inFarm) {
        return inFarm ? Math.min(level, EXP_LEVEL_CAP) : level;
    }

    /** The level range and the Zero rule; null when the character may use a pass or enter. */
    public static String levelRefusal(int level, int job, boolean zeroStoryDone) {
        if (level < MIN_LEVEL || level > MAX_LEVEL || JobConstants.isZero(job) && !zeroStoryDone) {
            return RULES;
        }
        return null;
    }

    public static String levelRefusal(Char chr) {
        return levelRefusal(chr.getLevel(), chr.getJob(), chr.getQuestManager().hasQuestCompleted(ZERO_STORY));
    }

    // the waves -------------------------------------------------------------------------------------------------------

    /** Blueberries defeated once waves 1 to {@code wave} are cleared. */
    public static int killsThrough(int wave) {
        int kills = 0;
        for (int i = 0; i < Math.min(wave, WAVE_SIZES.length); i++) {
            kills += WAVE_SIZES[i];
        }
        return kills;
    }

    /** The harvest progress (%) after this many monsters; the Giant's kill makes 100. */
    public static int progress(int totalKill) {
        return Math.min(100, totalKill * 100 / TOTAL_MOBS);
    }

    /** Monsters the wave still has to spawn when the character comes in with this many Blueberries defeated. */
    public static int toSpawn(int wave, int normal, boolean bossDown) {
        if (wave >= 1 && wave <= WAVE_SIZES.length) {
            return Math.max(0, killsThrough(wave) - normal);
        }
        return wave == BOSS_WAVE && !bossDown ? 1 : 0;
    }

    // the record ------------------------------------------------------------------------------------------------------

    static String timeLimitValue(long millis) {
        return ResetClock.wallTime(millis).format(TIME_LIMIT_FORMAT);
    }

    static String enterTimeValue(long millis) {
        return ResetClock.wallTime(millis).format(ENTER_TIME_FORMAT);
    }

    private static long parseTime(String value, DateTimeFormatter format) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        try {
            return LocalDateTime.parse(value, format).atZone(ResetClock.zone()).toInstant().toEpochMilli();
        } catch (DateTimeParseException e) {
            return 0;
        }
    }

    static long timeLimitOf(String value) {
        return parseTime(value, TIME_LIMIT_FORMAT);
    }

    static long enterTimeOf(String value) {
        return parseTime(value, ENTER_TIME_FORMAT);
    }

    private static String value(Char chr, String key) {
        Quest quest = chr.getQuestManager().getQuestById(RECORD);
        return quest == null ? null : quest.getProperty(key);
    }

    private static int intValue(Char chr, String key) {
        return (int) parse(value(chr, key));
    }

    public static long parse(String value) {
        try {
            return value == null || value.isEmpty() ? 0 : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** One key, sent as GMS sends each change: the whole record in its own message. */
    private static void put(Char chr, String key, Object value) {
        Quest quest = chr.getQuestManager().putExKeys(RECORD, Map.of(key, String.valueOf(value)));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }

    /**
     * True while the pass is open: access on, its 24 hours not over, and, once the character has been in, its 30
     * minutes not over. The Giant's kill turns access off.
     */
    public static boolean passInUse(boolean access, long timeLimit, int wave, long enterTime, long now) {
        if (!access || now >= timeLimit || wave >= DONE_WAVE) {
            return false;
        }
        return wave < 1 || enterTime <= 0 || now < enterTime + LIMIT_MS;
    }

    public static boolean passInUse(Char chr, long now) {
        return passInUse(intValue(chr, ACCESS) == 1, timeLimitOf(value(chr, TIME_LIMIT)), intValue(chr, WAVE),
                enterTimeOf(value(chr, ENTER_TIME)), now);
    }

    /** Milliseconds left of the 30 minutes for a character entering at {@code now}; the first entry starts them. */
    public static long remainingMs(int wave, long enterTime, long now) {
        return wave < 1 ? LIMIT_MS : remainingMs(enterTime, now);
    }

    /** Milliseconds left of the 30 minutes that started at {@code start} (none yet: all of them). */
    public static long remainingMs(long start, long now) {
        return start <= 0 ? LIMIT_MS : Math.max(0, start + LIMIT_MS - now);
    }

    /**
     * A pass used: a new harvest, in GMS's order (the keys it changes, alphabetically), then the map to go back to.
     * A pass used at the entrance keeps the map the last one was used in.
     */
    public static void openPass(Char chr, long now) {
        put(chr, ACCESS, 1);
        put(chr, BOSS, 0);
        put(chr, NORMAL, 0);
        put(chr, PROGRESS, 0);
        put(chr, TIME_LIMIT, timeLimitValue(now + ENTRY_WINDOW_MS));
        put(chr, TOTAL_KILL, 0);
        put(chr, WAVE, 0);
    }

    public static void setReturnMap(Char chr) {
        int fieldId = chr.getFieldID();
        if (fieldId != ENTRANCE && !isFarm(fieldId)) {
            put(chr, RETURN_MAP, fieldId);
        }
    }

    /** Where the entrance's way out leads: the map the pass was used in (Henesys if none). */
    public static int returnMap(Char chr) {
        int map = intValue(chr, RETURN_MAP);
        return map > 0 ? map : FieldConstants.HENESYS_FIELD_ID;
    }

    // in the farm -----------------------------------------------------------------------------------------------------

    /** The character came into its farm (enter_993300000): the first entry starts the 30 minutes. */
    public static void enter(Char chr) {
        Field field = chr.getField();
        if (!isFarm(field)) {
            return;
        }
        RUNS.keySet().removeIf(f -> f.getChars().isEmpty());
        long now = System.currentTimeMillis();
        int wave = intValue(chr, WAVE);
        long left;
        if (wave < 1) {
            put(chr, WAVE, 1);
            put(chr, ENTER_TIME, enterTimeValue(now));
            left = LIMIT_MS;
        } else {
            left = remainingMs(wave, enterTimeOf(value(chr, ENTER_TIME)), now);
        }
        for (OutPacket packet : entryPackets(left)) {
            chr.write(packet);
        }
        Run run = new Run(chr);
        RUNS.put(field, run);
        EventManager.addEvent(() -> timeUp(field, chr), left);
        EventManager.addEvent(() -> spawnWave(field, run), WAVE_DELAY_MS);
    }

    /** GMS at the entry: the no-EXP-effects notice, the progress window, the clock. */
    static List<OutPacket> entryPackets(long leftMs) {
        List<OutPacket> packets = new ArrayList<>();
        packets.add(UserPacket.progressMessageFont(ProgressMessageFontType.Normal2, ENTER_MESSAGE_FONT_SIZE,
                ProgressMessageColourType.GreyBlue, 0, ENTER_MESSAGE));
        packets.add(FieldPacket.openUI(HARVEST_UI));
        packets.add(FieldPacket.clock(ClockPacket.secondsClock((int) TimeUnit.MILLISECONDS.toSeconds(leftMs))));
        return packets;
    }

    private static boolean inFarm(Field field, Char chr) {
        return chr.isOnline() && chr.getField() == field;
    }

    private static void timeUp(Field field, Char chr) {
        if (inFarm(field, chr)) {
            leave(chr);
        }
    }

    /** Out to the entrance (Miho in the farm, the time limit, the harvest done). */
    public static void leave(Char chr) {
        Field field = chr.getField();
        if (field != null) {
            RUNS.remove(field);
        }
        chr.getScriptManager().warpInstanceOut(ENTRANCE, 0);
    }

    /** At the entrance (enter_993301000): the progress window closes, as GMS closes it there. */
    public static void atEntrance(Char chr) {
        chr.write(FieldPacket.closeUI(HARVEST_UI));
    }

    static void spawnWave(Field field, Run run) {
        Char chr = run.chr;
        if (RUNS.get(field) != run || !inFarm(field, chr)) {
            RUNS.remove(field, run);
            return;
        }
        int wave;
        int count;
        synchronized (run) {
            wave = intValue(chr, WAVE);
            if (wave <= run.spawnedWave) {
                return;
            }
            run.spawnedWave = wave;
            count = toSpawn(wave, intValue(chr, NORMAL), intValue(chr, BOSS) == 1);
        }
        if (wave == BOSS_WAVE) {
            if (count > 0) {
                spawn(field, GIANT_BLUEBERRY, 0, chr.getLevel());
            }
            return;
        }
        for (int i = 0; i < count; i++) {
            spawn(field, BLUEBERRY, ThreadLocalRandom.current().nextInt(SPAWN_MIN_X, SPAWN_MAX_X + 1), chr.getLevel());
        }
    }

    private static void spawn(Field field, int template, int x, int level) {
        Mob mob = MobData.getMobDeepCopyById(template);
        if (mob == null) {
            log.warn("Blueberry Farm: no monster {}", template);
            return;
        }
        ChangeableMobStats.scaleNearest(mob, level);
        Position pos = new Position(x, GROUND_Y);
        mob.setEnterTag(ENTER_TAG);
        mob.setNotRespawnable(true);
        mob.setField(field);
        mob.setPosition(pos.deepCopy());
        mob.setPrevPos(pos.deepCopy());
        mob.setHomePosition(pos.deepCopy());
        Foothold fh = field.findFootHoldBelow(pos);
        mob.setCurFoodhold(fh);
        mob.setHomeFoothold(fh);
        field.spawnLife(mob, null);
    }

    /** The EXP a farm monster gives before the killer's rates: the Giant's is 480 Blueberries'. */
    public static long killExp(Mob mob, long exp) {
        return mob.getTemplateId() == GIANT_BLUEBERRY && isFarm(mob.getField()) ? exp * GIANT_EXP_RATE : exp;
    }

    /** A farm monster fell: the record counts it; the last of a wave calls the next, the Giant ends the harvest. */
    public static void onMobKilled(Mob mob) {
        Field field = mob.getField();
        int template = mob.getTemplateId();
        if (!isFarm(field) || template != BLUEBERRY && template != GIANT_BLUEBERRY) {
            return;
        }
        Run run = RUNS.get(field);
        Char chr = run != null ? run.chr : mob.getMostDamageChar();
        if (chr == null || chr.getField() != field) {
            return;
        }
        boolean nextWave;
        synchronized (run != null ? run : chr) {
            nextWave = count(chr, template == GIANT_BLUEBERRY);
        }
        if (template == GIANT_BLUEBERRY) {
            harvested(field, chr);
        } else if (nextWave && run != null) {
            EventManager.addEvent(() -> spawnWave(field, run), WAVE_DELAY_MS);
        }
    }

    /**
     * The record after one kill, in GMS's order: totalKill, then for a Blueberry normal, restoreProgress when it
     * moves and the wave when it was the wave's last; for the Giant boss, restoreProgress 100, wave 17, access 0.
     *
     * @return whether the kill cleared a wave of Blueberries
     */
    static boolean count(Char chr, boolean giant) {
        int total = intValue(chr, TOTAL_KILL) + 1;
        put(chr, TOTAL_KILL, total);
        if (giant) {
            put(chr, BOSS, 1);
            put(chr, PROGRESS, 100);
            put(chr, WAVE, DONE_WAVE);
            put(chr, ACCESS, 0);
            return false;
        }
        int normal = intValue(chr, NORMAL) + 1;
        put(chr, NORMAL, normal);
        int progress = progress(normal);
        if (progress != intValue(chr, PROGRESS)) {
            put(chr, PROGRESS, progress);
        }
        int wave = intValue(chr, WAVE);
        if (wave >= 1 && wave <= WAVE_SIZES.length && normal >= killsThrough(wave)) {
            put(chr, WAVE, wave + 1);
            return true;
        }
        return false;
    }

    /** GMS: the message, the clear effect and its sound, then out to the entrance 5 seconds later. */
    private static void harvested(Field field, Char chr) {
        chr.write(WvsContext.message(MessagePacket.systemMessage(CLEAR_MESSAGE)));
        chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz(CLEAR_EFFECT, 0)));
        chr.write(FieldPacket.fieldEffect(FieldEffect.playSound(CLEAR_SOUND, CLEAR_SOUND_VOLUME)));
        EventManager.addEvent(() -> {
            if (inFarm(field, chr)) {
                leave(chr);
            }
        }, EXIT_DELAY_MS);
    }
}
