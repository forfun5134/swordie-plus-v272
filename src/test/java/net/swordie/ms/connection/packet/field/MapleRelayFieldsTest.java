package net.swordie.ms.connection.packet.field;

import org.junit.Assert;
import org.junit.Test;

/** MAPLE_RELAY_BLOCK_FIELD per field as GMS v272 sent it (gms-1111-v272-1111-night 2234 Channel 1 22:39:32.332 / 22:35:17.904). */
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
