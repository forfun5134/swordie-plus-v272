package net.swordie.ms.client.character;

import net.swordie.ms.client.character.BurningRewards.Reward;
import net.swordie.ms.client.character.BurningWindows.Kind;
import org.junit.Test;
import org.w3c.dom.Element;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/** The Hyper Burning MAX rows of burning-level-rewards.tsv against the gift windows in UI.wz UIWindowEvent.img. */
public class HyperBurningGiftTableWzTest {

    private static final String UI = "UI.wz/UIWindowEvent.img.xml";
    private static final List<String> WINDOWS = List.of("HyperStepup", "QuanahBurning");
    private static final int SUPPORT_STEP = 0;
    /** A symbol's rewardStr is its level ("Lv.10"), not a count: it is one item. */
    private static final String SYMBOL_LEVEL = "Lv.";

    private record WzReward(int count, String qrexKey) {
    }

    private static Map<Integer, WzReward> rewards(Element step) {
        Map<Integer, WzReward> byItem = new HashMap<>();
        Element list = WzXml.at(step, "reward");
        for (int i = 0; WzXml.at(list, String.valueOf(i)) != null; i++) {
            Element r = WzXml.at(list, String.valueOf(i));
            String shown = WzXml.value(r, "rewardStr");
            int count = shown.startsWith(SYMBOL_LEVEL) ? 1 : Integer.parseInt(shown);
            byItem.put(WzXml.intValue(r, "rewardID"), new WzReward(count, WzXml.value(r, "qrexKey")));
        }
        return byItem;
    }

    private static List<Reward> supportRows() {
        return BurningRewards.all().stream()
                .filter(r -> r.kind() == Kind.HYPER && r.slot() == BurningGifts.BUTTON_SUPPORT).toList();
    }

    @Test
    public void theCreationSupportGiftIsTheWindowsStepZero() {
        Element ui = WzXml.root(UI);
        for (String window : WINDOWS) {
            Element step = WzXml.at(ui, window + "/step/" + SUPPORT_STEP);
            assertEquals(window, BurningGifts.SUPPORT_QUEST, WzXml.intValue(step, "questID"));
            Map<Integer, WzReward> wz = rewards(step);
            List<Reward> rows = supportRows();
            assertEquals(window, wz.size(), rows.size());
            for (Reward r : rows) {
                WzReward w = wz.get(r.item());
                assertNotNull(window + " support item " + r.item(), w);
                assertEquals(window + " support item " + r.item(), w.count(), r.count());
            }
        }
    }

    @Test
    public void everyLevelRowIsInItsStepWithItsCountAndPlace() {
        Element ui = WzXml.root(UI);
        for (String window : WINDOWS) {
            for (int i = 0; i < BurningGifts.GIFT_LEVELS.length; i++) {
                int level = BurningGifts.GIFT_LEVELS[i];
                Element step = WzXml.at(ui, window + "/step/" + (i + 1));
                String where = window + " Lv. " + level;
                assertEquals(where, level, WzXml.intValue(step, "level"));
                assertEquals(where, BurningModule.giftQuest(level), WzXml.intValue(step, "questID"));
                Map<Integer, WzReward> wz = rewards(step);
                List<Reward> rows = BurningGifts.rewardsOf(level);
                assertFalse(where, rows.isEmpty());
                for (Reward r : rows) {
                    WzReward w = wz.get(r.item());
                    assertNotNull(where + " item " + r.item(), w);
                    assertEquals(where + " item " + r.item(), w.count(), r.count());
                    assertEquals(where + " item " + r.item(), w.qrexKey(), BurningGifts.key(i, r.slot()));
                }
            }
        }
    }
    /** The window ticks a level once every key of its step is set, so each step's reward needs a row to set its key. */
    @Test
    public void everyStepRewardHasARowSoItsLevelCanTick() {
        Element ui = WzXml.root(UI);
        for (String window : WINDOWS) {
            for (int i = 0; i < BurningGifts.GIFT_LEVELS.length; i++) {
                int level = BurningGifts.GIFT_LEVELS[i];
                Map<Integer, WzReward> wz = rewards(WzXml.at(ui, window + "/step/" + (i + 1)));
                List<Reward> rows = BurningGifts.rewardsOf(level);
                for (Map.Entry<Integer, WzReward> e : wz.entrySet()) {
                    assertFalse(window + " Lv. " + level + " item " + e.getKey() + " has no row",
                            rows.stream().noneMatch(r -> r.item() == e.getKey()));
                }
                assertEquals(window + " Lv. " + level, wz.size(), rows.size());
            }
        }
    }

    @Test
    public void theWindowsSymbolsComeAtTheLevelItShows() {
        for (Reward r : BurningGifts.rewardsOf(260)) {
            if (r.item() == 1713000) {
                assertEquals(5, r.symbolLevel());
            }
        }
        for (Reward r : BurningGifts.rewardsOf(210)) {
            if (r.item() == 1712002) {
                assertEquals(10, r.symbolLevel());
            }
        }
    }
}
