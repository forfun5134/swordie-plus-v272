package net.swordie.ms.client.character.items;

import net.swordie.ms.loaders.containerclasses.ItemInfo;
import org.junit.Assert;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** The Bypass Key record the client reads (docs/bypass-keys.md). */
public class BypassKeysTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 7, 15, 30);

    private static ItemInfo key(int level) {
        ItemInfo info = new ItemInfo();
        info.setMinusLevel(level);
        info.setSelectedSlots(List.of(11, 10));
        info.setAddTime(30 * 86400);
        info.setMaxDays(365);
        return info;
    }

    @Test
    public void entryIsSlotThenExpiryAndLevel() {
        BypassKeys.SlotKey weapon = new BypassKeys.SlotKey(30, NOW);
        BypassKeys.SlotKey top = new BypassKeys.SlotKey(5, NOW.plusDays(1));
        Assert.assertEquals("5=261108153005;11=261107153030;", BypassKeys.encode(new TreeMap<>(
                Map.of(11, weapon, 5, top))));
        Map<Integer, BypassKeys.SlotKey> back = BypassKeys.parse("5=261108153005;11=261107153030;junk;x=1;");
        Assert.assertEquals(Map.of(11, weapon, 5, top), back);
    }

    @Test
    public void sameLevelAddsTimeToWhatIsLeft() {
        BypassKeys.SlotKey first = BypassKeys.applied(null, key(30), NOW);
        Assert.assertEquals(NOW.plusDays(30), first.expiry());
        Assert.assertEquals(NOW.plusDays(60), BypassKeys.applied(first, key(30), NOW).expiry());
        // a run-out key counts from now
        BypassKeys.SlotKey old = new BypassKeys.SlotKey(30, NOW.minusDays(3));
        Assert.assertEquals(NOW.plusDays(30), BypassKeys.applied(old, key(30), NOW).expiry());
    }

    @Test
    public void anotherLevelAndTooMuchTimeAreRefused() {
        BypassKeys.SlotKey thirty = new BypassKeys.SlotKey(30, NOW.plusDays(10));
        Assert.assertEquals(BypassKeys.Refusal.OTHER_LEVEL, BypassKeys.refusal(thirty, key(20), NOW));
        Assert.assertNull(BypassKeys.refusal(thirty, key(30), NOW));
        // a run-out key of another level doesn't stop a new one
        Assert.assertNull(BypassKeys.refusal(new BypassKeys.SlotKey(30, NOW.minusDays(1)), key(20), NOW));
        BypassKeys.SlotKey nearlyFull = new BypassKeys.SlotKey(30, NOW.plusDays(340));
        Assert.assertEquals(BypassKeys.Refusal.TOO_LONG, BypassKeys.refusal(nearlyFull, key(30), NOW));
        Assert.assertEquals("A slot can't hold a Bypass Key for more than 365 days.",
                BypassKeys.Refusal.TOO_LONG.message(key(30)));
    }

    @Test
    public void onlyKeysWithLevelAndSlotsCount() {
        Assert.assertTrue(BypassKeys.isBypassKey(key(10)));
        Assert.assertFalse(BypassKeys.isBypassKey(new ItemInfo()));
    }
}
