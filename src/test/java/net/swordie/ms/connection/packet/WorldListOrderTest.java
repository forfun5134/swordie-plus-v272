package net.swordie.ms.connection.packet;

import net.swordie.ms.client.QuickStart;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class WorldListOrderTest {
    private static final int HEROIC = 2;
    private static final int INTERACTIVE = 1;
    private static final int SEASONAL = 4;
    private static final QuickStart.Records NO_RECORDS = QuickStart.Records.NONE;

    @Rule public StandInDatabase database = new StandInDatabase();
    @After public void restore() { FeatureOverrides.clear(); }

    private static Map<Integer, Integer> groups() {
        Map<Integer, Integer> groups = new LinkedHashMap<>();
        for (int id : new int[]{1, 19, 30, 48}) groups.put(id, INTERACTIVE);
        for (int id : new int[]{70, 52, 45}) groups.put(id, HEROIC);
        groups.put(40, SEASONAL);
        return groups;
    }

    private static List<Integer> order(Map<Integer, Integer> positions) {
        return new ArrayList<>(Login.listOrder(groups(), positions).keySet());
    }

    @Test public void withoutPositionsTheListIsGmsOrder() {
        assertEquals(List.of(45, 70, 52, 19, 1, 48, 30, 40), order(Map.of()));
    }

    @Test public void numberedWorldsComeFirstAndEachGroupStaysUnderOneHeading() {
        assertEquals(List.of(19, 1, 48, 30, 45, 70, 52, 40), order(Map.of(19, 1, 45, 2, 1, 3)));
        assertEquals(List.of(40, 52, 45, 70, 19, 1, 48, 30), order(Map.of(40, 1, 52, 2)));
    }

    @Test public void aSharedNumberKeepsGmsOrder() {
        assertEquals(List.of(45, 70, 52, 19, 1, 48, 30, 40), order(Map.of(1, 5, 19, 5, 45, 5)));
    }

    private static World world(WorldId id, WorldType type) {
        return new World(id, id.name(), 0, "", 100, 100, 0, 0, false, type);
    }

    private static int[] tables(byte[] packet) {
        ByteBuffer data = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN);
        // opcode, list terminator, three flags, the default and Quick Start records, the last-played record
        data.position(Short.BYTES + 4 + 3 * Integer.BYTES + 3 * Integer.BYTES + 1 + 1 + Integer.BYTES + 1
                + 3 * Integer.BYTES);
        int[] rest = new int[data.remaining() / Integer.BYTES];
        for (int i = 0; i < rest.length; i++) rest[i] = data.getInt();
        assertEquals(0, data.remaining());
        return rest;
    }

    @Test public void theSettingOrdersTheListAndTheTablesStayById() {
        var worlds = List.of(world(WorldId.Kronos, WorldType.Reboot), world(WorldId.Bera, WorldType.Normal));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.WORLD_LIST_POSITION, 1));
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        int[] expected = {
                2, 1, 1, 45, 2, // world -> group, by id
                2, 1, 45, // the listed worlds, Bera first
                2, 1, 1, 45, 1, // world -> list state, by id
                2, 1, 1, 2, 1}; // group -> its world count, in list order
        assertArrayEquals(expected, tables(Login.sendWorldInformationEnd(1, NO_RECORDS, worlds).getData()));
    }

    @Test public void aOneWorldListCountsItsWorldUnderTheGroupItSends() {
        var worlds = List.of(world(WorldId.Kronos, WorldType.Reboot));
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        int[] expected = {
                1, 45, 0, // world -> group: one world draws no group title
                1, 45, // the listed worlds
                1, 45, 1, // world -> list state
                1, 0, 1}; // group -> its world count, under the same group 0
        assertArrayEquals(expected, tables(Login.sendWorldInformationEnd(45, NO_RECORDS, worlds).getData()));
    }

    @Test public void unsetPositionsSendTheSameBytesAsGmsOrder() {
        var worlds = List.of(world(WorldId.Bera, WorldType.Normal), world(WorldId.Kronos, WorldType.Reboot),
                world(WorldId.Quanah, WorldType.Reboot));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        FeatureOverrides.setWorld(WorldId.Quanah.getVal(), Map.of());
        assertArrayEquals(Login.sendWorldInformationEnd(1, NO_RECORDS, worlds, id -> id == 40, id -> 0).getData(),
                Login.sendWorldInformationEnd(1, NO_RECORDS, worlds, id -> id == 40).getData());
    }
}
