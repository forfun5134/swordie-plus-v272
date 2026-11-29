package net.swordie.ms.client.character.challenger;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/**
 * The window's CLEAR badge reads quest-ex 600551 with {@code s<row index> = 1}, not the mission's own quest (GMS
 * sends {@code s0=1;s1=1;s2=1;s18=1} beside the completed quest; UI.wz binds the tab's {@code seasonMissionClearQR}
 * to 600551). The index is the row's place among the seasonal missions, so it must stay in step with the mission
 * table's order.
 */
public class ChallengerSeasonalClearTest {

    private static ChallengerMissions.Mission seasonal(int quest) {
        return ChallengerMissions.missions().stream()
                .filter(m -> m.kind() == ChallengerMissions.Kind.SEASONAL && m.quest() == quest)
                .findFirst().orElseThrow(() -> new AssertionError("no seasonal mission " + quest));
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(1, 7, "SeasonalClear", 260);
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    @Test
    public void theRowIndexIsThePositionAmongSeasonalMissions() {
        // the three ability rows, then the boost-node row GMS marks s18
        assertEquals(0, ChallengerMissions.seasonalIndex(seasonal(506014)));
        assertEquals(1, ChallengerMissions.seasonalIndex(seasonal(506015)));
        assertEquals(2, ChallengerMissions.seasonalIndex(seasonal(506016)));
        assertEquals(18, ChallengerMissions.seasonalIndex(seasonal(506032)));
        assertEquals(33, ChallengerMissions.seasonalIndex(seasonal(506047)));
    }

    @Test
    public void aCompletedSeasonalMissionSetsItsClearKey() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = player();
        chr.getQuestManager().addQuest(new Quest(506032, QuestStatus.Completed));

        ChallengerMissions.syncSeasonalDone(chr);

        assertEquals("1", chr.getScriptManager().getQRValue(ChallengerMissions.SEASONAL_CLEAR_RECORD, "s18"));
        assertNull("a mission that is not completed gets no CLEAR key",
                chr.getScriptManager().getQRValue(ChallengerMissions.SEASONAL_CLEAR_RECORD, "s19"));
    }
}
