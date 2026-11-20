package net.swordie.ms.client.character;

import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.world.field.Field;

import java.util.Set;

/**
 * A new character's class tutorial: its first question (sm.askTutorialSkip, the job story's SKIP / PLAY screen of
 * {@link StorySkipModule}), where the character is in it, and the story skip's finish once it's over.
 */
public final class TutorialModule {

    /** Who asks (Maple Administrator, as in the tutorials' skip questions). */
    public static final int SPEAKER = 2007;
    /** The level a class without a tutorial is made at (with its 1st job). */
    private static final int TOWN_START_LEVEL = 10;

    private TutorialModule() {
    }

    /**
     * The first question of a class tutorial (sm.askTutorialSkip): the job story's SKIP / PLAY screen where the class
     * has one. Without it the tutorial plays; bots that skip the stories take the tutorial's own skip.
     *
     * @param destinationMap where the tutorial's skip takes the character
     * @return true to skip the tutorial
     */
    public static boolean askInTutorial(ScriptManagerImpl sm, Char chr, int destinationMap) {
        noteTutorial(sm, chr, destinationMap);
        return ServerHooks.skipsStories(chr) || Boolean.TRUE.equals(StorySkipModule.askInTutorial(sm, chr, true));
    }

    /**
     * @return whether the character took a class with @job and is past its Beginner job, so a tutorial map it is still
     * in takes the skip unasked (on GMS a character past the tutorial is never in one)
     */
    public static boolean isPastTutorial(Char chr) {
        return chr != null && chr.getQuestManager() != null && !JobConstants.isBeginnerJob(chr.getJob())
                && JobPathModule.isManaged(chr);
    }

    /** @return whether the character's class starts in a town without a playable tutorial on this server */
    static boolean hasNoTutorial(Char chr) {
        int job = chr.getJob();
        return JobConstants.isLynn(job) || JobConstants.isPinkBean(job) || JobConstants.isYeti(job);
    }

    /**
     * @return whether a new character of a class without a tutorial still gets the job story's SKIP / PLAY screen,
     * which its tutorial would ask on GMS (not after a job path was chosen with @job)
     */
    static boolean storyScreenDue(Char chr) {
        return StorySkipModule.choiceOpen(chr) && hasNoTutorial(chr) && chr.getLevel() <= TOWN_START_LEVEL
                && !JobPathModule.isManaged(chr);
    }

    /**
     * The job story's SKIP / PLAY screen of a class without a tutorial (storySkip.py, after logging in), then the
     * Burning greeting it held back. SKIP is finished by the same script.
     */
    public static void askStoryScreen(ScriptManagerImpl sm, Char chr) {
        if (storyScreenDue(chr)) {
            StorySkipModule.askInTutorial(sm, chr, true);
            BurningModule.onLogin(chr);
        }
    }

    public static void onLogin(Char chr) {
        if (chr != null && chr.getQuestManager() != null) {
            if (tutorialRecord(chr) == null) {
                StorySkipModule.schedule(chr);
            }
        }
        BossUiAccess.onLogin(chr);
    }

    /** Called on every map change (Events#onWarp). */
    public static void onWarp(Char chr, Field newField) {
        noteTutorialLeft(chr, newField);
        if (newField != null && newField.getInstance() == null) {
            if (chr.getQuestManager() != null && tutorialRecord(chr) == null) {
                StorySkipModule.schedule(chr); // landed after the tutorial's skip
            }
            BossUiAccess.showNewlyDue(chr);
        }
    }

    /**
     * Server-only record of the class tutorial a character is in: the tutorial's first script (the one that asks
     * sm.askTutorialSkip), its map, the skip's destination, and the job and level then. Cleared on reaching the
     * destination or any town.
     */
    private static final int TUTORIAL_QR = 89999973;

    /** The tutorials' first scripts. */
    private static final Set<String> TUTORIAL_SCRIPTS = Set.of("PTtutor000", "Resi_tutor10", "angelic_tuto0",
            "aranTutorAlone", "enter_140090010", "cannon_tuto_01", "cannon_tuto_start", "ds_tuto_0_0", "dubl2Tuto0", "enter_130030000", "enter_875003000",
            "enter_331001110", "enter_402090000", "enter_693007000", "enter_867172055", "enter_910090301", "enter_993267320", "enter_940200500", "enter_993166000", "enter_993166400",
            "enter_illium_hunt1", "enter_993162001", "enter_993164003", "eunwol_tuto_illust", "evanAlone", "goAdventure", "kaiser_tuto_0_0",
            "kenjiTutoDirection", "lightning_tuto_1_0", "map_913070000", "merTutorDrecotion00", "newKannaTuto", "np_tuto_0_0_before",
            "q59000_tuto", "xn_tuto_0_0", "zeroProl000", "enter_993299700", "enter_993166800", "enter_993165501",
            "enter_993167300", "enter_940202001", "enter_993164001", "newHayatoTuto", "enter_993218100", "enter_910090300",
            "enter_993217970", "enter_993160100", "enter_875011000");

    private static String scriptBaseName(String name) {
        return name != null && name.endsWith(".py") ? name.substring(0, name.length() - 3) : name;
    }

    private static void noteTutorial(ScriptManagerImpl sm, Char chr, int destinationMap) {
        if (chr == null || chr.getQuestManager() == null) {
            return;
        }
        for (ScriptType type : new ScriptType[]{ScriptType.FirstEnterField, ScriptType.Field}) {
            var si = sm.getScriptInfoByType(type);
            String name = si == null || !si.isActive() ? null : scriptBaseName(si.getScriptName());
            if (name != null && TUTORIAL_SCRIPTS.contains(name)) {
                chr.getQuestManager().setHiddenRecord(TUTORIAL_QR, String.format("%s;%d;%d;%d;%d", name,
                        chr.getFieldID(), destinationMap, chr.getJob(), chr.getLevel()));
                return;
            }
        }
    }

    private static void noteTutorialLeft(Char chr, Field newField) {
        if (chr == null || newField == null || chr.getQuestManager() == null) {
            return;
        }
        String[] rec = tutorialRecord(chr);
        if (rec == null) {
            return;
        }
        boolean town = newField.getInfo() != null && newField.getInfo().isTown()
                && !FieldConstants.isEventBlockField(newField.getId());
        if (town || String.valueOf(newField.getId()).equals(rec[2]) || !sameTutorialJob(chr, rec)) {
            chr.getQuestManager().setHiddenRecord(TUTORIAL_QR, "");
        }
    }

    /** @return the record's parts (script, map, destination, job, level), or null */
    private static String[] tutorialRecord(Char chr) {
        String rec = chr.getQuestManager().getHiddenRecord(TUTORIAL_QR);
        if (rec == null || rec.isEmpty()) {
            return null;
        }
        String[] parts = rec.split(";");
        return parts.length == 5 ? parts : null;
    }

    /** @return false once the character advanced past the job it had when the tutorial started (the tutorial ended) */
    private static boolean sameTutorialJob(Char chr, String[] rec) {
        try {
            return chr.getJob() == Integer.parseInt(rec[3]) || JobConstants.isBeginnerJob(chr.getJob())
                    || chr.getLevel() < GameConstants.JOB_PATH_MIN_LEVEL;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
