package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class ChallengerSeasonalClearTest {

    private static ChallengerMissions.Mission seasonal(int quest) {
        return ChallengerMissions.missions().stream()
                .filter(m -> m.kind() == ChallengerMissions.Kind.SEASONAL && m.quest() == quest)
                .findFirst().orElseThrow(() -> new AssertionError("no seasonal mission " + quest));
    }

    private static Char player() {
        Char chr = MockUtil.createPlayer(1, 7, "SeasonalClear", 260);
        QuestManager qm = new QuestManager(chr);
        chr.setQuestManager(qm);
        qm.getQuests().put(ChallengerMissions.SEASONAL_CLEAR_RECORD,
                new Quest(ChallengerMissions.SEASONAL_CLEAR_RECORD, QuestStatus.NotStarted));
        return chr;
    }

    @Test
    public void theRowIsThePlaceAmongTheSeasonalMissions() {
        assertEquals(0, ChallengerMissions.seasonalIndex(seasonal(506014)));
        assertEquals(2, ChallengerMissions.seasonalIndex(seasonal(506016)));
        assertEquals(18, ChallengerMissions.seasonalIndex(seasonal(506032)));
        assertEquals(33, ChallengerMissions.seasonalIndex(seasonal(506047)));
    }

    @Test
    public void aCompletedSeasonalMissionSetsItsClearKey() {
        Char chr = player();
        chr.getQuestManager().getQuests().put(506032, new Quest(506032, QuestStatus.Completed));

        ChallengerMissions.syncSeasonalDone(chr);

        assertEquals("1", ChallengerMissions.recordValue(chr, ChallengerMissions.SEASONAL_CLEAR_RECORD, "s18"));
        String other = ChallengerMissions.recordValue(chr, ChallengerMissions.SEASONAL_CLEAR_RECORD, "s19");
        assertTrue(other == null || other.isEmpty());
    }
}
