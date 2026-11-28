package net.swordie.ms.loaders;

import net.swordie.ms.loaders.RewardDisplayData.DateNode;
import net.swordie.ms.loaders.RewardDisplayData.Slot;
import net.swordie.ms.loaders.RewardDisplayData.SlotKind;
import org.junit.Test;

import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class RewardDisplayDataTest {
    private static final String WINTER = "UI/UIWindowEvent4.img/2511WinterCountDown/";
    private static final String QUIRK_WINDOW = "HyperStepup3", QUIRK_TEXT = "20";
    private static final int QUIRK_ROWS = 10;
    private static final Set<String> DATE_NAMES = Set.of("start", "end", "alertTimeStart", "alertTimeEnd");

    private static Slot find(SlotKind kind, int level, int qrexKey) {
        for (Slot s : RewardDisplayData.slots()) {
            if (s.kind() == kind && s.level() == level && s.qrexKey() == qrexKey) {
                return s;
            }
        }
        return null;
    }

    private static long count(SlotKind kind) {
        return RewardDisplayData.slots().stream().filter(s -> s.kind() == kind).count();
    }

    @Test
    public void slotsLoad() {
        Slot first = find(SlotKind.HYPER, 215, 151);
        Slot second = find(SlotKind.HYPER, 215, 152);
        assertNotNull(first);
        assertNotNull(second);
        assertEquals(2631527, first.clientItem());
        assertEquals("40", first.clientText());
        assertEquals(2048768, second.clientItem());
        assertEquals("100", second.clientText());
    }

    @Test
    public void beyondStep5IsTheLv5Reward() {
        Slot s = find(SlotKind.BEYOND, 265, 651);
        assertNotNull(s);
        assertEquals(2639960, s.clientItem());
        assertEquals("Lv.5", s.clientText());
    }

    @Test
    public void winterHas30SlotsAnd3Tooltips() {
        assertEquals(30, count(SlotKind.WINTER));
        assertEquals(3, count(SlotKind.WINTER_TOOLTIP));
    }

    @Test
    public void solErdaIconIs2637338() {
        assertEquals(2637338, RewardDisplayData.solErdaIcon());
        assertEquals(1, count(SlotKind.ICON));
    }

    @Test
    public void winterSlot4ShowsACountAndSlot5DoesNot() {
        assertTrue(RewardDisplayData.countShown(WINTER + "itemslot/itemslot:4"));
        assertFalse(RewardDisplayData.countShown(WINTER + "itemslot/itemslot:5"));
    }

    @Test
    public void winterTooltipsShowNoCount() {
        for (String tooltip : List.of("tooltip:0", "tooltip:1", "tooltip:4")) {
            assertFalse(tooltip, RewardDisplayData.countShown(WINTER + tooltip));
        }
    }

    @Test
    public void winterDatesHaveAnchors() {
        String path = WINTER + "button:attend/showBy/enable/conditionTree/and:0/time:0/";
        DateNode start = null, end = null;
        for (DateNode d : RewardDisplayData.dates()) {
            if (d.path().equals(path + "start")) {
                start = d;
            } else if (d.path().equals(path + "end")) {
                end = d;
            }
        }
        assertNotNull(start);
        assertNotNull(end);
        assertEquals(RewardDisplayData.Anchor.WINTER_START, start.anchor());
        assertEquals(202610070000L, start.clientValue());
        assertEquals(RewardDisplayData.Anchor.WINTER_DDAY, end.anchor());
        assertEquals(202611102359L, end.clientValue());
    }

    @Test
    public void everyDatePathEndsInAnAllowedName() {
        List<DateNode> dates = RewardDisplayData.dates();
        assertFalse(dates.isEmpty());
        for (DateNode d : dates) {
            assertTrue(d.path(), DATE_NAMES.contains(d.path().substring(d.path().lastIndexOf('/') + 1)));
        }
    }


    private static boolean hasNoPicture(Slot s) {
        return (s.kind() == SlotKind.HYPER || s.kind() == SlotKind.BEYOND)
                && !RewardDisplayData.shownCounts(s.window()).contains(s.clientText());
    }

    @Test
    public void shownCountsHaveTheClientTexts() {
        for (Slot s : RewardDisplayData.slots()) {
            if (!(s.window().equals(QUIRK_WINDOW) && s.clientText().equals(QUIRK_TEXT))) {
                assertFalse(s.path() + " text " + s.clientText(), hasNoPicture(s));
            }
        }
    }

    @Test
    public void hyperSharesTheCountsOfTheWindowsThatAreWrittenTo() {
        Set<String> hyper = RewardDisplayData.sharedCounts(SlotKind.HYPER);
        assertTrue(hyper.toString(), hyper.containsAll(Set.of("20", "40", "400")));
    }

    @Test
    public void hyperStepup3TwentyHasNoPicture() {
        List<Slot> without = RewardDisplayData.slots().stream().filter(RewardDisplayDataTest::hasNoPicture).toList();
        assertEquals(QUIRK_ROWS, without.size());
        for (Slot s : without) {
            assertEquals(QUIRK_WINDOW, s.window());
            assertEquals(QUIRK_TEXT, s.clientText());
        }
        assertFalse(RewardDisplayData.shownCounts(QUIRK_WINDOW).contains(QUIRK_TEXT));
    }
}
