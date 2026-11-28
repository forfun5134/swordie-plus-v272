package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.UnionStatTable;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class LegionStatTest {

    private static final int LEGENDARY_II = 402;
    private static final int STR = 0, ATT = 4, CRIT_DAMAGE = 8, CRIT_RATE = 11, NORMAL_DAMAGE = 13, IED = 15;

    private UnionStatTable table;
    private Account account;
    private Union union;
    private final Set<Char> chars = new HashSet<>();
    private int nextId = 1;

    @Before
    public void setup() {
        table = EtcData.readUnionStatTable(new WzFile("src/test/resources/legion-v272/Etc.wz").getChild("mapleUnion.img"));
        EtcData.setUnionStatTable(table);
        account = mock(Account.class);
        when(account.getCharacters()).thenReturn(chars);
        union = new Union();
        union.setAccount(account);
        union.setUnionBoards(new ArrayList<>());
        union.setStatPresets(new ArrayList<>());
    }

    @After
    public void restore() {
        EtcData.setUnionStatTable(null);
    }

    @Test
    public void tableReadsTheSixteenStatsInTheClientsOrder() {
        assertEquals(UnionStatPreset.STAT_COUNT, table.statCount());
        for (int stat = 0; stat < table.statCount(); stat++) {
            assertEquals(71004000 + stat, table.skillOf(stat));
            assertEquals(stat >= 8, table.isExpanded(stat));
        }
        assertEquals(List.of(1, 2, 3, 4, 5), table.memberRankPoints());
        assertEquals(10, table.presetCount());
    }

    /** Public servers read a copy of the client's Data folder (wz/Etc/Etc_000.wz), not an XML export. */
    @Test
    public void theServerReadsTheTableFromItsOwnGameDataInAnyLayout() {
        GameDataAssume.wz();
        EtcData.setUnionStatTable(null);
        UnionStatTable loaded = EtcData.getUnionStatTable();
        assertEquals(table.statSkills(), loaded.statSkills());
        assertEquals(table.memberRankPoints(), loaded.memberRankPoints());
        assertEquals(table.presetCount(), loaded.presetCount());
    }

    @Test
    public void expandedCapNeedsBothTheLevelAndTheRank() {
        assertEquals(0, table.expandedCap(1999, 104));
        assertEquals(0, table.expandedCap(2000, 103));
        assertEquals(5, table.expandedCap(2000, 104));
        assertEquals(10, table.expandedCap(3500, 201));
        assertEquals(30, table.expandedCap(5999, 302));
        assertEquals(40, table.expandedCap(6000, 302));
        assertEquals(40, table.expandedCap(12500, 505));
    }

    /** Rank 402, these members and one SSS event block gave 158 points. */
    @Test
    public void pointsCountTheBestRankingMembersAsGmsDid() {
        friendsLegion();
        assertEquals(37, union.getAttackerCount());
        assertEquals(37, union.getRankingMembers().size());
        int eventBlock = table.pointsOf(4);
        assertEquals(158, union.getLegionPoints() + eventBlock);
    }

    @Test
    public void noPointsBeforeTheLegionIsFounded() {
        addChars(3, 200, 112);
        assertEquals(0, union.getLegionPoints());
    }

    /** The preset GMS took used exactly the 158 points. */
    @Test
    public void theGmsPresetPassesAndOneLevelMoreDoesNot() {
        friendsLegion();
        UnionStatPreset preset = new UnionStatPreset();
        preset.setLevels(levels(STR, 15, ATT, 15, CRIT_DAMAGE, 40, CRIT_RATE, 8, NORMAL_DAMAGE, 40, IED, 40));
        assertEquals(158, preset.getPointsUsed());
        assertEquals(UnionStatCheck.OverPoints, union.check(preset));
        union.setUnionRank(505);
        addChars(1, 250, 2112);
        assertEquals(UnionStatCheck.Ok, union.check(preset));
    }

    @Test
    public void basicStatsStopAtFifteenAndExpandedAtTheRankCap() {
        friendsLegion();
        union.setUnionRank(203);
        UnionStatPreset preset = new UnionStatPreset();
        preset.setLevels(levels(STR, 16));
        assertEquals(UnionStatCheck.BasicOverMax, union.check(preset));
        preset.setLevels(levels(CRIT_DAMAGE, 21));
        assertEquals(UnionStatCheck.ExpandedOverCap, union.check(preset));
        preset.setLevels(levels(CRIT_DAMAGE, 20));
        assertEquals(UnionStatCheck.Ok, union.check(preset));
    }

    @Test
    public void aRejectedPresetKeepsItsOldLevels() {
        friendsLegion();
        assertEquals(UnionStatCheck.Ok, union.saveStatPreset(1, preset(STR, 10)));
        assertEquals(UnionStatCheck.BasicOverMax, union.saveStatPreset(1, preset(STR, 16)));
        assertEquals(10, union.getStatPreset(1).getLevel(STR));
        assertEquals(10, union.getStatPresets().size());
        assertFalse(union.hasStatPreset(10));
    }

    @Test
    public void rankingMembersGoByRankThenLevel() {
        union.setUnionRank(101);
        Char zero = addChars(1, 179, 10112).get(0);
        Char hero = addChars(1, 140, 112).get(0);
        addChars(9, 120, 112);
        List<Char> ranking = union.getRankingMembers();
        assertEquals(9, ranking.size());
        assertEquals(hero.getId(), ranking.get(0).getId());
        assertEquals(zero.getId(), ranking.get(1).getId());
    }

    @Test
    public void theActivePresetGivesItsStatsOnlyWhileItPassesTheChecks() {
        Assume.assumeTrue("no Legion stat skills in the skill data", SkillData.getSkillInfoById(71004000) != null);
        friendsLegion();
        Char chr = chars.iterator().next();
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.UNION_START_QUEST,
                new Quest(QuestConstants.UNION_START_QUEST, QuestStatus.Completed));
        union.getStatPreset(0).setLevels(levels(STR, 15, ATT, 15, CRIT_RATE, 8));
        union.updateUnionBonuses(chr);
        assertEquals(75, union.getGridBaseStat(BaseStat.str));
        assertEquals(15, union.getGridBaseStat(BaseStat.pad));
        assertEquals(8, union.getGridBaseStat(BaseStat.cr));
        union.getStatPreset(0).setLevels(levels(STR, 16));
        union.updateUnionBonuses(chr);
        assertEquals(0, union.getGridBaseStat(BaseStat.str));
    }

    @Test
    public void presetNamesFollowTheClientsRules() {
        assertEquals(null, Union.checkPresetNames(List.of("Bossing", "Training")));
        assertEquals(UnionStatError.NAME_EMPTY, Union.checkPresetNames(List.of("Bossing", " ")));
        assertEquals(UnionStatError.NAME_TOO_LONG, Union.checkPresetNames(List.of("ABCDEFGHIJKLMNOPQ")));
        assertEquals(UnionStatError.NAME_SEMICOLON, Union.checkPresetNames(List.of("a;b")));
        union.setStatPresetNames(List.of("Bossing", "Training"));
        assertEquals("Training", union.getStatPreset(1).getName());
        // the window reads the names from record 500630 under the preset number (INFERRED key format)
        assertEquals("presetNo=" + union.getActivePreset() + ";0=Bossing;1=Training", union.presetRecord());
        assertEquals("", union.getStatPreset(2).getName());
    }

    @Test
    public void resetEmptiesOnlyThatPreset() {
        friendsLegion();
        union.saveStatPreset(0, preset(STR, 5));
        union.saveStatPreset(1, preset(STR, 7));
        union.resetStatPreset(1);
        assertEquals(0, union.getStatPreset(1).getPointsUsed());
        assertEquals(5, union.getStatPreset(0).getPointsUsed());
    }

    private void friendsLegion() {
        union.setUnionRank(LEGENDARY_II);
        for (int level : new int[]{290, 289, 261, 260, 253}) {
            addChars(1, level, 2112);
        }
        addChars(46, 200, 112);
        for (int level : new int[]{143, 150, 162}) {
            addChars(1, level, 3112);
        }
    }

    private List<Char> addChars(int count, int level, int job) {
        List<Char> added = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            var chr = MockUtil.createChar();
            chr.setId(nextId++);
            chr.getAvatarData().getCharacterStat().setLevel(level);
            chr.getAvatarData().getCharacterStat().setJob(job);
            chars.add(chr);
            added.add(chr);
        }
        return added;
    }

    private static UnionStatPreset preset(int... statLevelPairs) {
        UnionStatPreset preset = new UnionStatPreset();
        preset.setLevels(levels(statLevelPairs));
        return preset;
    }

    private static byte[] levels(int... statLevelPairs) {
        byte[] levels = new byte[UnionStatPreset.STAT_COUNT];
        for (int i = 0; i < statLevelPairs.length; i += 2) {
            levels[statLevelPairs[i]] = (byte) statLevelPairs[i + 1];
        }
        return levels;
    }
}
