package net.swordie.ms.world;

import net.swordie.ms.client.character.BurnType;
import net.swordie.ms.world.ServerEvents.Effect;
import net.swordie.ms.world.ServerEvents.Event;
import org.junit.Assert;
import org.junit.Test;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

/**
 * The parts of events that decide things: which date a text means, who a gift is for, and what's due. Giving one for real
 * needs the database and is checked on a running server.
 */
public class ServerEventsTest {

    private static final ZoneId LA = ZoneId.of("America/Los_Angeles");
    private static final long NOW = at("2026-11-03T18:30:20");

    private static long at(String local) {
        return LocalDateTime.parse(local).atZone(LA).toInstant().toEpochMilli();
    }

    private static Event event(int id, String status, long startsAtMs, BurnType type, int amount) {
        return new Event(id, "", startsAtMs, List.of(new Effect(ServerEvents.KIND_BURNS, type, amount)), status, "admin",
                0, 0);
    }

    @Test
    public void effectsSurviveJson() {
        List<Effect> effects = List.of(new Effect(ServerEvents.KIND_BURNS, BurnType.BEYOND, 3));

        Assert.assertEquals(effects, ServerEvents.parseEffects(ServerEvents.effectsJson(effects)));
    }

    @Test
    public void anUnknownEffectKindIsSkipped() {
        Assert.assertEquals(List.of(), ServerEvents.parseEffects("[{\"kind\":\"spawns\",\"mobId\":100100}]"));
    }

    @Test
    public void textThatIsNotAListOfEffectsGivesNone() {
        Assert.assertEquals(List.of(), ServerEvents.parseEffects("not json"));
    }

    @Test
    public void whenNowIsNow() {
        Assert.assertEquals(NOW, ServerEvents.parseWhen("now", NOW, LA));
    }

    @Test
    public void aFutureDateIsItsInstantInTheServersZone() {
        Assert.assertEquals(at("2026-11-20T18:00:00"), ServerEvents.parseWhen("2026-11-20T18:00", NOW, LA));
    }

    @Test(expected = IllegalArgumentException.class)
    public void aPastMinuteIsRefused() {
        ServerEvents.parseWhen("2026-11-03T18:29", NOW, LA);
    }

    @Test
    public void theCurrentMinuteIsNotPast() {
        Assert.assertEquals(at("2026-11-03T18:30:00"), ServerEvents.parseWhen("2026-11-03T18:30", NOW, LA));
    }

    @Test(expected = IllegalArgumentException.class)
    public void textThatIsNotADateIsRefused() {
        ServerEvents.parseWhen("next tuesday", NOW, LA);
    }

    @Test
    public void aDaylightSavingGapStillGivesOneInstant() {
        long ms = ServerEvents.parseWhen("2027-03-14T02:30", NOW, LA);

        Assert.assertEquals(Instant.parse("2027-03-14T10:30:00Z").toEpochMilli(), ms);
    }

    @Test
    public void aDaylightSavingOverlapStillGivesOneInstant() {
        long now = at("2026-10-01T00:00:00");

        long ms = ServerEvents.parseWhen("2026-11-01T01:30", now, LA);

        Assert.assertEquals(Instant.parse("2026-11-01T08:30:00Z").toEpochMilli(), ms);
    }

    @Test
    public void aLoginWithNoCreationDateQualifies() {
        Assert.assertTrue(ServerEvents.qualifies(null, NOW));
    }

    @Test
    public void aLoginCreatedAtTheExactMomentQualifies() {
        Assert.assertTrue(ServerEvents.qualifies(NOW, NOW));
    }

    @Test
    public void aLoginCreatedLaterDoesNotQualify() {
        Assert.assertFalse(ServerEvents.qualifies(NOW + 1, NOW));
    }

    @Test
    public void giftsAddUpByTypeAndOnlyWhenGiven() {
        List<Event> events = List.of(
                event(1, ServerEvents.GIVEN, NOW, BurnType.HYPER, 2),
                event(2, ServerEvents.GIVEN, NOW, BurnType.HYPER, 1),
                event(3, ServerEvents.GIVEN, NOW, BurnType.BEYOND, 5),
                event(4, ServerEvents.SCHEDULED, NOW, BurnType.HYPER, 7),
                event(5, ServerEvents.CANCELLED, NOW, BurnType.HYPER, 9));

        Assert.assertEquals(3, ServerEvents.sumBurns(events, NOW - 1, BurnType.HYPER));
        Assert.assertEquals(5, ServerEvents.sumBurns(events, NOW - 1, BurnType.BEYOND));
    }

    @Test
    public void aLoginCreatedAfterAGiftGetsOnlyLaterOnes() {
        List<Event> events = List.of(
                event(1, ServerEvents.GIVEN, NOW - 1000, BurnType.HYPER, 2),
                event(2, ServerEvents.GIVEN, NOW + 1000, BurnType.HYPER, 1));

        Assert.assertEquals(1, ServerEvents.sumBurns(events, NOW, BurnType.HYPER));
    }

    @Test
    public void aGivenOrCancelledEventIsNeverDueAgain() {
        List<Event> events = List.of(event(1, ServerEvents.GIVEN, NOW - 60000, BurnType.HYPER, 1),
                event(2, ServerEvents.CANCELLED, NOW - 60000, BurnType.HYPER, 1));

        Assert.assertEquals(List.of(), ServerEvents.dueEvents(events, NOW));
    }

    @Test
    public void aDateMissedWhileOffIsDue() {
        Event missed = event(1, ServerEvents.SCHEDULED, NOW - 86400000L, BurnType.HYPER, 1);
        Event later = event(2, ServerEvents.SCHEDULED, NOW + 60000, BurnType.HYPER, 1);

        Assert.assertEquals(List.of(missed), ServerEvents.dueEvents(List.of(missed, later), NOW));
    }

    @Test
    public void displayUsesTheOwnersFormat() {
        Assert.assertEquals("10/20/2026, 12:00 AM", ServerEvents.display(at("2026-10-20T00:00:00"), LA));
        Assert.assertEquals("11/03/2026, 6:30 PM", ServerEvents.display(at("2026-11-03T18:30:00"), LA));
    }

    @Test
    public void aRowHasWhatTheLauncherShows() {
        Event event = new Event(4, "Winter gift", at("2026-12-01T09:00:00"),
                List.of(new Effect(ServerEvents.KIND_BURNS, BurnType.HYPER, 1)), ServerEvents.SCHEDULED, "admin",
                at("2026-11-03T18:30:00"), 0);

        java.util.Map<String, Object> row = ServerEvents.toJson(event, LA);

        Assert.assertEquals(4, row.get("id"));
        Assert.assertEquals("Winter gift", row.get("name"));
        Assert.assertEquals(at("2026-12-01T09:00:00"), row.get("startsAtMs"));
        Assert.assertEquals("12/01/2026, 9:00 AM", row.get("startsAt"));
        Assert.assertEquals("hyper", row.get("burnType"));
        Assert.assertEquals("Hyper Burn", row.get("burnTypeLabel"));
        Assert.assertEquals(1, row.get("amount"));
        Assert.assertEquals("1 Hyper Burn", row.get("gift"));
        Assert.assertEquals(ServerEvents.SCHEDULED, row.get("status"));
        Assert.assertEquals("admin", row.get("createdBy"));
        Assert.assertEquals("11/03/2026, 6:30 PM", row.get("createdAt"));
    }

    @Test
    public void aGiftsTextNamesTheBurnsInPlainWords() {
        Assert.assertEquals("1 Hyper Burn", ServerEvents.giftText(List.of(new Effect(ServerEvents.KIND_BURNS, BurnType.HYPER, 1))));
        Assert.assertEquals("2 Burning Beyonds", ServerEvents.giftText(List.of(new Effect(ServerEvents.KIND_BURNS, BurnType.BEYOND, 2))));
    }
}
