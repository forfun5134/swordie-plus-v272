package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** GMS v272's Dimensional Mirror list: the Battleground card, Grand Athenaeum and Party Quests (368 bytes). */
public class DimensionalMirrorV272GoldenTest {
    private static final int GRAND_ATHENAEUM = 302000000;
    private static final int PARTY_QUEST_MAP = 910002000;

    private FieldInfo athenaeumBefore;
    private FieldInfo partyQuestBefore;

    @Before
    public void registerDestinations() {
        athenaeumBefore = FieldData.getFields().put(GRAND_ATHENAEUM, new FieldInfo(GRAND_ATHENAEUM));
        partyQuestBefore = FieldData.getFields().put(PARTY_QUEST_MAP, new FieldInfo(PARTY_QUEST_MAP));
    }

    @After
    public void restoreDestinations() {
        restore(GRAND_ATHENAEUM, athenaeumBefore);
        restore(PARTY_QUEST_MAP, partyQuestBefore);
    }

    private static void restore(int id, FieldInfo before) {
        if (before == null) {
            FieldData.getFields().remove(id);
        } else {
            FieldData.getFields().put(id, before);
        }
    }

    @Test
    public void mirrorListMatchesGms() {
        assertBytes("F70A" +
                "03000000180044696D656E73696F6E616C20426174746C6567726F756E643800426174746C652043726F737320576F72" +
                "6C6420626F737365732077697468206865726F65732066726F6D206F7468657220776F726C647321C800000000000000" +
                "0000000000000000000000000F004772616E6420417468656E6165756D3A004865616420746F20746865204772616E64" +
                "20417468656E6165756D20746F20657870657269656E636520766172696F75732073746F726965732E64000000010000" +
                "00000000009E7F000003000000D71F1100360D2E005F0F2E000C005061727479205175657374735F0049742773206D6F" +
                "72652066756E207768656E20796F7520706C6179207769746820667269656E6473212043726561746520612070617274" +
                "79205C6E746F20706172746963697061746520696E2061207370656369616C206D697373696F6E2E3200000002000000" +
                "00000000CF1E000005000000F2500F0079980F00DF980F00E0051D00831C2500",
                FieldPacket.openDimensionalMirror());
    }
}
