package net.swordie.ms.client.character;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.commands.AdminCommands;
import net.swordie.ms.client.character.hexa.HexaStat;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipDropFilter;
import net.swordie.ms.client.character.items.GiftBoxes;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.SetBoxes;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.vmatrix.BoostNodeModule;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.connection.ClientText;
import net.swordie.ms.connection.packet.HexaPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.HexaConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.handlers.LoginHandler;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ForbiddenWordsData;
import net.swordie.ms.loaders.HexaCoreData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.VCoreData;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.world.World;
import net.swordie.orm.dao.CharDao;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UserDao;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * A character ready for class tests (!testready, !allclasses): its class's last job at level 300, the 5th and 6th job,
 * every skill at its maximum, the V Matrix and HEXA at their top levels, Hyper Stats spent, and endgame gear
 * (resources/data/test-character-gear.tsv). Only for the logins listed in {@value #ACCOUNTS_SETTING}.
 */
public final class TestCharacterKit {
    private static final Logger log = LogManager.getLogger(TestCharacterKit.class);
    /** The v272 level cap. */
    public static final int LEVEL = 300;
    /** server.properties: the login ids (comma separated) the kit and !allclasses may be used on; empty = none. */
    public static final String ACCOUNTS_SETTING = "test.allClassesAccounts";
    private static final int LEGENDARY_TIER = 4;
    /** Item.wz ItemOption 040051 / 040052 */
    private static final int LEGENDARY_ATTACK_PERCENT = 40051;
    private static final int LEGENDARY_MAGIC_ATTACK_PERCENT = 40052;
    /** HEXA Stat nodes: {main, additional, additional} (0 crit damage, 1 boss, 2 ignore defense, 6 main stat) */
    private static final int[][] HEXA_STATS = {{1, 0, 2}, {0, 1, 6}, {2, 1, 0}};
    /** Boost Node trios (two nodes per three boosts). */
    private static final int BOOST_TRIOS = 3;
    private static final int MAX_SLOT_ENHANCEMENT = 5;
    private static final int V_MATRIX_LEVEL = 200;
    private static final int ROPE_LIFT_NODE = 10000000;
    private static final int ARCANE_FIRST_SLOT = 1600;
    private static final int SACRED_FIRST_SLOT = 1700;
    private static final int POTENTIAL_LINES = 3;
    /** Etc.wz MakeCharInfo/000: the first face and hair of each gender */
    private static final int[][] FACE_HAIR = {{20100, 30000}, {21700, 31002}};
    private static final int MAX_NAME_SUFFIX = 9;
    private static final int MAX_JOB_DIGITS = 6;
    private static final int MAX_NUMBER_DIGITS = 4;
    private static final String PENDING_SEPARATOR = ";";
    private static final String KIT_ARGUMENT = "kit";
    /** "lv140" reads as 140 */
    private static final String LEVEL_ARGUMENT = "lv";
    public static final String DEFAULT_PREFIX = "Test";
    public static final int MAX_PREFIX = 5;
    private static final CharDao charDao = (CharDao) SworDaoFactory.getByClass(Char.class);
    private static final UserDao userDao = (UserDao) SworDaoFactory.getByClass(User.class);

    record GearRow(String part, int slot, String items, int stars, String potential) {
        boolean isSymbols() {
            return "arcane".equals(part) || "sacred".equals(part);
        }
    }

    private static final Supplier<List<GearRow>> GEAR = DataTable.cached("test-character-gear", t -> t.rows().stream()
            .map(r -> new GearRow(r.str("part").trim(), r.str("slot").isBlank() ? 0
                    : BodyPart.valueOf(r.str("slot").trim()).getVal(), r.str("items").trim(), r.i("stars", 0),
                    r.str("potential").trim()))
            .toList());

    private TestCharacterKit() {
    }

    static List<GearRow> gearRows() {
        return GEAR.get();
    }

    /** @return whether the login id is in the comma-separated list */
    static boolean isListed(int userId, String list) {
        for (String part : list.split(",")) {
            String id = part.trim();
            if (!id.isEmpty() && id.length() < 10 && id.chars().allMatch(Character::isDigit)
                    && Integer.parseInt(id) == userId) {
                return true;
            }
        }
        return false;
    }

    /** @return whether this login may use the kit and !allclasses ({@value #ACCOUNTS_SETTING}) */
    public static boolean isTestLogin(User user) {
        return user != null && isListed(user.getId(), ServerSettings.getString(ACCOUNTS_SETTING, ""));
    }

    /** @return the answer to a login that isn't a test login */
    public static String notTestLogin(User user) {
        return String.format("Only for test logins: add login id %d to %s in server.properties (comma separated), "
                + "then restart.", user == null ? 0 : user.getId(), ACCOUNTS_SETTING);
    }

    /** The class's last job the kit gives the character at its next login (0: none). */
    public static void markPending(Char chr, int finalJob) {
        markPending(chr, finalJob, 0);
    }

    /** The class's last job and the level (0: the kit instead) the character gets at its next login. */
    public static void markPending(Char chr, int finalJob, int level) {
        chr.getQuestManager().setHiddenRecord(GameConstants.TEST_KIT_QR,
                level > 0 ? finalJob + PENDING_SEPARATOR + level : String.valueOf(finalJob));
    }

    /** @return the job waiting for this character's next login, 0 if none */
    public static int pendingJob(Char chr) {
        return pendingPart(chr, 0);
    }

    /** @return the level waiting for this character's next login, 0 if it waits for the kit (or nothing) */
    public static int pendingLevel(Char chr) {
        return pendingPart(chr, 1);
    }

    private static int pendingPart(Char chr, int index) {
        String rec = chr.getQuestManager().getHiddenRecord(GameConstants.TEST_KIT_QR);
        if (rec == null) {
            return 0;
        }
        String[] parts = rec.split(PENDING_SEPARATOR, -1);
        if (parts.length > 2 || index >= parts.length) {
            return 0;
        }
        String v = parts[index].trim();
        return v.isEmpty() || v.length() > MAX_JOB_DIGITS || !v.chars().allMatch(Character::isDigit) ? 0
                : Integer.parseInt(v);
    }

    /** A character made by !allclasses gets the kit, or its level, at its first login (a test login only). */
    public static void onLogin(Char chr) {
        int job = pendingJob(chr);
        if (job <= 0) {
            return;
        }
        if (!isTestLogin(chr.getUser())) {
            log.info(String.format("Character %d waits for the test kit (job %d), but login %d isn't in %s",
                    chr.getId(), job, chr.getUser() == null ? 0 : chr.getUser().getId(), ACCOUNTS_SETTING));
            return;
        }
        int level = pendingLevel(chr);
        markPending(chr, 0);
        try {
            chr.chatMessage(level > 0 ? toLevel(chr, job, level) : makeReady(chr, job));
        } catch (RuntimeException e) {
            log.error(String.format("Test %s for character %d (job %d) stopped", level > 0 ? "level " + level : "kit",
                    chr.getId(), job), e);
            chr.chatMessage((level > 0 ? "Levelling this character stopped early: " : "The test kit stopped early: ")
                    + e.getMessage() + (level > 0 ? "." : ". Run !testready to finish it."));
        }
    }

    /**
     * A character !allclasses made at a level, at its first login: the levels as level-ups give them, along its class's
     * job path (its job advancements at their levels), with its SP and AP left to spend; no gear, no starter kit.
     *
     * @return what was done
     */
    static String toLevel(Char chr, int finalJob, int level) {
        if (!JobPathModule.isUnsupportedClass(chr.getJob())) {
            chr.jumpToLevel(GameConstants.JOB_PATH_MIN_LEVEL);
            String result = JobPathModule.choosePath(chr, finalJob, true);
            if (JobPathModule.getActivePath(chr).isEmpty()) {
                log.error(String.format("Test level: character %d (job %d) couldn't take the job path of %d: %s",
                        chr.getId(), chr.getJob(), finalJob, result));
                return "Couldn't put this character on its job path: " + result;
            }
        }
        chr.jumpToLevel(level);
        JobPathModule.checkAdvancement(chr);
        LevelUnlockModule.check(chr);
        chr.heal(chr.getMaxHP());
        chr.healMP(chr.getMaxMP());
        log.info(String.format("Test level: character %d, job %d, level %d, sub job %d", chr.getId(), chr.getJob(),
                chr.getLevel(), chr.getSubJob()));
        return String.format("Levelled: job %d, level %d. Your SP and AP are yours to spend.", chr.getJob(),
                chr.getLevel());
    }

    /** New characters have instant AP and SP on (as on GMS); a level-mode character keeps its points to spend. */
    static void keepPointsToSpend(Char chr) {
        chr.getQuestManager().setHiddenRecord(AutoAbilityModule.QUEST_ID, AutoAbilityModule.KEY + "=0");
        chr.getQuestManager().setHiddenRecord(AutoSkillPointModule.QUEST_ID, AutoSkillPointModule.KEY + "=0");
    }

    /** A !allclasses level: a level, or a Legion member rank (rank 0 B to 4 SSS) at the level it starts at. */
    public record LevelTarget(int level, int rank) {
        /** @return the level for the class ending in this job (a Legion rank's own level for Zero) */
        public int levelFor(int finalJob) {
            return rank < 0 ? level : UnionMember.levelOfMemberRank(rank, JobConstants.isZero(finalJob));
        }

        public String label() {
            return rank < 0 ? "level " + level : "Legion rank " + UnionMember.MEMBER_RANK_NAMES[rank];
        }
    }

    /** What !allclasses asks for: the kit (target null) or a level, the world and the name prefix. */
    public record AllClassesRequest(LevelTarget target, int worldId, String prefix) {
    }

    /** @return the level a !allclasses argument means (140, lv140, or a Legion rank B to SSS), null if neither */
    public static LevelTarget parseLevel(String arg) {
        for (int rank = 0; rank < UnionMember.MEMBER_RANK_NAMES.length; rank++) {
            if (UnionMember.MEMBER_RANK_NAMES[rank].equalsIgnoreCase(arg)) {
                return new LevelTarget(0, rank);
            }
        }
        String digits = arg.regionMatches(true, 0, LEVEL_ARGUMENT, 0, LEVEL_ARGUMENT.length())
                ? arg.substring(LEVEL_ARGUMENT.length()) : arg;
        if (!isDigits(digits)) {
            return null;
        }
        int level = Integer.parseInt(digits);
        return level >= GameConstants.JOB_PATH_MIN_LEVEL && level <= GameConstants.MAX_CHAR_LEVEL
                ? new LevelTarget(level, -1) : null;
    }

    private static boolean isDigits(String s) {
        return !s.isEmpty() && s.length() <= MAX_NUMBER_DIGITS && s.chars().allMatch(Character::isDigit);
    }

    /**
     * !allclasses [kit | level | B | A | S | SS | SSS] [world] [prefix]
     *
     * @return what is asked for, null when the arguments don't read as that
     */
    public static AllClassesRequest parseAllClasses(String[] args, int worldId) {
        int i = 1;
        LevelTarget target = null;
        if (args.length > i) {
            target = parseLevel(args[i]);
            if (target == null && !KIT_ARGUMENT.equalsIgnoreCase(args[i])) {
                return null;
            }
            i++;
        }
        int world = worldId;
        if (args.length > i && isDigits(args[i])) {
            world = Integer.parseInt(args[i++]);
        }
        String prefix = args.length > i ? args[i++] : DEFAULT_PREFIX;
        if (args.length > i || prefix.length() > MAX_PREFIX || !ClientText.isNameText(prefix)) {
            return null;
        }
        return new AllClassesRequest(target, world, prefix);
    }

    /** @return the !allclasses help: its usage, the job advancement levels and the Legion rank levels */
    public static List<String> allClassesHelp() {
        return List.of("Usage: !allclasses [kit | <level " + GameConstants.JOB_PATH_MIN_LEVEL + "-"
                        + GameConstants.MAX_CHAR_LEVEL + "> | B | A | S | SS | SSS] [world] [name prefix, letters and "
                        + "digits, at most " + MAX_PREFIX + "]. Alone or kit: the missing classes test-ready at "
                        + LEVEL + " with gear. A level or Legion rank: the missing classes at it along their job path, "
                        + "SP and AP to spend, no gear.",
                "Job advancements: " + JobPathModule.advanceLevelsText(false) + ", "
                        + LevelUnlockModule.FIFTH_JOB_LEVEL + " (5th), " + HexaConstants.SIXTH_JOB_LEVEL
                        + " (6th). Dual Blade: " + JobPathModule.advanceLevelsText(true) + ".",
                "Legion ranks: " + memberRanksText(false) + ". Zero: " + memberRanksText(true) + ".");
    }

    static String memberRanksText(boolean zero) {
        StringBuilder sb = new StringBuilder();
        for (int rank = 0; rank < UnionMember.MEMBER_RANK_NAMES.length; rank++) {
            sb.append(rank == 0 ? "" : ", ").append(UnionMember.MEMBER_RANK_NAMES[rank]).append(' ')
                    .append(UnionMember.levelOfMemberRank(rank, zero));
        }
        return sb.toString();
    }

    /** Makes an online character test-ready as the class that ends in this job. @return what was done */
    public static String makeReady(Char chr, int finalJob) {
        AdminCommands.TestClass.execute(chr, new String[]{"testclass", String.valueOf(finalJob), String.valueOf(LEVEL)});
        int worn = wearGear(chr);
        int symbols = fillSymbols(chr);
        int hexaStats = maxHexaStats(chr);
        String matrix = maxMatrix(chr);
        int hyper = AutoGearModule.spendHyperStats(chr);
        chr.getEquippedInventory().recalcBaseStats(chr);
        chr.initBaseStats();
        chr.heal(chr.getMaxHP());
        chr.healMP(chr.getMaxMP());
        log.info(String.format("Test kit: character %d, job %d, level %d: %d gear, %d symbols, %d HEXA Stat nodes, %s, "
                + "%d Hyper Stat levels", chr.getId(), chr.getJob(), chr.getLevel(), worn, symbols, hexaStats, matrix,
                hyper));
        return String.format("Test-ready: job %d, level %d, %d endgame items, %d symbols, %d HEXA Stat nodes, %s, %d "
                + "Hyper Stat levels. Change channel or relog to see it all.", chr.getJob(), chr.getLevel(), worn,
                symbols, hexaStats, matrix, hyper);
    }

    /** @return the item of the row this character's class uses, 0 if none */
    static int itemOf(Char chr, GearRow row) {
        if (row.items().startsWith("name:")) {
            String part = "weapon".equals(row.part()) ? "weapon" : "secondary";
            List<Integer> ids = SetBoxes.candidates(chr, new SetBoxes.SetBox(0, "job",
                    row.items().substring("name:".length()), part, 0, "", 0, ""));
            return ids.isEmpty() ? 0 : ids.get(0);
        }
        for (String id : row.items().split(",")) {
            int itemId = Integer.parseInt(id.trim());
            if (ItemData.getEquipInfoById(itemId) != null && EquipDropFilter.isUsableBy(itemId, chr)) {
                return itemId;
            }
        }
        return 0;
    }

    /** @return the Legendary line of the token: stat = main stat % (else attack), att = Attack Power or Magic ATT % */
    static int potentialLine(int job, String token) {
        if (!"stat".equals(token) && !"att".equals(token)) {
            return 0;
        }
        GiftBoxes.PotentialStat stat = "stat".equals(token) ? GiftBoxes.mainPotential(job) : null;
        if (stat != null) {
            return stat.option(LEGENDARY_TIER);
        }
        return JobConstants.getMainStatByJob(job) == BaseStat.inte ? LEGENDARY_MAGIC_ATTACK_PERCENT
                : LEGENDARY_ATTACK_PERCENT;
    }

    /** The row's stars (at most the item's own maximum) and three Legendary lines. */
    static void enhance(Equip e, GearRow row, int job) {
        int max = GameConstants.getMaxStars(e);
        if (row.stars() > 0 && max > 0) {
            e.setChuc((short) Math.min(row.stars(), max));
        }
        int line = row.potential().isEmpty() || !ItemConstants.canEquipHavePotential(e) ? 0
                : potentialLine(job, row.potential());
        if (line != 0) {
            for (int i = 0; i < POTENTIAL_LINES; i++) {
                e.setOptionBase(i, line);
            }
        }
    }

    /** Puts the gear table's items on, each replacing what is worn there. @return items worn */
    static int wearGear(Char chr) {
        int gender = chr.getAvatarData().getCharacterStat().getGender();
        Set<Integer> filled = new HashSet<>();
        int worn = 0;
        for (GearRow row : gearRows()) {
            if (row.isSymbols()) {
                continue;
            }
            int itemId = itemOf(chr, row);
            if (itemId == 0) {
                continue;
            }
            int slot = row.slot() != 0 ? row.slot() : ItemConstants.getBodyPartFromItem(itemId, gender);
            Equip e = ItemData.getEquipDeepCopy(itemId, false);
            if (e == null || slot == 0 || !filled.add(slot)) {
                continue;
            }
            enhance(e, row, chr.getJob());
            if (equip(chr, e, slot)) {
                worn++;
            }
        }
        return worn;
    }

    /** The player's own equip path, so the look has the item too; the old item is deleted. */
    private static boolean equip(Char chr, Equip e, int slot) {
        var equipTab = chr.getInventoryByType(InvType.EQUIP);
        if (equipTab.isFull()) {
            chr.chatMessage(String.format("Equip tab is full: %d not worn.", e.getItemId()));
            return false;
        }
        Item old = chr.getEquippedInventory().getItemBySlot(slot);
        if (old != null) {
            chr.getEquippedInventory().removeItem(old, true);
            chr.getAvatarData().getAvatarLook().removeItem(old.getItemId(), 0, old.isCash(), 0);
            chr.write(WvsContext.inventoryOperation(true, false, InventoryOperation.Remove, (short) -slot, (short) 0,
                    0, old));
        }
        chr.addItemToInventory(InvType.EQUIP, e, false);
        short from = (short) e.getBagIndex();
        chr.equip(e, -slot);
        chr.write(WvsContext.inventoryOperation(true, false, InventoryOperation.Move, from, (short) -slot, 0, e));
        return true;
    }

    /**
     * The Arcane Symbols (level 20) from slot 1600 and, from level 260, the Sacred Symbols (level 11) from 1700.
     *
     * @return how many were added
     */
    public static int fillSymbols(Char chr) {
        int added = 0;
        for (GearRow row : gearRows()) {
            if ("arcane".equals(row.part())) {
                added += fillSymbols(chr, row.items(), ARCANE_FIRST_SLOT, ItemConstants.MAX_ARCANE_SYMBOL_LEVEL);
            } else if ("sacred".equals(row.part()) && chr.getLevel() >= HexaConstants.SIXTH_JOB_LEVEL) {
                added += fillSymbols(chr, row.items(), SACRED_FIRST_SLOT, ItemConstants.MAX_AUTH_SYMBOL_LEVEL);
            }
        }
        if (added > 0) {
            chr.getEquippedInventory().recalcBaseStats(chr);
            chr.initBaseStats();
        }
        return added;
    }

    private static int fillSymbols(Char chr, String items, int firstSlot, int level) {
        var worn = chr.getEquippedInventory();
        String[] ids = items.split(",");
        int added = 0;
        for (int i = 0; i < ids.length; i++) {
            int id = Integer.parseInt(ids[i].trim());
            int slot = firstSlot + i;
            Item there = worn.getItemBySlot(slot);
            if (there instanceof Equip eq && eq.getItemId() == id && eq.getSymbolLevel() >= level) {
                continue;
            }
            for (Item it : new ArrayList<>(worn.getItems())) {
                if (it.getItemId() == id || it.getBagIndex() == slot) {
                    worn.removeItem(it, true);
                }
            }
            Equip sym = ItemData.getEquipDeepCopy(id, false);
            if (sym == null) {
                continue;
            }
            sym.setSymbolLevel((short) level);
            sym.initSymbolStats(level, 0, chr.getJob());
            sym.setInvType(InvType.EQUIPPED);
            sym.setBagIndex(slot);
            chr.addItemToInventory(InvType.EQUIPPED, sym, true);
            added++;
        }
        return added;
    }

    /** Three HEXA Stat nodes at their top levels (from level 260). @return nodes set */
    public static int maxHexaStats(Char chr) {
        if (chr.getLevel() < HexaConstants.SIXTH_JOB_LEVEL || !HexaCoreData.hasJobCores(chr.getJob())) {
            return 0;
        }
        int n = 0;
        for (int i = 0; i < HexaConstants.STAT_CORE_UNLOCK.length && i < HEXA_STATS.length; i++) {
            int coreId = HexaConstants.STAT_CORE_UNLOCK[i][0];
            var core = HexaCoreData.getStatCore(coreId);
            if (core == null || chr.getLevel() < core.reqLevel) {
                continue;
            }
            HexaStat stat = chr.getHexaStats().stream().filter(s -> s.getCoreId() == coreId).findFirst().orElse(null);
            if (stat == null) {
                stat = new HexaStat(coreId);
                chr.getHexaStats().add(stat);
            }
            int main = Math.min(HexaConstants.STAT_MAX_LEVEL, core.maxLevel);
            int rest = Math.max(0, core.maxLevel - main);
            int[] levels = {main, Math.min(HexaConstants.STAT_MAX_LEVEL, (rest + 1) / 2),
                    Math.min(HexaConstants.STAT_MAX_LEVEL, rest / 2)};
            for (int j = 0; j < levels.length; j++) {
                stat.setType(j, HEXA_STATS[i][j]);
                stat.setLevel(j, levels[j]);
            }
            n++;
        }
        if (!chr.getHexaStats().isEmpty() && !chr.hasSkill(HexaConstants.HEXA_STAT_SKILL)) {
            chr.addSkill(HexaConstants.HEXA_STAT_SKILL, 1, 1);
        }
        chr.write(HexaPacket.skillUpdate(chr));
        chr.write(HexaPacket.statUpdate(chr));
        return n;
    }

    /**
     * A full V Matrix (online: the slots exist then): the class's skill nodes, attack skills first, and Boost Node
     * trios for the skills it hits hardest with, all at their top level, slots enhanced with every matrix point. Rope
     * Lift stays as it is; the other nodes are replaced.
     */
    public static String maxMatrix(Char chr) {
        int slots = chr.getMaxMatrixSlots();
        if (slots <= 0 || chr.getLevel() < V_MATRIX_LEVEL) {
            return "V Matrix: no slots";
        }
        MatrixRecord rope = null;
        for (MatrixRecord mr : new ArrayList<>(chr.getMatrixRecords())) {
            if (mr.getIconID() == ROPE_LIFT_NODE && rope == null) {
                rope = mr;
                continue;
            }
            if (mr.isActive()) {
                mr.deactivate(chr, -1);
            }
            mr.setLocked(false);
            chr.removeMatrixRecord(mr);
        }
        int ropePos = rope != null && rope.isActive() ? rope.getPosition() : -1;
        int free = slots - (ropePos >= 0 ? 1 : 0);
        var infos = VCoreData.getPossibilitiesByJob(chr.getJob());
        List<VCoreInfo> boosts = new ArrayList<>();
        for (VCoreInfo vci : infos) {
            if (vci.isEnforce() && boostWorth(chr, vci) > 0) {
                boosts.add(vci);
            }
        }
        boosts.sort(Comparator.comparingLong((VCoreInfo v) -> -boostWorth(chr, v)));
        int trios = Math.min(BOOST_TRIOS, Math.min(boosts.size() / 3, free / 2));
        List<VCoreInfo> skills = new ArrayList<>();
        for (VCoreInfo vci : infos) {
            if (vci.isSkill() && vci.getIconID() != ROPE_LIFT_NODE) {
                skills.add(vci);
            }
        }
        skills.sort(Comparator.comparingLong((VCoreInfo v) -> -BoostNodeModule.attackWorth(
                SkillData.getSkillInfoById(v.getSkillID()))));
        List<MatrixRecord> made = new ArrayList<>();
        for (int t = 0; t < trios; t++) {
            VCoreInfo a = boosts.get(t * 3), b = boosts.get(t * 3 + 1), c = boosts.get(t * 3 + 2);
            made.add(node(chr, a, b.getSkillID(), c.getSkillID()));
            made.add(node(chr, b, c.getSkillID(), a.getSkillID()));
        }
        for (VCoreInfo vci : skills) {
            if (made.size() >= free) {
                break;
            }
            made.add(node(chr, vci, 0, 0));
        }
        int points = chr.getAvailableMatrixPoints();
        for (MatrixSlot ms : chr.getMatrixSlots()) {
            if (ms.getPosition() == ropePos) {
                continue;
            }
            points += ms.getEnhancementLv();
            ms.setEnhancementLv(0);
        }
        for (int pos = 0; pos < slots && points > 0; pos++) {
            MatrixSlot ms = chr.getMatrixSlotByPosition(pos);
            if (ms == null || pos == ropePos) {
                continue;
            }
            int lv = Math.min(MAX_SLOT_ENHANCEMENT, points);
            ms.setEnhancementLv(lv);
            points -= lv;
        }
        int worn = 0;
        for (MatrixRecord mr : made) {
            int pos = chr.getFirstOpenMatrixSlot();
            if (pos < 0) {
                break;
            }
            mr.activate(chr, pos);
            worn++;
        }
        chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
        return "V Matrix: " + worn + "/" + slots + " node(s) at top level (" + trios * 2 + " Boost, "
                + Math.max(0, worn - trios * 2) + " skill)";
    }

    private static MatrixRecord node(Char chr, VCoreInfo main, int skill2, int skill3) {
        MatrixRecord mr = new MatrixRecord(chr);
        mr.setIconID(main.getIconID());
        mr.setMaxLevel(main.getMaxLevel());
        mr.setSlv(main.getMaxLevel());
        mr.setSkillID1(main.getSkillID());
        mr.setSkillID2(skill2);
        mr.setSkillID3(skill3);
        chr.addMatrixRecord(mr);
        return mr;
    }

    private static long boostWorth(Char chr, VCoreInfo vci) {
        SkillInfo bsi = SkillData.getSkillInfoById(vci.getSkillID());
        long worth = 0;
        if (bsi != null) {
            for (int base : bsi.getPsdSkills()) {
                if (chr.getSkillLevel(base) > 0) {
                    // a passive-marked attack (psd) still counts: most v272 Boost targets are psd skills
                    worth += Math.max(1, BoostNodeModule.attackWorth(SkillData.getSkillInfoById(base)));
                }
            }
        }
        return worth;
    }

    /** @return the classes (not parked) none of the characters is or waits to become */
    public static List<CreatableClasses.Entry> missingClasses(Iterable<Char> characters) {
        Set<Integer> have = new HashSet<>();
        for (Char c : characters) {
            int pending = pendingJob(c);
            have.add(JobStarterKit.kitJob(pending > 0 ? pending : c.getJob()));
        }
        List<CreatableClasses.Entry> out = new ArrayList<>();
        for (CreatableClasses.Entry e : CreatableClasses.entries()) {
            if (!e.isParked() && !have.contains(JobStarterKit.kitJob(e.finalJob()))) {
                out.add(e);
            }
        }
        return out;
    }

    /** @return prefix + the class's short name, with a digit when that is taken, or null when none is free */
    static String freeName(String prefix, CreatableClasses.Entry e, int worldId) {
        String base = prefix + e.shortName();
        for (int n = 1; n <= MAX_NAME_SUFFIX; n++) {
            String name = n == 1 ? base : base + n;
            if (GameConstants.isValidName(name) && !ForbiddenWordsData.isForbiddenIGN(name)
                    && charDao.getByNameAndWorld(name, worldId) == null) {
                return name;
            }
        }
        return null;
    }

    /**
     * A new character as the creation screen makes it ({@link LoginHandler#createCharacter}: the class's beginner
     * job, sub job, keys and starting equips), with the first face and hair of its gender, in Henesys. Not saved again
     * after the Henesys change: the caller saves it.
     *
     * @param gender 0 male, 1 female
     */
    public static Char createCharacter(Account acc, World world, String name, JobConstants.LoginJob loginJob,
                                       int gender) {
        int face = FACE_HAIR[gender][0], hair = FACE_HAIR[gender][1];
        int[] items = loginJob == JobConstants.LoginJob.ZERO
                ? new int[]{face, hair, ItemConstants.SHARP_SHADOW} : new int[]{face, hair};
        Char nc = LoginHandler.createCharacter(acc, world, name, 0, 0, loginJob, loginJob.getCreationSubJob(),
                (byte) gender, (byte) 0, face, hair, items);
        nc.getAvatarData().getCharacterStat().setPosMap(FieldConstants.HENESYS_FIELD_ID);
        return nc;
    }

    /**
     * One character of every class the account doesn't have yet (made as the creation screen makes it, in Henesys),
     * each getting the kit, or its level along its job path, at its first login; the login's character slots are
     * raised to fit them.
     *
     * @param online the login's character in the game (its save carries the new slot count), or null
     * @param target the level each gets, or null for the kit
     * @return what was done
     */
    public static String createAllClasses(User user, int worldId, String prefix, Char online, LevelTarget target) {
        Account acc = user.getAccountByWorldId(worldId);
        World world = Server.getInstance().getWorldById(worldId);
        if (acc == null || world == null) {
            return "No account in world " + worldId + ": log in to that world once first.";
        }
        if (acc.getUser() == null) {
            acc.setUser(user);
        }
        List<CreatableClasses.Entry> missing = missingClasses(acc.getCharacters());
        if (missing.isEmpty()) {
            return "Every class is already on this account.";
        }
        int toMake = Math.max(0, Math.min(ServerConstants.MAX_CHARACTERS - acc.getCharacters().size(), missing.size()));
        int slots = acc.getCharacters().size() + toMake;
        if (user.getCharacterSlots() < slots) {
            user.setCharacterSlots(slots);
            userDao.saveOrUpdate(user, online);
        }
        List<String> made = new ArrayList<>(), failed = new ArrayList<>();
        for (CreatableClasses.Entry e : missing.subList(0, toMake)) {
            String name = freeName(prefix, e, worldId);
            if (name == null) {
                failed.add(e.className() + " (no free name)");
                continue;
            }
            try {
                Char nc = createCharacter(acc, world, name, JobConstants.LoginJob.valueOf(e.loginJob()),
                        Math.max(0, e.gender()));
                if (target == null) {
                    markPending(nc, e.finalJob());
                } else {
                    markPending(nc, e.finalJob(), Math.max(target.levelFor(e.finalJob()), nc.getLevel()));
                    keepPointsToSpend(nc);
                }
                charDao.saveOrUpdate(nc);
                LoginHandler.recordCharacterMade("test kit", worldId);
                made.add(name);
            } catch (RuntimeException ex) {
                log.error(String.format("Couldn't make the %s test character %s for login %d", e.className(), name,
                        user.getId()), ex);
                failed.add(e.className() + " (" + ex.getMessage() + ")");
            }
        }
        String mode = target == null ? "test-ready" : target.label();
        log.info(String.format("!allclasses: login %d world %d made %d %s (%s), %d failed, %d past the slot limit",
                user.getId(), worldId, made.size(), mode, String.join(", ", made), failed.size(),
                missing.size() - toMake));
        StringBuilder sb = new StringBuilder(String.format("Made %d characters (%s). Each becomes %s at its first "
                + "login.", made.size(), String.join(", ", made),
                target == null ? mode : mode + " along its job path, SP and AP to spend"));
        if (!failed.isEmpty()) {
            sb.append(" Not made: ").append(String.join(", ", failed)).append('.');
        }
        if (missing.size() > toMake) {
            sb.append(String.format(" %d classes left out: a world holds %d characters.", missing.size() - toMake,
                    ServerConstants.MAX_CHARACTERS));
        }
        return sb.toString();
    }
}
