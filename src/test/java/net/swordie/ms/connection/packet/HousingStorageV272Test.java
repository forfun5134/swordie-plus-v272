package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.home.HomeActors;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.user.GameUserRpcHandler;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;

import static org.mockito.Mockito.*;
import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class HousingStorageV272Test {
    @Test
    public void ownerPropertiesUseLocalIdsAndCapturedWidths() {
        assertBytes("2F02 B3247D3F 0E00 48 0100 44332211 0200 01000000 "
                        + "0600 0807060504030201 1600 0C00000000000000 0000 0000",
                WvsContext.extraSystemHousingStorageOwner(0x11223344, 0x0102030405060708L));
    }

    @Test
    public void storageAndBuildControllerCarryBlueprintAndRoofInOneInventory() {
        var unlocks = List.of(2, 2670008);
        String entries = "04 0100 02000000 0200 B8BD2800 0000";
        assertBytes("2F02 B3247D3F 0E00 6A 0100 44332211 0200 01000000 "
                        + "0600 0807060504030201 0A00 " + entries + " 1600 0C00000000000000 0000 0000",
                WvsContext.extraSystemHousingStorageOwner(0x11223344, 0x0102030405060708L, 12, unlocks));
        OutPacket actor = new OutPacket();
        HomeActors.encodeUnlockInventory(actor, 42, unlocks);
        assertBytes("2A000000 DE366914 03 00 1900 " + entries + " 0000 0000 00", actor);
    }

    @Test
    public void armchairRequestLooksUpTheClickedUseSlot() {
        Char chr = mock(Char.class);
        Inventory inventory = mock(Inventory.class);
        when(chr.getInventoryByType(InvType.CONSUME)).thenReturn(inventory);
        when(inventory.getSlots()).thenReturn(24);
        var request = new InPacket(HexFormat.of().parseHex("3A381A0A100008000000"));
        try {
            GameUserRpcHandler.handleGameUserRpc(chr, request);
            verify(inventory).getItemBySlot(8);
        } finally {
            request.release();
        }
    }
}
