package net.swordie.ms.connection.netty;

import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.script.ScriptHandler;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.*;

/**
 * In 798 is the client reaching a directionInfo node of a scene (the int node index), as the Demon story sends it on
 * 927000000 for nodes 1, 0 and 2. Unmapped, the scene stopped after its first part and the character was stuck there.
 */
public class DirectionNodeTransportTest {

    @Test
    public void opcode798IsTheDirectionNodeAndPassesTheFieldTestGate() throws Exception {
        assertEquals(InHeader.DIRECTION_NODE_COLLISION, InHeader.getInHeaderByOp((short) 798));
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("DIRECTION_NODE_COLLISION"));
        Method method = ScriptHandler.class.getMethod("handleDirectionNodeCollision", Client.class, InPacket.class);
        assertEquals(InHeader.DIRECTION_NODE_COLLISION, method.getAnnotation(Handler.class).op());
    }
}
