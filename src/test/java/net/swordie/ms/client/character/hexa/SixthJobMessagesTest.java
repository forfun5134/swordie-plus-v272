package net.swordie.ms.client.character.hexa;

import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

/** The 6th job advancement's two system lines (gms-1112-v272-friend1112b lethe 6.txt 21:30:22.502). */
public class SixthJobMessagesTest {
    @Test
    public void advancementLinesAreGms() {
        PacketBytes.assertBytes("B5000B2B0054686520367468204A6F6220416476616E63656D656E7420686173206265656E20636F6D706C"
                        + "657465642E",
                WvsContext.message(MessagePacket.systemMessage(HexaModule.SIXTH_JOB_DONE)));
        PacketBytes.assertBytes("B5000B4700446F6D696E75733A20457965206F6620457465726E69747920736B696C6C206F627461696E6564"
                        + "2E20506C6561736520636865636B2074686520536B696C6C2077696E646F772E",
                WvsContext.message(MessagePacket.systemMessage(
                        String.format(HexaModule.ORIGIN_OBTAINED, "Dominus: Eye of Eternity"))));
    }
}
