package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;
import net.swordie.ms.loaders.QuestData;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * The Item Burning Plus Pass: 1,000 Maple Points for the 100 Challenge Crests of a Weekly Hunting Mission the week did
 * not earn (v272's notes), so the week's five missions are never paid by both hunting and a pass.
 */
public class ItemBurningPlusPassTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private static final int COIN_RECORD = 102993;
    private static final int HUNT_QUEST = 103033;

    @Before
    public void setUp() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static Char player(int maplePoints) {
        Char chr = MockUtil.createChar();
        chr.setId(1);
        Account account = new Account(7, WorldId.Challenger.getVal());
        account.setNxPrepaid(maplePoints);
        chr.setAccount(account);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(COIN_RECORD, new Quest(COIN_RECORD, QuestStatus.Started));
        chr.getQuestManager().getQuests().put(HUNT_QUEST, new Quest(HUNT_QUEST, QuestStatus.Started));
        chr.setItemBurningPlusStarted(true);
        return chr;
    }

    private static int crests(Char chr) {
        String value = ItemBurningPlus.key(chr, COIN_RECORD, "coin");
        return value == null || value.isEmpty() ? 0 : Integer.parseInt(value);
    }

    private static void hunted(Char chr, int kills) {
        ItemBurningPlus.setKey(chr, HUNT_QUEST, "m0", String.valueOf(kills));
    }

    @Test
    public void theLedgerIsReadOncePerSessionNotPerKill() {
        int[] reads = {0};
        AccountLedger old = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                reads[0]++;
                return 1;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return true;
            }
        });
        try {
            Char chr = player(0);
            chr.setItemBurningPlusStarted(null);
            for (int i = 0; i < 1000; i++) {
                ItemBurningPlus.started(chr);
            }
            assertEquals(1, reads[0]);
        } finally {
            ItemBurningPlus.useLedger(old);
        }
    }

    @Test
    public void aPassCosts1000MaplePointsAndPays100Crests() {
        Char chr = player(1000);
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
        assertNull(ItemBurningPlus.passRefusal(chr));
        assertNull(ItemBurningPlus.buyPass(chr));
        assertEquals(0, chr.getNX());
        assertEquals(4, ItemBurningPlus.passesLeft(chr));
        assertEquals(100, crests(chr));
    }

    @Test
    public void aPassWithoutTheMaplePointsChargesNothing() {
        Char chr = player(999);
        assertEquals(ItemBurningPlus.PassRefusal.NO_POINTS, ItemBurningPlus.buyPass(chr));
        assertEquals(999, chr.getNX());
        assertEquals(0, crests(chr));
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
    }

    @Test
    public void fiveBoughtPassesAreTheWeeksWholeHunt() {
        Char chr = player(5000);
        for (int i = 0; i < 5; i++) {
            assertNull(ItemBurningPlus.buyPass(chr));
        }
        assertEquals(500, crests(chr));
        assertEquals(0, chr.getNX());
        assertEquals(ItemBurningPlus.PassRefusal.NO_PASSES, ItemBurningPlus.buyPass(chr));
        assertEquals(500, crests(chr));
    }

    @Test
    public void huntingAndPassesNeverPayTheSameMissionTwice() {
        Char chr = player(5000);
        assertEquals(5, ItemBurningPlus.passesLeft(chr)); // starts the week, so open() does not reset it
        hunted(chr, 10000);
        ItemBurningPlus.open(chr);
        assertEquals(500, crests(chr));
        assertEquals(ItemBurningPlus.PassRefusal.ALL_EARNED, ItemBurningPlus.buyPass(chr));
        assertEquals(500, crests(chr));
        assertEquals(5000, chr.getNX());
    }

    @Test
    public void twoPassesCost2000MaplePointsAndPay200Crests() {
        Char chr = player(2000);
        assertNull(ItemBurningPlus.buyPasses(chr, 2));
        assertEquals(0, chr.getNX());
        assertEquals(3, ItemBurningPlus.passesLeft(chr));
        assertEquals(200, crests(chr));
    }

    @Test
    public void morePassesThanTheWeekHasLeftIsRefusedAndChangesNothing() {
        Char chr = player(50000);
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
        assertEquals(ItemBurningPlus.PassRefusal.NO_PASSES, ItemBurningPlus.buyPasses(chr, 6));
        assertEquals(50000, chr.getNX());
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
        assertEquals(0, crests(chr));
    }

    @Test
    public void aCountTheMaplePointsCannotPayIsRefusedWithTheGmsLineAndChangesNothing() {
        Char chr = player(1999);
        assertEquals(ItemBurningPlus.PassRefusal.NO_POINTS, ItemBurningPlus.buyPasses(chr, 2));
        assertEquals("Please make sure you have enough Maple Points and try again.",
                ItemBurningPlus.PassRefusal.NO_POINTS.message());
        assertEquals(1999, chr.getNX());
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
        assertEquals(0, crests(chr));
    }

    @Test
    public void aBoughtPassReplacesOneOfTheWeeksMissions() {
        Char chr = player(5000);
        assertEquals(5, ItemBurningPlus.passesLeft(chr));
        assertNull(ItemBurningPlus.buyPass(chr));
        hunted(chr, 10000);
        ItemBurningPlus.open(chr);
        assertEquals(500, crests(chr)); // one bought plus four hunted, not 600
        assertEquals(4, ItemBurningPlus.passesLeft(chr));
        assertEquals(4000, chr.getNX());
    }
}
