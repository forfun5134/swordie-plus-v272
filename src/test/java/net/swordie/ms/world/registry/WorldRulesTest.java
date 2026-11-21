package net.swordie.ms.world.registry;

import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.registry.WorldRefusal.Reason;
import net.swordie.ms.world.registry.WorldRules.Shown;
import org.junit.Test;
import org.junit.function.ThrowingRunnable;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.world.registry.WorldRules.checkChannels;
import static net.swordie.ms.world.registry.WorldRules.deletable;
import static net.swordie.ms.world.registry.WorldRules.nameEditable;
import static net.swordie.ms.world.registry.WorldRules.ports;
import static net.swordie.ms.world.registry.WorldRules.shown;
import static net.swordie.ms.world.registry.WorldRules.typeEditable;
import static org.junit.Assert.*;

/** One assertion per cell of the design's state and Rules tables, and the names the client shows. */
public class WorldRulesTest {

    private static final int SOLIS = WorldId.Euboot.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();

    @Test
    public void statesAndRules() throws Exception {
        WorldRecord draft = record(SOLIS).build();
        WorldRecord liveEmpty = record(SOLIS).open().opened().build();
        WorldRecord livePlayed = record(SOLIS).open().opened().hadCharacter().build();
        WorldRecord closedPlayed = record(SOLIS).opened().hadCharacter().build();
        WorldRecord closedEmpty = record(SOLIS).opened().build();
        assertEquals(Shown.NOT_LAUNCHED, shown(draft, false));
        assertEquals(Shown.OPENS_AT_RESTART, shown(record(SOLIS).open().build(), false));
        assertEquals(Shown.LIVE, shown(liveEmpty, true));
        assertEquals(Shown.CLOSES_AT_RESTART, shown(record(SOLIS).opened().build(), true));
        assertEquals(Shown.CLOSED, shown(closedPlayed, false));
        assertTrue(nameEditable(draft));
        assertFalse(nameEditable(liveEmpty));
        assertFalse(nameEditable(closedEmpty));
        assertTrue(typeEditable(draft));
        assertTrue(typeEditable(liveEmpty));
        assertFalse(typeEditable(livePlayed));
        assertTrue(typeEditable(closedEmpty));
        assertFalse(typeEditable(closedPlayed));
        assertTrue(typeEditable(record(WorldId.Broa.getVal()).opened().hadCharacter().typeUnverified().build()));
        assertTrue(deletable(draft, false));
        assertTrue(deletable(closedEmpty, false));
        assertFalse(deletable(liveEmpty, true));
        assertFalse(deletable(closedPlayed, false));
        assertEquals(List.of(13085, 13086), ports(8484, SOLIS, 2));
        assertRefused(Reason.CHANNELS_OUT_OF_RANGE, () -> checkChannels(SOLIS, 0, 8484, Set.of()));
        assertRefused(Reason.CHANNELS_OUT_OF_RANGE, () -> checkChannels(SOLIS, 21, 8484, Set.of()));
        assertRefused(Reason.PORT_PROBLEM, () -> checkChannels(SOLIS, 2, 8484, Set.of(13086)));
        assertRefused(Reason.PORT_PROBLEM, () -> checkChannels(100, 2, 60000, Set.of()));
        checkChannels(SOLIS, WorldRules.MAX_CHANNELS, 8484, Set.of(8484, 8483, 3000));
    }

    @Test
    public void refusalsSayWhat() {
        WorldRefusal tooMany = refusal(() -> checkChannels(SOLIS, 21, 8484, Set.of()));
        assertEquals(Map.of("channels", 21, "min", 1, "max", WorldRules.MAX_CHANNELS), tooMany.details());
        WorldRefusal taken = refusal(() -> checkChannels(SOLIS, 2, 8484, Set.of(13086)));
        assertEquals(13086, taken.details().get("port"));
    }

    @Test
    public void offeredNamesAreTheOnesTheClientShows() {
        assertEquals(List.of(WorldId.Bera, WorldId.Scania2, WorldId.LunaEU, WorldId.Quanah, WorldId.Kronos,
                WorldId.Euboot, WorldId.Burning, WorldId.ArcaneKR, WorldId.Challenger, WorldId.Hyperion),
                WorldNames.offered());
        assertEquals("Scania", WorldNames.label(WorldId.Scania2.getVal()));
        assertEquals("Hyperion", WorldNames.label(WorldId.Hyperion.getVal()));
        assertEquals("Luna", WorldNames.label(WorldId.LunaEU.getVal()));
        assertEquals("Quanah", WorldNames.label(WorldId.Quanah.getVal()));
        assertEquals("Solis", WorldNames.label(SOLIS));
        assertEquals("Challenger-Interactive", WorldNames.label(WorldId.Burning.getVal()));
        assertEquals("Yeti x Pink Bean", WorldNames.label(WorldId.ArcaneKR.getVal()));
        assertEquals("Challenger-Heroic", WorldNames.label(WorldId.Challenger.getVal()));
        assertNull("same label as 48", WorldNames.label(WorldId.BurningEU.getVal()));
        assertNull(WorldNames.label(AURORA));
        assertNull(WorldNames.label(WorldId.Scania.getVal()));
    }

    /** GMS v272 WORLD_INFORMATION names (2226 Login 22:26:51.691): 40 Quanah, 48 Burning, 52 Challenger. */
    @Test
    public void newWorldsGetTheNamesGmsSends() {
        assertEquals("Quanah", WorldNames.serverName(WorldId.Quanah.getVal()));
        assertEquals("Burning", WorldNames.serverName(WorldId.Burning.getVal()));
        assertEquals("Challenger", WorldNames.serverName(WorldId.Challenger.getVal()));
        assertEquals("Solis", WorldNames.serverName(SOLIS));
        assertNull(WorldNames.serverName(AURORA));
    }

    @Test
    public void availableLeavesOutEveryRecordThatIsntDeleted() {
        List<WorldRecord> records = List.of(record(WorldId.Bera.getVal()).open().opened().build(),
                record(WorldId.Kronos.getVal()).opened().hadCharacter().build(),
                record(SOLIS).deleted().build(),
                record(AURORA).build());
        assertEquals(List.of(WorldId.Scania2, WorldId.LunaEU, WorldId.Quanah, WorldId.Euboot, WorldId.Burning,
                WorldId.ArcaneKR, WorldId.Challenger, WorldId.Hyperion), WorldNames.available(records));
    }

    private static void assertRefused(Reason reason, ThrowingRunnable call) {
        assertEquals(reason, refusal(call).reason());
    }

    private static WorldRefusal refusal(ThrowingRunnable call) {
        return assertThrows(WorldRefusal.class, call);
    }

    private static Builder record(int worldId) {
        return new Builder(worldId);
    }

    private static final class Builder {
        private final int worldId;
        private boolean open;
        private Instant firstOpenedAt;
        private boolean hadCharacter;
        private boolean typeUnverified;
        private boolean deleted;

        private Builder(int worldId) {
            this.worldId = worldId;
        }

        Builder open() {
            open = true;
            return this;
        }

        Builder opened() {
            firstOpenedAt = Instant.EPOCH;
            return this;
        }

        Builder hadCharacter() {
            hadCharacter = true;
            return this;
        }

        Builder typeUnverified() {
            typeUnverified = true;
            return this;
        }

        Builder deleted() {
            deleted = true;
            return this;
        }

        WorldRecord build() {
            return new WorldRecord(worldId, "World " + worldId, WorldType.Normal, 2, open, firstOpenedAt, hadCharacter,
                    null, typeUnverified, deleted, 0);
        }
    }
}
