package net.swordie.ms.world;

import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.Assert.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Buffed channels: the shared rates decide when, from which channel, how many and how strong; each world's own
 * channels bound that range. The expected texts are the ones the server gave a world with that many channels.
 */
public class BuffedChannelsWorldTest {
    private static final int FIRST = 2;
    private static final int COUNT = 3;
    private static final int CASES = 200;
    private static final int THREADS = 8;

    private final Map<String, Object> previous = new LinkedHashMap<>();
    private World twoChannelWorld;
    private World fiveChannelWorld;

    @Before
    public void sharedSettings() throws ReflectiveOperationException {
        // as the rates table gives them, and not read again during the case
        share("mode", BuffedChannels.ALWAYS);
        share("first", FIRST);
        share("count", COUNT);
        share("readAt", Long.MAX_VALUE);
        twoChannelWorld = world(WorldId.Bera, 2);
        fiveChannelWorld = world(WorldId.Kronos, 5);
    }

    @After
    public void restore() throws ReflectiveOperationException {
        for (Map.Entry<String, Object> e : previous.entrySet()) {
            field(e.getKey()).set(null, e.getValue());
        }
    }

    private void share(String name, Object value) throws ReflectiveOperationException {
        Field field = field(name);
        previous.putIfAbsent(name, field.get(null));
        field.set(null, value);
    }

    private static Field field(String name) throws NoSuchFieldException {
        Field field = BuffedChannels.class.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private static World world(WorldId id, int channels) {
        World world = mock(World.class);
        List<Channel> list = new ArrayList<>();
        for (int channel = 1; channel <= channels; channel++) {
            list.add(new Channel(id, channel));
        }
        when(world.getWorldId()).thenReturn(id);
        when(world.getChannels()).thenReturn(list);
        return world;
    }

    @Test
    public void eachWorldBoundsTheSharedRangeByItsOwnChannels() {
        assertEquals(List.of(2), BuffedChannels.getChannelIds(twoChannelWorld));
        assertEquals(List.of(2, 3, 4), BuffedChannels.getChannelIds(fiveChannelWorld));

        assertEquals(2, BuffedChannels.channelCount(twoChannelWorld));
        assertEquals(5, BuffedChannels.channelCount(fiveChannelWorld));
        assertEquals(FIRST, BuffedChannels.getFirst(twoChannelWorld));
        assertEquals(FIRST, BuffedChannels.getFirst(fiveChannelWorld));
        assertEquals(1, BuffedChannels.getCount(twoChannelWorld));
        assertEquals(COUNT, BuffedChannels.getCount(fiveChannelWorld));
        assertFalse(BuffedChannels.isBuffed(twoChannelWorld, 1));
        assertTrue(BuffedChannels.isBuffed(twoChannelWorld, 2));
        assertFalse("channel 3 isn't in that world's range", BuffedChannels.isBuffed(twoChannelWorld, 3));
        assertTrue(BuffedChannels.isBuffed(fiveChannelWorld, 4));
        assertFalse(BuffedChannels.isBuffed(fiveChannelWorld, 5));
        assertEquals("Channel 2", BuffedChannels.channelsText(twoChannelWorld));
        assertEquals("Channels 2, 3 and 4", BuffedChannels.channelsText(fiveChannelWorld));
        assertEquals("Buff on: 2x monster HP and EXP, ch. 2", BuffedChannels.worldNotice(twoChannelWorld));
        assertEquals("Buff on: 2x monster HP and EXP, ch. 2-5", BuffedChannels.worldNotice(fiveChannelWorld));
    }

    @Test
    public void aWorldWithOneChannelIsBuffedEverywhere() {
        World oneChannelWorld = world(WorldId.Aurora, 1);

        assertEquals(List.of(1), BuffedChannels.getChannelIds(oneChannelWorld));
        assertEquals("Every channel", BuffedChannels.channelsText(oneChannelWorld));
        assertEquals("Buff on: 2x monster HP and EXP, ", BuffedChannels.worldNotice(oneChannelWorld));
        assertEquals(List.of(2, 3, 4), BuffedChannels.getChannelIds(fiveChannelWorld));
    }

    @Test
    public void alternatingAndConcurrentCallsKeepEachWorldsChannels() throws Exception {
        List<Integer> two = BuffedChannels.getChannelIds(twoChannelWorld);
        List<Integer> five = BuffedChannels.getChannelIds(fiveChannelWorld);
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            List<Future<Boolean>> results = new ArrayList<>();
            for (int i = 0; i < CASES; i++) {
                boolean inTwo = i % 2 == 0;
                results.add(pool.submit(() -> inTwo
                        ? BuffedChannels.getChannelIds(twoChannelWorld).equals(two)
                        && "Channel 2".equals(BuffedChannels.channelsText(twoChannelWorld))
                        : BuffedChannels.getChannelIds(fiveChannelWorld).equals(five)
                        && "Channels 2, 3 and 4".equals(BuffedChannels.channelsText(fiveChannelWorld))));
            }
            for (Future<Boolean> result : results) {
                assertTrue(result.get());
            }
        } finally {
            pool.shutdownNow();
        }
        assertEquals(two, BuffedChannels.getChannelIds(twoChannelWorld));
        assertEquals(five, BuffedChannels.getChannelIds(fiveChannelWorld));
    }

    @Test
    public void theTimeAndStrengthStayShared() throws ReflectiveOperationException {
        assertTrue(BuffedChannels.isActive());
        assertEquals("2x monster HP and EXP", BuffedChannels.effectText());

        share("mode", BuffedChannels.OFF);

        assertFalse(BuffedChannels.isBuffed(twoChannelWorld, 2));
        assertFalse(BuffedChannels.isBuffed(fiveChannelWorld, 3));
        assertEquals("", BuffedChannels.worldNotice(twoChannelWorld));
        assertEquals("", BuffedChannels.worldNotice(fiveChannelWorld));
        assertEquals("the range is still each world's own", List.of(2, 3, 4),
                BuffedChannels.getChannelIds(fiveChannelWorld));
    }

    @Test
    public void noWorldIsNeverAnotherWorld() {
        assertThrows(IllegalArgumentException.class, () -> BuffedChannels.channelCount(null));
        assertThrows(IllegalArgumentException.class, () -> BuffedChannels.getChannelIds(null));
        assertThrows(IllegalArgumentException.class, () -> BuffedChannels.isBuffed(null, FIRST));
        assertThrows(IllegalArgumentException.class, () -> BuffedChannels.worldNotice(null));
    }
}
