package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.LimboFieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.handlers.PatternHotfixHandler;
import net.swordie.ms.world.field.MapDynamicObjects;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

public class LimboFieldGoldenTest {

    private static final int CHAR_ID = 42;
    /** GMS's fall teleport is Normal's (End Bosses, 410009100): Specter B's one-platform hit, 1013 n002. */
    private static final int NORMAL = 0;
    private static final int ONE_PLATFORM_CATEGORY = 1013;
    private static final int ONE_PLATFORM_PATTERN = 2;

    @Test
    public void entry() {
        assertBytes("F108 00000000 00000000 00000000 E8030000", LimboFieldPacket.init(0, 0, 1000));
        assertBytes("D603 890AE64A 01000000 2A000000 00000000",
                LimboFieldPacket.erosionList(0x4AE60A89, Map.of(CHAR_ID, 0)));
    }

    @Test
    public void purificationEnergy() {
        assertBytes("F108 01000000 00000000 0F000000 00", LimboFieldPacket.energy(0, 15, false));
        assertBytes("F108 01000000 00000000 1E000000 00", LimboFieldPacket.energy(0, 30, false));
        assertBytes("F108 01000000 00000000 00000000 01", LimboFieldPacket.energy(0, 0, true));
        assertBytes("F108 02000000 84030000", LimboFieldPacket.risk(900));
    }

    @Test
    public void turnSwitch() {
        assertBytes("F108 04000000 01", LimboFieldPacket.turnSoon(true));
        assertBytes("F108 05000000 00", LimboFieldPacket.turn(false));
        assertBytes("F108 04000000 00", LimboFieldPacket.turnSoon(false));
        assertBytes("F108 05000000 01", LimboFieldPacket.turn(true));
        assertBytes("F108 02000000 E8030000", LimboFieldPacket.risk(1000));
        assertBytes("1401 1C00 4465737061697220626561727320646F776E2075706F6E20796F7521 A7010000 C4090000 01",
                WvsContext.weatherEffectNotice(WeatherEffNoticeType.Limbo, "Despair bears down upon you!", 2500));
        assertBytes("D603 4E53E94A 01000000 2A000000 7C030000",
                LimboFieldPacket.erosionList(0x4AE9534E, Map.of(CHAR_ID, 892)));
    }

    @Test
    public void phaseThreeTurnHasNoSideByte() {
        assertBytes("F108 04000000", LimboFieldPacket.turnSoon());
        assertBytes("F108 05000000 01000000", LimboFieldPacket.turn(1));
        assertBytes("F108 05000000 00000000", LimboFieldPacket.turn(0));
    }

    @Test
    public void platformsAtEntry() {
        List<MapDynamicObjects.DynamicObject> platforms = List.of(platform("limbo1_0", -927), platform("limbo1_1", -697),
                platform("limbo1_2", -467), platform("limbo1_3", -244), platform("limbo1_4", -4),
                platform("limbo1_5", 232), platform("limbo1_6", 462), platform("limbo1_7", 692),
                platform("limbo1_8", 922), platform("limboA_0", -1163), platform("limboA_1", 1152));
        assertBytes("4E03 0B000000"
                + "08006C696D626F315F30000100000061FCFFFF05000000" + "08006C696D626F315F31000100000047FDFFFF05000000"
                + "08006C696D626F315F3200010000002DFEFFFF05000000" + "08006C696D626F315F3300010000000CFFFFFF05000000"
                + "08006C696D626F315F340001000000FCFFFFFF05000000" + "08006C696D626F315F350001000000E800000005000000"
                + "08006C696D626F315F360001000000CE01000005000000" + "08006C696D626F315F370001000000B402000005000000"
                + "08006C696D626F315F3800010000009A03000005000000" + "08006C696D626F415F30000100000075FBFFFF05000000"
                + "08006C696D626F415F31000100000080040000 05000000", FieldPacket.footholdAppear(platforms));
    }

    @Test
    public void purificationRestoresAPlatform() {
        assertBytes("F108 0D000000 95C2C404 01000000 08006C696D626F315F35",
                LimboFieldPacket.platformsRestored(80003733, List.of("limbo1_5")));
        assertBytes("4D03 08006C696D626F315F32 01000000 00000000 01 E1F1E84A",
                FieldPacket.dynamicObjVisible("limbo1_2", 1, 0x4AE8F1E1));
    }

    private static MapDynamicObjects.DynamicObject platform(String name, int x) {
        return new MapDynamicObjects.DynamicObject(name, 5, x, 5, 1, 0);
    }

    @Test
    public void fallBelowThePlatforms() {
        int platformHit = PatternHotfixHandler.patternKey(ONE_PLATFORM_CATEGORY, NORMAL, ONE_PLATFORM_PATTERN);
        assertBytes("2D06 22B70906 00000000 B3020000 FEFFFFFF", UserLocal.bossPatternTeleport(platformHit, 691, -2));
        assertBytes("2D06 22B70906 00000000 E7000000 FEFFFFFF", UserLocal.bossPatternTeleport(platformHit, 231, -2));
        assertBytes("2D06 22B70906 00000000 36FEFFFF FEFFFFFF", UserLocal.bossPatternTeleport(platformHit, -458, -2));
        assertBytes("B500 0B 4600 546F756368696E67206172656173206F66206F7665727768656C6D696E6720736F756C"
                        + "732077696C6C206361757365207468652065726F73696F6E20746F20776F7273656E2E",
                WvsContext.message(MessagePacket.systemMessage(
                        "Touching areas of overwhelming souls will cause the erosion to worsen.")));
        assertBytes("B200", WvsContext.exclRequest2());
        assertBytes("D603 8DF8D207 01000000 E860CB00 DD000000",
                LimboFieldPacket.erosionList(0x07D2F88D, Map.of(0x00CB60E8, 221)));
    }

    @Test
    public void fallReturnIsThePlatformFootholdMiddle() {
        MapDynamicObjects.DynamicObject limbo12 = new MapDynamicObjects.DynamicObject("limbo1_2", 5, -467, 5, 1, 3);
        assertEquals(-458, new MapDynamicObjects.Platform(limbo12, -572, -343, 3).centerX());
        MapDynamicObjects.DynamicObject limbo17 = new MapDynamicObjects.DynamicObject("limbo1_7", 5, 692, 5, 1, 4);
        assertEquals(691, new MapDynamicObjects.Platform(limbo17, 576, 806, 3).centerX());
    }

    @Test
    public void erosionRemove() {
        assertBytes("D703 4E53E94A 2A000000", LimboFieldPacket.erosionRemove(0x4AE9534E, CHAR_ID));
    }
}
