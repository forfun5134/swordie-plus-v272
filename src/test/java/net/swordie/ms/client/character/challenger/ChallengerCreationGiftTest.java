package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The Challenger World creation gift is part of the season: it closes with it, and a failed second ledger write must
 * give the account's character counter back (EVT-05).
 */
public class ChallengerCreationGiftTest {

    private static final int ACCOUNT = 7;
    private static final int SEASON = 4;

    private final Map<String, Integer> records = new HashMap<>();
    private boolean failCharacterWrite;
    private AccountLedger old;
    private MockedStatic<ChallengerSeason> season;

    @Before
    public void setUp() {
        old = ChallengerWorld.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + ":" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                if (failCharacterWrite && key.startsWith(ChallengerWorld.GIFT_KEY + ":")) {
                    return false;
                }
                records.put(accId + ":" + key, amount);
                return true;
            }
        });
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true));
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneOffset.UTC));
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
        if (season != null) {
            season.close();
        }
        ChallengerWorld.useLedger(old);
    }

    private void seasonEnds(String end) {
        if (season != null) {
            season.close();
        }
        season = Mockito.mockStatic(ChallengerSeason.class, Mockito.CALLS_REAL_METHODS);
        LocalDateTime start = LocalDateTime.of(2026, 11, 11, 14, 0);
        season.when(ChallengerSeason::current).thenReturn(new ChallengerSeason(SEASON, start,
                LocalDateTime.parse(end), start, LocalDateTime.parse(end), 5, 64));
    }

    private static Char player(int id) {
        Char chr = MockUtil.createPlayer(id, ACCOUNT, "Challenger" + id, 260);
        chr.setAccount(new Account(ACCOUNT, WorldId.Challenger.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void theCreationGiftClosesWithTheSeason() {
        seasonEnds("2026-11-20T00:00:00");
        assertFalse(ChallengerWorld.claimCreationGift(player(1)));
        assertTrue("nothing was written after the season ended", records.isEmpty());
    }

    @Test
    public void aFailedCharacterWriteGivesTheCounterBack() {
        seasonEnds("2027-02-09T23:59:00");
        failCharacterWrite = true;
        assertFalse(ChallengerWorld.claimCreationGift(player(1)));
        assertEquals("the account's character slot was not used up",
                Integer.valueOf(0), records.get(ACCOUNT + ":" + ChallengerWorld.GIFT_KEY));
    }

    @Test
    public void fiveClaimsPerAccount() {
        seasonEnds("2027-02-09T23:59:00");
        records.put(ACCOUNT + ":" + ChallengerWorld.GIFT_KEY, 5);

        assertFalse("GMS allows a total of 5 creation claims", ChallengerWorld.claimCreationGift(player(1)));
        assertEquals("nothing new was written", Integer.valueOf(5), records.get(ACCOUNT + ":" + ChallengerWorld.GIFT_KEY));
    }

    @Test
    public void theCreationPerkExpandsEveryTabToSixtyFour() {
        Char chr = player(1);
        chr.getEquipInventory().setSlots(48);
        chr.getConsumeInventory().setSlots(52);
        chr.getEtcInventory().setSlots(60);
        chr.getInstallInventory().setSlots(64);

        ChallengerWorld.expandCreationSlots(chr);

        assertEquals(64, chr.getEquipInventory().getSlots());
        assertEquals(64, chr.getConsumeInventory().getSlots());
        assertEquals(64, chr.getEtcInventory().getSlots());
        assertEquals("a tab already at 64 is left alone", 64, chr.getInstallInventory().getSlots());
    }
}
