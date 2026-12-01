package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningWindows.Kind;
import net.swordie.ms.client.character.BurningWindows.Window;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;

import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;

/**
 * The Hyper Blink Tutorial window (UI 1802, UI.wz UIWindowEvent5.img HyperBlink), as GMS v272 answers it: the client
 * lists Spiegelette's entries by itself from the level, the story quests and record 102619; the server opens the window
 * from its icon (Spiegelette's greeting the first time) and answers an entry's Details button with her question.
 */
public final class HyperBlinkTutorial {

    public static final int WINDOW = 1802;
    static final int BUTTON_OPEN = 1002;
    /** UI.wz HyperBlink entities/N/childWnd:0/button:guideB id: 4000 + the entry */
    static final int BUTTON_DETAILS = 4000;
    /** UI.wz HyperBlink entities/N/childWnd:0/button:guideA id: 5000 + the entry (Replay once watched) */
    static final int BUTTON_REPLAY = 5000;
    static final int ENTRIES = 32;
    /** the 5th job guide record; guide=1 once Spiegelette has greeted */
    static final int GUIDE_RECORD = 102620;
    static final String GUIDE_KEY = "guide";
    private static final String GREETED = "1";
    private static final int SPIEGELETTE = 9063744;
    private static final String SCRIPT = "hyperBlinkTutorial";
    private static final DateTimeFormatter END = DateTimeFormatter.ofPattern("M/d/yyyy (EEE) hh:mm a", Locale.US);

    private HyperBlinkTutorial() {
    }

    /** @return whether the button was this window's */
    public static boolean onButton(Char chr, int window, int button) {
        if (window != WINDOW) {
            return false;
        }
        if (button == BUTTON_OPEN) {
            open(chr);
        } else if (button >= BUTTON_DETAILS && button < BUTTON_DETAILS + ENTRIES) {
            run(chr, "details", button - BUTTON_DETAILS);
        } else if (button >= BUTTON_REPLAY && button < BUTTON_REPLAY + ENTRIES) {
            run(chr, "details", button - BUTTON_REPLAY);
        }
        return true;
    }

    private static void open(Char chr) {
        ScriptManagerImpl sm = chr.getScriptManager();
        boolean first = !GREETED.equals(sm.getQRValue(GUIDE_RECORD, GUIDE_KEY));
        chr.write(FieldPacket.openUI(WINDOW));
        if (first) {
            sm.setQRValue(GUIDE_RECORD, GUIDE_KEY, GREETED);
            run(chr, "greet", 0);
        }
    }

    private static void run(Char chr, String action, int entry) {
        chr.getScriptManager().startScript(SPIEGELETTE, SCRIPT, ScriptType.Npc, Map.of("action", action, "entry", entry));
    }

    /** When Hyper Blink: Spiegelette's Spirit ends (Etc.wz HyperBlink/expSkillEndTime), as her greeting gives it. */
    public static String spiritEndText() {
        Window w = BurningWindows.of(Kind.HYPER_BLINK);
        return w == null ? "" : w.end().format(END);
    }
}
