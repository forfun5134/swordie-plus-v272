package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.QuietQuests;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntPredicate;
import java.util.function.IntSupplier;
import java.util.function.ToIntFunction;

/**
 * The job story choice a new character gets first (UI.wz StoryUI.img/tutoskipUI, AskStoryUI):
 * <ul>
 * <li>screen 0: SKIP (button 1000) or PLAY (1001). PLAY plays the class tutorial.</li>
 * <li>screen 1 after SKIP: skip entirely (1000), story summary (1001), back (2000).</li>
 * <li>SKIP runs the tutorial's own skip, then (on landing) picks the class where the beginner job leads to several
 * (screens 2-10: Explorer class and job, Cygnus, Resistance, Demon), advances to the 1st job, levels to 30, advances
 * to the 2nd job and completes the class's Story &gt; Job quests up to Lv. 30 (resources/story-skip.tsv). The summary
 * shows the completed texts of some of those quests (resources/story-summary.tsv). Zero: screens 12/13, Lv. 120.</li>
 * </ul>
 * Asked from the tutorial's first script (sm.askTutorialSkip, {@link TutorialModule#askInTutorial}), or after logging
 * in for a class without a tutorial ({@link TutorialModule#askStoryScreen}). Bots never see it.
 */
public final class StorySkipModule {

    private static final Logger log = LogManager.getLogger(StorySkipModule.class);

    /** Server-only record: "" not asked, "play", "skip;&lt;summary 0/1&gt;" (to finish), "done". */
    static final int STORY_QR = 89999943;
    private static final String SCRIPT = "storySkip";

    private static final String UI = "UI/StoryUI.img/tutoskipUI/";
    private static final String STORY_UI_KEY = "key";
    private static final byte STORY_UI_TYPE = 1;
    private static final int STORY_UI_FADE_MS = 300;
    private static final int SKIP = 1000;
    private static final int PLAY = 1001;
    private static final int SUMMARY = 1001;
    private static final int BACK = 2000;
    private static final int FIRST_CARD = 1000; // a card screen's buttons count up from here

    static final int TARGET_LEVEL = 30;
    static final int ZERO_TARGET_LEVEL = 120;
    private static final int PARTEM_FIRST_FIELD = 910090301; // Partem Ruins Interior 1, the Pathfinder tutorial's start
    private static final int PARTEM_LAST_FIELD = 910090314; // Karuppa Town
    private static final int PARTEM_ABYSS_FIELD = 910090350; // Deathly Abyss
    private static final int DUAL_BLADE_SUB_JOB = 1;
    private static final int CANNONEER_SUB_JOB = 2;
    /** one a second: a welcome or Burning window can stay open a few minutes */
    private static final int MAX_START_TRIES = 300;
    private static final int FIELD_SCRIPT_WAIT_TRIES = 50;
    private static final long FIELD_SCRIPT_WAIT_MS = 100;

    /** Explorer class card (screen 2, buttons 1000-1004) -> its job screen and finals in button order. */
    private static final int[][] EXPLORER_JOBS = {
            {3, 112, 122, 132}, {4, 212, 222, 232}, {5, 322, 312}, {6, 422, 412}, {7, 512, 522}};
    /** Beginner job -> its job screen and finals in button order. */
    private static final Map<Integer, int[]> BEGINNER_SCREENS = Map.of(
            1000, new int[]{8, 1112, 1212, 1312, 1412, 1512},
            3000, new int[]{9, 3712, 3212, 3312, 3512},
            3001, new int[]{10, 3112, 3122});

    /** GMS v272's record of a job story skip in progress. */
    static final int SKIP_RECORD = 36419;
    /** The steps of a job advancement in GMS's skip: the job, its SP, its Max MP, the slots, the items, the skills. */
    private static final int STEPS_PER_ADVANCEMENT = 6;
    private static final int LAST_STEP = 13;

    private static final Set<Integer> scheduled = ConcurrentHashMap.newKeySet();

    private StorySkipModule() {
    }

    // ------------------------------------------------------------------------------------------------- asking

    /**
     * @return whether the choice is shown to this character (and, once made, answered from the record)
     */
    private static boolean applies(Char chr) {
        return chr != null && chr.getQuestManager() != null && !ServerHooks.isAutomated(chr)
                && hasSkip(chr.getJob());
    }

    /**
     * @return whether this character's world offers the job story skip. Interactive worlds always do; Heroic worlds
     * keep the story_skip setting (off in the GMS-like and Heroic presets), where the tutorial plays instead
     */
    public static boolean skipOffered(Char chr) {
        return chr == null || chr.getWorld() == null || !chr.getWorld().isReboot()
                || ServerFeatures.forCharacter(chr)
                .on(ServerFeatures.Feature.STORY_SKIP);
    }

    /** @return whether characters of this job get the skip (Beast Tamer, Pink Bean and Yeti have no job path) */
    static boolean hasSkip(int job) {
        return JobConstants.isZero(job) || !JobConstants.isBeastTamer(job) && !JobPathModule.isUnsupportedClass(job);
    }

    /**
     * The tutorial's first question.
     *
     * @return true to skip, false to play, null when this character isn't asked here (the tutorial plays)
     */
    static Boolean askInTutorial(ScriptManagerImpl sm, Char chr, boolean newCharacter) {
        if (!applies(chr)) {
            return null;
        }
        String rec = record(chr);
        if ("play".equals(rec)) {
            return false;
        }
        if (rec.startsWith("skip") || rec.startsWith(APPLIED)) {
            return true; // the tutorial's script ran again before the skip finished
        }
        if (!rec.isEmpty() || !newCharacter || !skipOffered(chr)) {
            return null;
        }
        boolean zero = JobConstants.isZero(chr.getJob());
        int first = zero ? 12 : 0;
        int second = zero ? 13 : 1;
        while (true) {
            int a = sm.sendAskStoryUI(UI + first, STORY_UI_KEY, STORY_UI_TYPE);
            if (a == PLAY) {
                setRecord(chr, "play");
                log.info(chr.getName() + " chose to play the job story");
                // GMS fades the screen and closes the story UI
                sm.showFade(STORY_UI_FADE_MS);
                sm.closeStoryUI(STORY_UI_KEY);
                if (JobConstants.isLethe(chr.getJob())) {
                    BurningModule.onLogin(chr);
                }
                return false;
            }
            if (a != SKIP) {
                continue; // closed: ask again
            }
            // GMS asks the class's cards between the two screens
            Integer finalJob = zero ? null : pickFinalJob(sm, chr);
            sm.showFade(STORY_UI_FADE_MS);
            int b = sm.sendAskStoryUI(UI + second, STORY_UI_KEY, STORY_UI_TYPE);
            if (b == BACK || (b != SKIP && b != SUMMARY)) {
                continue;
            }
            setRecord(chr, "skip;" + (b == SUMMARY ? 1 : 0) + (finalJob == null ? "" : ";" + finalJob));
            if (!zero) {
                sendSkipRecord(chr, "skip=1");
            }
            log.info(chr.getName() + " chose to skip the job story" + (b == SUMMARY ? " (with the summary)" : ""));
            return true;
        }
    }

    private static String record(Char chr) {
        String rec = chr.getQuestManager().getHiddenRecord(STORY_QR);
        return rec == null ? "" : rec;
    }

    private static void setRecord(Char chr, String value) {
        chr.getQuestManager().setHiddenRecord(STORY_QR, value);
    }

    /** @return whether this character is still to make its SKIP / PLAY choice */
    public static boolean choiceOpen(Char chr) {
        return applies(chr) && record(chr).isEmpty() && skipOffered(chr);
    }

    /** @return whether a SKIP still has to be finished */
    public static boolean isPending(Char chr) {
        return chr != null && chr.getQuestManager() != null
                && (record(chr).startsWith("skip") || record(chr).startsWith(APPLIED));
    }

    /** @return whether storySkip.py has something to do: a SKIP to finish or a town start's screen to ask */
    private static boolean isDue(Char chr) {
        return isPending(chr) || TutorialModule.storyScreenDue(chr);
    }

    /** Record of a skip whose levels, jobs and quests are done (in the tutorial), its dialogs still to come. */
    private static final String APPLIED = "applied";

    /**
     * SKIP chosen in a tutorial: as GMS, the levels, the job advancements and the story quests come at once in the
     * tutorial's map, and the tutorial's warp then goes to the class's town. The summary and the closing dialog follow
     * in the town ({@link #run}).
     */
    public static boolean applyInTutorial(Char chr) {
        String rec = record(chr);
        String[] parts = rec.split(";");
        if (!rec.startsWith("skip") || parts.length < 3 || JobConstants.isZero(chr.getJob())) {
            return false; // no class picked yet or Zero: the scheduled run does it all
        }
        int finalJob;
        try {
            finalJob = Integer.parseInt(parts[2]);
        } catch (NumberFormatException e) {
            log.error("Story skip: bad record " + rec + " of " + chr.getName());
            return false;
        }
        int done;
        QuietQuests.begin(chr);
        try {
            done = levelUpTo(chr, finalJob);
        } finally {
            QuietQuests.end(chr, false);
        }
        setRecord(chr, APPLIED + ";" + parts[1]);
        int town = townAfterSkip(chr);
        if (town > 0) {
            chr.setStorySkipLanding(town);
        }
        log.info(String.format("%s skipped the job story: level %d, job %d, %d quests completed", chr.getName(),
                chr.getLevel(), chr.getJob(), done));
        return true;
    }

    /** @return the field a tutorial's warp goes to: the class's town right after its skip was applied, else fieldId */
    public static int landingField(Char chr, int fieldId) {
        int town = chr == null ? 0 : chr.getStorySkipLanding();
        if (town <= 0) {
            return fieldId;
        }
        chr.setStorySkipLanding(0);
        return town;
    }

    /**
     * Luminous's Light or Dark choice in its tutorial's skip branch: screen 11 (Light 1000, Dark 1001) during a SKIP.
     *
     * @return 0 Light, 1 Dark, or -1 when no SKIP is under way (the tutorial asks with its own menu)
     */
    public static int askLuminousPath(ScriptManagerImpl sm, Char chr) {
        if (!isPending(chr)) {
            return -1;
        }
        while (true) {
            int a = sm.sendAskStoryUI(UI + 11, STORY_UI_KEY, STORY_UI_TYPE);
            if (a == SKIP || a == SKIP + 1) {
                return a - SKIP;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------- finishing

    /**
     * Called when the character left its tutorial (or logged in outside it) with a SKIP to finish, or logged in as a
     * class without a tutorial still to be asked.
     */
    static void schedule(Char chr) {
        if (!isDue(chr) || !scheduled.add(chr.getId())) {
            return;
        }
        tryStart(chr, 0);
    }

    private static void tryStart(Char chr, int tries) {
        EventManager.addEvent(() -> {
            try {
                if (!chr.isOnline() || chr.getClient() == null || chr.getField() == null || !isDue(chr)) {
                    scheduled.remove(chr.getId());
                    return;
                }
                var sm = chr.getScriptManager();
                boolean busy = sm.isActive(ScriptType.Npc) || sm.isActive(ScriptType.Quest)
                        || sm.isActive(ScriptType.Field) || sm.isActive(ScriptType.FirstEnterField)
                        || sm.isWaitingForAnswer() || sm.isUiLocked();
                if (busy) {
                    if (tries < MAX_START_TRIES) {
                        tryStart(chr, tries + 1);
                    } else {
                        scheduled.remove(chr.getId()); // tried again on the next map change or login
                    }
                    return;
                }
                scheduled.remove(chr.getId());
                sm.startScript(TutorialModule.SPEAKER, SCRIPT, ScriptType.Npc);
            } catch (Exception e) {
                scheduled.remove(chr.getId());
                log.error("Could not finish the story skip of " + chr.getName(), e);
            }
        }, tries == 0 ? 1500 : 1000);
    }

    /** scripts/npc/storySkip.py: the class choice where needed, Lv. 30 and the 2nd job, the quests, the summary. */
    public static void run(ScriptManagerImpl sm, Char chr) {
        if (!isPending(chr)) {
            return;
        }
        String rec = record(chr);
        boolean applied = rec.startsWith(APPLIED);
        String[] parts = rec.split(";");
        boolean summary = parts.length > 1 && "1".equals(parts[1]);
        boolean zero = JobConstants.isZero(chr.getJob());
        int target = zero ? ZERO_TARGET_LEVEL : TARGET_LEVEL;
        if (!applied) {
            int done;
            QuietQuests.begin(chr); // the quests reach the client with a map reload, not as a notice each
            try {
                if (!zero) {
                    Integer finalJob = parts.length > 2 ? Integer.valueOf(parts[2]) : pickFinalJob(sm, chr);
                    if (finalJob == null) {
                        sm.setSpeakerID(TutorialModule.SPEAKER);
                        sm.sendSayOkay("Your job story couldn't be skipped from here. Carry on with your class's quests.");
                        setRecord(chr, "done");
                        log.warn("Story skip: no class path for " + chr.getName() + " (job " + chr.getJob() + ")");
                        return;
                    }
                    done = levelUpTo(chr, finalJob);
                } else {
                    for (int level = chr.getLevel(); level < target; level++) {
                        chr.gainOneLevel();
                    }
                    // the weapon window and the later chapters
                    for (int q : new int[]{QuestConstants.LAPIS_LAZULI,
                            QuestConstants.ZERO_LAST_QUEST}) {
                        if (!chr.getQuestManager().hasQuestCompleted(q)) {
                            chr.getQuestManager().completeQuest(q, false);
                        }
                    }
                    done = completeStoryQuests(chr);
                    finishSkip(chr);
                }
            } finally {
                QuietQuests.end(chr, true);
            }
            log.info(String.format("%s skipped the job story: level %d, job %d, %d quests completed", chr.getName(),
                    chr.getLevel(), chr.getJob(), done));
        }
        setRecord(chr, "done");
        int town = townAfterSkip(chr);
        if (town > 0 && chr.getFieldID() != town) {
            chr.warp(town);
            awaitFieldScripts(sm);
        }
        if (JobConstants.isLethe(chr.getJob())) {
            BurningModule.onLogin(chr);
            if (!summary && HyperBlink.offerAfterStorySkip(chr, sm)) {
                return;
            }
        }
        sm.setSpeakerID(TutorialModule.SPEAKER);
        sm.removeEscapeButton();
        if (summary) {
            showSummary(sm, chr);
        }
        sm.sendSayOkay(String.format("Your job story up to #bLv. %d#k is complete. You can carry on from here as "
                + "#b%s#k.", target, JobPathModule.getClassName(chr.getJob(), chr.getSubJob())));
    }

    /**
     * Lv. 30 along the class's path with its job advancements (GMS's skip steps), then the story quests.
     *
     * @return how many story quests were completed
     */
    private static int levelUpTo(Char chr, int finalJob) {
        boolean kit = JobConstants.isBeginnerJob(chr.getJob());
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        sendStep(chr, 0);
        kit = advanceUpTo(chr, path, chr.getLevel(), finalJob, kit);
        for (int level = chr.getLevel(); level < TARGET_LEVEL; level++) {
            chr.gainOneLevel();
            kit = advanceUpTo(chr, path, chr.getLevel(), finalJob, kit);
        }
        JobMedalModule.check(chr);
        int done = completeStoryQuests(chr);
        sendStep(chr, LAST_STEP);
        finishSkip(chr);
        return done;
    }

    private static void finishSkip(Char chr) {
        AutoAbilityModule.onLevelUp(chr); // AP saved up as a beginner and from the advancements
        AutoSkillPointModule.onLevelUp(chr);
        ClassQuestSetupModule.onLogin(chr);
    }

    /**
     * The town's enter script starts with the warp and takes over the dialog state: a Say sent meanwhile waits on it,
     * and the script's end (or its dispose()) drops that Say's script while the client still shows it.
     */
    private static void awaitFieldScripts(ScriptManagerImpl sm) {
        for (int i = 0; i < FIELD_SCRIPT_WAIT_TRIES
                && (sm.isActive(ScriptType.Field) || sm.isActive(ScriptType.FirstEnterField)); i++) {
            try {
                Thread.sleep(FIELD_SCRIPT_WAIT_MS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        sm.resumeNpcScript(TutorialModule.SPEAKER, SCRIPT);
    }

    /** @return the class's last job, asking with the class/job cards where the job still leads to several */
    private static Integer pickFinalJob(ScriptManagerImpl sm, Char chr) {
        List<Integer> active = JobPathModule.getActivePath(chr);
        if (!active.isEmpty()) {
            return active.get(active.size() - 1); // @job was used before the skip finished
        }
        int job = chr.getJob();
        int subJob = chr.getSubJob();
        Integer tutorialClass = classOfTutorialField(chr.getFieldID());
        if (job == JobEnum.BEGINNER.getJobId() && tutorialClass != null) {
            return tutorialClass; // a Pathfinder is still a beginner when its tutorial asks the skip
        }
        IntPredicate confirm = finalJob -> confirmJob(sm, finalJob);
        if (isExplorerBeginner(job, subJob)) {
            return pickExplorerJob(() -> sm.sendAskStoryUI(UI + 2, STORY_UI_KEY, STORY_UI_TYPE),
                    screen -> askCards(sm, screen), confirm);
        }
        int[] cards = cardsFor(job, subJob);
        if (cards != null) {
            while (true) {
                int finalJob = askCards(sm, cards);
                if (confirm.test(finalJob)) {
                    return finalJob;
                }
            }
        }
        List<Integer> finals = finalJobsFor(job, subJob);
        return finals.size() == 1 ? finals.get(0) : null;
    }

    /**
     * The Pathfinder's tutorial (Partem, 910090301-910090314 and 910090350) runs as a beginner with no sub job, like an
     * Explorer's, and makes it a Pathfinder (301) only after the skip is chosen.
     *
     * @return the last job of the class whose tutorial this field is in, or null when the field doesn't tell
     */
    static Integer classOfTutorialField(int fieldId) {
        boolean partem = fieldId >= PARTEM_FIRST_FIELD && fieldId <= PARTEM_LAST_FIELD || fieldId == PARTEM_ABYSS_FIELD;
        return partem ? JobEnum.PATHFINDER_4.getJobId() : null;
    }

    private static boolean isExplorerBeginner(int job, int subJob) {
        return job == JobEnum.BEGINNER.getJobId() && subJob != DUAL_BLADE_SUB_JOB && subJob != CANNONEER_SUB_JOB;
    }

    /** @return the job cards asked for this job (screen, then the finals in button order), or null when none are */
    static int[] cardsFor(int job, int subJob) {
        if (JobConstants.isBeginnerJob(job)) {
            return BEGINNER_SCREENS.get(job);
        }
        if (finalJobsFor(job, subJob).size() > 1) { // an Explorer 1st job
            for (int[] e : EXPLORER_JOBS) {
                if (JobPathModule.getJobPath(e[1]).get(0) == job) {
                    return e;
                }
            }
        }
        return null;
    }

    /**
     * Level-independent: a tutorial may finish below Lv. 10, where {@link JobPathModule#getChoices} has nothing yet.
     *
     * @return the last jobs of the classes a character of this job can still become
     */
    static List<Integer> finalJobsFor(int job, int subJob) {
        List<Integer> res = new ArrayList<>();
        if (!JobConstants.isBeginnerJob(job)) {
            JobPathModule.getClassesContaining(job, subJob).forEach(c -> res.add(c.getFinalJob()));
            return res;
        }
        if (job == JobEnum.BEGINNER.getJobId()) {
            if (subJob == DUAL_BLADE_SUB_JOB) {
                res.add(JobEnum.BLADE_MASTER.getJobId());
            } else if (subJob == CANNONEER_SUB_JOB) {
                res.add(JobEnum.CANNON_MASTER.getJobId());
            } else {
                for (int[] e : EXPLORER_JOBS) {
                    for (int i = 1; i < e.length; i++) {
                        res.add(e[i]);
                    }
                }
            }
            return res;
        }
        int[] screen = BEGINNER_SCREENS.get(job);
        if (screen != null) {
            for (int i = 1; i < screen.length; i++) {
                res.add(screen[i]);
            }
            return res;
        }
        for (JobPathModule.ClassChoice c : JobPathModule.getAllChoices()) {
            List<Integer> path = JobPathModule.getJobPath(c.getFinalJob());
            JobEnum first = path.isEmpty() ? null : JobEnum.getJobById(path.get(0));
            if (first != null && first.getBeginnerJobId() == job) {
                res.add(c.getFinalJob());
            }
        }
        return res;
    }

    /**
     * The Explorer class card, then that class's job card, then a confirmation. The job cards (UI.wz
     * tutoskipUI/3-7) have no back button, so a wrong class could only be undone by quitting the game: No on the
     * confirmation goes back to the class card.
     *
     * @return the chosen final job
     */
    static int pickExplorerJob(IntSupplier askClass,
                               ToIntFunction<int[]> askJob,
                               IntPredicate confirm) {
        while (true) {
            int a = askClass.getAsInt();
            if (a < FIRST_CARD || a >= FIRST_CARD + EXPLORER_JOBS.length) {
                continue;
            }
            int finalJob = askJob.applyAsInt(EXPLORER_JOBS[a - FIRST_CARD]);
            if (confirm.test(finalJob)) {
                return finalJob;
            }
        }
    }

    /** @return whether the player keeps the job just picked (No shows the class choice again) */
    private static boolean confirmJob(ScriptManagerImpl sm, int finalJob) {
        JobPathModule.ClassChoice choice = JobPathModule.getChoice(finalJob);
        String name = choice == null ? "this class" : choice.getName();
        return sm.sendAskYesNo(String.format("Become a #b%s#k?\r\n\r\nChoose #bNo#k to pick your class again.", name));
    }

    /** @param screen the screen number, then the finals in button order (1000, 1001, ...) */
    private static int askCards(ScriptManagerImpl sm, int[] screen) {
        while (true) {
            int a = sm.sendAskStoryUI(UI + screen[0], STORY_UI_KEY, STORY_UI_TYPE);
            int i = a - FIRST_CARD + 1;
            if (i >= 1 && i < screen.length) {
                return screen[i];
            }
        }
    }

    /**
     * Advances along the path through every job whose advancement level the character has reached, in the order of
     * GMS's skip with its steps: the job, its SP, the class's own stats, the inventory tabs, then the 1st job's skills
     * and items or the 2nd job's items and skills. The class's starter kit comes with the 1st job's items; no AP
     * besides the job's own (GMS: INT 63 at Lv. 11).
     *
     * @return whether the starter kit is still to be given
     */
    private static boolean advanceUpTo(Char chr, List<Integer> path, int level, int finalJob, boolean kit) {
        int[] levels = JobPathModule.getAdvanceLevels(path);
        boolean changed = false;
        for (int i = 0; i < path.size() && i < levels.length; i++) {
            int job = path.get(i);
            int tier = JobConstants.getAdvancementTier(job);
            if (levels[i] > level || JobConstants.getAdvancementTier(chr.getJob()) >= tier) {
                continue;
            }
            if (chr.advanceJob(job, false) < 0) {
                continue;
            }
            int first = (tier - 1) * STEPS_PER_ADVANCEMENT + 1;
            boolean steps = tier <= 2;
            sendStep(chr, steps, first);
            sendStep(chr, steps, first + 1);
            JobPathModule.giveClassAdvancementStats(chr, path, i);
            sendStep(chr, steps, first + 2);
            chr.growInventories();
            sendStep(chr, steps, first + 3);
            // GMS's 1st job learns its skills before its items come, the 2nd job after
            if (tier == 1) {
                AutoSkillPointModule.onJobAdvance(chr);
                sendStep(chr, steps, first + 4);
                kit = giveItems(chr, path, i, finalJob, kit);
            } else {
                kit = giveItems(chr, path, i, finalJob, kit);
                sendStep(chr, steps, first + 4);
                AutoSkillPointModule.onJobAdvance(chr);
            }
            sendStep(chr, steps, first + 5);
            if (steps) {
                sendSkipRecord(chr, skipValue(tier, first + STEPS_PER_ADVANCEMENT - 1));
            }
            changed = true;
        }
        if (changed) {
            JobPathModule.sendJobAndSp(chr);
        }
        return kit;
    }

    /** @return whether the starter kit is still to be given */
    private static boolean giveItems(Char chr, List<Integer> path, int index, int finalJob, boolean kit) {
        JobPathModule.giveClassAdvancementItems(chr, path, index);
        if (kit) {
            JobStarterKit.giveMissing(chr, finalJob);
        }
        JobMedals.give(chr, path, index);
        return false;
    }

    private static void sendStep(Char chr, boolean steps, int step) {
        if (steps) {
            sendStep(chr, step);
        }
    }

    /** Steps 1-6 are the 1st job's, 7-12 the 2nd job's: a step carries the advancements finished before it. */
    private static void sendStep(Char chr, int step) {
        sendSkipRecord(chr, skipValue(Math.min(2, Math.max(0, (step - 1) / STEPS_PER_ADVANCEMENT)), step));
    }

    static String skipValue(int advancementsDone, int step) {
        return "skip=1" + (advancementsDone >= 1 ? ";1st=1" : "") + (advancementsDone >= 2 ? ";2nd=1" : "")
                + ";step=" + step;
    }

    private static void sendSkipRecord(Char chr, String value) {
        QuestManager qm = chr.getQuestManager();
        Quest record = qm.getQuestById(SKIP_RECORD);
        if (record == null) {
            record = new Quest(SKIP_RECORD, QuestStatus.NotStarted);
            qm.getQuests().put(SKIP_RECORD, record);
        }
        record.setQrValue(value);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    // ------------------------------------------------------------------------------------------------- data

    private record StoryRow(Set<Integer> jobs, int level, List<Integer> quests, int town) {
    }

    private record SummaryLine(String title, String text) {
    }

    private static volatile List<StoryRow> rows;
    private static volatile Map<Integer, List<SummaryLine>> summaries;

    private static void load() {
        if (rows != null) {
            return;
        }
        List<StoryRow> r = new ArrayList<>();
        Map<Integer, List<SummaryLine>> s = new HashMap<>();
        Map<String, Integer> keyIndex = new HashMap<>();
        try {
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "story-skip.tsv"),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("\t", -1);
                if (c.length < 4) {
                    continue;
                }
                Set<Integer> jobs = new HashSet<>();
                for (String j : c[1].split(",")) {
                    jobs.add(Integer.parseInt(j.trim()));
                }
                List<Integer> quests = new ArrayList<>();
                for (String q : c[3].split(",")) {
                    if (!q.isBlank()) {
                        quests.add(Integer.parseInt(q.trim()));
                    }
                }
                keyIndex.put(c[0], r.size());
                int town = c.length > 4 && !c[4].isBlank() ? Integer.parseInt(c[4].trim()) : 0;
                r.add(new StoryRow(jobs, Integer.parseInt(c[2].trim()), quests, town));
            }
            for (String line : Files.readAllLines(Path.of(ServerConstants.RESOURCES_DIR, "story-summary.tsv"),
                    StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] c = line.split("\t", -1);
                Integer idx = c.length < 4 ? null : keyIndex.get(c[0]);
                if (idx != null) {
                    s.computeIfAbsent(idx, k -> new ArrayList<>())
                            .add(new SummaryLine(c[2], c[3].replace("\\n", "\r\n")));
                }
            }
        } catch (Exception e) {
            log.error("Could not read the story skip data", e);
        }
        summaries = s;
        rows = r;
    }

    /** @return the map GMS sends the class to once its story is skipped (story-skip.tsv town column), 0 for none */
    static int townAfterSkip(Char chr) {
        int row = rowOf(chr);
        return row < 0 ? 0 : rows.get(row).town();
    }

    private static int rowOf(Char chr) {
        return rowOf(chr.getJob());
    }

    /** @return the story-skip.tsv row of this job, or -1 */
    static int rowOf(int job) {
        load();
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).jobs().contains(job)) {
                return i;
            }
        }
        return -1;
    }

    static List<Integer> storyQuests(Char chr) {
        int row = rowOf(chr);
        return row < 0 ? List.of() : rows.get(row).quests();
    }

    private static int completeStoryQuests(Char chr) {
        QuestManager qm = chr.getQuestManager();
        int n = 0;
        for (int q : storyQuests(chr)) {
            if (!qm.hasQuestCompleted(q) && qm.completeQuestSilently(q)) {
                n++;
            }
        }
        return n;
    }

    private static void showSummary(ScriptManagerImpl sm, Char chr) {
        int row = rowOf(chr);
        List<SummaryLine> lines = row < 0 ? null : summaries.get(row);
        if (lines == null || lines.isEmpty()) {
            sm.sendNext("#e[Story summary]#n\r\n\r\nThere's no summary of your class's story yet.");
            return;
        }
        for (int i = 0; i < lines.size(); i += 2) {
            StringBuilder sb = new StringBuilder("#e[Story summary]#n");
            for (int j = i; j < Math.min(i + 2, lines.size()); j++) {
                sb.append("\r\n\r\n#b").append(lines.get(j).title()).append("#k\r\n").append(lines.get(j).text());
            }
            sm.sendNext(sb.toString());
        }
    }
}
