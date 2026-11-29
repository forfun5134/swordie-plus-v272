package net.swordie.ms.client.character.ultima;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EventGifts;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.Randomizer;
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

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import org.mockito.Mockito;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Operation Ultima Etherion Relics (windows 1806, 1807, 1808, 1817): the child windows, the weekly energy
 * collection, the 12-mission ladder, core activation and the enhancement costs and rates.
 */
public class EtherionRelicsTest {

    private static final int WINDOW = EtherionRelics.WINDOW;
    private static final int ACTIVATE = EtherionRelics.ACTIVATE;
    private static final int ENCHANT = EtherionRelics.ENCHANT;
    private static final int LEVEL_REWARDS = EtherionRelics.LEVEL_REWARDS;

    private static final int RELIC = EtherionRelics.RECORD;
    private static final int KILLS = EtherionRelics.KILL_RECORD;
    private static final int TOTAL = EtherionRelics.TOTAL_RECORD;
    private static final int UI = EtherionRelics.UI_RECORD;

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);
    private final MockedStatic<EventGifts> gifts = mockStatic(EventGifts.class);
    private final MockedStatic<FieldPacket> fieldPacket = mockStatic(FieldPacket.class);
    private final MockedStatic<Randomizer> randomizer = mockStatic(Randomizer.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
        fieldPacket.when(() -> FieldPacket.openUI(anyInt())).thenCallRealMethod();
        randomizer.when(() -> Randomizer.isSuccess(anyInt())).thenReturn(false);
    }

    private Field field;

    @Before
    public void setUp() {
        // the test clock, 20:00 UTC: the second week of the Event List tab 4, row 1 period (202611110000..202702092359)
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
        field = mock(Field.class);
    }

    @After
    public void tearDown() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        randomizer.close();
        fieldPacket.close();
        gifts.close();
        questData.close();
    }

    private Char player() {
        return player(1);
    }

    private Char player(int id) {
        Char chr = MockUtil.createChar();
        chr.setId(id);
        chr.getAvatarData().getCharacterStat().setName("Ultima" + id);
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(UltimaEvent.STORY_QUEST,
                new Quest(UltimaEvent.STORY_QUEST, QuestStatus.Completed));
        chr.setField(field);
        EtherionRelics.sync(chr);
        return chr;
    }

    private static void set(Char chr, int record, String key, String value) {
        chr.getScriptManager().setQRValue(record, key, value);
    }

    private static int get(Char chr, int record, String key) {
        String value = chr.getScriptManager().getQRValue(record, key);
        return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private static String text(Char chr, int record, String key) {
        return chr.getScriptManager().getQRValue(record, key);
    }

    private void kill(Char chr, int count) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn((int) chr.getLevel());
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);
        for (int i = 0; i < count; i++) {
            EtherionRelics.onMobKilled(mob);
        }
    }

    private Mob mobKilledBy(Char... chars) {
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn(200);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        for (Char chr : chars) {
            damage.put(chr, 1_000L);
        }
        when(mob.getDamageDone()).thenReturn(damage);
        return mob;
    }

    // ---------------------------------------------------------------------------------------------------- windows

    @Test
    public void anotherWindowsButtonGetsNoRelicAnswer() {
        Char chr = Mockito.spy(MockUtil.createChar());
        chr.setField(field);

        EtherionRelics.onButton(chr, 1799, 9000);

        Mockito.verify(chr, Mockito.never()).chatMessage(Mockito.anyString());
        fieldPacket.verify(() -> FieldPacket.openUI(Mockito.anyInt()), times(0));
    }

    @Test
    public void theActivateAndEnchantButtonsOpenTheirChildWindowsOnTopOfTheRelicWindow() {
        Char chr = player();

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_ACTIVATE);
        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_ENCHANT);
        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_LEVEL_REWARDS);

        // every child is drawn on 1806, which is standalone (no parentUINum): the report is never opened for Etherion
        fieldPacket.verify(() -> FieldPacket.openUI(UltimaEvent.REPORT), times(0));
        fieldPacket.verify(() -> FieldPacket.openUI(WINDOW), times(3));
        fieldPacket.verify(() -> FieldPacket.openUI(ACTIVATE));
        fieldPacket.verify(() -> FieldPacket.openUI(ENCHANT));
        fieldPacket.verify(() -> FieldPacket.openUI(LEVEL_REWARDS));
    }

    /**
     * The window ids on the wire: OPEN_UI (0x04FE) then the four bytes of the id, as GMS sends 1794..1797 in the
     * GMS. The child windows have parentUINum 1806, so they are sent after it.
     */
    @Test
    public void theRelicWindowsAreTheV272OpenUiPackets() {
        assertBytes("FE04 02070000", FieldPacket.openUI(UltimaEvent.REPORT));
        assertBytes("FE04 0E070000", FieldPacket.openUI(WINDOW));
        assertBytes("FE04 0F070000", FieldPacket.openUI(ACTIVATE));
        assertBytes("FE04 10070000", FieldPacket.openUI(ENCHANT));
        assertBytes("FE04 19070000", FieldPacket.openUI(LEVEL_REWARDS));
    }

    /**
     * The gauge reads quest 600553's own record key m0 (gaugeBar:0 and label:m0), so a kill has to reach the client as
     * that id with that key: MESSAGE (0xB5), type 13, the id little-endian, the string.
     */
    @Test
    public void aKillReachesTheClientAsTheGaugeRecord() {
        Char chr = player();

        kill(chr, 1);

        Quest gauge = chr.getQuestManager().getQuestById(KILLS);
        assertBytes("B500 0D E9290900 0400 6D303D31",
                WvsContext.message(MessagePacket.questRecordExMessage(gauge)));
    }

    @Test
    public void collectingDoesNotOpenAWindow() {
        Char chr = player();

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        fieldPacket.verify(() -> FieldPacket.openUI(ACTIVATE), never());
        fieldPacket.verify(() -> FieldPacket.openUI(ENCHANT), never());
        fieldPacket.verify(() -> FieldPacket.openUI(LEVEL_REWARDS), never());
    }

    // ----------------------------------------------------------------------------------------------------- energy

    @Test
    public void tenThousandNearLevelKillsFillOneCollection() {
        Char chr = player();
        int before = EtherionRelics.ready(chr);
        set(chr, KILLS, "m0", String.valueOf(EtherionRelics.KILLS_PER_COLLECTION - 1));

        kill(chr, 1);

        // one collection on top of the week's own count
        assertEquals(before + 1, EtherionRelics.ready(chr));
        assertEquals(0, EtherionRelics.kills(chr));
        // the gauge reads the record itself, so the kill counter must be the record's own key
        assertEquals(0, get(chr, KILLS, "m0"));
    }

    @Test
    public void theGaugeKeepsTheRemainderOfTheNextCollection() {
        Char chr = player();
        int before = EtherionRelics.ready(chr);
        set(chr, KILLS, "m0", String.valueOf(EtherionRelics.KILLS_PER_COLLECTION - 20));

        kill(chr, 30);

        assertEquals(before + 1, EtherionRelics.ready(chr));
        assertEquals(10, EtherionRelics.kills(chr));
    }

    @Test
    public void monstersOutsideTheTwentyLevelBandDoNotCount() {
        Char chr = player();
        int before = EtherionRelics.ready(chr);
        Mob mob = mock(Mob.class);
        when(mob.getField()).thenReturn(field);
        when(mob.getLevel()).thenReturn((int) chr.getLevel() + 21);
        Map<Char, Long> damage = new ConcurrentHashMap<>();
        damage.put(chr, 1_000L);
        when(mob.getDamageDone()).thenReturn(damage);

        EtherionRelics.onMobKilled(mob);

        assertEquals(0, EtherionRelics.kills(chr));
        assertEquals(before, EtherionRelics.ready(chr));
    }

    @Test
    public void everyCharacterTheKillIsCreditedToFillsTheirOwnGauge() {
        Char first = player(1);
        Char second = player(2);

        EtherionRelics.onMobKilled(mobKilledBy(first, second));

        assertEquals(1, EtherionRelics.kills(first));
        assertEquals(1, EtherionRelics.kills(second));
    }

    @Test
    public void theWeeklyUnlockGrowsWithTheEventWeeksAndStopsAtTwelve() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-11T12:00:00Z"), ZoneOffset.UTC));
        assertEquals(1, EtherionRelics.availableMissions());

        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-25T12:00:00Z"), ZoneOffset.UTC));
        assertEquals(3, EtherionRelics.availableMissions());

        // past the event's last week the count is the event's 12, not the weeks since it ended
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2027-03-10T12:00:00Z"), ZoneOffset.UTC));
        assertEquals(EtherionRelics.MISSIONS, EtherionRelics.availableMissions());
    }

    @Test
    public void aCollectionWaitsUntilOneIsReady() {
        // the first week: one mission is unlocked, and the character has already collected it
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-12T12:00:00Z"), ZoneOffset.UTC));
        Char chr = player();
        set(chr, RELIC, "missionDone", "1");
        set(chr, RELIC, "missionCnt", "0");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(1, EtherionRelics.missionsDone(chr));
        assertEquals(0, EtherionRelics.ready(chr));

        // a full gauge is what puts one back
        set(chr, RELIC, "missionCnt", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(2, EtherionRelics.missionsDone(chr));
        assertEquals(0, EtherionRelics.ready(chr));
    }

    // --------------------------------------------------------------------------------------------------- missions

    @Test
    public void theFirstCollectionActivatesTheFirstRelicAndHandsOneCore() {
        // the event's first week: one collection is unlocked, the one this test spends
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-12T12:00:00Z"), ZoneOffset.UTC));
        Char chr = player();
        set(chr, RELIC, "missionCnt", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(1, EtherionRelics.missionsDone(chr));
        assertEquals(0, EtherionRelics.ready(chr));
        // slot 1 reads two keys for each of its relic and core, and the window needs both
        assertEquals("1", text(chr, RELIC, "0"));
        assertEquals("1", text(chr, RELIC, "1"));
        assertEquals(1, EtherionRelics.corePoints(chr));
    }

    @Test
    public void theSecondCollectionHandsASecondCoreWithoutARelic() {
        Char chr = player();
        set(chr, RELIC, "missionDone", "1");
        set(chr, RELIC, "missionCnt", "1");
        set(chr, RELIC, "core", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(2, EtherionRelics.missionsDone(chr));
        assertEquals(2, EtherionRelics.corePoints(chr));
        // relic 2 arrives with mission 3
        assertFalse(EtherionRelics.relicActive(chr, 2));
    }

    @Test
    public void theThirdCollectionActivatesTheSecondRelic() {
        Char chr = player();
        set(chr, RELIC, "missionDone", "2");
        set(chr, RELIC, "missionCnt", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(3, EtherionRelics.missionsDone(chr));
        assertEquals("1", text(chr, RELIC, "4"));
        assertTrue(EtherionRelics.relicActive(chr, 2));
    }

    @Test
    public void theTwelfthCollectionUnlocksTheThreeHundredEtherion() {
        Char chr = player();
        set(chr, RELIC, "missionDone", "11");
        set(chr, RELIC, "missionCnt", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(12, EtherionRelics.missionsDone(chr));
        assertEquals("1", text(chr, RELIC, "r1"));
        // the Etherion is the 8001 claim, not part of the collection
        assertEquals(0, EtherionRelics.etherion(chr));
    }

    @Test
    public void theFinalRewardPaysThreeHundredEtherionOnce() {
        Char chr = player();
        set(chr, RELIC, "missionDone", "12");
        set(chr, RELIC, "r1", "1");
        set(chr, RELIC, "etr", "7");
        set(chr, RELIC, "totalEtr", "7");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_FINAL_REWARD);

        assertEquals(307, EtherionRelics.etherion(chr));
        assertEquals(307, EtherionRelics.totalEtherion(chr));
        assertEquals("2", text(chr, RELIC, "r1"));

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_FINAL_REWARD);

        assertEquals(307, EtherionRelics.etherion(chr));
    }

    @Test
    public void theFinalRewardNeedsAllTwelveMissions() {
        Char chr = player();
        set(chr, RELIC, "missionDone", "11");
        set(chr, RELIC, "r1", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_FINAL_REWARD);

        assertEquals(0, EtherionRelics.etherion(chr));
        assertEquals("1", text(chr, RELIC, "r1"));
    }

    // ----------------------------------------------------------------------------------------- core activation

    @Test
    public void aCoreGoesIntoAnActivatedRelicAfterThePointsAreSpent() {
        Char chr = player();
        set(chr, RELIC, "0", "1");
        set(chr, RELIC, "1", "1");
        set(chr, RELIC, "core", "1");

        EtherionRelics.onButton(chr, ACTIVATE, 1001);
        // the selection is one index, 103122:enhSel, and 'activate' is what draws 1807's confirm button
        assertEquals("0", text(chr, UI, "enhSel"));
        assertEquals("1", text(chr, UI, "activate"));

        EtherionRelics.onButton(chr, ACTIVATE, EtherionRelics.BUTTON_ACTIVATE_CONFIRM);

        assertEquals(0, EtherionRelics.corePoints(chr));
        assertEquals(1, EtherionRelics.coreLevel(chr, 1));
        assertEquals("0", text(chr, UI, "activate"));
        assertEquals(0, EtherionRelics.missionsDone(chr));
    }

    @Test
    public void aCoreCannotGoIntoARelicThatIsNotActive() {
        Char chr = player();
        set(chr, RELIC, "core", "1");

        EtherionRelics.onButton(chr, ACTIVATE, 1002);

        // nothing is selected, so 'activate' never rises and the confirm button never appears
        assertEquals("", text(chr, UI, "activate"));

        EtherionRelics.onButton(chr, ACTIVATE, EtherionRelics.BUTTON_ACTIVATE_CONFIRM);

        assertEquals(1, EtherionRelics.corePoints(chr));
        assertEquals(0, EtherionRelics.coreLevel(chr, 2));
    }

    @Test
    public void corePointsAreNeverSpentBeyondWhatIsHeld() {
        Char chr = player();
        set(chr, RELIC, "0", "1");
        set(chr, RELIC, "1", "1");
        set(chr, RELIC, "4", "1");
        set(chr, RELIC, "core", "1");

        EtherionRelics.onButton(chr, ACTIVATE, 1001);
        EtherionRelics.onButton(chr, ACTIVATE, EtherionRelics.BUTTON_ACTIVATE_CONFIRM);
        assertEquals(0, EtherionRelics.corePoints(chr));

        // the second slot can be selected, but the confirm has no point left to spend
        EtherionRelics.onButton(chr, ACTIVATE, 1002);
        EtherionRelics.onButton(chr, ACTIVATE, EtherionRelics.BUTTON_ACTIVATE_CONFIRM);

        assertEquals(1, EtherionRelics.coreLevel(chr, 1));
        assertEquals(0, EtherionRelics.coreLevel(chr, 2));
        assertEquals("1", text(chr, UI, "activate"));
    }

    // ----------------------------------------------------------------------------------------------- enhancing

    @Test
    public void anEnhancementCostsByLevelAndRaisesTheCombinedLevel() {
        Char chr = player();
        set(chr, RELIC, "0", "1");
        set(chr, RELIC, "1", "1");
        set(chr, RELIC, "2", "1");
        set(chr, RELIC, "3", "1");
        set(chr, RELIC, "etr", "10");
        randomizer.when(() -> Randomizer.isSuccess(anyInt())).thenReturn(true);

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(2, EtherionRelics.coreLevel(chr, 1));
        assertEquals(0, EtherionRelics.etherion(chr));
        assertEquals(2, EtherionRelics.totalLevel(chr));
        assertEquals("2", text(chr, TOTAL, "totalLv"));
        assertEquals("15", text(chr, TOTAL, "nextM"));
    }

    @Test
    public void aFailedEnhancementStillConsumesTheEtherionAndKeepsTheLevel() {
        Char chr = player();
        set(chr, RELIC, "2", "3");
        set(chr, RELIC, "3", "3");
        set(chr, RELIC, "etr", "50");

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(3, EtherionRelics.coreLevel(chr, 1));
        assertEquals(0, EtherionRelics.etherion(chr));
        // only a Lv. 5 attempt counts toward the pity, so a level 3 failure leaves the counter alone
        assertEquals(0, EtherionRelics.failures(chr, 1));
    }

    @Test
    public void theFifthLevelCountsFailuresAndTheThirtiethGuaranteesTheNext() {
        Char chr = player();
        set(chr, RELIC, "2", "5");
        set(chr, RELIC, "3", "5");
        set(chr, RELIC, "etr", "300");
        set(chr, TOTAL, "enhFail1", "29");

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(5, EtherionRelics.coreLevel(chr, 1));
        assertEquals(30, EtherionRelics.failures(chr, 1));
        assertEquals(150, EtherionRelics.etherion(chr));

        // the counter is full: the next attempt succeeds even though the roll says no
        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(6, EtherionRelics.coreLevel(chr, 1));
        assertEquals(0, EtherionRelics.failures(chr, 1));
        assertEquals(0, EtherionRelics.etherion(chr));
    }

    @Test
    public void anEnhancementNeedsTheEtherionItCosts() {
        Char chr = player();
        set(chr, RELIC, "2", "1");
        set(chr, RELIC, "3", "1");
        set(chr, RELIC, "etr", "9");
        randomizer.when(() -> Randomizer.isSuccess(anyInt())).thenReturn(true);

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(1, EtherionRelics.coreLevel(chr, 1));
        assertEquals(9, EtherionRelics.etherion(chr));
    }

    @Test
    public void aSlotWithoutACoreCannotBeEnhanced() {
        Char chr = player();
        set(chr, RELIC, "etr", "10");

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(10, EtherionRelics.etherion(chr));
        assertEquals(0, EtherionRelics.coreLevel(chr, 1));
    }

    @Test
    public void aLevelSixCoreCannotBeEnhanced() {
        Char chr = player();
        set(chr, RELIC, "2", "6");
        set(chr, RELIC, "3", "6");
        set(chr, RELIC, "etr", "150");

        EtherionRelics.onButton(chr, ENCHANT, 3009);

        assertEquals(6, EtherionRelics.coreLevel(chr, 1));
        assertEquals(150, EtherionRelics.etherion(chr));
    }

    // ----------------------------------------------------------------------------------------- level rewards

    @Test
    public void theCombinedLevelReachesItsMilestonesAndTheMedalIsClaimedOnce() {
        Char chr = player();
        for (int slot = 1; slot <= 6; slot++) {
            String key = slot == 1 ? "2" : String.valueOf(2 * slot + 1);
            set(chr, RELIC, key, "5");
        }
        // the slot's second level key, which the window also reads
        set(chr, RELIC, "3", "5");

        EtherionRelics.sync(chr);

        assertEquals(30, EtherionRelics.totalLevel(chr));
        assertEquals("30", text(chr, TOTAL, "totalLv"));
        assertEquals("1", text(chr, RELIC, "15"));
        assertEquals("1", text(chr, RELIC, "20"));
        assertEquals("1", text(chr, RELIC, "25"));
        assertEquals("1", text(chr, RELIC, "r0"));

        EtherionRelics.onButton(chr, LEVEL_REWARDS, EtherionRelics.BUTTON_MEDAL);

        assertEquals("2", text(chr, RELIC, "r0"));
        gifts.verify(() -> EventGifts.give(eq(chr), eq(EtherionRelics.MEDAL_COUPON), eq(1), anyString()));

        EtherionRelics.onButton(chr, LEVEL_REWARDS, EtherionRelics.BUTTON_MEDAL);

        gifts.verify(() -> EventGifts.give(eq(chr), eq(EtherionRelics.MEDAL_COUPON), eq(1), anyString()), times(1));
    }

    @Test
    public void theMedalNeedsACombinedLevelOfThirty() {
        Char chr = player();
        set(chr, RELIC, "2", "5");
        set(chr, RELIC, "3", "5");

        EtherionRelics.onButton(chr, LEVEL_REWARDS, EtherionRelics.BUTTON_MEDAL);

        assertEquals("0", text(chr, RELIC, "r0"));
        gifts.verify(() -> EventGifts.give(any(), anyInt(), anyInt(), anyString()), never());
    }

    @Test
    public void theEnchantTabMirrorsTheSlotTheClientShows() {
        Char chr = player();

        EtherionRelics.onButton(chr, ENCHANT, 3001);
        assertEquals("0", text(chr, UI, "enhSel"));

        EtherionRelics.onButton(chr, ENCHANT, 3004);
        assertEquals("4", text(chr, UI, "enhSel"));
    }

    /**
     * 600552 is GMS's record: missionCnt is the HUD's "Remaining Collections This Week" and missionAble is not bound to
     * it, so the module must never overwrite GMS's own keys while it moves the count.
     */
    @Test
    public void theCollectionCountIsMissionCntAndGmsOwnKeysAreLeftAlone() {
        Char chr = player();
        // GMS's login bundle: missionAble=3; lastWeek=5; usedEtr=4; start=1
        set(chr, RELIC, "missionAble", "3");
        set(chr, RELIC, "lastWeek", "5");
        set(chr, RELIC, "usedEtr", "4");
        set(chr, RELIC, "start", "1");
        set(chr, RELIC, "missionDone", "11");
        set(chr, RELIC, "missionCnt", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        assertEquals(12, EtherionRelics.missionsDone(chr));
        assertEquals("3", text(chr, RELIC, "missionAble"));
        assertEquals("5", text(chr, RELIC, "lastWeek"));
        assertEquals("4", text(chr, RELIC, "usedEtr"));
        assertEquals("1", text(chr, RELIC, "start"));
        // the twelfth mission spent the one collection that was ready
        assertEquals("0", text(chr, RELIC, "missionCnt"));
    }

    /** 103122 carries only the keys GMS writes: no sel1..6 and no selSum. */
    @Test
    public void theSelectionUsesOneIndexAndNoSelKeys() {
        Char chr = player();
        set(chr, RELIC, "0", "1");
        set(chr, RELIC, "1", "1");
        set(chr, RELIC, "core", "1");

        EtherionRelics.onButton(chr, ACTIVATE, 1001);
        EtherionRelics.onButton(chr, ACTIVATE, EtherionRelics.BUTTON_ACTIVATE_CONFIRM);

        assertEquals("0", text(chr, UI, "enhSel"));
        assertEquals("0", text(chr, UI, "activate"));
        assertNull(text(chr, UI, "sel1"));
        assertNull(text(chr, UI, "selSum"));
    }

    /** GMS's write: opening 1808 adds fail=0, pay=0 and success=0. */
    @Test
    public void theEnchantWindowAddsGmsResultFlags() {
        Char chr = player();

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_ENCHANT);

        assertEquals("0", text(chr, UI, "fail"));
        assertEquals("0", text(chr, UI, "pay"));
        assertEquals("0", text(chr, UI, "success"));

        // a value that is already there is never reset by reopening
        set(chr, UI, "success", "1");

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_ENCHANT);

        assertEquals("1", text(chr, UI, "success"));
    }

    /** 103122's first write: MESSAGE (0xB5), type 13, the record id little-endian, the string. */
    @Test
    public void theEnchantOpenReachesTheClientAsThe103122Record() {
        Char chr = player();

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_ENCHANT);

        Quest ui = chr.getQuestManager().getQuestById(UI);
        // 103122, then "success=0;pay=0;fail=0": GMS's write, in its own key order
        assertBytes("B500 0D D2920100 1600 737563636573733D303B7061793D303B6661696C3D30",
                WvsContext.message(MessagePacket.questRecordExMessage(ui)));
    }

    @Test
    public void theEventWindowIsClosedOutsideItsPeriod() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2027-03-01T12:00:00Z"), ZoneOffset.UTC));
        Char chr = player();

        EtherionRelics.onButton(chr, WINDOW, EtherionRelics.BUTTON_COLLECT);

        fieldPacket.verify(() -> FieldPacket.openUI(anyInt()), never());
        assertEquals(0, EtherionRelics.missionsDone(chr));
    }
}
