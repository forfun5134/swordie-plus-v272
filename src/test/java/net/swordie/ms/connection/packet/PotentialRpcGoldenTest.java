package net.swordie.ms.connection.packet;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.potential.PotentialRpcResult;
import net.swordie.ms.handlers.item.ItemHandler;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.potential.PotentialRpcResultCode.Failed;
import static net.swordie.ms.connection.packet.potential.PotentialRpcResultCode.Ok;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** POTENTIAL_RPC_RESULT replies to the Enhance window's cube calls, and the calls they answer. */
public class PotentialRpcGoldenTest {

    private static final int CALL_ID = 0x12345678;

    @Test
    public void uniCubeReplies() {
        // the line set anew opens the Unicube window (bonus lines are 3-5)
        assertBytes("3002 78563412 00000000 03 00000000 04000000",
                PotentialRpc.result(PotentialRpcResult.uniCube(CALL_ID, Ok, 4)));
        assertBytes("3002 78563412 00000000 01 01000000",
                PotentialRpc.result(PotentialRpcResult.uniCube(CALL_ID, Failed, 0)));
        assertBytes("3002 78563412 00000000 01 00000000",
                PotentialRpc.result(PotentialRpcResult.uniCubeConfirm(CALL_ID, Ok)));
    }

    @Test
    public void violetCubeReplies() {
        // pick 2 of the 4 lines
        assertBytes("3002 78563412 00000000 07 00000000 02000000 08 699C0000 494E0000 6A9C0000 4B4E0000",
                PotentialRpc.result(PotentialRpcResult.violetCube(CALL_ID, Ok, 2,
                        List.of(40041, 20041, 40042, 20043))));
        assertBytes("3002 78563412 00000000 01 01000000",
                PotentialRpc.result(PotentialRpcResult.violetCube(CALL_ID, Failed, 0, null)));
        assertBytes("3002 78563412 00000000 01 00000000",
                PotentialRpc.result(PotentialRpcResult.violetCube(CALL_ID, Ok, 2, List.of())));
    }

    @Test
    public void cubeUseReplies() {
        assertBytes("3002 78563412 00000000 03 00000000 01000000",
                PotentialRpc.result(PotentialRpcResult.cubeUse(CALL_ID, Ok, true)));
        assertBytes("3002 78563412 00000000 03 01000000 00000000",
                PotentialRpc.result(PotentialRpcResult.cubeUse(CALL_ID, Failed, false)));
    }

    @Test
    public void uniCubeCallWithoutTheCubeFails() {
        // Unicube, sub-call 0, mask 3, slot 5, equip -1; then B, reply header 555, call id
        assertReply("DE 20 9C 26 00 00 03 05 00 00 00 FF FF FF FF 00 2B 02 78 56 34 12",
                "3002 78563412 00000000 01 01000000");
    }

    @Test
    public void bonusUniCubeCallWithoutTheCubeFails() {
        // Bonus Unicube roll: sub-call 1, mask 3, slot 5 and equip -1 as shorts
        assertReply("DA FE 77 E4 01 00 03 05 00 FF FF 00 2B 02 78 56 34 12",
                "3002 78563412 00000000 01 01000000");
    }

    @Test
    public void uniCubeKeepWithoutARollAnswersOk() {
        assertReply("DE 20 9C 26 01 00 01 00 00 2B 02 78 56 34 12", "3002 78563412 00000000 01 00000000");
    }

    @Test
    public void violetPickWithoutARollFails() {
        assertReply("72 75 A7 21 01 00 01 02 69 9C 00 00 00 2B 02 78 56 34 12", "3002 78563412 00000000 01 01000000");
    }

    @Test
    public void violetCubeCallWithoutTheCubeFails() {
        // Violet Cube, sub-call 0, mask 3, slot 5 and equip -1 as shorts
        assertReply("72 75 A7 21 00 00 03 05 00 FF FF 00 2B 02 78 56 34 12", "3002 78563412 00000000 01 01000000");
    }

    @Test
    public void familyCubeCallWithoutTheCubeFails() {
        // Glowing Cube family, sub-call 0, mask 3, compact 1 slot (5), equip -1
        assertReply("FE AF E5 FB 00 00 03 02 05 00 00 00 FF FF FF FF 00 2B 02 78 56 34 12",
                "3002 78563412 00000000 03 01000000 00000000");
    }

    @Test
    public void familyCubeCallWithoutSlotsFails() {
        assertReply("FE AF E5 FB 00 00 02 FF FF FF FF 00 2B 02 78 56 34 12",
                "3002 78563412 00000000 03 01000000 00000000");
    }

    private static void assertReply(String request, String expected) {
        Char chr = mock(Char.class);
        Inventory empty = mock(Inventory.class);
        when(chr.getInventoryByType(any())).thenReturn(empty);
        when(empty.getItemBySlot(anyInt())).thenReturn(null);
        List<OutPacket> sent = new ArrayList<>();
        doAnswer(call -> sent.add(call.getArgument(0))).when(chr).write(any(OutPacket.class));
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        ItemHandler.handlePotentialRpcRequest(c, new InPacket(bytes(request)));
        assertBytes(expected, sent.get(sent.size() - 1));
    }

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] b = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            b[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return b;
    }
}
