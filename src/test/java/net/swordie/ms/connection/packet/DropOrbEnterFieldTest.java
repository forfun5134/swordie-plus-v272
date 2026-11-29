package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.DropEnterType;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class DropOrbEnterFieldTest {
    private static final int GMS_V272_CHARACTER = 13038413;
    private static final int GMS_V272_ORB_SOURCE = 14733984;
    private static final String PURPLE_ORB_HEAD = "7C07 00 %s F20B0700 00 00000000 00000000 00000000 46E01E00 4DF3C600 00"
            + " 10FEA2FF 0000000000000000 A0D2E000";
    private static final String ORB_TAIL = " 10FEA2FF 00000000 00 00 0080 05BB46E61702 00 00 0000 00 01000000 00 01"
            + " 00000000 00000000 00000000 00000000 000000000000F03F";
    private static final String ZEROS_UP_TO_THE_MONEY_TYPE = " 00000000 0000000000000000 00000000 00"
            + " 0000000000000000 00000000 0000000000000000 00 00 00";

    private static Drop orb(int objectId, int itemId, int owner, Position at) {
        Item item = new Item();
        item.setItemId(itemId);
        Drop drop = new Drop(-1, item, true);
        drop.setObjectId(objectId);
        drop.setOwnerID(owner);
        drop.setPosition(at);
        return drop;
    }

    /** A purple Combo Kill orb as GMS v272 sends it: floating in, then the same drop lying (enter type 1, then 0). */
    @Test
    public void comboOrbMatchesGmsV272() {
        Position at = new Position(-496, -94);
        Drop drop = orb(461810, GameConstants.PURPLE_EXP_ORB_ID, GMS_V272_CHARACTER, at);
        assertBytes(String.format(PURPLE_ORB_HEAD, "01") + ZEROS_UP_TO_THE_MONEY_TYPE + ORB_TAIL,
                DropPool.dropEnterFieldCollisionPickUp(drop, DropEnterType.Floating, at, GMS_V272_ORB_SOURCE));
        assertBytes(String.format(PURPLE_ORB_HEAD, "00") + ZEROS_UP_TO_THE_MONEY_TYPE + ORB_TAIL,
                DropPool.dropEnterFieldCollisionPickUp(drop, DropEnterType.Default, at, GMS_V272_ORB_SOURCE));
    }

    /** A rare item's light is the byte after the explosive flag; the rest is the GMS drop unchanged. */
    @Test
    public void aRareDropCarriesTheRewardLightAfterTheExplosiveFlag() {
        Position at = new Position(-496, -94);
        Drop drop = orb(461810, GameConstants.PURPLE_EXP_ORB_ID, GMS_V272_CHARACTER, at);
        drop.setRewardEffect(true);
        assertBytes(String.format(PURPLE_ORB_HEAD, "00") + ZEROS_UP_TO_THE_MONEY_TYPE
                        + ORB_TAIL.replaceFirst("00000000 00 00", "00000000 00 01"),
                DropPool.dropEnterFieldCollisionPickUp(drop, DropEnterType.Default, at, GMS_V272_ORB_SOURCE));
    }

    /** An Elite Champion orb lands away from where it floats in from; its body is the Combo Kill orb's. */
    @Test
    public void eliteChampionOrbMatchesGms() {
        Drop drop = orb(0x01629E, GameConstants.ELITE_CHAMPION_ORB, 0x109E33, new Position(1014, -116));
        assertBytes("7C07 00 01 9E620100 00 00000000 00000000 00000000 F7E11E00 339E1000 00 F6038CFF 0000000000000000"
                        + " D4B62A00" + ZEROS_UP_TO_THE_MONEY_TYPE
                        + " B1038CFF 00000000 00 00 0080 05BB46E61702 00 00 0000 00 01000000 00 01"
                        + " 00000000 00000000 00000000 00000000 000000000000F03F",
                DropPool.dropEnterFieldCollisionPickUp(drop, DropEnterType.Floating, new Position(945, -116),
                        0x2AB6D4));
    }

    @Test
    public void eliteChampionOrbIsCollectedByTouch() {
        Assert.assertTrue(ItemConstants.isCollisionLootItem(GameConstants.ELITE_CHAMPION_ORB));
        Assert.assertTrue(ItemConstants.isExpOrb(GameConstants.ELITE_CHAMPION_ORB));
    }
}
