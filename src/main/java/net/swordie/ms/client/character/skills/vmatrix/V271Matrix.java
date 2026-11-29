package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The v271 V Matrix: no nodes or slots. Every core of the job's group (Etc/VCore.img/vSkill/coreGroup) has a level
 * bought with V points (quest ex 1477 "vPoint"; Nodestones give points per Etc/VCore.img/coreGemstone). A core's level
 * is the level of its connected skill(s), so characters from the node system keep what their nodes gave.
 * <p>
 * Client: core map 0x140793990 (CharacterData F50, MATRIX_UPDATE 499), result 0x145817710 (MATRIX_RESULT 500),
 * requests 0x1459c79b0..7d40 (MATRIX_UPDATE_REQUEST 668, int type first), level cost 0x140eefb40.
 */
public class V271Matrix {
    private static final Logger log = LogManager.getLogger();

    public static final int POINT_QUEST = 1477;
    public static final String POINT_KEY = "vPoint";
    public static final int MAX_POINTS = 9999;

    public static final int REQ_TRANSFORM = 0; // 4 amount
    public static final int REQ_GEMSTONE = 1; // 4 item, 4 count
    public static final int REQ_LEVEL_UP = 2; // 4 core, 4 target level
    public static final int REQ_SPECIAL_EXTEND = 3; // 4 core
    public static final int REQ_SPECIAL_EQUIP = 4; // 4 core
    public static final int REQ_SPECIAL_UNEQUIP = 5; // 4 core
    public static final int REQ_RESET = 6; // no body

    private static final String SPECIAL_KEY = "sp";
    private static final String SPECIAL_ACTIVE_KEY = "spOn";
    private static final long MINUTE_MS = 60_000L;
    private static final long DAY_MS = 86_400_000L;
    private static final int SPECIAL_EXTEND_DAYS = 30;
    private static final int SPECIAL_CORE_TYPE = 2;
    private static final int SPECIAL_CORE_LEVEL = 1;
    /** Skill.wz vSkill of a Special Node's effect skill. */
    private static final int SPECIAL_NODE_SKILL = 2;
    private static final int RESULT_NO_LEVEL = 0;
    private static final long MS_PER_SECOND = 1000L;
    private static final String SPECIAL_EQUIPPED = "[%s] V Matrix Special Node equipped. (Cooldown: %d sec)";
    private static final String SPECIAL_EQUIPPED_FRACTION = "[%s] V Matrix Special Node equipped. (Cooldown: %.1f sec)";
    private static final String SPECIAL_EXTENDED =
            "The stat duration of the [%s] Special Node has been extended to %d/%d/%04d %d:%d.";
    private static final String SPECIAL_NOT_EXTENDABLE = "This Special Node cannot be extended.";

    static final class Core {
        int id;
        int type; // 0 skill, 1 enforce, 2 special
        int maxLevel;
        boolean notSelfOpen;
        List<Integer> skills = new ArrayList<>();
        String name = "";
        int expireDays;
        boolean hidden;
        boolean notExtended;
        Set<String> jobs = new HashSet<>();
        VCoreInfo special;
    }

    /** One core of the client's core map */
    record CoreEntry(int core, int level, boolean registered, FileTime expire) {
    }

    static final class Gem {
        int vPoint;
        int openCore;
        int reqQuest;
        String questAlert;
    }

    private static volatile boolean loaded;
    private static final Map<Integer, Core> cores = new HashMap<>();
    private static final Map<Integer, List<Integer>> groups = new HashMap<>(); // job -> core ids
    private static final Set<Integer> commonCores = new HashSet<>(); // listed under a group's "common"
    private static final Set<Integer> everyGroupCores = new HashSet<>(); // listed by every class (Decent skills, ...)
    private static final Map<Integer, Set<Integer>> otherJobsSkills = new ConcurrentHashMap<>();
    /** CoreData job names of the class branches, indexed by JobConstants.getBranchIdByJob */
    private static final List<String> BRANCH_CORE_JOBS = List.of("", "warrior", "magician", "archer", "rogue", "pirate");
    private static final int FIFTH_JOB_BASE_TIER = 4;
    private static final TreeMap<Integer, Integer> skillCost = new TreeMap<>();
    private static final TreeMap<Integer, Integer> enforceCost = new TreeMap<>();
    private static final Map<Integer, Gem> gems = new HashMap<>();
    private static final Map<Integer, int[]> boostFrom265 = new HashMap<>(); // v271 boost skill -> v265 boost skills
    private static long resetMeso = 10_000_000L;
    private static int transformValue, transformItem, transformMinutes;
    private static int specialRegisterCost;
    private static int specialExtendCost;

    /** quest ex 1477 key set once the node-system state has been carried over */
    public static final String MIGRATED_KEY = "vMig";

    private static synchronized void load() {
        if (loaded) {
            return;
        }
        try {
            WzFile file = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz");
            WzObject<?, ?> top = file.getChild("VCore.img");
            loadFrom(top);
        } catch (RuntimeException e) {
            log.error("[V271Matrix] could not read Etc/VCore.img", e);
        }
        loadBoostMap();
        loaded = true;
    }

    /** Shared parser for the shipped WZ and independently extracted protocol test data. */
    static synchronized void loadFrom(WzObject<?, ?> top) {
        if (top == null) throw new IllegalArgumentException("Missing VCore data");
        cores.clear(); groups.clear(); commonCores.clear(); gems.clear(); skillCost.clear(); enforceCost.clear();
        everyGroupCores.clear(); otherJobsSkills.clear();
        WzObject<?, ?> vSkill = top.getChild("vSkill");
        if (vSkill != null) {
            for (WzObject<?, ?> c : kids(vSkill.getChild("CoreData"))) {
                Core core = new Core();
                core.id = Integer.parseInt(c.getName());
                core.type = intOf(c.getChild("type"), core.id / 10_000_000 - 1);
                core.maxLevel = intOf(c.getChild("maxLevel"), 0);
                core.notSelfOpen = intOf(c.getChild("notAbleSelfOpen"), 0) != 0;
                WzObject<?, ?> cs = c.getChild("connectSkill");
                if (cs != null) {
                    for (WzObject<?, ?> s : kids(cs)) {
                        core.skills.add(intOf(s, 0));
                    }
                }
                for (WzObject<?, ?> job : kids(c.getChild("job"))) {
                    core.jobs.add(job.toString().trim());
                }
                if (core.type == SPECIAL_CORE_TYPE) {
                    readSpecial(core, c);
                }
                cores.put(core.id, core);
            }
            for (WzObject<?, ?> g : kids(vSkill.getChild("coreGroup"))) {
                List<Integer> ids = new ArrayList<>();
                for (String part : new String[]{"skill", "enforce", "common"}) {
                    WzObject<?, ?> list = g.getChild(part);
                    if (list != null) {
                        for (WzObject<?, ?> id : kids(list)) {
                            ids.add(intOf(id, 0));
                            if (part.equals("common")) {
                                commonCores.add(intOf(id, 0));
                            }
                        }
                    }
                }
                groups.put(Integer.parseInt(g.getName()), ids);
            }
            // Beast Tamer (retired in GMS) has no group in v271, but its own skill cores are still in CoreData:
            // its four skills + the magician common list (Lynn's), no boost cores (none left in the data)
            if (!groups.containsKey(11212) && groups.containsKey(17212)) {
                List<Integer> bt = new ArrayList<>(List.of(10020010, 10020020, 10020034, 10020045)); // hardcode-ok
                for (int id : groups.get(17212)) {
                    if (commonCores.contains(id)) {
                        bt.add(id);
                    }
                }
                if (bt.stream().limit(4).allMatch(cores::containsKey)) {
                    groups.put(11212, bt);
                }
            }
            groups.values().stream().findFirst().ifPresent(everyGroupCores::addAll);
            groups.values().forEach(everyGroupCores::retainAll);
        }
        WzObject<?, ?> vPoint = top.getChild("vPoint");
        if (vPoint != null) {
            readCostTable(vPoint.getChild("skill"), skillCost);
            readCostTable(vPoint.getChild("enforce"), enforceCost);
        }
        WzObject<?, ?> gemNode = top.getChild("coreGemstone");
        if (gemNode != null) {
            for (WzObject<?, ?> g : kids(gemNode)) {
                Gem gem = new Gem();
                gem.vPoint = intOf(g.getChild("vPoint"), 0);
                gem.openCore = intOf(g.getChild("openCore"), 0);
                gem.reqQuest = intOf(g.getChild("reqQuest"), 0);
                WzObject<?, ?> alert = g.getChild("questAlert");
                gem.questAlert = alert instanceof WzProperty<?> ap ? ap.toString() : null;
                WzObject<?, ?> ids = g.getChild("id");
                if (ids != null) {
                    for (WzObject<?, ?> id : kids(ids)) {
                        gems.put(intOf(id, 0), gem);
                    }
                }
            }
        }
        WzObject<?, ?> info = top.getChild("info");
        if (info != null && info.getChild("resetMeso") != null) {
            resetMeso = intOf(info.getChild("resetMeso"), 10_000_000);
        }
        if (info != null) {
            specialRegisterCost = intOf(info.getChild("registerSpecialCorevPoint"), 0);
            specialExtendCost = intOf(info.getChild("extendSpecialCorevPoint"), 0);
        }
        log.info(String.format("[V271Matrix] %d cores, %d job groups, %d gemstone items", cores.size(),
                groups.size(), gems.size()));
        WzObject<?, ?> dataInfo = top.getChild("info");
        transformValue = intOf(dataInfo.getChild("vPointTransformValue"), 0);
        transformItem = intOf(dataInfo.getChild("vPointTransformID"), 0);
        transformMinutes = intOf(dataInfo.getChild("vPointTransformPeriod"), 0);
        V271SpecialNodes.configure(top);
        loaded = true;
    }

    static Core core(int id) { load(); return cores.get(id); }
    static Gem gem(int id) { load(); return gems.get(id); }
    static int transformValue() { load(); return transformValue; }
    static int transformItem() { load(); return transformItem; }
    static int transformMinutes() { load(); return transformMinutes; }
    static long resetCost() { load(); return resetMeso; }

    private static void readSpecial(Core core, WzObject<?, ?> node) {
        WzObject<?, ?> name = node.getChild("name");
        core.name = name instanceof WzProperty<?> np ? np.toString() : "";
        core.expireDays = intOf(node.getChild("expireAfter"), 0);
        core.hidden = intOf(node.getChild("Wz2_DisabledHide"), 0) != 0;
        core.notExtended = intOf(node.getChild("Wz2_notExtended"), 0) != 0;
        WzObject<?, ?> option = node.getChild("spCoreOption");
        if (option == null) {
            return;
        }
        VCoreInfo info = new VCoreInfo();
        info.setIconID(core.id);
        info.setMaxLevel(core.maxLevel);
        WzObject<?, ?> cond = option.getChild("cond");
        if (cond != null) {
            info.setCooltime(intOf(cond.getChild("cooltime"), 0));
            info.setCount(intOf(cond.getChild("count"), 0));
            info.setValidTime(intOf(cond.getChild("validtime"), 0));
            WzObject<?, ?> type = cond.getChild("type");
            info.setType(type instanceof WzProperty<?> tp ? tp.toString() : "");
            WzObject<?, ?> prob = cond.getChild("prob");
            if (prob instanceof WzProperty<?> pp) {
                try {
                    info.setProp(Double.parseDouble(pp.toString().trim()));
                } catch (NumberFormatException e) {
                    log.warn("[V271Matrix] core {} has an unreadable prob", core.id);
                }
            }
        }
        WzObject<?, ?> effect = option.getChild("effect");
        if (effect != null) {
            info.setSkillID(intOf(effect.getChild("skill_id"), 0));
            info.setSlv(intOf(effect.getChild("skill_level"), 0));
            info.setHealR(intOf(effect.getChild("heal_percent"), 0));
            info.setReduceR(intOf(effect.getChild("reducePercent"), 0));
            WzObject<?, ?> type = effect.getChild("type");
            info.setEffectType(type instanceof WzProperty<?> tp ? tp.toString() : "");
        }
        core.special = info;
    }

    /** resources/v271-boost-v265.tsv: v271 boost skill, job, v265 boost skill ids (comma list), name */
    private static void loadBoostMap() {
        java.nio.file.Path file = java.nio.file.Paths.get(ServerConstants.RESOURCES_DIR, "v271-boost-v265.tsv");
        try {
            for (String line : java.nio.file.Files.readAllLines(file)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] f = line.split("\t");
                if (f.length < 3) {
                    continue;
                }
                boostFrom265.put(Integer.parseInt(f[0].trim()),
                        Arrays.stream(f[2].split(",")).map(String::trim).mapToInt(Integer::parseInt).toArray());
            }
        } catch (java.io.IOException | RuntimeException e) {
            log.warn("[V271Matrix] no v265 boost map (" + file + "): " + e);
        }
    }

    private static void readCostTable(WzObject<?, ?> node, TreeMap<Integer, Integer> out) {
        if (node == null) {
            return;
        }
        for (WzObject<?, ?> e : kids(node)) {
            out.put(Integer.parseInt(e.getName()), intOf(e, 0));
        }
    }

    private static List<WzObject<?, ?>> kids(WzObject<?, ?> node) {
        List<WzObject<?, ?>> out = new ArrayList<>();
        if (node != null) {
            for (Object o : node) {
                out.add((WzObject<?, ?>) o);
            }
        }
        return out;
    }

    private static int intOf(WzObject<?, ?> node, int def) {
        if (!(node instanceof WzProperty<?> p)) {
            return def;
        }
        try {
            return p.getIntValue();
        } catch (RuntimeException e) {
            try {
                return Integer.parseInt(p.toString().trim());
            } catch (NumberFormatException e2) {
                return def;
            }
        }
    }

    /** V points for raising a core to this level (the client's table: first key >= level) */
    public static int levelCost(int coreId, int level) {
        load();
        Core core = cores.get(coreId);
        if (core == null || level <= 0) {
            return 0;
        }
        TreeMap<Integer, Integer> table = core.type == 0 ? skillCost : core.type == 1 ? enforceCost : null;
        if (table == null) {
            return 0;
        }
        Map.Entry<Integer, Integer> e = table.ceilingEntry(level);
        return e == null ? 0 : e.getValue();
    }

    public static int costBetween(int coreId, int from, int to) {
        int sum = 0;
        for (int l = from + 1; l <= to; l++) {
            sum += levelCost(coreId, l);
        }
        return sum;
    }

    static List<Integer> groupOf(Char chr) {
        load();
        return groups.getOrDefault((int) chr.getJob(), List.of());
    }

    /** The 5th job skills of the other jobs' cores: not the job's own group's (common ones included), nor those every class has */
    public static Set<Integer> getOtherJobsSkills(int job) {
        load();
        return otherJobsSkills.computeIfAbsent(job, V271Matrix::otherJobsSkillsOf);
    }

    private static Set<Integer> otherJobsSkillsOf(int job) {
        Set<Integer> ownCores = new HashSet<>(groups.containsKey(job) ? groups.get(job) : coresNaming(job));
        ownCores.addAll(everyGroupCores);
        Set<Integer> own = new HashSet<>();
        Set<Integer> other = new HashSet<>();
        for (int coreId : ownCores) {
            Core core = cores.get(coreId);
            if (core != null) {
                own.addAll(core.skills);
            }
        }
        groups.values().forEach(coreIds -> {
            for (int coreId : coreIds) {
                Core core = cores.get(coreId);
                if (core != null && !ownCores.contains(coreId)) {
                    other.addAll(core.skills);
                }
            }
        });
        other.removeAll(own);
        return Set.copyOf(other);
    }

    /** A job with no coreGroup (Jett): the cores whose job list names it, and at the 4th job those of its branch */
    private static Set<Integer> coresNaming(int job) {
        Set<String> names = new HashSet<>();
        names.add(String.valueOf(job));
        int branch = JobConstants.getBranchIdByJob(job);
        if (JobConstants.getJobLevel(job) >= FIFTH_JOB_BASE_TIER && branch > 0 && branch < BRANCH_CORE_JOBS.size()) {
            names.add(BRANCH_CORE_JOBS.get(branch));
        }
        Set<Integer> ids = new HashSet<>();
        cores.values().forEach(core -> {
            if (core.type != SPECIAL_CORE_TYPE && !Collections.disjoint(core.jobs, names)) {
                ids.add(core.id);
            }
        });
        return ids;
    }

    public static int coreLevel(Char chr, int coreId) {
        load();
        Core core = cores.get(coreId);
        if (core == null || core.skills.isEmpty()) {
            return 0;
        }
        int level = 0;
        for (int skillId : core.skills) {
            Skill s = chr.getSkill(skillId);
            if (s != null) {
                level = Math.max(level, s.getCurrentLevel());
            }
        }
        return core.maxLevel > 0 ? Math.min(level, core.maxLevel) : level;
    }

    /** Cores with a level, in client order (the map is keyed by core id) */
    private static TreeMap<Integer, Integer> levels(Char chr) {
        TreeMap<Integer, Integer> out = new TreeMap<>();
        if (chr.getId() == 0) {
            return out;
        }
        for (int coreId : groupOf(chr)) {
            int level = coreLevel(chr, coreId);
            if (level > 0) {
                out.put(coreId, level);
            }
        }
        return out;
    }

    private static List<CoreEntry> entries(Char chr) {
        TreeMap<Integer, CoreEntry> out = new TreeMap<>();
        FileTime forever = FileTime.fromType(FileTime.Type.MAX_TIME);
        for (Map.Entry<Integer, Integer> e : levels(chr).entrySet()) {
            out.put(e.getKey(), new CoreEntry(e.getKey(), e.getValue(), false, forever));
        }
        if (V271MatrixTransactions.heroic(chr)) {
            // Heroic: the durable owned Special Nodes (V271SpecialNodes), shown once the 5th job is done
            if (chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)) {
                long now = ResetClock.millis();
                for (var owned : V271SpecialNodes.owned(chr).values()) {
                    out.put(owned.coreId(), new CoreEntry(owned.coreId(), SPECIAL_CORE_LEVEL,
                            owned.active() && owned.expiresAt() > now, FileTime.fromEpochMillis(owned.expiresAt())));
                }
            }
        } else if (chr.getId() != 0) {
            int active = activeCoreId(chr);
            for (Core core : cores.values()) {
                long expire = core.type == SPECIAL_CORE_TYPE ? specialExpiry(chr, core) : 0;
                if (expire != 0) {
                    out.put(core.id, new CoreEntry(core.id, SPECIAL_CORE_LEVEL, core.id == active,
                            FileTime.fromEpochMillis(expire)));
                }
            }
        }
        return new ArrayList<>(out.values());
    }

    /** CharacterData F50 body: B4 n, n x (B4 core, B17: 4 core, 4 level, 1 registered, FT expire), 1 has int set */
    static void encode(List<CoreEntry> entries, OutPacket outPacket) {
        outPacket.encodeInt(entries.size());
        for (CoreEntry e : entries) {
            outPacket.encodeInt(e.core());
            outPacket.encodeInt(e.core());
            outPacket.encodeInt(e.level());
            outPacket.encodeByte(e.registered());
            outPacket.encodeFT(e.expire());
        }
        outPacket.encodeByte(0);
    }

    public static void encode(Char chr, OutPacket outPacket) {
        load();
        encode(entries(chr), outPacket);
    }

    /** The notice GMS v272's MATRIX_UPDATE names after its flag: none */
    private static final int NO_NOTICE = 0;

    /** GMS v272 sets the notice flag on every MATRIX_UPDATE, core requests and job advancements alike */
    static OutPacket update(List<CoreEntry> entries) {
        OutPacket outPacket = new OutPacket(OutHeader.MATRIX_UPDATE);
        encode(entries, outPacket);
        outPacket.encodeByte(true);
        outPacket.encodeInt(NO_NOTICE);
        return outPacket;
    }

    public static OutPacket update(Char chr) {
        load();
        return update(entries(chr));
    }

    /** MATRIX_RESULT 505: B4 type, B4 code; code 0 bodies: 0 (4), 1 (4 item, 4 count, 1 opened, 4 core), 2 (4 core, 4 level), 3 (4 core), 4 and 5 (4 core) */
    public static OutPacket result(int type, int code, int... body) {
        OutPacket outPacket = new OutPacket(OutHeader.MATRIX_RESULT);
        outPacket.encodeInt(type);
        outPacket.encodeInt(code);
        if (code == 0) {
            switch (type) {
                case REQ_TRANSFORM -> outPacket.encodeInt(body.length > 0 ? body[0] : 0);
                case REQ_GEMSTONE -> {
                    outPacket.encodeInt(body[0]);
                    outPacket.encodeInt(body[1]);
                    outPacket.encodeByte(body[2] != 0);
                    outPacket.encodeInt(body[3]);
                }
                case REQ_LEVEL_UP -> {
                    outPacket.encodeInt(body[0]);
                    outPacket.encodeInt(body[1]);
                }
                case REQ_SPECIAL_EXTEND, REQ_SPECIAL_EQUIP, REQ_SPECIAL_UNEQUIP -> outPacket.encodeInt(body[0]);
                default -> {
                }
            }
        }
        return outPacket;
    }

    /** 1477 is also the v265 node shard record ("count"), so the vPoint key may be missing from an existing record */
    static Quest pointQuest(Char chr) {
        Quest q = chr.getQuestManager().getQuestById(POINT_QUEST);
        if (q == null) {
            q = QuestData.createQuestFromId(POINT_QUEST);
            q.setProperty(POINT_KEY, net.swordie.ms.ServerSettings.getInt("test.v271StartVPoint", 0));
            chr.getQuestManager().addQuest(q);
        }
        if (!q.hasProperty(POINT_KEY)) {
            q.setProperty(POINT_KEY, net.swordie.ms.ServerSettings.getInt("test.v271StartVPoint", 0));
        }
        return q;
    }

    /** The V point record GMS sends at a 1st job advancement. */
    public static void sendPointRecord(Char chr) {
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(pointQuest(chr))));
    }

    /** Adds V points (the Experience Nodestone's 3), capped at MAX_POINTS, and sends the 1477 record. */
    public static void addPoints(Char chr, int amount) {
        if (chr == null || amount <= 0) {
            return;
        }
        Quest q = pointQuest(chr);
        int points = Math.min(MAX_POINTS, q.getIntProperty(POINT_KEY) + amount);
        q.setProperty(POINT_KEY, points);
        sendPointRecord(chr);
    }

    /** Creates the V point record (no packet) so the login's quest ex section carries it */
    public static void ensurePoints(Char chr) {
        if (chr.getId() != 0) {
            pointQuest(chr);
        }
    }

    /**
     * Before the login's skill section: V points, and once per character the node-system state as core levels.
     * Skill cores take the best owned node of that core when it beats the skill's level (owned, not only equipped);
     * boost cores take the highest level among the v265 boost skills their connected skills replace.
     */
    public static void prepare(Char chr) {
        if (chr.getId() == 0) {
            return;
        }
        load();
        Quest q = pointQuest(chr);
        if (q.hasProperty(MIGRATED_KEY)) {
            return;
        }
        int changed = 0;
        for (int coreId : groupOf(chr)) {
            Core core = cores.get(coreId);
            if (core == null || core.skills.isEmpty() || core.type == 2) {
                continue;
            }
            int cur = coreLevel(chr, coreId);
            int old = core.type == 0 ? ownedNodeLevel(chr, core) : oldBoostLevel(chr, core);
            int max = core.maxLevel > 0 ? core.maxLevel : 30;
            old = Math.min(old, max);
            if (old > cur) {
                setCoreLevel(chr, core, old, false);
                changed++;
            }
        }
        q.setProperty(MIGRATED_KEY, 1);
        if (changed > 0) {
            log.info(String.format("[V271Matrix] %s: %d core(s) carried over from the node system", chr.getName(),
                    changed));
        }
    }

    private static int ownedNodeLevel(Char chr, Core core) {
        int level = 0;
        for (MatrixRecord mr : chr.getMatrixRecords()) {
            if (mr.getIconID() == core.id || (mr.getSkillID1() != 0 && mr.getIconID() / 10_000_000 == 1
                    && core.skills.contains(mr.getSkillID1()))) {
                level = Math.max(level, mr.getSlv());
            }
        }
        return level;
    }

    private static int oldBoostLevel(Char chr, Core core) {
        int level = 0;
        for (int skillId : core.skills) {
            for (int old : boostFrom265.getOrDefault(skillId, new int[0])) {
                Skill s = chr.getSkill(old);
                if (s != null) {
                    level = Math.max(level, s.getCurrentLevel());
                }
            }
        }
        return level;
    }

    public static int getPoints(Char chr) {
        return pointQuest(chr).getIntProperty(POINT_KEY);
    }

    public static void setPoints(Char chr, int points) {
        Quest q = pointQuest(chr);
        q.setProperty(POINT_KEY, Math.max(0, points));
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }

    /** !maxv: every core of the character's job at its max level. @return how many cores were raised */
    public static int maxAll(Char chr) {
        load();
        int n = 0;
        for (int coreId : groupOf(chr)) {
            Core core = cores.get(coreId);
            if (core != null && core.maxLevel > 0 && coreLevel(chr, coreId) < core.maxLevel) {
                setCoreLevel(chr, core, core.maxLevel);
                n++;
            }
        }
        chr.write(update(chr));
        return n;
    }

    private static void setCoreLevel(Char chr, Core core, int level) {
        setCoreLevel(chr, core, level, true);
    }

    private static void setCoreLevel(Char chr, Core core, int level, boolean send) {
        for (int skillId : core.skills) {
            Skill skill = chr.getSkill(skillId);
            if (skill == null) {
                skill = SkillData.getSkillDeepCopyById(skillId);
                if (skill == null) {
                    continue;
                }
            }
            skill.setCurrentLevel(level);
            chr.addSkill(skill);
            if (send) {
                chr.write(WvsContext.changeSkillRecordResult(skill));
            }
        }
    }

    /** The 5th job's first skill cores: their connected skills at level 1 (a core's level is its skill's) */
    public static void openSkill(Char chr, int skillId) {
        load();
        List<Integer> group = groupOf(chr);
        for (int coreId : group) {
            Core core = cores.get(coreId);
            if (core != null && core.type == 0 && core.skills.contains(skillId)) {
                if (coreLevel(chr, coreId) == 0) {
                    setCoreLevel(chr, core, 1);
                }
                return;
            }
        }
        // the old first-skill id isn't one of this job's v271 cores: open the group's first skill core
        Core first = group.isEmpty() ? null : cores.get(group.get(0));
        if (first != null && first.type == 0 && coreLevel(chr, first.id) == 0) {
            setCoreLevel(chr, first, 1);
        }
    }

    public static void handleRequest(Char chr, InPacket inPacket) {
        load();
        if (V271MatrixTransactions.heroic(chr)) {
            if (inPacket.getUnreadAmount() < 4) return;
            int type = inPacket.decodeInt();
            int required = switch (type) {
                case REQ_TRANSFORM, REQ_SPECIAL_EXTEND, REQ_SPECIAL_EQUIP, REQ_SPECIAL_UNEQUIP -> 4;
                case REQ_LEVEL_UP, REQ_GEMSTONE -> 8;
                case REQ_RESET -> 0;
                default -> -1;
            };
            if (required < 0 || inPacket.getUnreadAmount() != required) return;
            switch (type) {
                case REQ_TRANSFORM -> {
                    int amount = inPacket.decodeInt();
                    var outcome = V271MatrixTransactions.convert(chr, amount);
                    V271MatrixTransactions.tell(chr, outcome);
                    chr.write(update(chr));
                    if (outcome == V271MatrixTransactions.Result.APPLIED)
                        chr.write(result(REQ_TRANSFORM, 0, amount));
                }
                case REQ_GEMSTONE -> useGemstones(chr, inPacket.decodeInt(), inPacket.decodeInt(), true);
                case REQ_LEVEL_UP -> levelUp(chr, inPacket.decodeInt(), inPacket.decodeInt());
                case REQ_SPECIAL_EXTEND, REQ_SPECIAL_EQUIP, REQ_SPECIAL_UNEQUIP ->
                        heroicSpecialRequest(chr, type, inPacket.decodeInt());
                case REQ_RESET -> reset(chr);
                default -> chr.write(update(chr));
            }
            return;
        }
        int type = inPacket.decodeInt();
        int a = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        int b = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        switch (type) {
            case REQ_LEVEL_UP -> levelUp(chr, a, b);
            case REQ_SPECIAL_EXTEND -> extendSpecial(chr, a);
            case REQ_SPECIAL_EQUIP -> equipSpecial(chr, a);
            case REQ_SPECIAL_UNEQUIP -> unequipSpecial(chr, a);
            case REQ_GEMSTONE -> useGemstones(chr, a, b, true);
            case REQ_RESET -> reset(chr);
            default -> {
                log.info(String.format("[V271Matrix] %s: request type %d (%d, %d) not handled", chr.getName(), type, a, b));
                chr.write(update(chr));
            }
        }
    }

    private static void heroicSpecialRequest(Char chr, int type, int coreId) {
        var outcome = type == REQ_SPECIAL_EXTEND ? V271MatrixTransactions.extendSpecial(chr, coreId)
                : V271MatrixTransactions.equipSpecial(chr, coreId, type == REQ_SPECIAL_EQUIP);
        afterHeroicSpecialRequest(chr, outcome);
    }

    private static void afterHeroicSpecialRequest(Char chr, V271MatrixTransactions.Result outcome) {
        V271MatrixTransactions.tell(chr, outcome);
        chr.write(update(chr));
        syncSpecialSkill(chr, true);
    }

    /**
     * Takes the equipped Special Node off the way the window's Unequip does; the node stays owned. A rolled-back
     * Heroic unequip is tried once more.
     *
     * @return whether no Special Node is equipped afterwards
     */
    public static boolean unequipActiveSpecial(Char chr) {
        if (chr == null) {
            return true;
        }
        if (chr.getId() != 0) {
            load();
            if (V271MatrixTransactions.heroic(chr)) {
                unequipHeroicSpecial(chr);
            } else {
                Core core = cores.get(activeCoreId(chr));
                if (core != null && specialExpiry(chr, core) > System.currentTimeMillis()) {
                    unequipSpecial(chr, core.id);
                }
            }
        }
        return chr.getActiveSpecialNode() == null;
    }

    private static void unequipHeroicSpecial(Char chr) {
        if (!chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)) {
            return;
        }
        long now = ResetClock.millis();
        for (var owned : List.copyOf(V271SpecialNodes.owned(chr).values())) {
            if (owned.active() && owned.expiresAt() > now) {
                var outcome = V271MatrixTransactions.equipSpecial(chr, owned.coreId(), false);
                if (outcome == V271MatrixTransactions.Result.RETRY && !CharacterMutation.isQuarantined(chr)) {
                    outcome = V271MatrixTransactions.equipSpecial(chr, owned.coreId(), false);
                }
                afterHeroicSpecialRequest(chr, outcome);
            }
        }
    }

    private static void levelUp(Char chr, int coreId, int target) {
        Core special = cores.get(coreId);
        // Heroic special nodes are bought through raise (V271MatrixTransactions), with their own ownership rows
        if (special != null && special.type == SPECIAL_CORE_TYPE && !V271MatrixTransactions.heroic(chr)) {
            boolean unlocked = unlockSpecial(chr, special, target);
            chr.write(update(chr));
            if (unlocked) {
                chr.write(result(REQ_LEVEL_UP, 0, coreId, RESULT_NO_LEVEL));
            }
            return;
        }
        if (raise(chr, coreId, target)) {
            chr.write(update(chr));
            chr.write(result(REQ_LEVEL_UP, 0, coreId, target));
        } else {
            chr.write(update(chr));
        }
    }

    private static long minuteFloor(long millis) {
        return millis - millis % MINUTE_MS;
    }

    /** Expiry (epoch millis) of a special core the character holds, 0 when it doesn't hold it */
    private static long specialExpiry(Char chr, Core core) {
        Quest q = pointQuest(chr);
        String key = SPECIAL_KEY + core.id;
        return q.hasProperty(key) ? q.getLongProperty(key) : 0;
    }

    private static int activeCoreId(Char chr) {
        Quest q = pointQuest(chr);
        return q.hasProperty(SPECIAL_ACTIVE_KEY) ? q.getIntProperty(SPECIAL_ACTIVE_KEY) : 0;
    }

    private static void setSpecialExpiry(Char chr, Core core, long expire) {
        pointQuest(chr).setProperty(SPECIAL_KEY + core.id, expire);
    }

    private static void setActiveCore(Char chr, int coreId) {
        pointQuest(chr).setProperty(SPECIAL_ACTIVE_KEY, coreId);
    }

    private static boolean jobMay(Core core, Char chr) {
        return core.jobs.isEmpty() || core.jobs.contains("all") || core.jobs.contains(String.valueOf(chr.getJob()));
    }

    /**
     * The V tab lists the equipped, unexpired Special Node's skill and no other node's; send is false at login, where
     * the character data carries the skills.
     */
    public static void syncSpecialSkill(Char chr, boolean send) {
        if (chr == null || chr.getId() == 0) {
            return;
        }
        load();
        VCoreInfo active = chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)
                ? chr.getActiveSpecialNode() : null;
        int activeSkill = active != null && isSpecialNodeSkill(active.getSkillID()) ? active.getSkillID() : 0;
        List<Skill> stale = new ArrayList<>();
        for (Core core : cores.values()) {
            int skillId = core.type == SPECIAL_CORE_TYPE && core.special != null ? core.special.getSkillID() : 0;
            Skill held = skillId == 0 || skillId == activeSkill ? null : chr.getSkill(skillId);
            if (held != null && isSpecialNodeSkill(skillId)) {
                stale.add(held);
            }
        }
        if (send) {
            chr.removeSkills(stale);
        } else {
            stale.forEach(skill -> chr.removeSkill(skill.getSkillId()));
        }
        if (activeSkill == 0) {
            return;
        }
        int level = Math.max(SPECIAL_CORE_LEVEL, active.getSlv());
        Skill held = chr.getSkill(activeSkill);
        Skill skill = held != null ? held : SkillData.getSkillDeepCopyById(activeSkill);
        if (skill == null || (held != null && held.getCurrentLevel() == level)) {
            return;
        }
        skill.setCurrentLevel(level);
        skill.setMasterLevel(level);
        if (send) {
            chr.addSkillAndSendPacket(skill);
        } else {
            chr.addSkill(skill);
        }
    }

    /** Passive ones are left out: listing one would give its stats all the time. */
    private static boolean isSpecialNodeSkill(int skillId) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        return si != null && si.getvSkill() == SPECIAL_NODE_SKILL && !SkillConstants.isPassiveSkill(skillId);
    }

    /** The equipped special core with its trigger data, null when none is equipped or its time ran out */
    public static VCoreInfo activeSpecial(Char chr) {
        if (chr.getId() == 0) {
            return null;
        }
        load();
        Core core = cores.get(activeCoreId(chr));
        if (core == null || core.special == null || specialExpiry(chr, core) <= System.currentTimeMillis()) {
            return null;
        }
        return core.special;
    }

    private static Core ownedSpecial(Char chr, int coreId, String action) {
        Core core = cores.get(coreId);
        if (core == null || core.type != SPECIAL_CORE_TYPE || specialExpiry(chr, core) == 0) {
            log.info(String.format("[V271Matrix] %s: %s of special core %d refused (not held)", chr.getName(), action,
                    coreId));
            return null;
        }
        return core;
    }

    /** Unlocking a special core (a level-up to its only level): V points, and it lasts its expireAfter days */
    private static boolean unlockSpecial(Char chr, Core core, int target) {
        int points = getPoints(chr);
        if (target != SPECIAL_CORE_LEVEL || core.hidden || core.special == null || !jobMay(core, chr)
                || specialExpiry(chr, core) != 0 || points < specialRegisterCost) {
            log.info(String.format("[V271Matrix] %s: unlock of special core %d refused (cost %d, points %d)",
                    chr.getName(), core.id, specialRegisterCost, points));
            return false;
        }
        setPoints(chr, points - specialRegisterCost);
        setSpecialExpiry(chr, core, minuteFloor(System.currentTimeMillis() + core.expireDays * DAY_MS));
        return true;
    }

    private static void extendSpecial(Char chr, int coreId) {
        Core core = ownedSpecial(chr, coreId, "extend");
        if (core == null) {
            chr.write(update(chr));
            return;
        }
        if (core.notExtended) {
            chr.chatMessage(SPECIAL_NOT_EXTENDABLE);
            chr.write(update(chr));
            return;
        }
        int points = getPoints(chr);
        if (points < specialExtendCost) {
            log.info(String.format("[V271Matrix] %s: extend of special core %d refused (cost %d, points %d)",
                    chr.getName(), coreId, specialExtendCost, points));
            chr.write(update(chr));
            return;
        }
        setPoints(chr, points - specialExtendCost);
        long expire = minuteFloor(System.currentTimeMillis() + SPECIAL_EXTEND_DAYS * DAY_MS);
        setSpecialExpiry(chr, core, expire);
        if (activeCoreId(chr) == coreId) {
            announceEquipped(chr, core);
        }
        var when = FileTime.fromEpochMillis(expire).toClientDateTime();
        chr.chatMessage(ChatType.SystemNotice, SPECIAL_EXTENDED, core.name, when.getMonthValue(),
                when.getDayOfMonth(), when.getYear(), when.getHour(), when.getMinute());
        chr.write(update(chr));
    }

    private static void equipSpecial(Char chr, int coreId) {
        Core core = ownedSpecial(chr, coreId, "equip");
        if (core == null || core.special == null || specialExpiry(chr, core) <= System.currentTimeMillis()) {
            chr.write(update(chr));
            return;
        }
        setActiveCore(chr, coreId);
        announceEquipped(chr, core);
        chr.write(update(chr));
        chr.write(result(REQ_SPECIAL_EQUIP, 0, coreId));
        syncSpecialSkill(chr, true);
    }

    private static void unequipSpecial(Char chr, int coreId) {
        if (activeCoreId(chr) == coreId) {
            setActiveCore(chr, 0);
        }
        syncSpecialSkill(chr, true);
        chr.write(update(chr));
        chr.write(result(REQ_SPECIAL_UNEQUIP, 0, coreId));
    }

    private static void announceEquipped(Char chr, Core core) {
        int cooltime = core.special.getCooltime();
        if (cooltime % MS_PER_SECOND == 0) {
            chr.chatMessage(ChatType.SystemNotice, SPECIAL_EQUIPPED, core.name, cooltime / MS_PER_SECOND);
        } else {
            chr.chatMessage(ChatType.SystemNotice, SPECIAL_EQUIPPED_FRACTION, core.name,
                    cooltime / (double) MS_PER_SECOND);
        }
    }

    /** Pays for and sets a core's level; false (nothing changed) when the request isn't allowed */
    private static boolean raise(Char chr, int coreId, int target) {
        if (V271MatrixTransactions.heroic(chr)) {
            Core core=cores.get(coreId);
            var outcome = core!=null && core.type==2
                    ? target==1 ? V271MatrixTransactions.registerSpecial(chr,coreId) : V271MatrixTransactions.Result.INELIGIBLE
                    : V271MatrixTransactions.raise(chr, coreId, target);
            V271MatrixTransactions.tell(chr, outcome);
            return outcome == V271MatrixTransactions.Result.APPLIED;
        }
        Core core = cores.get(coreId);
        if (core == null || core.type == 2 || !groupOf(chr).contains(coreId)) {
            log.info(String.format("[V271Matrix] %s: level-up of core %d refused (not in job %d's group)",
                    chr.getName(), coreId, chr.getJob()));
            return false;
        }
        int cur = coreLevel(chr, coreId);
        int max = core.maxLevel > 0 ? core.maxLevel : 30;
        int cost = costBetween(coreId, cur, target);
        int points = getPoints(chr);
        if (cur == 0 && core.notSelfOpen) {
            log.info(String.format("[V271Matrix] %s: core %d is opened by its Nodestone only", chr.getName(), coreId));
            return false;
        }
        if (target <= cur || target > max || cost > points) {
            log.info(String.format("[V271Matrix] %s: core %d %d -> %d refused (cost %d, points %d)", chr.getName(),
                    coreId, cur, target, cost, points));
            return false;
        }
        setPoints(chr, points - cost);
        setCoreLevel(chr, core, target);
        return true;
    }

    public static boolean isGemstone(int itemId) {
        load();
        return gems.containsKey(itemId);
    }

    /** A Nodestone double-clicked in the Use tab (the item script path): same as the V Matrix's own request */
    public static void useGemstonesFromItem(Char chr, int itemId, int count) {
        load();
        useGemstones(chr, itemId, count, false);
    }

    /** The matrix window groups interchangeable point-only stones from the same Etc/VCore.img entry. */
    static List<Item> gemstoneStacks(Char chr, int itemId, boolean includeEquivalent) {
        Gem gem = gems.get(itemId);
        boolean group = includeEquivalent && gem != null && gem.vPoint > 0 && gem.openCore == 0 && gem.reqQuest == 0;
        return chr.getConsumeInventory().getItems().stream()
                .filter(item -> item.getItemId() == itemId || (group && gems.get(item.getItemId()) == gem))
                .filter(item -> item.getQuantity() > 0 && (item.getDateExpire() == null || !item.getDateExpire().isExpired()))
                .sorted(Comparator.comparing((Item item) -> item.getItemId() != itemId))
                .toList();
    }

    private static void useGemstones(Char chr, int itemId, int count, boolean includeEquivalent) {
        if (V271MatrixTransactions.heroic(chr)) {
            CharacterMutation.LOCK.lock();
            try {
                Gem gem = gems.get(itemId);
                int opened = gem != null && gem.openCore != 0 && coreLevel(chr, gem.openCore) == 0
                        ? gem.openCore : 0;
                var outcome = V271MatrixTransactions.useGemstones(chr, itemId, count, includeEquivalent);
                V271MatrixTransactions.tell(chr, outcome);
                chr.write(update(chr));
                if (outcome == V271MatrixTransactions.Result.APPLIED)
                    chr.write(result(REQ_GEMSTONE, 0, itemId, count, opened != 0 ? 1 : 0, opened));
            } finally {
                CharacterMutation.LOCK.unlock();
            }
            return;
        }
        Gem gem = gems.get(itemId);
        List<Item> stones = gemstoneStacks(chr, itemId, includeEquivalent);
        long held = stones.stream().mapToLong(Item::getQuantity).sum();
        count = (int) Math.min(count, held);
        if (gem == null || count <= 0) {
            log.info(String.format("[V271Matrix] %s: gemstone %d x%d refused", chr.getName(), itemId, count));
            chr.write(update(chr));
            return;
        }
        if (!chr.getQuestManager().hasQuestCompleted(net.swordie.ms.constants.QuestConstants.FIFTH_JOB_QUEST)) {
            chr.chatMessage("Can only be used by Lv. 200+ characters who have completed the 5th Job Advancement.");
            chr.write(update(chr));
            return;
        }
        if (gem.reqQuest != 0 && !chr.getQuestManager().hasQuestCompleted(gem.reqQuest)) {
            chr.chatMessage(gem.questAlert != null ? gem.questAlert : "You can't use this item yet.");
            chr.write(update(chr));
            return;
        }
        int remaining = count;
        for (Item stone : stones) {
            int used = Math.min(remaining, stone.getQuantity());
            chr.consumeItem(stone, used);
            remaining -= used;
            if (remaining == 0) {
                break;
            }
        }
        int opened = 0;
        Core open = gem.openCore != 0 ? cores.get(gem.openCore) : null;
        if (open != null && coreLevel(chr, open.id) == 0) {
            setCoreLevel(chr, open, 1);
            opened = open.id;
        }
        // the stone that unlocks its core gives no points; the rest do
        setPoints(chr, Math.min(MAX_POINTS, getPoints(chr) + gem.vPoint * (opened != 0 ? count - 1 : count)));
        chr.write(update(chr));
        chr.write(result(REQ_GEMSTONE, 0, itemId, count, opened != 0 ? 1 : 0, opened));
    }

    private static final SkillStat[] DAMAGE_STATS = {
            SkillStat.damR, SkillStat.indieDamR, SkillStat.bdR, SkillStat.indieBDR, SkillStat.ignoreMobpdpR,
            SkillStat.indieIgnoreMobpdpR, SkillStat.cr, SkillStat.indieCr, SkillStat.criticaldamage,
            SkillStat.criticaldamageMax, SkillStat.indieCD, SkillStat.pad, SkillStat.mad, SkillStat.padX,
            SkillStat.madX, SkillStat.indiePad, SkillStat.indieMad, SkillStat.indiePadR, SkillStat.indieMadR,
            SkillStat.indieAllStat,
    };

    /** Attack worth of the skills a core raises: its own skills, or for a boost core the skills it boosts */
    private static long coreWorth(Char chr, Core core) {
        long worth = 0;
        for (int skillId : core.skills) {
            SkillInfo si = SkillData.getSkillInfoById(skillId);
            if (si == null) {
                continue;
            }
            if (core.type == 1) {
                for (int base : si.getPsdSkills()) {
                    if (chr.getSkillLevel(base) > 0) {
                        worth += BoostNodeModule.attackWorth(SkillData.getSkillInfoById(base));
                    }
                }
            } else {
                worth += BoostNodeModule.attackWorth(si);
            }
        }
        return worth;
    }

    /** A common core worth points: it attacks or raises a damage stat (Blink, Rope Lift, Haste and the like don't) */
    private static boolean helpsDamage(Core core) {
        for (int skillId : core.skills) {
            SkillInfo si = SkillData.getSkillInfoById(skillId);
            if (si == null) {
                continue;
            }
            if (BoostNodeModule.attackWorth(si) > 0) {
                return true;
            }
            int lv = Math.max(1, si.getMaxLevel());
            for (SkillStat st : DAMAGE_STATS) {
                if (si.getValue(st, lv) > 0) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String coreName(Core core) {
        for (int skillId : core.skills) {
            var ssi = StringData.getSkillStringById(skillId);
            if (ssi != null && ssi.getName() != null && !ssi.getName().isBlank()) {
                return ssi.getName();
            }
        }
        return "Core " + core.id;
    }

    /** Raises a core as far as the points go, up to cap, through the normal level-up checks */
    private static void raiseAffordable(Char chr, Core core, int cap) {
        int cur = coreLevel(chr, core.id);
        if (core.notSelfOpen && cur == 0) {
            return;
        }
        int points = getPoints(chr);
        int target = cur, cost = 0;
        while (target < cap) {
            int next = levelCost(core.id, target + 1);
            if (cost + next > points) {
                break;
            }
            cost += next;
            target++;
        }
        if (target > cur) {
            raise(chr, core.id, target);
        }
    }

    /** Uses every Nodestone that fits under the point cap, the same way as using them by hand */
    private static void convertGemstones(Char chr) {
        Map<Integer, Integer> held = new TreeMap<>();
        for (Item item : chr.getConsumeInventory().getItems()) {
            if (gems.containsKey(item.getItemId())) {
                held.merge(item.getItemId(), item.getQuantity(), Integer::sum);
            }
        }
        for (Map.Entry<Integer, Integer> e : held.entrySet()) {
            Gem gem = gems.get(e.getKey());
            if (gem.reqQuest != 0 && !chr.getQuestManager().hasQuestCompleted(gem.reqQuest)) {
                continue;
            }
            boolean opens = gem.openCore != 0 && cores.containsKey(gem.openCore) && coreLevel(chr, gem.openCore) == 0;
            int count = gem.vPoint > 0
                    ? Math.min(e.getValue(), (MAX_POINTS - getPoints(chr)) / gem.vPoint + (opens ? 1 : 0))
                    : opens ? 1 : 0;
            if (count > 0) {
                useGemstones(chr, e.getKey(), count, false);
            }
        }
    }

    private static int heldGemstones(Char chr) {
        int n = 0;
        for (Item item : chr.getConsumeInventory().getItems()) {
            if (gems.containsKey(item.getItemId())) {
                n += item.getQuantity();
            }
        }
        return n;
    }

    /**
     * Turns the character's Nodestones into V points and spends them where they add the most damage per point:
     * boost cores (their cheap levels first), then the job's skill cores, then common cores that attack or raise
     * damage. Utility common cores are left alone.
     *
     * @return a message for the player
     */
    public static String spendPoints(Char chr) {
        load();
        if (!chr.getQuestManager().hasQuestCompleted(QuestConstants.FIFTH_JOB_QUEST)) {
            return "The V Matrix opens with the 5th job.";
        }
        List<Core> boosts = new ArrayList<>(), skills = new ArrayList<>(), common = new ArrayList<>();
        // utility shared cores (Blink and the like) last, so damage comes first but every core gets levels
        List<Core> utility = new ArrayList<>();
        for (int coreId : groupOf(chr)) {
            Core core = cores.get(coreId);
            if (core == null || core.type == 2 || core.skills.isEmpty()) {
                continue;
            }
            if (commonCores.contains(coreId)) {
                if (helpsDamage(core)) {
                    common.add(core);
                } else {
                    utility.add(core);
                }
            } else if (core.type == 1) {
                boosts.add(core);
            } else {
                skills.add(core);
            }
        }
        List<List<Core>> order = List.of(boosts, skills, common, utility);
        for (List<Core> list : order) {
            list.sort(Comparator.comparingLong((Core c) -> -coreWorth(chr, c)).thenComparingInt(c -> c.id));
        }
        Map<Integer, Integer> before = new HashMap<>();
        for (int coreId : groupOf(chr)) {
            before.put(coreId, coreLevel(chr, coreId));
        }
        int startPoints = getPoints(chr);
        int startStones = heldGemstones(chr);
        int gained = 0, spent = 0;
        Integer step = enforceCost.isEmpty() ? null : enforceCost.firstKey();
        // Nodestones past the point cap wait until spending makes room
        for (int round = 0; round < 20; round++) {
            int pts = getPoints(chr);
            convertGemstones(chr);
            gained += getPoints(chr) - pts;
            int ready = getPoints(chr);
            if (step != null) {
                for (Core c : boosts) {
                    raiseAffordable(chr, c, Math.min(step, c.maxLevel > 0 ? c.maxLevel : 30));
                }
            }
            for (List<Core> list : order) {
                for (Core c : list) {
                    raiseAffordable(chr, c, c.maxLevel > 0 ? c.maxLevel : 30);
                }
            }
            spent += ready - getPoints(chr);
            if (ready == getPoints(chr) || heldGemstones(chr) == 0) {
                break;
            }
        }
        StringBuilder lines = new StringBuilder();
        int lastCore = 0;
        for (List<Core> list : order) {
            for (Core c : list) {
                int was = before.get(c.id), now = coreLevel(chr, c.id);
                if (now > was) {
                    lines.append(String.format("\r\n#b%s#k Lv. %d -> %d", coreName(c), was, now));
                    lastCore = c.id;
                }
            }
        }
        if (lastCore != 0) {
            chr.write(update(chr));
            chr.write(result(REQ_LEVEL_UP, 0, lastCore, coreLevel(chr, lastCore)));
        }
        StringBuilder msg = new StringBuilder();
        int used = startStones - heldGemstones(chr);
        if (used > 0) {
            msg.append(String.format("%,d Nodestone(s) gave #b%,d#k V points. ", used, gained));
        }
        if (spent == 0) {
            msg.append(String.format("Nothing to raise: you have #b%,d#k V points", getPoints(chr)));
            msg.append(startPoints + gained > 0 ? ", and every core they could buy is already at its cap or out of reach."
                    : ". Nodestones turn into V points.");
            return msg.toString();
        }
        msg.append(String.format("Spent #b%,d#k V points, #b%,d#k left.", spent, getPoints(chr)));
        return msg.append(lines).toString();
    }

    private static void reset(Char chr) {
        if (V271MatrixTransactions.heroic(chr)) {
            var outcome = V271MatrixTransactions.reset(chr);
            V271MatrixTransactions.tell(chr, outcome);
            chr.write(update(chr));
            if (outcome == V271MatrixTransactions.Result.APPLIED) chr.write(result(REQ_RESET, 0));
            return;
        }
        if (chr.getMoney() < resetMeso) {
            chr.chatMessage("You don't have enough mesos.");
            chr.write(update(chr));
            return;
        }
        int refund = 0;
        for (Map.Entry<Integer, Integer> e : levels(chr).entrySet()) {
            Core core = cores.get(e.getKey());
            int base = core.notSelfOpen ? 0 : 1;
            if (e.getValue() > base) {
                refund += costBetween(core.id, base, e.getValue());
                setCoreLevel(chr, core, base);
            }
        }
        chr.deductMoney(resetMeso, ProgressionLog.Sink.FEES);
        setPoints(chr, getPoints(chr) + refund);
        chr.write(update(chr));
        chr.write(result(REQ_RESET, 0));
    }
}
