package net.swordie.ms.client.character.achievement;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.db.BackgroundWrites;
import net.swordie.ms.connection.db.DatabaseManager;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** An account's progress stays in memory while it plays and is dropped, then loaded again, once it is offline. */
public class MapleAchievementsLogoutTest {

    private static final int ACHIEVEMENT = 999_999_201;
    private static final int ACCOUNT = 999_999_202;
    private static final byte WHOLE = -1;
    private static final byte DONE = 2;

    private static Char character() {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getAccount().getId()).thenReturn(ACCOUNT);
        return chr;
    }

    @Test
    public void progressIsDroppedWhenTheAccountIsOfflineAndReloadedAtTheNextLogin() throws Exception {
        AtomicInteger loads = new AtomicInteger();
        Char chr = character();
        try (MockedStatic<DatabaseManager> db = mockStatic(DatabaseManager.class, inv -> {
            if (inv.getMethod().getName().equals("queryRows")) {
                loads.incrementAndGet();
                return List.of(Map.<String, Object>of("i", ACHIEVEMENT, "m", (int) WHOLE, "s", (int) DONE,
                        "v", 0L, "t", 0L));
            }
            return null;
        })) {
            assertTrue(MapleAchievements.isComplete(chr, ACHIEVEMENT));
            assertTrue(MapleAchievements.isComplete(chr, ACHIEVEMENT));
            assertEquals(1, loads.get());

            MapleAchievements.evictWhenOffline(ACCOUNT, () -> true);
            assertTrue(BackgroundWrites.flush(5, TimeUnit.SECONDS));
            assertTrue(MapleAchievements.isComplete(chr, ACHIEVEMENT));
            assertEquals("still playing: kept", 1, loads.get());

            MapleAchievements.evictWhenOffline(ACCOUNT, () -> false);
            assertTrue(BackgroundWrites.flush(5, TimeUnit.SECONDS));
            assertTrue(MapleAchievements.isComplete(chr, ACHIEVEMENT));
            assertEquals("offline: dropped and reloaded", 2, loads.get());

            MapleAchievements.evictWhenOffline(ACCOUNT, () -> false);
            assertTrue(BackgroundWrites.flush(5, TimeUnit.SECONDS));
        }
    }
}
