package net.swordie.ms.connection.netty;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.MonsterCollectionResultType;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;
import static org.junit.Assert.*;

/** Exercises the production field filter, which model-only collection tests do not pass through. */
public class MonsterCollectionTransportTest {
    @Test public void dailyLimitUsesTheV271ResultCode(){
        var packet=WvsContext.monsterCollectionResult(MonsterCollectionResultType.ExplorationRewardLimit,null);
        var in=new InPacket(packet.getData());
        assertEquals(OutHeader.MONSTER_COLLECTION_RESULT.getValue(),in.decodeShort());
        assertEquals(18,in.decodeInt());assertEquals(0,in.decodeInt());
        assertEquals(0,in.decodeInt());assertEquals(14,packet.getData().length);
    }
    @Test public void collectionPagesClaimsAndExplorationsReachTheV271ClientThroughTheFieldFilter(){
        var channel=new EmbeddedChannel();var client=new Client(channel,new byte[4],new byte[4]);client.setFieldTestGate(true);boolean wasHold=FieldGateMode.INSTANCE.isHold();FieldGateMode.INSTANCE.setHold(true);
        try{
            int[] keys={100900,191,20};String[] values={"0=ffffffffffffffffffe00000000000000000000000000000","S:9:0:0:0=1","mobKey=9:0:0:0;end=202611052000;state=1"};
            for(int i=0;i<keys.length;i++){
                var packet=WvsContext.message(MessagePacket.collectionRecordMessage(keys[i],values[i]));
                client.write(packet);
                assertSame("Collection record "+keys[i]+" must reach the channel",packet,channel.readOutbound());
            }
            assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("MONSTER_COLLECTION_COMPLETE_REWARD_REQ"));
            assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains("MONSTER_COLLECTION_EXPLORE_REQ"));
            assertTrue(NettyClient.FIELD_TEST_OUT_ALLOW.contains("MONSTER_COLLECTION_RESULT"));
            var unverified=new OutPacket(OutHeader.MESSAGE);unverified.encodeByte(127);client.write(unverified);
            assertNull("Do not bypass the filter for unrelated message types",channel.readOutbound());
        }finally{FieldGateMode.INSTANCE.setHold(wasHold);channel.finishAndReleaseAll();}
    }
}
