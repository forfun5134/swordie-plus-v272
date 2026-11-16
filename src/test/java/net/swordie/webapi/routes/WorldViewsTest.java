package net.swordie.webapi.routes;

import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** The ports an older launcher forwards follow the login port it was set up for, as the world ports do. */
public class WorldViewsTest {

    @Test
    public void oldRelayPortsFollowTheLoginPort() {
        assertEquals(List.of(8585, 8604), WorldViews.oldRelayPorts(8484));
        assertEquals(List.of(9585, 9604), WorldViews.oldRelayPorts(9484));
    }
}
