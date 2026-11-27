package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;

import java.util.Map;

/**
 * The Sharenian Culvert (guild boss): Daedal in the Guild Base or the guild window's Culvert button lead to the Culvert
 * Entrance, the run goes through the Path to the Altar (150 s to reach the altar) to Arcanus's Altar (120 s against
 * Arcanus), and ends in the Path from the Altar. GMS keeps the map the character came from in quest-ex 100811 "rMap",
 * and the entrance's way out (portal ps_out, script gb_out) leads back there.
 */
public final class GuildCulvert {

    public static final int ENTRANCE = 941000000;
    public static final int FINISH = 941000001;
    public static final int PATH = 941000100;
    public static final int ALTAR = 941000200;
    public static final int DAEDAL = 2012041;
    public static final int ARCANUS = 9500800;
    public static final int SCARECROW = 9500806;

    /** Quest-ex record 100811: the return map ("rMap") and the week's best score ("weeklyRecord"). */
    static final int RECORD = 100811;
    static final String RETURN_KEY = "rMap";
    static final String BEST_KEY = "weeklyRecord";

    /** The Path to the Altar's clock: the altar must be reached within it. */
    public static final int PATH_SECONDS = 150;
    /** Arcanus's fight clock. */
    public static final int FIGHT_SECONDS = 120;
    /** From the altar's SET_FIELD to the 3-2-1 countdown, Arcanus, and from the finish to the warp out (GMS timings). */
    public static final int COUNT_START_MS = 4400;
    public static final int COUNT_STEP_MS = 1100;
    public static final int FIGHT_START_MS = 8800;
    public static final int FINISH_TO_WARP_MS = 2200;
    public static final int ARCANUS_X = 235;
    public static final int ARCANUS_Y = 95;
    static final String[] COUNTDOWN = {"3", "2", "1", "start"};
    static final String COUNT_SCREEN = "Effect/EventEffect.img/ChallengeMission/";
    static final String COUNT_SOUND = "Sound/MiniGame.img/multiBingo/";
    static final String FINISH_SCREEN = "Map/Effect.img/gloryGolem/finish";

    private GuildCulvert() {
    }

    /** Daedal's "Enter the Sharenian Culvert." in the Guild Base, and the guild window's Culvert button. */
    public static void enter(Char chr) {
        if (chr.getGuild() == null || chr.getFieldID() == ENTRANCE) {
            chr.dispose();
            return;
        }
        if (FieldConstants.teleportWouldBreak(chr, chr.getField())) {
            chr.chatMessage("You may not warp to that map.");
            chr.dispose();
            return;
        }
        Field entrance = chr.getOrCreateFieldByCurrentInstanceType(ENTRANCE);
        if (entrance == null) {
            chr.dispose();
            return;
        }
        int from = chr.getFieldID();
        if (!isCulvertField(from)) {
            Quest record = chr.getQuestManager().putExKeys(RECORD, Map.of(RETURN_KEY, String.valueOf(from)));
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
        }
        chr.write(FieldPacket.closeUI(GuildBaseReturn.GUILD_WINDOW));
        chr.warp(entrance);
    }

    /** The entrance's way out (gb_out): back to the map recorded on the way in, else the Guild Base. */
    public static void leave(Char chr) {
        int to = returnMap(chr);
        Field field = to > 0 && !isCulvertField(to) ? chr.getOrCreateFieldByCurrentInstanceType(to) : null;
        if (field == null || FieldConstants.teleportWouldBreak(chr, field)) {
            field = chr.getOrCreateFieldByCurrentInstanceType(GameConstants.GUILD_BASE);
        }
        if (field == null) {
            chr.dispose();
            return;
        }
        chr.warp(field);
    }

    public static int returnMap(Char chr) {
        return parse(value(chr, RETURN_KEY));
    }

    /** The week's best score Daedal shows at the entrance. */
    public static int weeklyBest(Char chr) {
        return parse(value(chr, BEST_KEY));
    }

    /**
     * Daedal on the Path to the Altar: the warp to the altar, where the path's clock no longer counts. The 3-2-1
     * countdown starts, then Arcanus and the fight's clock, and the instance ends when the fight and its finish are
     * over, which takes the character to the Path from the Altar.
     */
    public static void toAltar(Char chr) {
        Instance instance = chr.getInstance();
        Field altar = instance == null || chr.getFieldID() != PATH ? null : chr.getOrCreateFieldByCurrentInstanceType(ALTAR);
        if (altar == null) {
            chr.dispose();
            return;
        }
        chr.warp(altar);
        instance.setTimeoutNoBroadcast(altarSeconds());
        for (int i = 0; i < COUNTDOWN.length; i++) {
            String step = i < COUNTDOWN.length - 1 ? "Count/" + COUNTDOWN[i] : COUNTDOWN[i];
            String sound = COUNT_SOUND + COUNTDOWN[i] + "d";
            later(chr, altar, COUNT_START_MS + (long) i * COUNT_STEP_MS, () -> {
                chr.write(FieldPacket.fieldEffect(FieldEffect.topScreen(COUNT_SCREEN + step)));
                chr.write(FieldPacket.fieldEffect(FieldEffect.playSound(sound, 0)));
            });
        }
        later(chr, altar, FIGHT_START_MS, () -> {
            altar.spawnMob(ARCANUS, ARCANUS_X, ARCANUS_Y, false, 0);
            chr.write(FieldPacket.clock(ClockPacket.secondsClock(FIGHT_SECONDS)));
        });
        later(chr, altar, FIGHT_START_MS + FIGHT_SECONDS * 1000L,
                () -> chr.write(FieldPacket.fieldEffect(FieldEffect.topScreen(FINISH_SCREEN))));
    }

    /** A step of the altar's run; it is dropped when the character has left the altar (the instance's events stop). */
    private static void later(Char chr, Field altar, long delayMs, Runnable step) {
        chr.getScriptManager().addEvent(EventManager.addEvent(() -> {
            if (chr.getField() == altar) {
                step.run();
            }
        }, delayMs));
    }

    static int altarSeconds() {
        return (FIGHT_START_MS + FIGHT_SECONDS * 1000 + FINISH_TO_WARP_MS + 999) / 1000;
    }

    public static boolean isCulvertField(int fieldId) {
        return fieldId == ENTRANCE || fieldId == FINISH || fieldId == PATH || fieldId == ALTAR;
    }

    private static String value(Char chr, String key) {
        Quest quest = chr.getQuestManager().getQuestById(RECORD);
        return quest == null ? null : quest.getProperty(key);
    }

    private static int parse(String value) {
        if (value == null || !value.matches("\\d{1,9}")) {
            return 0;
        }
        return Integer.parseInt(value);
    }
}
