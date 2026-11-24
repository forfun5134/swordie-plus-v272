package net.swordie.ms.loaders;

import net.swordie.ms.loaders.BurningEventData.Table;
import net.swordie.ms.world.events.RunOverrides;
import net.swordie.ms.world.events.Track;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;

public class BurningEventDataViewTest {
    private static BurningEventData shipped;

    @BeforeClass
    public static void load() {
        shipped = BurningEventData.load();
    }

    @Test
    public void anOverriddenRuleAnswersItsNewValue() {
        BurningEventData view = shipped.with(RunOverrides.of(Map.of("hyper.bonus_levels", "2"), Map.of(), null));
        assertEquals("2", view.rule("hyper.bonus_levels"));
        assertEquals("4", shipped.rule("hyper.bonus_levels"));
        assertEquals(shipped.rule("hyper.max_level"), view.rule("hyper.max_level"));
    }

    @Test
    public void noOverridesIsTheShippedProfileItself() {
        assertSame(shipped, shipped.with(RunOverrides.EMPTY));
    }

    @Test
    public void aViewKeepsRowsStatusesAndBlockers() {
        BurningEventData view = shipped.with(RunOverrides.of(Map.of("hyper.bonus_levels", "2"), Map.of(), null));
        assertEquals(shipped.rows(Table.REWARDS, Track.TERA_BLINK), view.rows(Table.REWARDS, Track.TERA_BLINK));
        assertEquals(shipped.claimableMilestones(Track.TERA_BLINK), view.claimableMilestones(Track.TERA_BLINK));
        assertEquals(shipped.available(Track.TERA_BLINK), view.available(Track.TERA_BLINK));
    }

    @Test
    public void stepRewardsOfHyperAndBeyondAreTheGamesOwnSoNothingIsWithheld() {
        for (Track track : new Track[]{Track.HYPER_MAX, Track.BEYOND}) {
            assertFalse(shipped.summary(track), shipped.summary(track).contains("Withheld"));
        }
    }
}
