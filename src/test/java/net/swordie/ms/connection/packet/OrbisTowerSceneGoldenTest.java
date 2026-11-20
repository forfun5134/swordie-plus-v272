package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.ScenePacket;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Lethe Orbis Tower scenes (993299707-709), GMS v272 2022 Channel 1. */
public class OrbisTowerSceneGoldenTest {

    @Test
    public void npcActionLists() {
        // 20:27:16.602: Fel leaves after "Sorry, Dominus..."
        assertBytes("7307 4731DC02 01 02000000 0300 6F6666 01000000 0400 6E6F6E65 FFFFFFFF",
                NpcPool.npcSetSpecialActions(0x02DC3147, true, List.of("off", "none"), List.of(1, -1)));
        // 20:28:06.322: the Explorer's fight with the Warden
        assertBytes("7307 697FDC02 01 02000000 0300 646972 01000000 0600 646972656E64 FFFFFFFF",
                NpcPool.npcSetSpecialActions(0x02DC7F69, true, List.of("dir", "dirend"), List.of(1, -1)));
        // 20:28:34.836: the Explorer down on the floor
        assertBytes("7307 27ADDC02 01 03000000 0400 6461726B A00F0000 0800 6461726B5F6F6666 01000000"
                        + " 0400 646F776E FFFFFFFF",
                NpcPool.npcSetSpecialActions(0x02DCAD27, true, List.of("dark", "dark_off", "down"),
                        List.of(4000, 1, -1)));
    }

    @Test
    public void summonWithoutLocalFlag() {
        assertBytes("7407 4631DC02 0600 73756D6D6F6E 00000000 00 00",
                NpcPool.npcSetSpecialAction(0x02DC3146, "summon", 0, false));
    }

    @Test
    public void floatingShakeAndSettle() {
        assertBytes("7C05 FC8C343B 0F000000 0F000000 0A000000 01 00000000",
                ScenePacket.fieldFloating(993299708, 15, 15, 10, true, 0));
        assertBytes("7C05 FC8C343B 00000000 00000000 00000000 01 DC050000",
                ScenePacket.fieldFloating(993299708, 0, 0, 0, true, 1500));
    }

    @Test
    public void cameraZoomWithCurve() {
        // 20:27:57.414
        assertBytes("2605 09 00 E8030000 DC050000 E8030000 F6FFFFFF 8EFEFFFF 05000000 0000 00 00",
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoom(1000, 1500, 1000,
                        new Position(-10, -370), 5)));
    }

    @Test
    public void effectWithoutNpc() {
        // 20:28:39.137
        assertBytes("2605 03 2500 4566666563742F446972656374696F6E34382E696D672F6C657468652F6566666563742F32"
                        + " 00000000 CEFFFFFF E2FFFFFF 01 00000000 00 00",
                UserLocal.inGameDirectionEvent(InGameDirectionEvent.effectPlay(
                        "Effect/Direction48.img/lethe/effect/2", 0, new Position(-50, -30), 0, -2, true, 0)));
    }

    @Test
    public void lockWithoutSkipButton() {
        // 20:28:34.836
        assertBytes("0605 01000000 000000", UserLocal.setInGameDirectionModeWithSkip(false, ""));
    }
}
