package net.swordie.ms.connection.packet;

import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.client.trunk.TrunkDlg;
import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import java.util.ArrayList;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class TrunkOpenGoldenTest {

    @Test
    public void emptyStorageOpens() {
        Trunk trunk = new Trunk(48);
        trunk.setItems(new ArrayList<>());
        String flags = "00" + "01".repeat(6) + "00".repeat(37) + "01" + "00".repeat(55);
        assertBytes("C909" + "1C" + "1E668A00" + "30" + flags + "00".repeat(8) + "00".repeat(24),
                FieldPacket.trunkDlg(TrunkDlg.open(9070110, trunk)));
    }

    @Test
    public void loginSummaryIsEmpty() {
        assertBytes("C909" + "1D" + "00000000" + "0000000000000000", FieldPacket.trunkDlg(TrunkDlg.loginSummary()));
    }
}
