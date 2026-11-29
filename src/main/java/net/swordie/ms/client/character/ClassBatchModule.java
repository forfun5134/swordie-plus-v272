package net.swordie.ms.client.character;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.keys.FuncKeyMap;
import net.swordie.ms.client.jobs.JobManager;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.shine.SiaAstelle;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.constants.JobConstants.LoginJob;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * !allclasses &lt;level&gt;: one character of every class the creation screen offers (resources/data/creatable-classes.tsv,
 * parked classes left out) on the account, each named after its class (Shadower, IceLightning, Arkk) and made as the
 * creation screen makes it. The levels come on the character's first login ({@link GameConstants#CLASS_BATCH_QR}):
 * as a level-up does them, with the job advancements of the job path at their levels, so the SP and AP are what the
 * class has at that level, left to spend. No gear is given.
 */
public final class ClassBatchModule {

    private static final Logger log = LogManager.getLogger(ClassBatchModule.class);
    /** Names are 4 to 13 bytes ({@link GameConstants#isValidName}). */
    private static final int MIN_NAME = 4;
    /** Class names that don't make the name as they are: too long, or a word the table runs together. */
    private static final Map<String, String> NAMES = Map.of(
            "Thunder Breaker", "ThunderBreak",
            "Hoyoung", "HoYoung");
    /** Classes the creation screen makes female only. */
    private static final Set<String> FEMALE = Set.of("Mercedes", "Angelic Buster", "Kanna", "Cadena", "Adele",
            "Lara", "Khali", "Lynn", "Sia Astelle");
    private static final int MALE_FACE = 20000, MALE_HAIR = 30000, FEMALE_FACE = 21000, FEMALE_HAIR = 31000;
    private static final int DUAL_BLADE_SUB_JOB = 1, CANNONEER_SUB_JOB = 2;
    private static final List<Integer> QUICKSLOT_KEYS = List.of(42, 82, 71, 73, 29, 83, 79, 81, 2, 3, 4, 5, 16, 17,
            18, 19, 6, 7, 8, 9, 20, 30, 31, 32, 10, 11, 33, 34, 37, 38, 49, 50);
    private static final long SETUP_DELAY_MS = 1500;

    public record ClassRow(String className, int finalJob, LoginJob loginJob) {
        public String charName() {
            return nameFor(className);
        }
    }

    private static final Supplier<List<ClassRow>> CLASSES = DataTable.cached("creatable-classes", t -> t.rows()
            .stream().filter(r -> !"parked".equals(r.str("status").trim()))
            .map(r -> new ClassRow(r.str("class").trim(), r.i("final_job"), LoginJob.valueOf(r.str("login_job").trim())))
            .toList());

    private static final Set<Integer> settingUp = ConcurrentHashMap.newKeySet();

    private ClassBatchModule() {
    }

    public static List<ClassRow> classes() {
        return CLASSES.get();
    }

    /**
     * @return the character name of a class: its words run together ("Night Lord" -> NightLord), an Arch Mage by its
     * elements (IceLightning), and a name under 4 letters with its last letter added (Ark -> Arkk)
     */
    static String nameFor(String className) {
        String name = NAMES.get(className);
        if (name == null) {
            int open = className.indexOf('(');
            String words = open >= 0 ? className.substring(open + 1, className.indexOf(')', open)) : className;
            StringBuilder sb = new StringBuilder();
            for (String word : words.split("[^A-Za-z]+")) {
                if (!word.isEmpty()) {
                    sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
                }
            }
            name = sb.toString();
        }
        while (name.length() < MIN_NAME) {
            name += name.charAt(name.length() - 1);
        }
        return name;
    }

    // ------------------------------------------------------------------------------------------------- making

    // ------------------------------------------------------------------------------------------------- levels

    /** Legion ranks and the level each needs (UnionMember.memberRankOf; Zero has its own). */
    private static final String[] LEGION_RANKS = {"B", "A", "S", "SS", "SSS"};
    private static final int[] LEGION_LEVELS = {60, 100, 140, 200, 250};
    private static final int[] ZERO_LEGION_LEVELS = {130, 160, 180, 200, 250};
    private static final int FIFTH_JOB_LEVEL = 200, SIXTH_JOB_LEVEL = 260;

    /** @param zeroLevel Zero's level: a Legion rank's own for Zero, else the same level */
    public record Target(int level, int zeroLevel, String label) {
        int levelOf(ClassRow row) {
            return JobConstants.isZero(row.finalJob()) ? zeroLevel : level;
        }
    }

    /** @return the level a !allclasses argument means (a level, or a Legion rank: S), or null if it's neither */
    public static Target parseTarget(String arg) {
        for (int i = 0; i < LEGION_RANKS.length; i++) {
            if (LEGION_RANKS[i].equalsIgnoreCase(arg)) {
                return new Target(LEGION_LEVELS[i], ZERO_LEGION_LEVELS[i], "Legion rank " + LEGION_RANKS[i]);
            }
        }
        try {
            int level = Integer.parseInt(arg);
            if (level >= GameConstants.JOB_PATH_MIN_LEVEL && level <= GameConstants.MAX_CHAR_LEVEL) {
                return new Target(level, level, "level " + level);
            }
        } catch (NumberFormatException ignored) {
        }
        return null;
    }

    /** The milestones !allclasses lists. */
    public static List<String> milestones() {
        List<String> lines = new ArrayList<>();
        lines.add("Job advancements: 10 (1st), 30 (2nd), 60 (3rd), 100 (4th), " + FIFTH_JOB_LEVEL + " (5th), "
                + SIXTH_JOB_LEVEL + " (6th). Dual Blade also 20 and 45.");
        StringBuilder legion = new StringBuilder("Legion ranks:");
        for (int i = 0; i < LEGION_RANKS.length; i++) {
            legion.append(String.format(" %s %d%s", LEGION_RANKS[i], LEGION_LEVELS[i],
                    i < LEGION_RANKS.length - 1 ? "," : "."));
        }
        StringBuilder zero = new StringBuilder("Zero's Legion ranks:");
        for (int i = 0; i < LEGION_RANKS.length; i++) {
            zero.append(String.format(" %s %d%s", LEGION_RANKS[i], ZERO_LEGION_LEVELS[i],
                    i < LEGION_RANKS.length - 1 ? "," : "."));
        }
        lines.add(legion.toString());
        lines.add(zero.toString() + " A rank (!allclasses S) gives each class that rank, Zero included.");
        return lines;
    }

    /** @return the job a class has at a level along its job path (a 5th/6th job keeps the 4th job's id) */
    static int jobAtLevel(int finalJob, int startJob, int level) {
        if (JobConstants.isZero(finalJob)) {
            return startJob;
        }
        List<Integer> path = JobPathModule.getJobPath(finalJob);
        int[] levels = JobPathModule.getAdvanceLevels(path);
        int job = startJob;
        for (int i = 0; i < path.size() && i < levels.length; i++) {
            if (level >= levels[i]) {
                job = path.get(i);
            }
        }
        return job;
    }

    // ------------------------------------------------------------------------------------------------- making

    /** !allclasses: makes the characters on the account of chr, in the table's order, while there are slots. */
    public static void makeAll(Char chr, Target target) {
        Account acc = chr.getAccount();
        User user = chr.getUser();
        int worldId = acc.getWorldId();
        var charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
        if (user.getCharacterSlots() < ServerConstants.MAX_CHARACTERS) {
            user.setCharacterSlots(ServerConstants.MAX_CHARACTERS);
        }
        List<String> made = new ArrayList<>(), taken = new ArrayList<>(), noRoom = new ArrayList<>(),
                failed = new ArrayList<>();
        for (ClassRow row : classes()) {
            String name = row.charName();
            if (charDao.getByNameAndWorld(name, worldId) != null) {
                taken.add(name);
                continue;
            }
            if (acc.getCharacters().size() >= Login.creationLimit(user, worldId)) {
                noRoom.add(name);
                continue;
            }
            try {
                Char nc = makeCharacter(acc, user.getId(), name, row.loginJob(), FEMALE.contains(row.className()));
                var cs = nc.getAvatarData().getCharacterStat();
                int startLevel = cs.getLevel(), startJob = cs.getJob();
                int level = Math.max(target.levelOf(row), startLevel);
                var qm = nc.getQuestManager();
                qm.setHiddenRecord(GameConstants.CLASS_BATCH_QR,
                        row.finalJob() + ";" + level + ";" + startLevel + ";" + startJob);
                qm.setHiddenRecord(StorySkipModule.STORY_QR, "done"); // no job story SKIP / PLAY screen
                // first login in a town, not in the class's tutorial or story video
                cs.setPosMap(FieldConstants.HENESYS_FIELD_ID);
                // the level and job it will have, so character select and the Legion count it before its first login;
                // beforeEnter puts the creation ones back for the level-ups
                showAs(nc, level, jobAtLevel(row.finalJob(), startJob, level));
                charDao.saveOrUpdate(nc);
                made.add(name);
            } catch (Exception e) {
                log.error("[AllClasses] couldn't make " + name, e);
                failed.add(name);
            }
        }
        log.info(String.format("[AllClasses] %s (world %d): made %d at %s; taken %s; no room %s; failed %s",
                user.getName(), worldId, made.size(), target.label(), taken, noRoom, failed));
        chr.chatMessage(String.format("Made %d characters at %s. Their skills, SP and AP are set up the first time "
                + "you log into each one.", made.size(), target.label()));
        if (!taken.isEmpty()) {
            chr.chatMessage("Name taken, skipped: " + String.join(", ", taken));
        }
        if (!noRoom.isEmpty()) {
            chr.chatMessage("No slot left (" + ServerConstants.MAX_CHARACTERS + " max): " + String.join(", ", noRoom));
        }
        if (!failed.isEmpty()) {
            chr.chatMessage("Couldn't make (see the server log): " + String.join(", ", failed));
        }
    }

    /** Sets the level and job (also the look's: it decides the class-only fields of the look packet). */
    private static void showAs(Char chr, int level, int job) {
        var cs = chr.getAvatarData().getCharacterStat();
        cs.setLevel(level);
        cs.setJob(job);
        if (chr.getAvatarData().getAvatarLook() != null) {
            chr.getAvatarData().getAvatarLook().setJob(job);
        }
    }

    /**
     * A new character as the creation screen makes it, outside its tutorial (as the bots and !makechar are made), saved
     * on the account and shown last on character select.
     *
     * @param loginJob the creation screen's class, or null for a plain Beginner
     */
    public static Char makeCharacter(Account acc, int userId, String name, LoginJob loginJob, boolean female) {
        var charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
        boolean zero = loginJob == LoginJob.ZERO;
        byte gender = (byte) (female ? 1 : 0);
        int face = female ? FEMALE_FACE : MALE_FACE, hair = female ? FEMALE_HAIR : MALE_HAIR;
        int job = loginJob != null ? loginJob.getBeginJob().getJobId() : JobEnum.BEGINNER.getJobId();
        // a Zero's creation look carries Alpha's Lazuli; its Lapis goes on below, as LoginHandler does
        int[] items = zero ? new int[]{face, hair, ItemConstants.SHARP_SHADOW} : new int[]{face, hair};
        Char nc = new Char(acc, name, 0, 0, job, (short) 0, gender, (byte) 0, face, hair, items);
        nc.setUserId(userId);
        List<FuncKeyMap> keyMaps = new ArrayList<>();
        keyMaps.add(FuncKeyMap.getDefaultMapping(0));
        nc.setFuncKeyMap(keyMaps);
        nc.setQuickslotKeys(new ArrayList<>(QUICKSLOT_KEYS));
        charDao.saveOrUpdate(acc, nc);
        var cs = nc.getAvatarData().getCharacterStat();
        cs.setCharacterId(nc.getId());
        cs.setCharacterIdForLog(nc.getId());
        cs.setWorldIdForLog(acc.getWorldId());
        if (loginJob == LoginJob.DUAL_BLADE) {
            cs.setSubJob(DUAL_BLADE_SUB_JOB);
        } else if (loginJob == LoginJob.CANNONER) {
            cs.setSubJob(CANNONEER_SUB_JOB);
        }
        JobManager.getJobById(job, nc).setCharCreationStats(nc);
        if (job == JobEnum.KINESIS_0.getJobId()) {
            Kinesis.startAtFirstJob(nc);
        }
        if (job == JobEnum.SIA_ASTELLE.getJobId()) {
            SiaAstelle.startAtFirstJob(nc);
        }
        if (job == JobEnum.REN.getJobId()) {
            Ren.startAtFirstJob(nc);
        }
        if (zero) {
            for (int weapon : new int[]{ItemConstants.SHARP_SHADOW, ItemConstants.MASSIVE_SHADOW}) {
                Equip equip = ItemData.getEquipDeepCopy(weapon, false);
                if (equip == null) {
                    log.error("[MakeChar] no equip data for Zero weapon " + weapon);
                    continue;
                }
                equip.setBagIndex(ItemConstants.getBodyPartFromItem(weapon, gender));
                nc.addItemToInventory(InvType.EQUIPPED, equip, true);
            }
        }
        nc.setLocation(ServerConstants.MAX_CHARACTERS);
        acc.addCharacter(nc);
        acc.applyCompletedAccountQuests(nc);
        charDao.saveOrUpdate(nc);
        log.info("[MakeChar] made " + name + " (character " + nc.getId() + ", job " + job + ") for user " + userId);
        return nc;
    }

    // ------------------------------------------------------------------------------------------------- first login

    /**
     * MigrationHandler, before anything reads the character: a !allclasses character not yet set up goes back to its
     * creation level and job, from where {@link #setUp} levels it.
     */
    public static void beforeEnter(Char chr) {
        String rec = chr.getQuestManager() == null ? null
                : chr.getQuestManager().getHiddenRecord(GameConstants.CLASS_BATCH_QR);
        if (rec == null) {
            return;
        }
        String[] parts = rec.split(";");
        if (parts.length < 4) {
            return;
        }
        try {
            showAs(chr, Integer.parseInt(parts[2]), Integer.parseInt(parts[3]));
        } catch (NumberFormatException e) {
            log.error("[AllClasses] bad record " + rec + " of " + chr.getName());
        }
    }

    /** Char.login: a character made with !allclasses gets its levels and jobs once it's in the field. */
    public static void onLogin(Char chr) {
        if (chr.getQuestManager() == null || chr.getQuestManager().getHiddenRecord(GameConstants.CLASS_BATCH_QR) == null
                || !settingUp.add(chr.getId())) {
            return;
        }
        EventManager.addEvent(() -> {
            try {
                if (chr.isOnline() && chr.getClient() != null && chr.getField() != null) {
                    setUp(chr);
                }
            } catch (Exception e) {
                log.error("[AllClasses] couldn't set up " + chr.getName(), e);
                chr.chatMessage("Couldn't finish setting up this character (see the server log). Relog to try again.");
            } finally {
                settingUp.remove(chr.getId());
            }
        }, SETUP_DELAY_MS);
    }

    private static void setUp(Char chr) {
        var qm = chr.getQuestManager();
        String[] rec = qm.getHiddenRecord(GameConstants.CLASS_BATCH_QR).split(";");
        int finalJob, level;
        try {
            finalJob = Integer.parseInt(rec[0]);
            level = Integer.parseInt(rec[1]);
        } catch (RuntimeException e) {
            log.error("[AllClasses] bad record " + Arrays.toString(rec) + " of " + chr.getName());
            qm.removeQuestQuietly(GameConstants.CLASS_BATCH_QR);
            return;
        }
        // done first: a failure part way isn't run again on top of what it did
        qm.removeQuestQuietly(GameConstants.CLASS_BATCH_QR);
        if (!JobConstants.isZero(chr.getJob())) { // Zero starts at Lv. 100 with every job and levels on its own
            if (chr.getLevel() < GameConstants.JOB_PATH_MIN_LEVEL) {
                chr.jumpToLevel(Math.min(level, GameConstants.JOB_PATH_MIN_LEVEL));
            }
            String result = JobPathModule.choosePath(chr, finalJob, true);
            if (JobPathModule.getActivePath(chr).isEmpty()) {
                log.error(String.format("[AllClasses] %s (job %d) couldn't take the job path %d: %s", chr.getName(),
                        chr.getJob(), finalJob, result));
                chr.chatMessage("Couldn't give this character its class: " + result);
                return;
            }
        }
        if (chr.getLevel() < level) {
            chr.jumpToLevel(level); // each level's level-up, which advances the job at its level
        }
        JobPathModule.checkAdvancement(chr);
        LevelUnlockModule.check(chr);
        chr.heal(chr.getMaxHP());
        chr.healMP(chr.getMaxMP());
        log.info(String.format("[AllClasses] set up %s: job %d, level %d", chr.getName(), chr.getJob(), chr.getLevel()));
        chr.chatMessage(ChatType.Notice2, String.format("%s is ready: level %d, job %d. Your SP and AP are yours to "
                + "spend.", chr.getName(), chr.getLevel(), chr.getJob()));
        int town = StorySkipModule.townAfterSkip(chr);
        if (town > 0 && town != chr.getFieldID()) {
            chr.warp(town);
        }
    }
}
