package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.Util;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertTrue;

/**
 * The Item Burning Plus window's cache packets in GMS v272: Out 2852 (key, text, count, items) and Out 2853 (key),
 * routed by the UI-event router 0x144989100 to 0x141c5ce60 and 0x141c5d1a0. Key 0 is window 1740's manager, key 1
 * window 1798's.
 */
public class ItemBurningPlusGoldenTest {
    private static final String ITEM = "AABBCC";
    private static final String STAGE_TEXT_HEX = "6D697373696F6E33";

    private static Item item() {
        return new Item() {
            @Override
            public void encode(OutPacket out) {
                out.encodeArr(Util.getByteArrayByString(ITEM));
            }
        };
    }

    @Test
    public void stageKey0() {
        assertBytes("240B" + "00000000" + "0800" + STAGE_TEXT_HEX + "01000000" + ITEM,
                ItemBurningPlusPacket.stage(0, "mission3", List.of(item())));
    }

    @Test
    public void stageKey0WithNoItems() {
        assertBytes("240B" + "00000000" + "0800" + STAGE_TEXT_HEX + "00000000",
                ItemBurningPlusPacket.stage(0, "mission3", List.of()));
    }

    @Test
    public void resetKey0() {
        assertBytes("250B" + "00000000", ItemBurningPlusPacket.reset(0));
    }

    @Test
    public void resetKey1() {
        assertBytes("250B" + "01000000", ItemBurningPlusPacket.reset(1));
    }

    @Test
    public void bothPacketsAreOnTheAllowList() throws Exception {
        List<String> lines = Files.readAllLines(Path.of("resources/server.defaults.properties"));
        String allow = lines.stream().filter(l -> l.startsWith("test.fieldAllowEnhance=")).findFirst().orElseThrow();
        List<String> names = List.of(allow.substring(allow.indexOf('=') + 1).trim().split(","));
        for (OutHeader header : List.of(OutHeader.ITEM_BURNING_PLUS_MISSION_GEAR, OutHeader.ITEM_BURNING_PLUS_RESET)) {
            assertTrue(header + " is dropped by the packet filter", names.contains(header.name()));
        }
    }

    @Test
    public void missionGearKey1Unchanged() {
        assertBytes("240B" + "01000000" + "0800" + STAGE_TEXT_HEX + "01000000" + ITEM,
                ItemBurningPlusPacket.stage(1, "mission3", List.of(item())));
    }
}
