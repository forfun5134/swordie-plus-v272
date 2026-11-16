package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class MonsterCollectionLastSeenTest {
    private static final int LAST_COLLECTED_RECORD = 18821;

    @Test public void replyKeepsOnlyTheCountAsGmsDoes() {
        assertBytes("B5000D854900000800636F756E743D3132", WvsContext.message(
                MessagePacket.questRecordExMessage(LAST_COLLECTED_RECORD, MonsterCollection.countValue(12))));
    }
}
