package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Before;
import org.junit.Test;

import java.sql.SQLException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

import static net.swordie.ms.client.character.ArcaneRewards.Result.INELIGIBLE;
import static net.swordie.ms.client.character.ArcaneRewards.Result.RETRY;
import static org.junit.Assert.assertEquals;

/** A refused clear is INELIGIBLE and never opens the database; only a failed save is RETRY. */
public class ArcaneCompletionSaveTest {
    @Rule public StandInDatabase database = new StandInDatabase();
    private static final int MIDNIGHT_CHASER = 34341, LACHELEIN_DECISIVE_BATTLE = 34331;
    private static final int SPIRIT_SAVIOR = 16214, ARCANA_HARMONY_OF_THE_FOREST = 34478;
    private final AtomicInteger opened = new AtomicInteger();
    private final EconomicTransaction down = new EconomicTransaction(() -> {
        opened.incrementAndGet();
        throw new SQLException("Database unreachable");
    });

    @Before
    public void open() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.ARCANE_WEEKLY_MINIGAMES, true));
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private Char player(int level, int... completed) {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setUserId(301);
        chr.getAvatarData().getCharacterStat().setLevel(level);
        for (int q : completed) {
            chr.getQuestManager().getQuests().put(q, new Quest(q, QuestStatus.Completed));
        }
        return chr;
    }

    private ArcaneRewards.Result save(Char chr, int content) {
        return ArcaneRewards.recordCompletion(chr, content, UUID.randomUUID(), ResetClock.millis(), down);
    }

    @Test
    public void aClearWithoutTheRegionsStoryQuestIsRefusedNotRetried() {
        assertEquals(INELIGIBLE, save(player(250), MIDNIGHT_CHASER));
        assertEquals(0, opened.get());
    }

    @Test
    public void aClearBelowTheContentsLevelIsRefusedNotRetried() {
        assertEquals(INELIGIBLE, save(player(140, ARCANA_HARMONY_OF_THE_FOREST), SPIRIT_SAVIOR));
        assertEquals(0, opened.get());
    }

    @Test
    public void aClosedMinigameIsRefusedNotRetried() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.ARCANE_WEEKLY_MINIGAMES, false));
        assertEquals(INELIGIBLE, save(player(250, LACHELEIN_DECISIVE_BATTLE), MIDNIGHT_CHASER));
        assertEquals(0, opened.get());
    }

    @Test
    public void anEligibleClearTheDatabaseCannotTakeIsRetried() {
        assertEquals(RETRY, save(player(250, LACHELEIN_DECISIVE_BATTLE), MIDNIGHT_CHASER));
        assertEquals(1, opened.get());
    }
}
