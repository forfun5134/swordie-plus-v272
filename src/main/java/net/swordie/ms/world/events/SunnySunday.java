package net.swordie.ms.world.events;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.SunnySundayMode;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Sunny Sunday: the perks of resources/data/sunny-sunday.tsv and the Special Sunny Sunday window, on Sundays in the
 * server's time zone unless the world's {@link ServerFeatures.Feature#SUNNY_SUNDAY} setting forces it on or off.
 */
public final class SunnySunday {
    private static final Logger log = LogManager.getLogger(SunnySunday.class);

    private static final int PERCENT = 100;

    public enum Perk {
        TREASURE_HUNTER_EXP("treasure_hunter_exp"),
        RUNE_MINUTES("rune_minutes"),
        RUNE_EXP_BUFF("rune_exp_buff"),
        COMBO_ORB_EXP("combo_orb_exp"),
        MONSTER_PARK_CLEAR_EXP("monster_park_clear_exp"),
        SOL_ERDA_HUNTING("sol_erda_hunting");

        private final String key;

        Perk(String key) {
            this.key = key;
        }

        public String getKey() {
            return key;
        }

        static Perk byKey(String key) {
            for (Perk perk : values()) {
                if (perk.key.equals(key)) {
                    return perk;
                }
            }
            return null;
        }
    }

    /** One perk the window lists: its value and the text after the line's bullet. */
    public record Line(Perk perk, int value, String text) {
    }

    /** The SET_FIELD window block (272 0x145f6ee70). */
    static final class Window {
        static final String UOL = "UI/UIWindowEvent.img/sundayMaple2";
        static final String ICON = "SpecialSunday";
        static final String TOOLTIP = "Check your Sunny Sunday perks!";
        static final String BULLET = "#sunday# ";
        /** the client's own line break escape, sent as these four characters */
        static final String LINE_BREAK = "\\r\\n";
        static final String DATE_STYLE = "#fnArial##fs15##fc0xFFB7EC00#";
        static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, MM/dd/yyyy", Locale.US);
        /** the window shows only while this is 1 (272 0x145f6ee30); GMS later sent 0 in one session, reason not known */
        static final boolean SHOWN = true;
        /** the pair the window is made with after its texts (272 0x145f6ee90) */
        static final int FIRST_VALUE = 55;
        static final int SECOND_VALUE = 440;

        private Window() {
        }
    }

    private static final Supplier<List<Line>> LINES = DataTable.cached("sunny-sunday", t -> {
        List<Line> lines = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            Perk perk = Perk.byKey(r.str("perk").trim());
            if (perk == null) {
                log.warn("sunny-sunday.tsv line {}: unknown perk {}", r.line(), r.str("perk"));
                continue;
            }
            lines.add(new Line(perk, r.i("value"), r.str("line")));
        }
        return Collections.unmodifiableList(lines);
    });

    private SunnySunday() {
    }

    public static List<Line> lines() {
        return LINES.get();
    }

    static Map<Perk, Integer> perks(List<Line> lines) {
        Map<Perk, Integer> perks = new EnumMap<>(Perk.class);
        for (Line line : lines) {
            perks.put(line.perk(), line.value());
        }
        return perks;
    }

    public static boolean isOn(FeatureValues settings, LocalDate day) {
        return switch (settings.choice(ServerFeatures.Feature.SUNNY_SUNDAY)) {
            case SunnySundayMode.ON -> true;
            case SunnySundayMode.OFF -> false;
            default -> day.getDayOfWeek() == DayOfWeek.SUNDAY;
        };
    }

    public static boolean isOn(FeatureValues settings) {
        return isOn(settings, ResetClock.today());
    }

    /** @return the perk's value while Sunny Sunday is on and lists it, else 0 */
    public static int perk(FeatureValues settings, Perk perk) {
        return isOn(settings) ? perks(lines()).getOrDefault(perk, 0) : 0;
    }

    /** @return the minutes between runes and of the rune cooldown: the perk's while it is on, else normal */
    public static int runeMinutes(FeatureValues settings, int normal) {
        int minutes = perk(settings, Perk.RUNE_MINUTES);
        return minutes > 0 ? minutes : normal;
    }

    public static int runeMinutes(Char chr, int normal) {
        return runeMinutes(ServerFeatures.forCharacter(chr), normal);
    }

    public static int runeMinutes(Field field, int normal) {
        return runeMinutes(ServerFeatures.forField(field), normal);
    }

    /** @return a rune EXP buff's EXP with the perk's percent of it added */
    public static int runeExpBuff(FeatureValues settings, int indieExp) {
        return (int) ((long) indieExp * (PERCENT + perk(settings, Perk.RUNE_EXP_BUFF)) / PERCENT);
    }

    /** @return the Combo Kill orb EXP rate (percent) with the perk's percent added */
    public static long comboOrbExpRate(FeatureValues settings, long rate) {
        return rate + perk(settings, Perk.COMBO_ORB_EXP);
    }

    /** @return a Monster Park clear's EXP at the perk's percent, or -1 while there is no such perk */
    public static long monsterParkClearExp(FeatureValues settings, long exp) {
        int percent = perk(settings, Perk.MONSTER_PARK_CLEAR_EXP);
        return percent > 0 ? exp * percent / PERCENT : -1;
    }

    /** @return the hunting Sol Erda energy drop chance at the perk's percent, else chance */
    public static int solErdaHuntingChance(FeatureValues settings, int chance) {
        int percent = perk(settings, Perk.SOL_ERDA_HUNTING);
        return percent > 0 ? (int) Math.min(Integer.MAX_VALUE, (long) chance * percent / PERCENT) : chance;
    }

    static String windowText(List<Line> lines) {
        StringBuilder sb = new StringBuilder();
        for (Line line : lines) {
            if (!sb.isEmpty()) {
                sb.append(Window.LINE_BREAK);
            }
            sb.append(Window.BULLET).append(line.text());
        }
        return sb.toString();
    }

    /** The window block of SET_FIELD: off, or on with what the window shows for that day. */
    public static void encodeWindow(OutPacket outPacket, boolean on, LocalDate day, List<Line> lines) {
        outPacket.encodeByte(on);
        if (!on) {
            return;
        }
        outPacket.encodeByte(Window.SHOWN);
        outPacket.encodeString(Window.UOL);
        outPacket.encodeString(Window.ICON);
        outPacket.encodeString(Window.TOOLTIP);
        outPacket.encodeString(windowText(lines));
        outPacket.encodeString(Window.DATE_STYLE + Window.DATE.format(day));
        outPacket.encodeInt(Window.FIRST_VALUE);
        outPacket.encodeInt(Window.SECOND_VALUE);
    }

    public static void encodeWindow(OutPacket outPacket, Char chr) {
        LocalDate today = ResetClock.today();
        encodeWindow(outPacket, isOn(ServerFeatures.forCharacter(chr), today), today, lines());
    }
}
