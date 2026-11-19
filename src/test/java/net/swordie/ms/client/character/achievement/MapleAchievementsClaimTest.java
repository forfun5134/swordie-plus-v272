package net.swordie.ms.client.character.achievement;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.db.BackgroundWrites;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import org.junit.After;
import org.junit.Test;
import org.mockito.Mockito;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A claimed reward's row is written before the reward, on the claiming thread, so a failed write gives nothing. */
public class MapleAchievementsClaimTest {

    private static final int ACHIEVEMENT = 999_999_001;
    private static final int REWARD = 2_000_000;
    private static final byte WHOLE = -1;
    private static final byte CLAIMED = -2;
    private static final byte DONE = 2;
    private static final int FAILING_ACCOUNT = 999_999_101;
    private static final int WORKING_ACCOUNT = 999_999_102;

    private final List<Object[]> writes = new CopyOnWriteArrayList<>();

    private static Char completed(int accountId) {
        MapleAchievements.Info info = new MapleAchievements.Info();
        info.id = ACHIEVEMENT;
        info.rewards.add(REWARD);
        MapleAchievements.infos.put(ACHIEVEMENT, info);
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getAccount().getId()).thenReturn(accountId);
        when(chr.canHold(anyInt(), anyInt())).thenReturn(true);
        return chr;
    }

    private MockedStatic<DatabaseManager> database(boolean writeFails) {
        return mockStatic(DatabaseManager.class, inv -> switch (inv.getMethod().getName()) {
            case "queryRows" -> List.of(Map.<String, Object>of("i", ACHIEVEMENT, "m", (int) WHOLE, "s", (int) DONE,
                    "v", 0L, "t", 0L));
            case "executeQuery" -> {
                writes.add(inv.getRawArguments());
                if (writeFails) {
                    throw new DatabaseException("write refused");
                }
                yield 1L;
            }
            default -> Mockito.RETURNS_DEFAULTS.answer(inv);
        });
    }

    @After
    public void forget() {
        MapleAchievements.infos.remove(ACHIEVEMENT);
    }

    @Test
    public void aFailedClaimWriteThrowsBeforeTheReward() {
        Char chr = completed(FAILING_ACCOUNT);
        try (MockedStatic<DatabaseManager> db = database(true);
             MockedStatic<BackgroundWrites> background = mockStatic(BackgroundWrites.class)) {
            assertThrows(DatabaseException.class, () -> MapleAchievements.claim(chr, ACHIEVEMENT));
            background.verifyNoInteractions();
        }
        assertEquals(1, writes.size());
        Mockito.verifyNoInteractions(chr.getScriptManager());
    }

    @Test
    public void theClaimRowIsWrittenOnTheClaimingThreadThenTheRewardGiven() {
        Char chr = completed(WORKING_ACCOUNT);
        try (MockedStatic<DatabaseManager> db = database(false);
             MockedStatic<BackgroundWrites> background = mockStatic(BackgroundWrites.class)) {
            MapleAchievements.claim(chr, ACHIEVEMENT);
            background.verifyNoInteractions();
        }
        assertEquals(1, writes.size());
        Object[] row = (Object[]) writes.get(0)[1];
        assertEquals(List.of(WORKING_ACCOUNT, ACHIEVEMENT, (int) CLAIMED, (int) DONE), List.of(row).subList(0, 4));
        verify(chr.getScriptManager()).giveItem(REWARD, 1);
    }
}
