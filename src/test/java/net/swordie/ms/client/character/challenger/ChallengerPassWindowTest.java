package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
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

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * The Challenger Pass runs only for a Challenger World character at Lv. 260+, inside its Event List entry's period
 * (202611111400 to 202702092359, server time zone): EVT-02.
 */
public class ChallengerPassWindowTest {

    @Before
    public void setUp() {
        FeatureOverrides.setWorld(WorldId.Challenger.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, true));
        at("2026-12-01T12:00:00Z");
    }

    @After
    public void tearDown() {
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static void at(String instant) {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    private static Char player(int level) {
        Char chr = MockUtil.createPlayer(1, 7, "Challenger", level);
        chr.setAccount(new Account(7, WorldId.Challenger.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void onlyLevel260AndAboveHasThePass() {
        assertFalse(ChallengerPass.eligible(player(259)));
        assertTrue(ChallengerPass.eligible(player(260)));
    }

    @Test
    public void theEntrysPeriodClosesThePass() {
        assertTrue(ChallengerPass.inPeriod());
        at("2027-02-10T12:00:00Z");
        assertFalse(ChallengerPass.inPeriod());
        assertFalse(ChallengerPass.eligible(player(260)));
    }

    @Test
    public void beforeTheEntrysStartThePassIsClosed() {
        at("2026-11-10T12:00:00Z");
        assertFalse(ChallengerPass.inPeriod());
    }
}
