package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertTrue;

/**
 * An equip a script puts on, against GMS v272 (gms-1111-v272-lethe-friend 1928 Channel 1 19:28:34.002: the worn
 * weapon moved from -11 to slot 1 and Scheda added at -11, then stat change point 0x2A last).
 */
public class ScriptEquipGoldenTest {

    private static Equip equip(int itemId, InvType type) {
        Equip e = new Equip();
        e.setItemId(itemId);
        e.setInvType(type);
        e.setType(Item.Type.EQUIP);
        return e;
    }

    @Test
    public void aSwapIsOneUpdateWithTheMoveFlagOff() {
        List<ItemOperation> ops = new ArrayList<>();
        ops.add(new ItemOperation(InventoryOperation.Move, equip(1216000, InvType.EQUIP), (short) -11, (short) 1));
        ops.add(new ItemOperation(InventoryOperation.Add, equip(1216036, InvType.EQUIPPED), (short) -11, (short) 0));
        String hex = PacketBytes.hex(WvsContext.scriptEquip(ops, (byte) 0x2A)).replace(" ", "");
        assertTrue(hex, hex.startsWith("9600" + "00" + "00" + "02000000" + "00" + "02" + "01" + "F5FF" + "0100"
                + "00" + "01" + "F5FF"));
        assertTrue(hex, hex.endsWith("2A"));
    }

    /** 19:28:34.002: the quill put on an empty slot, no request and no trailing stat change point (249 bytes). */
    @Test
    public void anAddToAnEmptySlotHasNoRequest() {
        List<ItemOperation> ops = new ArrayList<>();
        ops.add(new ItemOperation(InventoryOperation.Add, equip(1726010, InvType.EQUIPPED), (short) -10, (short) 0));
        String hex = PacketBytes.hex(WvsContext.scriptEquip(ops, null)).replace(" ", "");
        assertTrue(hex, hex.startsWith("9600" + "00" + "00" + "01000000" + "00" + "00" + "01" + "F6FF"));
    }

    /** 19:28:34.002: the empty update GMS sends before an item a script puts into a tab. */
    @Test
    public void theEmptyUpdate() {
        PacketBytes.assertBytes("9600" + "00" + "00" + "00000000" + "00",
                WvsContext.inventoryOperation(false, false, new ArrayList<>()));
    }
}
