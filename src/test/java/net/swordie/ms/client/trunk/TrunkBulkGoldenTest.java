package net.swordie.ms.client.trunk;

import net.swordie.ms.connection.packet.field.FieldPacket;
import org.junit.Test;

import java.util.ArrayList;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Take All and Store All results, laid out from the client's TRUNK_DLG reader. */
public class TrunkBulkGoldenTest {

    private static final int SLOTS = 4;
    private static final String HEADER = "C909";
    private static final String STORAGE_BLOCK = "04"
            + "00" + "01".repeat(6) + "00".repeat(37) + "01" + "00".repeat(55)
            + "0000000000000000"
            + "00000000".repeat(6);

    private static Trunk emptyTrunk() {
        var trunk = new Trunk(SLOTS);
        trunk.setItems(new ArrayList<>());
        return trunk;
    }

    @Test
    public void takeAllResult() {
        assertBytes(HEADER + "0F" + "03000000" + "00" + "00000000" + STORAGE_BLOCK,
                FieldPacket.trunkDlg(TrunkDlg.takeAll(3, emptyTrunk())));
    }

    @Test
    public void storeAllResult() {
        assertBytes(HEADER + "16" + "02000000" + "00" + STORAGE_BLOCK,
                FieldPacket.trunkDlg(TrunkDlg.storeAll(2, emptyTrunk())));
    }
}
