package net.swordie.ms.client.character.events;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.IgnitiaSet;
import net.swordie.ms.client.character.events.ItemBurningProgress.Participation;
import net.swordie.ms.client.character.events.ItemBurningProgress.State;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.BurningEventData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.world.events.BurningEventRun;
import net.swordie.ms.world.events.BurningEventService;
import net.swordie.ms.world.events.EventContext;
import net.swordie.ms.world.events.EventSettings;
import net.swordie.ms.world.events.RunDraft;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.RunPhase;
import net.swordie.ms.world.events.Track;
import org.junit.After;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * Verifies package-private IgnitiaEffects.project (Q68980 pre-seeding), IgnitiaEffects.eightStageContext, and
 * BurningEventExpiry.templates tracking of Challenger Key 2340001.
 */
public class IgnitiaAndExpiryParityTest {

    private static final Instant START = Instant.parse("2026-11-11T14:00:00Z");
    private static final Instant END = Instant.parse("2027-02-09T23:59:00Z");
    private static final Instant EXPIRY = Instant.parse("2027-04-01T00:00:00Z");
    private static final int BERA = WorldId.Bera.getVal();

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    @Test
    public void projectPreSeedsQ68980WhenActiveEvenWithZeroLitKeysAndClearsWhenExpired() {
        BurningEventData profile = BurningEventData.load();
        Char chr = MockUtil.createChar();
        chr.setId(0);
        chr.setAccount(new Account(1, BERA));
        chr.setQuestManager(new QuestManager(chr));

        Instant future = Instant.now().plusSeconds(3600);
        chr.getItemBurning().publish(new Participation(90L, 0, 1, BERA, State.ACTIVE, 0, 1L, 1017, future), List.of());

        IgnitiaEffects.project(chr, profile, false);
        Quest q = chr.getQuestManager().getQuestById(68980);
        assertNotNull("Q68980 must be pre-seeded with start=1 before any key is lit", q);
        assertEquals("1", q.getProperty("start"));
        assertEquals("2606", q.getProperty("season"));

        // Expired participation clears start again
        chr.getItemBurning().publish(new Participation(90L, 0, 1, BERA, State.EXPIRED, 0, 1L, 1017, future), List.of());
        IgnitiaEffects.project(chr, profile, false);
        assertNull(q.getProperty("start"));
    }

    @Test
    public void burningEventExpiryTemplatesIncludesChallengerKeyForElevenStageRuns() throws Exception {
        BurningEventData profile = BurningEventData.load();
        RunDraft draft = new RunDraft("Test", Set.of(BERA), Set.of(Track.ITEM_BURNING_PLUS), START, END, END, EXPIRY,
                "p");
        BurningEventRun run = new BurningEventRun(77L, draft, null, null, RunPhase.ACTIVE, 1, "t", START);
        Connection con = mock(Connection.class);
        PreparedStatement ps = mock(PreparedStatement.class);
        ResultSet rs = mock(ResultSet.class);
        when(con.prepareStatement(anyString())).thenReturn(ps);
        when(ps.executeQuery()).thenReturn(rs);
        when(rs.next()).thenReturn(false);

        Set<Integer> templates = BurningEventExpiry.templates(con, run, profile);
        assertTrue("BurningEventExpiry must track Challenger Key 2340001 for 11-stage runs",
                templates.contains(IgnitiaSet.KEY_ITEM));
    }

    @Test
    public void eightStageContextOnlyMatchesEightStageRuns() {
        BurningEventData shipped = BurningEventData.load();
        RunDraft draft = new RunDraft("Test", Set.of(BERA), Set.of(Track.ITEM_BURNING_PLUS), START, END, END, EXPIRY,
                "p");
        BurningEventRun run = new BurningEventRun(78L, draft, null, null, RunPhase.ACTIVE, 1, "t", START);
        BurningEventData eightProfile = shipped.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.EIGHT.name()),
                Map.of(), null, Map.of()));
        BurningEventData elevenProfile = shipped.with(RunOverrides.of(
                Map.of(EventSettings.STAGE_PROFILE, EventSettings.StageProfile.ELEVEN.name()),
                Map.of(), null, Map.of()));
        Char chr = MockUtil.createPlayer(5, 5, "Tester", 260);
        chr.setAccount(new Account(5, BERA));

        try (MockedStatic<BurningEventService> serviceStatic = mockStatic(BurningEventService.class)) {
            BurningEventService mockService = mock(BurningEventService.class);
            serviceStatic.when(BurningEventService::get).thenReturn(mockService);

            EventContext eightCtx = new EventContext(run, eightProfile, Track.ITEM_BURNING_PLUS, 1, 5, BERA, START);
            when(mockService.own(eq(chr), eq(Track.ITEM_BURNING_PLUS), any())).thenReturn(Optional.of(eightCtx));
            assertEquals(Optional.of(eightCtx), IgnitiaEffects.eightStageContext(chr));

            EventContext elevenCtx = new EventContext(run, elevenProfile, Track.ITEM_BURNING_PLUS, 1, 5, BERA, START);
            when(mockService.own(eq(chr), eq(Track.ITEM_BURNING_PLUS), any())).thenReturn(Optional.of(elevenCtx));
            assertEquals(Optional.empty(), IgnitiaEffects.eightStageContext(chr));
        }
    }
}
