package net.swordie.ms.connection.netty;

import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * the cash weapon motion (Decoration Inventory) reached the server as In 1119 but the field filter dropped it,
 * so it was never saved, reset on every field change and other players never saw it.
 */
public class WeaponMotionTransportTest {

    @Test
    public void theMotionRequestPassesTheFieldFilter() {
        assertEquals(1119, InHeader.USER_WEAPON_MOTION_CHANGE_REQUEST.getValue());
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("USER_WEAPON_MOTION_CHANGE_REQUEST"));
        // what the change sends: the quest-ex record to the player, the new look to everyone else
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("REMOTE_AVATAR_MODIFIED"));
    }
}
