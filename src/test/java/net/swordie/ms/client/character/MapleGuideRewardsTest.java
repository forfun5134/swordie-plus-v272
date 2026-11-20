package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.util.container.Tuple;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/**
 * The Maple Guide's level reward claims against GMS v272 (gms-1111-v272-lethe-friend 2016 Channel 1 20:24:08-20:24:26,
 * gms-1113-v272-lethe-skip-arcane 2022 Channel 1 20:43:10-20:43:28).
 */
public class MapleGuideRewardsTest {

    private static String hex(String text) {
        return HexFormat.of().withUpperCase().formatHex(text.getBytes(StandardCharsets.US_ASCII));
    }

    /** The rows the client sent (levelReward 0, 1, 2, 4, 5, 8, 10, 11, 14) and what each gave. */
    @Test
    public void theRowsAreThoseGmsGave() {
        assertEquals(List.of(new MapleGuideRewards.Reward(0, 30, 2634282, 1, 7)), MapleGuideRewards.of(0));
        assertEquals(3000, MapleGuideRewards.of(4).get(0).count());
        assertEquals(2, MapleGuideRewards.of(2).get(0).count());
        assertEquals(List.of(1703168, 2633349), MapleGuideRewards.of(11).stream()
                .map(MapleGuideRewards.Reward::item).toList());
        assertEquals("180", MapleGuideRewards.claimKey(MapleGuideRewards.of(11).get(0)));
        assertEquals(30, MapleGuideRewards.of(11).get(0).days());
        assertEquals(0, MapleGuideRewards.of(14).get(0).days());
        assertEquals(List.of(), MapleGuideRewards.of(3));
    }

    /** 20:24:08.990: the empty update GMS sends before the items. */
    @Test
    public void theEmptyUpdate() {
        assertBytes("9600" + "00000000000000", WvsContext.inventoryOperation(false, false, new ArrayList<>()));
    }

    /** 20:24:09.069: the system line of the Lv. 30 reward. */
    @Test
    public void theDistributedLine() {
        String text = MapleGuideRewards.distributedLine(30);
        assertEquals("The <Maple Guide> Level 30 reward has been distributed.", text);
        assertBytes("B500" + "0B" + "3700" + hex(text), WvsContext.message(MessagePacket.systemMessage(text)));
    }

    /** 20:24:21.252: the Lv. 160 reward's two items in one gain effect, then the quest complete effect. */
    @Test
    public void theEffects() {
        assertBytes("EF04" + "0802" + "1A2E280001000000" + "00" + "852E280001000000" + "00" + "FFFFFFFF",
                UserPacket.effect(Effect.gainQuestItem(List.of(new Tuple<>(2633242, 1), new Tuple<>(2633349, 1)))));
        assertBytes("EF04" + "0F" + "FFFFFFFF", UserPacket.effect(Effect.questCompleteEffect()));
    }
}
