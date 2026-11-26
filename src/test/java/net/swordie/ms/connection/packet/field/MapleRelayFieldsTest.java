package net.swordie.ms.connection.packet.field;

import org.junit.Assert;
import org.junit.Test;

/** MAPLE_RELAY_BLOCK_FIELD per field as GMS v272 sent it. */
public class MapleRelayFieldsTest {

    @Test
    public void bossAndMonsterParkFieldsAreBlocked() {
        Assert.assertTrue(FieldEntryStates.relayBlocked(280030200));
        Assert.assertTrue(FieldEntryStates.relayBlocked(953020000));
    }

    @Test
    public void townsAndHuntingFieldsAreNot() {
        Assert.assertFalse(FieldEntryStates.relayBlocked(100000000));
        Assert.assertFalse(FieldEntryStates.relayBlocked(450001010));
    }
}
