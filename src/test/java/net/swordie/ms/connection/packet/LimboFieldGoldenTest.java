package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.LimboFieldPacket;
import net.swordie.ms.enums.WeatherEffNoticeType;
import net.swordie.ms.world.field.MapDynamicObjects;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class LimboFieldGoldenTest {

    private static final int CHAR_ID = 42;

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
    public void erosionRemove() {
        assertBytes("D703 4E53E94A 2A000000", LimboFieldPacket.erosionRemove(0x4AE9534E, CHAR_ID));
    }
}
