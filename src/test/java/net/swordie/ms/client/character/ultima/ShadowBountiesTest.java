package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BossFirstClearModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * The Operation Ultima Shadow Bounties (window 1726): the payout of a boss clear made alone, the difference a harder
 * clear pays, the weekly caps and the Wednesday reset.
 */
public class ShadowBountiesTest {

    private static final int TOTAL = ShadowBounties.TOTAL_RECORD;
    private static final int BASIC = ShadowBounties.BASIC_RECORD;
    private static final int INTERMEDIATE = ShadowBounties.INTERMEDIATE_RECORD;
    private static final int ADVANCED = ShadowBounties.ADVANCED_RECORD;

    /** Lotus' clear monsters, as boss-clear-mobs.tsv and BossConstants list them. */
    private static final int LOTUS_NORMAL = 8950002;
    private static final int LOTUS_HARD = 8950102;
    private static final int LOTUS_EXTREME = 8881203;
    private static final int MAYRIN_HARD = 8882210;
    private static final int KALOS_CHAOS = 8881038;
    private static final int MALEFIC_NORMAL = 8881904;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    private Field field;

    @Before
    public void setUp() {
        // inside the Event List tab 4, row 1 period the sub-events share (202611110000..202702092359), on a Wednesday
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
        field = mock(Field.class);
    }

    @After
    public void tearDown() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        questData.close();
    }

    private Char player(int id) {
        Char chr = MockUtil.createChar();
        chr.setId(id);
        chr.getAvatarData().getCharacterStat().setName("Bounty" + id);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setAccount(new Account(7, WorldId.Scania.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        // the Shadow Bounties entry shows for characters that finished the story quest
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        chr.setField(field);
        ShadowBounties.sync(chr);
        return chr;
    }

    private void kill(Char chr, int mobId) {
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(mobId);
        when(mob.getField()).thenReturn(field);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);
        ShadowBounties.onMobKilled(mob);
    }

    private static int balance(Char chr, int tier) {
        return ShadowBounties.balance(chr, tier);
    }

    private static int weekly(Char chr, int tier) {
        return ShadowBounties.weekly(chr, tier);
    }

    @Test
    public void aSoloLotusNormalClearPaysItsBasicCoins() {
        Char chr = player(1);

        kill(chr, LOTUS_NORMAL);

        assertEquals(1_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(0, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(0, balance(chr, ShadowBounties.ADVANCED));
        assertEquals(1_000, weekly(chr, ShadowBounties.BASIC));
        // the window's own label reads the raw record key
        assertEquals("1000", chr.getScriptManager().getQRValue(TOTAL, "wPoint"));
    }

    @Test
    public void aRepeatedClearPaysNothing() {
        Char chr = player(1);

        kill(chr, LOTUS_NORMAL);
        kill(chr, LOTUS_NORMAL);

        assertEquals(1_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(1_000, weekly(chr, ShadowBounties.BASIC));
    }

    @Test
    public void aHardClearAfterNormalPaysOnlyTheDifference() {
        Char chr = player(1);

        kill(chr, LOTUS_NORMAL);
        kill(chr, LOTUS_HARD);

        // Hard is 3,000/200/0 against Normal's 1,000/0/0
        assertEquals(3_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(200, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(0, balance(chr, ShadowBounties.ADVANCED));

        // and Extreme is 3,000/2,000/30 against that: still 1,800 Intermediate and the 30 Advanced
        kill(chr, LOTUS_EXTREME);

        assertEquals(3_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(2_000, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(30, balance(chr, ShadowBounties.ADVANCED));
        assertEquals(3_000, weekly(chr, ShadowBounties.BASIC));
        assertEquals(2_000, weekly(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(30, weekly(chr, ShadowBounties.ADVANCED));
    }

    @Test
    public void aLowerClearAfterAHarderOnePaysNothing() {
        Char chr = player(1);

        kill(chr, LOTUS_EXTREME);
        kill(chr, LOTUS_HARD);
        kill(chr, LOTUS_NORMAL);

        assertEquals(3_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(2_000, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(30, balance(chr, ShadowBounties.ADVANCED));
    }

    @Test
    public void theCapsStopAtThreeThousandTwoThousandAndOneHundred() {
        Char chr = player(1);

        // Mayrin Hard is 3,000/2,000/10, filling the two big caps
        kill(chr, MAYRIN_HARD);
        assertEquals(3_000, weekly(chr, ShadowBounties.BASIC));
        assertEquals(2_000, weekly(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(10, weekly(chr, ShadowBounties.ADVANCED));

        // Kalos Chaos is 3,000/2,000/100: only 90 Advanced fit
        kill(chr, KALOS_CHAOS);
        assertEquals(3_000, weekly(chr, ShadowBounties.BASIC));
        assertEquals(2_000, weekly(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(100, weekly(chr, ShadowBounties.ADVANCED));

        // Malefic Star Normal is 3,000/2,000/50: nothing fits any more
        kill(chr, MALEFIC_NORMAL);
        assertEquals(3_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(2_000, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(100, balance(chr, ShadowBounties.ADVANCED));
    }

    @Test
    public void theWeeklyResetClearsTheCounters() {
        Char chr = player(1);
        kill(chr, MAYRIN_HARD);
        assertEquals("20261118", chr.getScriptManager().getQRValue(TOTAL, "lastReset"));

        // a week later, on the next Wednesday 00:00 of the reset clock
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-11-25T20:00:00Z"), ZoneOffset.UTC));
        kill(chr, LOTUS_NORMAL);

        assertEquals("20261125", chr.getScriptManager().getQRValue(TOTAL, "lastReset"));
        assertEquals(1_000, weekly(chr, ShadowBounties.BASIC));
        assertEquals(0, weekly(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(0, weekly(chr, ShadowBounties.ADVANCED));
        // and the boss pays again, because last week's best went with the counters (the balance keeps what it had)
        assertEquals(4_000, balance(chr, ShadowBounties.BASIC));
    }

    /**
     * The window reads 506229:reward as 50 characters, one per entry, but no data establishes which character is which
     * boss (the window has no reward condition and the reward page's list is not 50 entries long), so the module must
     * leave GMS's own value alone rather than light a guessed row. bossPic is different: the window's own changeText
     * rules name each value, so a clear writes it (that is what draws "This Week's Boss Clear").
     */
    @Test
    public void theRewardBitmapAndGmsOwnRowKeysAreLeftAlone() {
        Char chr = player(1);
        String zeros = "0".repeat(ShadowBounties.REWARD_BITMAP);
        chr.getScriptManager().setQRValue(TOTAL, "reward=" + zeros + ";bossPic=noPic;lastWeek=5;past=1");

        kill(chr, LOTUS_NORMAL);

        assertEquals(1_000, balance(chr, ShadowBounties.BASIC));
        assertEquals(zeros, chr.getScriptManager().getQRValue(TOTAL, "reward"));
        assertEquals("the cleared boss is shown: 11 is Lotus (Normal)", "11",
                chr.getScriptManager().getQRValue(TOTAL, "bossPic"));
        assertEquals("5", chr.getScriptManager().getQRValue(TOTAL, "lastWeek"));
        assertEquals("1", chr.getScriptManager().getQRValue(TOTAL, "past"));
        // the internal bookkeeping still records the clear
        assertEquals("1000/0/0", chr.getScriptManager().getQRValue(TOTAL, "bLotus"));
    }

    @Test
    public void aPartyClearPaysNothing() {
        Char chr = player(1);
        Char other = player(2);

        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(LOTUS_NORMAL);
        when(mob.getField()).thenReturn(field);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        damage.put(other, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);
        ShadowBounties.onMobKilled(mob);

        assertEquals(0, balance(chr, ShadowBounties.BASIC));
        assertEquals(0, balance(other, ShadowBounties.BASIC));
    }

    @Test
    public void aPracticeClearStillPays() {
        Char chr = player(1);
        chr.setBossPractice(true);

        kill(chr, LOTUS_NORMAL);

        assertEquals(1_000, balance(chr, ShadowBounties.BASIC));
    }

    @Test
    public void aBossWithoutAPayoutRowPaysNothing() {
        Char chr = player(1);

        // Kai has no payout row: the clear must pay nothing, and say so rather than stay silent
        kill(chr, BossConstants.KAI_BASE[0] + BossConstants.KAI_CHEST);

        assertEquals(0, balance(chr, ShadowBounties.BASIC));
        assertEquals(0, balance(chr, ShadowBounties.INTERMEDIATE));
        assertEquals(0, balance(chr, ShadowBounties.ADVANCED));
    }

    @Test
    public void aClearNamesItsBossForTheWindowPicture() {
        Char chr = player(1);

        kill(chr, 8882013); // Jupiter (Normal)

        // 506229:bossPic is what "This Week's Boss Clear" draws; 55 is Jupiter (Normal) in the window's own table
        assertEquals("55", chr.getScriptManager().getQRValue(ShadowBounties.TOTAL_RECORD, "bossPic"));
    }

    @Test
    public void everyRowNamesClearMobsThatReportIt() {
        // 33 rows from the payout page plus the 12 the reward window draws with a 3,000 / 2,000 / 100 slot
        assertEquals(45, ShadowBounties.rows().size());
        assertNotEquals(0, ShadowBounties.rows().stream().filter(r -> r.amount(ShadowBounties.ADVANCED) > 0).count());
        for (ShadowBounties.Row row : ShadowBounties.rows()) {
            assertTrue(row.display(), BossFirstClearModule.clearKeys().contains(row.key()));
            assertTrue(row.display(), !row.mobs().isEmpty());
            for (int mob : row.mobs()) {
                BossFirstClearModule.Boss clear = BossFirstClearModule.getBoss(mob);
                assertNotNull(row.display() + ": mob " + mob, clear);
                assertEquals(row.display() + ": mob " + mob, row.key(), clear.key());
            }
        }
    }
}
