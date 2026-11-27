package net.swordie.ms.handlers;

import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.packet.Login;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.Map;
import static org.junit.Assert.*;

public class HeroicWorldPacketTest {
    @Rule public StandInDatabase database = new StandInDatabase();
    // the world select result's login clock reads the account's world (Bera)
    @Before public void bera() { FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of()); }
    @After public void restore() { FeatureOverrides.clear(); }

    private World world(WorldType type) {
        return new World(type == WorldType.Reboot ? WorldId.Kronos : WorldId.Bera, "test", 0, "", 100, 100, 0, 0, false, type);
    }

    private void checkCharacterLogin(WorldType type, int expectedType) {
        var data = ByteBuffer.wrap(Login.selectCharacterResult(
                LoginType.Success, (byte) 0, 28585, 88152, world(type)).getData()).order(ByteOrder.LITTLE_ENDIAN);
        data.getShort(); // opcode
        assertEquals(0, data.get()); // success
        assertEquals(0, data.getShort()); // empty message
        assertEquals(0, data.get()); // error code
        data.getInt(); // IP
        data.getShort(); // channel port
        assertEquals(88152, data.getInt());
        // v271 1439cb78d -> 1439cc102 -> 1410a9a90: this replaces the quest world's type.
        assertEquals(expectedType, data.getInt());
        assertEquals(expectedType, data.getInt()); // special-server type: the client's Heroic UI needs 2 (reboot)
        assertEquals(expectedType, data.getInt()); // the second rule table's section, as GMS sends it
    }

    private void checkWorldLogin(WorldType type, int expectedType) {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        var data = ByteBuffer.wrap(Login.selectWorldResult(new User("worldSelect"), new Account(null, 1), (byte) 0,
                world(type), 1, false, records).getData()).order(ByteOrder.LITTLE_ENDIAN);
        data.getShort();
        assertEquals(0, data.get());
        assertEquals(0, data.getShort());
        assertEquals(0, data.get());
        data.getLong(); // login clock
        assertEquals(type == WorldType.Reboot ? 45 : 1, data.getInt()); // native world identity
        assertEquals(0, data.getInt()); // channel
        // v271 1439c7028 -> 1439c7056 uses the same native world-type setter.
        assertEquals(expectedType, data.getInt());
        assertEquals(expectedType, data.getInt()); // special-server type: the client's Heroic UI needs 2 (reboot)
        assertEquals(expectedType, data.getInt()); // the second rule table's section, as GMS sends it
    }

    @Test public void heroicCharacterLoginRetainsHeroicQuestEligibility() { checkCharacterLogin(WorldType.Reboot, 2); }
    @Test public void interactiveCharacterLoginRetainsInteractiveQuestEligibility() { checkCharacterLogin(WorldType.Normal, 1); }
    @Test public void heroicWorldLoginSetsHeroicQuestEligibility() { checkWorldLogin(WorldType.Reboot, 2); }
    @Test public void interactiveWorldLoginSetsInteractiveQuestEligibility() { checkWorldLogin(WorldType.Normal, 1); }

    /** The list end up to the world -> group entries, which the returned buffer is positioned at. */
    private ByteBuffer listEnd(byte[] packet, int worldId) {
        ByteBuffer data = ByteBuffer.wrap(packet).order(ByteOrder.LITTLE_ENDIAN);
        data.getShort(); // opcode
        assertEquals(-1, data.get());
        assertEquals(0, data.get()); assertEquals(0, data.get()); assertEquals(1, data.get());
        assertEquals(-1, data.getInt()); assertEquals(-1, data.getInt()); assertEquals(-1, data.getInt());
        assertEquals(worldId, data.getInt()); assertEquals(0, data.getInt()); assertEquals(0, data.getInt());
        assertEquals(0, data.get()); // favourite
        assertEquals(1, data.get()); assertEquals(0, data.getInt()); assertEquals(0, data.get());
        assertEquals(worldId, data.getInt()); assertEquals(0, data.getInt()); assertEquals(0, data.getInt());
        return data;
    }

    private void tail(ByteBuffer data, int worldId, int group) {
        // the world list (count, world), the list state (count, world, 1), the groups (count, group, worlds)
        int[] tail = {1, worldId, 1, worldId, 1, 1, group, 1};
        for (int value : tail) assertEquals(value, data.getInt());
        assertFalse(data.hasRemaining());
    }

    private void check(WorldType type, int expectedGroup) {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        int worldId = type == WorldType.Reboot ? 45 : 1;
        ByteBuffer data = listEnd(Login.sendWorldInformationEnd(worldId, records, type).getData(), worldId);
        assertEquals(1, data.getInt()); // one world -> group entry
        // a lone world is filed under group 0: the client's one-world box has no room for a group title
        assertEquals(worldId, data.getInt()); assertEquals(0, data.getInt());
        tail(data, worldId, expectedGroup);
    }
    @Test public void loneHeroicWorldCountsUnderHeroicGroup() { check(WorldType.Reboot, 2); }
    @Test public void interactiveWorldRetainsItsPacketLayout() {
        check(WorldType.Normal, 1);
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        assertArrayEquals(Login.sendWorldInformationEnd(1, records).getData(),
                Login.sendWorldInformationEnd(1, records, WorldType.Normal).getData());
    }

    // v271 0x143a6d430 builds the world select rows from the second list, with a group heading where the group changes
    // GMS lists Heroic first, then Interactive, then Seasonal (Quanah), whatever order the server runs them in
    @Test public void everyWorldIsListedUnderItsGroup() {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        var worlds = List.of(world(WorldType.Normal), world(WorldType.Reboot));
        ByteBuffer data = listEnd(Login.sendWorldInformationEnd(1, records, worlds).getData(), 1);
        int[] rest = {
                2, 45, 2, 1, 1, // world -> group
                2, 45, 1, // the listed worlds, Heroic first
                2, 45, 1, 1, 1, // world -> list state
                2, 2, 1, 1, 1}; // group -> its world count
        for (int value : rest) assertEquals(value, data.getInt());
        assertFalse(data.hasRemaining());
    }

    @Test public void seasonalWorldComesAfterHeroicAndInteractive() {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        var quanah = new World(WorldId.Quanah, "test", 0, "", 100, 100, 0, 0, false, WorldType.Reboot);
        var worlds = List.of(quanah, world(WorldType.Normal), world(WorldType.Reboot));
        ByteBuffer data = listEnd(Login.sendWorldInformationEnd(1, records, worlds, id -> id == 40).getData(), 1);
        int[] rest = {
                3, 45, 2, 1, 1, 40, 4, // world -> group
                3, 45, 1, 40, // the listed worlds: Heroic, Interactive, Seasonal
                2, 45, 1, 1, 1, // world -> list state (no event worlds)
                3, 2, 1, 1, 1, 4, 1}; // group -> its world count
        for (int value : rest) assertEquals(value, data.getInt());
        assertFalse(data.hasRemaining());
    }

    @Test public void loneWorldListEndHasNoGroupTitle() {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        var packet = Login.sendWorldInformationEnd(1, records, List.of(world(WorldType.Normal)));
        assertEquals(OutHeader.WORLD_INFORMATION.getValue(), packet.getHeader());
        ByteBuffer data = listEnd(packet.getData(), 1);
        int[] rest = {1, 1, 0, 1, 1, 1, 1, 1, 1, 1, 1};
        for (int value : rest) assertEquals(value, data.getInt());
        assertFalse(data.hasRemaining());
    }

    @Test public void oneWorldListKeepsItsBytes() {
        var records = new QuickStart.Records(QuickStart.Entry.NONE, QuickStart.Entry.NONE);
        assertArrayEquals(Login.sendWorldInformationEnd(45, records, WorldType.Reboot).getData(),
                Login.sendWorldInformationEnd(45, records, List.of(world(WorldType.Reboot))).getData());
    }
}
