package net.swordie.ms.connection.netty;

import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The rune's end notice (Out 1574, 01 01 after a Rune of Might) frees the client's request lock so the Giants' Potion
 * can be drunk; in game (11-24) the field filter held it back, so the potion stayed out of reach.
 */
public class RuneStoneUseEndTransportTest {

    @Test
    public void theRuneEndNoticePassesTheFieldFilter() {
        assertEquals(1574, OutHeader.RUNE_STONE_USE_END.getValue());
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("RUNE_STONE_USE_END"));
    }
}
