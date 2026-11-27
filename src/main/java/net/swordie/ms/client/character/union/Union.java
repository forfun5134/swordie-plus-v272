package net.swordie.ms.client.character.union;

import java.util.function.ToLongFunction;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.ClientText;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ForbiddenWordsData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.UnionStatTable;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UnionBoardDao;
import net.swordie.orm.dao.UnionStatPresetDao;

import java.util.*;
import java.util.stream.Collectors;

public class Union {

    private static final UnionBoardDao unionBoardDao = (UnionBoardDao) SworDaoFactory.getByClass(UnionBoard.class);
    private static final UnionStatPresetDao statPresetDao = (UnionStatPresetDao) SworDaoFactory.getByClass(UnionStatPreset.class);
    private static final Comparator<Char> chrHighestLevelComparator = (chr1, chr2) -> Short.compare(chr2.getLevel(), chr1.getLevel());
    /** UI.wz mapleUnion/autoSetting_attacker/check:selectAll: "Selects members in order of rank and level." */
    private static final Comparator<Char> byRankThenLevel = Comparator.comparingInt(UnionMember::memberRankOf)
            .thenComparingInt(Char::getLevel).reversed();

    public static final int MAX_PRESETS = 5;
    public static final int MAX_STATS = 8; // changeable
    public static final int MAX_CHARS = 42; // characters counted towards the Legion level
    public static final int DEFAULT_PRESETS = 2;
    public static final int DEFAULT_RANK = 101;
    public static final int MAX_GRID_SLOTS = 440;
    /** The client's preset check (0x1410ce2c0) caps a Basic stat at 15, Skill.wz 71004000-71004007 maxLevel. */
    public static final int BASIC_STAT_MAX_LEVEL = 15;
    /** https://strategywiki.org/wiki/MapleStory/Maple_Union#Attacker_Union_Power */
    private static final int ATTACKER_BASE_POWER = 12500;
    private static final int POWER_MAX_LEVEL = 300;
    private static final int CP_POWER_OFFSET = 30000;

    private Account account;

    private List<UnionBoard> unionBoards;
    private List<UnionStatPreset> statPresets;

    private long id;
    private int unionCoin;
    private int unionRank;
    private int presets;
    private int activePreset;
    private Map<BaseStat, Integer> gridBaseStats = new HashMap<>(); // are multiplied by R vars
    private Map<BaseStat, Integer> memberBaseStats = new HashMap<>(); // are NOT multiplied by R vars

    public Union() {
    }

    public Union(int presets, int unionRank) {
        this.unionRank = unionRank;
        unionBoards = new ArrayList<>();
        for (int i = 0; i < presets; i++) {
            addPreset();
        }
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void setAccount(Account account) {
        this.account = account;
    }

    public Account getAccount() {
        return account;
    }

    public void addPreset() {
        if (getPresets() < MAX_PRESETS) {
            setPresets(getPresets() + 1);
            var ub = new UnionBoard(true);
            getUnionBoards().add(ub);
        }
    }

    public UnionBoard getBoardByPreset(int preset) {
        if (hasPresetUnlocked(preset)) {
            return getUnionBoards().get(preset);
        }
        return null;
    }

    public List<UnionBoard> getUnionBoards() {
        if (unionBoards == null) {
            unionBoards = unionBoardDao.byUnion(this);
        }
        return unionBoards;
    }

    public void setUnionBoards(List<UnionBoard> unionBoards) {
        this.unionBoards = unionBoards;
    }

    public boolean isStatPresetsLoaded() {
        return statPresets != null;
    }

    /** The Legion stat presets, as many as Etc.wz unionStat/presetCount. */
    public List<UnionStatPreset> getStatPresets() {
        if (statPresets == null) {
            statPresets = getId() == 0 ? new ArrayList<>() : statPresetDao.byUnion(this);
        }
        int count = EtcData.getUnionStatTable().presetCount();
        while (statPresets.size() < count) {
            statPresets.add(new UnionStatPreset());
        }
        return statPresets;
    }

    public void setStatPresets(List<UnionStatPreset> statPresets) {
        this.statPresets = statPresets;
    }

    public boolean hasStatPreset(int preset) {
        return preset >= 0 && preset < getStatPresets().size();
    }

    public UnionStatPreset getStatPreset(int preset) {
        return hasStatPreset(preset) ? getStatPresets().get(preset) : null;
    }

    public UnionStatPreset getActiveStatPreset() {
        return getStatPreset(getActivePreset());
    }

    public int getUnionCoin() {
        return unionCoin;
    }

    public void setUnionCoin(int unionCoin) {
        this.unionCoin = unionCoin;

        //Always visually update when we set coin, this makes it also happen upon login
        if (account == null) { return; }
        Char chr = account.getCurrentChr();
        if (chr != null) {
            Quest quest = chr.getQuestManager().getOrCreateQuestById(QuestConstants.UNION_COIN);
            quest.setProperty("point", unionCoin);
            chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
        }
    }

    public void addUnionCoin(int amount) {
        if((long)getUnionCoin() + (long) amount > Integer.MAX_VALUE) {
            setUnionCoin(Integer.MAX_VALUE);
            return;
        }

        setUnionCoin(getUnionCoin() + amount);
    }

    public int getUnionRank() {
        return unionRank;
    }

    public void setUnionRank(int unionRank) {
        this.unionRank = unionRank;
    }

    public int getActivePreset() {
        return activePreset;
    }

    public void setActivePreset(int activePreset) {
        this.activePreset = activePreset;
    }

    public static final String PRESET_RECORD_KEY = "presetNo";

    /** The active preset's quest-ex record value (QuestConstants.UNION_PRESET), with no trailing ';' as GMS sends it. */
    public static String presetRecord(int preset) {
        return PRESET_RECORD_KEY + "=" + preset;
    }

    /**
     * The same record with the preset names the player gave, one "n=name" pair per named preset. INFERRED: the
     * Legion window reads a preset's name from this record under the preset's number (client 0x141a9f710 asks record
     * 500630 for the key "0".."4" and falls back to the default "Preset n" when it is empty); the pair order and
     * the separator are not seen on GMS.
     */
    public String presetRecord() {
        StringBuilder record = new StringBuilder(presetRecord(getActivePreset()));
        List<UnionStatPreset> presets = getStatPresets();
        for (int preset = 0; preset < presets.size(); preset++) {
            String name = presets.get(preset).getName();
            if (!name.isEmpty()) {
                record.append(';').append(preset).append('=').append(name);
            }
        }
        return record.toString();
    }

    /** The UNION_RANK record key the client checks on a session's first Legion info: unset, it asks for it (and shows the stats-reset notice once). */
    public static final String STAT_NOTICE_KEY = "notice";
    public static final int STAT_NOTICE_SEEN = 1;

    public static final String RANK_RECORD_KEY = "rank";

    /** GMS sets notice=1 on the rank record in answer to the client's after-login request. */
    public static void markStatNoticeSeen(Quest rankRecord) {
        putRankRecord(rankRecord, STAT_NOTICE_KEY, STAT_NOTICE_SEEN);
    }

    /** Sets one key of the rank record and keeps the others (notice, cRank) that a record loaded from the database has. */
    public static void putRankRecord(Quest rankRecord, String key, int value) {
        rankRecord.convertQRValueToProperties();
        rankRecord.setProperty(key, value);
    }

    public int getPresets() {
        return presets;
    }

    public void setPresets(int presets) {
        this.presets = presets;
    }

    public boolean hasPresetUnlocked(int preset) {
        return preset >= 0 && preset < getPresets() && preset < getUnionBoards().size();
    }

    private int getUnionRankIndex() {
        int high = getUnionRank() / 100;
        int low = getUnionRank() % 100;
        return (low - 1) + (high - 1) * 5;
    }

    private boolean isMaxUnionRank() {
        return getUnionRank() == 505; // Supreme V
    }

    private static int clampRankIndex(int idx) {
        return Math.max(0, Math.min(idx, UnionMember.ranks.length - 1));
    }

    public String getUnionRankName() {
        return UnionMember.ranks[clampRankIndex(getUnionRankIndex())];
    }

    public String getUnionNextRankName() {
        return UnionMember.ranks[clampRankIndex(isMaxUnionRank() ? getUnionRankIndex() : getUnionRankIndex() + 1)];
    }

    public boolean isMaxRank() {
        return isMaxUnionRank();
    }

    /**
     * @return the Legion level needed to rank up from the current rank (0 at the highest rank)
     */
    public int getRankUpLevelReq() {
        int idx = getUnionRankIndex();
        return isMaxUnionRank() || idx < 0 || idx >= UnionMember.reqLev.length ? 0 : UnionMember.reqLev[idx];
    }

    /**
     * @return the Legion Coins needed to rank up from the current rank (0 at the highest rank)
     */
    public int getRankUpCoinReq() {
        int idx = getUnionRankIndex();
        return isMaxUnionRank() || idx < 0 || idx >= UnionMember.reqCoin.length ? 0 : UnionMember.reqCoin[idx];
    }

    public long getUnionPower() {
        return getUnionPower(null);
    }

    /** The Legion Raid power of the ranking members (the client's help: "based on your ranking members"). */
    public long getUnionPower(Char chr) {
        long power = 0;
        for (Char member : highestPower(liveMembers(getEligibleUnionChars(), chr), Union::memberPower, getAttackerCount())) {
            power += memberPower(member);
        }
        return power;
    }

    private static long memberPower(Char member) {
        return memberPower(UnionMember.NORMAL_TYPE, member.getLevel(), member.getCombatPower(), member.getTotalChuc());
    }

    /**
     * One member's Legion Power as the client works it out (0x145558350 / 0x145558790): the level term plus the Combat
     * Power term, or the Star Force term when the Combat Power is -1. Mobile (2) and lab-like (3-5) members count 0.
     */
    static long memberPower(int type, int level, long cp, int chuc) {
        if (type == UnionMember.MOBILE_TYPE || type >= 3 && type <= 5) {
            return 0;
        }
        long clampedLevel = Math.min(level, POWER_MAX_LEVEL);
        long levelTerm = (long) (Math.pow(clampedLevel, 3) * GameConstants.getUnionLevelMultiplierF32(level)
                + ATTACKER_BASE_POWER);
        if (cp == -1) {
            return levelTerm + starForcePower(chuc);
        }
        long clampedCp = Math.min(cp, GameConstants.UNION_CP_MAX);
        double cpMult = GameConstants.getUnionCpMultiplier(cp);
        long cpTerm = (long) (Math.sqrt(clampedCp + CP_POWER_OFFSET) * 750.0 * cpMult + 300000.0);
        return levelTerm + cpTerm;
    }

    /** UI.wz UIMapleUnion tooltip: "Raid Power is calculated by adding up the Legion Power of your characters with the highest Legion Power." */
    static <T> List<T> highestPower(List<T> members, ToLongFunction<T> power, int count) {
        var sorted = new ArrayList<>(members);
        sorted.sort(Comparator.comparingLong(power).reversed());
        return sorted.subList(0, Math.max(0, Math.min(count, sorted.size())));
    }

    private static long starForcePower(long chuc) {
        GameConstants.UnionChucMultiplier mult = GameConstants.getUnionChucMultiplier((int) chuc);
        return (long) (mult.firstMulti * Math.pow(chuc, 3) + mult.secondMulti * Math.pow(chuc, 2)
                + mult.thirdMulti * chuc + mult.fourthMulti);
    }

    /**
     * The Legion's characters, as the Legion window lists them: the ones placed on the active board first, then the
     * other eligible characters, highest level first. Like on live servers every eligible character is listed (only
     * the 42 highest level ones count towards the Legion level) and only one Zero (the highest level one) is.
     */
    public List<Char> getEligibleUnionChars() {
        var currentActiveUnionChars = new HashSet<Integer>();
        var active = getActiveUnionChars(getActivePreset());
        if (active != null) {
            for (UnionMember um : active) {
                currentActiveUnionChars.add(um.getCharId());
            }
        }
        var sorted = account.getCharacters().stream()
                .filter(this::isEligibleUnionChar)
                .sorted(chrHighestLevelComparator)
                .collect(Collectors.toList());
        var counted = new ArrayList<Char>();
        boolean hasZero = false;
        for (Char chr : sorted) {
            if (JobConstants.isZero(chr.getJob())) {
                if (hasZero) {
                    continue;
                }
                hasZero = true;
            }
            counted.add(chr);
        }
        // chars that are already placed first (the window expects them first), then the rest
        var eligibleChars = new ArrayList<Char>();
        for (Char chr : counted) {
            if (currentActiveUnionChars.contains(chr.getId())) {
                eligibleChars.add(chr);
            }
        }
        for (Char chr : counted) {
            if (!currentActiveUnionChars.contains(chr.getId())) {
                eligibleChars.add(chr);
            }
        }
        return eligibleChars;
    }

    /**
     * The members whose rank gives Legion Points (client 0x1410cca00): the eligible characters by member rank, then
     * level, as many as the Legion rank's attacker count.
     */
    public List<Char> getRankingMembers() {
        var members = new ArrayList<>(getEligibleUnionChars());
        members.sort(byRankThenLevel);
        return new ArrayList<>(members.subList(0, Math.min(getAttackerCount(), members.size())));
    }

    /** Legion Points: statPoint of each ranking member's member rank; none before the Legion is founded. */
    public int getLegionPoints() {
        if (getUnionRank() <= 0) {
            return 0;
        }
        UnionStatTable table = EtcData.getUnionStatTable();
        int points = 0;
        for (Char member : getRankingMembers()) {
            points += table.pointsOf(UnionMember.memberRankOf(member));
        }
        return points;
    }

    /** The highest level an Expanded stat can have at this Legion level and rank (0 before the first limit). */
    public int getExpandedStatCap() {
        return EtcData.getUnionStatTable().expandedCap(getUnionLevel(), getUnionRank());
    }

    public int getStatMaxLevel(int stat) {
        return EtcData.getUnionStatTable().isExpanded(stat) ? getExpandedStatCap() : BASIC_STAT_MAX_LEVEL;
    }

    /** The client's checks of a preset (0x1410ce2c0): the Legion Points first, then each stat's highest level. */
    public UnionStatCheck check(UnionStatPreset preset) {
        if (preset.getPointsUsed() > getLegionPoints()) {
            return UnionStatCheck.OverPoints;
        }
        UnionStatTable table = EtcData.getUnionStatTable();
        for (int stat = 0; stat < UnionStatPreset.STAT_COUNT; stat++) {
            int level = preset.getLevel(stat);
            if (level == 0) {
                continue;
            }
            if (stat >= table.statCount() || level > getStatMaxLevel(stat)) {
                return table.isExpanded(stat) ? UnionStatCheck.ExpandedOverCap : UnionStatCheck.BasicOverMax;
            }
        }
        return UnionStatCheck.Ok;
    }

    /** Stores the levels in an existing preset when the client's checks pass; the preset stays as it was otherwise. */
    public UnionStatCheck saveStatPreset(int preset, UnionStatPreset levels) {
        UnionStatCheck check = check(levels);
        if (check == UnionStatCheck.Ok) {
            getStatPresets().get(preset).setLevels(levels.getLevels());
        }
        return check;
    }

    public void resetStatPreset(int preset) {
        getStatPresets().get(preset).clear();
    }

    /** The first name the client would refuse (SID_CHARACTER_PRESET_ERROR_*), or null when every name is fine. */
    public static UnionStatError checkPresetNames(List<String> names) {
        for (String name : names) {
            if (name == null || name.isBlank()) {
                return UnionStatError.NAME_EMPTY;
            }
            if (ClientText.byteLength(name) > UnionStatPreset.MAX_NAME_LENGTH) {
                return UnionStatError.NAME_TOO_LONG;
            }
            if (name.contains(";")) {
                return UnionStatError.NAME_SEMICOLON;
            }
            if (ForbiddenWordsData.isForbiddenChat(name)) {
                return UnionStatError.NAME_FORBIDDEN;
            }
        }
        return null;
    }

    public void setStatPresetNames(List<String> names) {
        for (int preset = 0; preset < Math.min(names.size(), getStatPresets().size()); preset++) {
            getStatPresets().get(preset).setName(names.get(preset));
        }
    }

    /**
     * @return the Legion level (Cumulative Level): the levels of the {@link #MAX_CHARS} highest level characters added up
     */
    public int getUnionLevel() {
        int total = 0;
        var byLevel = new ArrayList<>(getEligibleUnionChars());
        byLevel.sort(chrHighestLevelComparator);
        for (Char chr : byLevel.subList(0, Math.min(MAX_CHARS, byLevel.size()))) {
            total += chr.getLevel();
        }
        return total;
    }

    /**
     * Lv. 60+ (Zero: Lv. 130+) characters that have made their 2nd job advancement, like on live servers.
     */
    public boolean isEligibleUnionChar(Char chr) {
        return (JobConstants.isZero(chr.getJob()) ? chr.getLevel() >= 130 : chr.getLevel() >= 60) // Level Requirement
                && JobConstants.getJobLevel(chr.getJob()) >= 2 // 2nd Job Advancement Requirement
                && !JobConstants.isBeginnerJob(chr.getJob());
    }

    /**
     * @return how many characters the current Legion rank can place on the board (Etc.wz mapleUnion/unionRank)
     */
    public int getAttackerCount() {
        int idx = getUnionRankIndex();
        if (idx < 0) {
            return UnionMember.attackerCount[0];
        }
        return UnionMember.attackerCount[Math.min(idx, UnionMember.attackerCount.length - 1)];
    }

    public Set<UnionMember> getActiveUnionChars(int preset) {
        // Get eligible characters that have a grid position of >= 0.
        if (hasPresetUnlocked(preset)) {
            return getBoardByPreset(preset).getActiveMembers();
        }
        return null;
    }

    public void setCharPosForPreset(int preset, Char chr, int rotation, int grid) {
        UnionBoard ub = getBoardByPreset(preset);
        if (ub != null) {
            ub.setCharGridPos(chr, rotation, grid, getAttackerCount());
        }
    }

    /**
     * Member effects of every eligible character (client 0x1460f3c40, the highest level of each effect skill), then the
     * active stat preset's stats while the preset passes the client's checks (0x1410ce210). Nothing before the Legion is
     * founded: the client counts none of it then (a Lv. 260 Lethe's +50 stats and +2500 Max HP missing).
     */
    public void updateUnionBonuses(Char chr) {
        removeUnionBonuses();
        if (chr != null && !chr.getQuestManager().hasQuestCompleted(QuestConstants.UNION_START_QUEST)) {
            return;
        }
        Map<Integer, Integer> memberEffects = new HashMap<>();
        for (Char member : liveMembers(getEligibleUnionChars(), chr)) {
            UnionMember um = member.createUnionMember();
            int skillId = um.getMemberBonusSkill();
            if (skillId > 0) {
                memberEffects.merge(skillId, um.getBonusSkillLv(), Math::max);
            }
        }
        memberEffects.forEach((skillId, level) -> baseStatsOf(chr, skillId, level).forEach(this::putMemberBaseStat));

        UnionStatPreset preset = getActiveStatPreset();
        if (preset == null || check(preset) != UnionStatCheck.Ok) {
            return;
        }
        UnionStatTable table = EtcData.getUnionStatTable();
        for (int stat = 0; stat < table.statCount(); stat++) {
            int level = preset.getLevel(stat);
            if (level > 0) {
                baseStatsOf(chr, table.skillOf(stat), level).forEach(this::putGridBaseStat);
            }
        }
    }

    /** The account's copies with the character being played swapped in, so its level is current. */
    static List<Char> liveMembers(List<Char> members, Char chr) {
        if (chr == null) {
            return members;
        }
        List<Char> live = new ArrayList<>(members.size());
        for (Char member : members) {
            live.add(member.getId() == chr.getId() ? chr : member);
        }
        return live;
    }

    private void removeUnionBonuses() {
        getMemberBaseStats().clear();
        getGridBaseStats().clear();
    }

    private static Map<BaseStat, Integer> baseStatsOf(Char chr, int skillId, int level) {
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null || level <= 0) {
            return new HashMap<>();
        }
        int slv = si.getMaxLevel() > 0 ? Math.min(level, si.getMaxLevel()) : level;
        return si.getBaseStatValues(chr, slv);
    }

    public Map<BaseStat, Integer> getGridBaseStats() {
        return gridBaseStats;
    }

    public void putGridBaseStat(BaseStat bs, Integer val) {
        if (getGridBaseStats().containsKey(bs)) {
            getGridBaseStats().put(bs, getGridBaseStat(bs) + val);
        } else {
            getGridBaseStats().put(bs, val);
        }
    }

    public int getGridBaseStat(BaseStat bs) {
        return getGridBaseStats().getOrDefault(bs, 0);
    }


    public Map<BaseStat, Integer> getMemberBaseStats() {
        return memberBaseStats;
    }

    public void putMemberBaseStat(BaseStat bs, Integer val) {
        if (getMemberBaseStats().containsKey(bs)) {
            getMemberBaseStats().put(bs, getMemberBaseStat(bs) + val);
        } else {
            getMemberBaseStats().put(bs, val);
        }
    }

    public int getMemberBaseStat(BaseStat bs) {
        return getMemberBaseStats().getOrDefault(bs, 0);
    }
}
