package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/**
 * The Legion Raid's dragon is the account's: a second character doing the Legion introduction (or logging in for the
 * first time on an account that has its Legion) keeps the dragon, its HP and shield and the raid timer.
 */
public class UnionRaidIntroductionTest {

    private static final int BOSS = 9833103;
    private static final long SHIELD = 12_345L;
    private static final long HP = 67_890L;
    private static final long LAST_TIME = 1_700_000_000_000L;

    private final Map<Integer, QuestInfo> oldInfos = new HashMap<>();

    /** initUnion's records and the quest alert record, as Quest.wz entries with no requirements or rewards. */
    @Before
    public void questInfos() {
        for (int id : List.of(QuestConstants.UNION_START_QUEST, QuestConstants.UNION_QUEST, QuestConstants.UNION_RANK,
                QuestConstants.UNION_PRESET, QuestConstants.QUEST_ALERT)) {
            QuestInfo info = new QuestInfo();
            info.setQuestID(id);
            oldInfos.put(id, QuestData.getBaseQuests().put(id, info));
        }
    }

    @After
    public void restoreQuestInfos() {
        oldInfos.forEach((id, old) -> {
            if (old == null) {
                QuestData.getBaseQuests().remove(id);
            } else {
                QuestData.getBaseQuests().put(id, old);
            }
        });
    }

    @Test
    public void aSecondCharactersIntroductionKeepsTheAccountsDragon() {
        UnionRaid raid = new UnionRaid();
        raid.setCurrentBoss(BOSS);
        raid.setCurShield(SHIELD);
        raid.setCurHp(HP);
        raid.setLastTime(LAST_TIME);

        character(raid).getQuestManager().initUnion();

        assertEquals(BOSS, raid.getCurrentBoss());
        assertEquals(SHIELD, raid.getCurShield());
        assertEquals(HP, raid.getCurHp());
        assertEquals(LAST_TIME, raid.getLastTime());
    }

    @Test
    public void theFirstIntroductionPicksTheDragon() {
        UnionRaid raid = new UnionRaid();

        character(raid).getQuestManager().initUnion();

        assertTrue(UnionRaid.bosses.contains(raid.getCurrentBoss()));
        assertNotEquals(0L, raid.getCurHp());
        assertNotEquals(0L, raid.getLastTime());
    }

    private static Char character(UnionRaid raid) {
        Char chr = spy(MockUtil.createChar());
        chr.setQuestManager(new QuestManager(chr));
        doReturn(new Union()).when(chr).getUnion();
        doReturn(raid).when(chr).getUnionRaid();
        doReturn(mock(Account.class)).when(chr).getAccount();
        doNothing().when(chr).write(any(OutPacket.class));
        return chr;
    }
}
