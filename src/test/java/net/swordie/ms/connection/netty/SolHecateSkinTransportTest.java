package net.swordie.ms.connection.netty;

import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The Sol Hecate skin window's request (In 673: unlock / wear) and its answers (Out 495: the skin rows, Out 702:
 * "activated" pop-up, "The %s skin has been equipped.") all have to pass the field filter: in game the request was
 * first dropped as not handled, then the answer was held back.
 */
public class SolHecateSkinTransportTest {

    @Test
    public void theSkinRequestAndItsAnswerPassTheFieldFilter() {
        assertEquals(673, InHeader.SOL_HECATE_SKIN_REQUEST.getValue());
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("SOL_HECATE_SKIN_REQUEST"));
        assertEquals(702, OutHeader.SKIN_EQUIP_MESSAGE.getValue());
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("SKIN_EQUIP_MESSAGE"));
        assertEquals(495, OutHeader.CHARACTER_DATA_UPDATE.getValue());
        assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("CHARACTER_DATA_UPDATE"));
    }
}
