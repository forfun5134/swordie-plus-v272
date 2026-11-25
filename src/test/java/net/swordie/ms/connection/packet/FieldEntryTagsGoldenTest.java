package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldEntryStates;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** The event tags and NPC template list GMS sends on entering Henesys (2026-11-11 2234 Channel 1.txt 22:37:33.356). */
public class FieldEntryTagsGoldenTest {

    private static final String GLGOWEST1 = "0900474C474F5745535431";
    private static final String GLGOWEST2 = "0900474C474F5745535432";
    private static final String KONOSUBA1 = "0B004A504B6F6E6F7375626131";
    private static final String KONOSUBA2 = "0B004A504B6F6E6F7375626132";
    private static final String TAGS = "0400" + GLGOWEST1 + GLGOWEST2 + KONOSUBA1 + KONOSUBA2;

    private static final String[] GMS_HENESYS_TAGS = {
            "9200" + GLGOWEST1 + "00000000" + "00000000",
            "9200" + GLGOWEST2 + "00000000" + "00000000",
            "9200" + KONOSUBA1 + "00000000" + "00000000",
            "9200" + KONOSUBA2 + "00000000" + "00000000",
            "A603" + "04000000" + GLGOWEST1 + "0000FFFFFFFF" + GLGOWEST2 + "0000FFFFFFFF" + KONOSUBA1 + "0000FFFFFFFF"
                    + KONOSUBA2 + "0000FFFFFFFF",
            "9300" + TAGS + TAGS,
    };

    private static String hex(OutPacket packet) {
        return PacketBytes.hex(packet).replace(" ", "").toUpperCase();
    }

    @Test
    public void henesysHidesTheEventTagsAsGmsDoes() {
        List<OutPacket> packets = FieldEntryStates.eventTags(100000000);
        Assert.assertEquals(GMS_HENESYS_TAGS.length, packets.size());
        for (int i = 0; i < GMS_HENESYS_TAGS.length; i++) {
            Assert.assertEquals("packet " + i, GMS_HENESYS_TAGS[i], hex(packets.get(i)));
        }
    }

    @Test
    public void aFieldWithoutTheEventObjectsGetsNoTagPackets() {
        Assert.assertTrue(FieldEntryStates.eventTags(100000100).isEmpty());
    }

    @Test
    public void npcTemplateListsMatchGms() {
        Assert.assertEquals("0001" + "01" + "06788F00", hex(FieldEntryStates.npcTemplateList(100000000).get(0)));
        // Lethe level 260.txt 21:07:46.688
        Assert.assertEquals("0001" + "05" + "4B4C8A00" + "4A4C8A00" + "B24C8A00" + "B34C8A00" + "06788F00",
                hex(FieldEntryStates.npcTemplateList(410000500).get(0)));
        Assert.assertTrue(FieldEntryStates.npcTemplateList(100000201).isEmpty());
    }

    @Test
    public void aTagFadeCarriesTheTagTheFlagAndTheDuration() {
        // 2026-11-11 2234 Channel 1.txt 22:37:33.356, before the backOff tag state
        Assert.assertEquals("9200" + "0700" + "6261636B4F6666" + "00000000" + "00000000",
                hex(MapLoadable.tagFade("backOff", false, 0)));
    }
}
