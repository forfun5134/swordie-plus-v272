package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.EquipBaseStat;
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

    /**
     * 1117-evening Challenger World 4 Events 18:14:45.083: Hayato's 1st job takes the worn Mist Cutter (usable by the
     * new job) off to the first free Equip slot, 4, and puts Simple Iron Sword on at -11 in the same update.
     */
    private static final String HAYATO_FIRST_JOB_SWAP = "9600000002000000000201F5FF040000"
            + "01F5FF017087170000008005BB46E617"
            + "02FFFFFFFF01400000001B0001001400"
            + "09FF0001000000000000000000000000"
            + "00000000000000000000000000000000"
            + "0000000000FFFFFFFFFFFF51A2030058"
            + "03001CC06F8E32FA76DD010000000000"
            + "0000000040E0FD3B374F010000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "0000000000000000FF7F0000FF7F0000"
            + "FF7F0000FF7F0000000000000000FFFF"
            + "008005BB46E617020040E0FD3B374F01"
            + "008005BB46E617020000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "2A";
    private static final String GMS_WORN_TIME = "C06F8E32FA76DD01";
    private static final String NO_TIME = "0040E0FD3B374F01";

    @Test
    public void aFirstJobWeaponSwapMatchesGms() {
        Equip sword = equip(1542000, InvType.EQUIPPED);
        sword.setId(0x1C0003580003A251L);
        sword.setBaseStat(EquipBaseStat.iPAD, 27);
        sword.setBaseStat(EquipBaseStat.tuc, 9);
        sword.setBaseStat(EquipBaseStat.cuttable, 0xFF);
        sword.setBaseStat(EquipBaseStat.hyperUpgrade, 0x100);
        List<ItemOperation> ops = new ArrayList<>();
        ops.add(new ItemOperation(InventoryOperation.Move, equip(1542044, InvType.EQUIP), (short) -11, (short) 4));
        ops.add(new ItemOperation(InventoryOperation.Add, sword, (short) -11, (short) 0));
        // the time GMS stamps on the new weapon after its serial is not kept by our equips (MIN_TIME)
        PacketBytes.assertBytes(HAYATO_FIRST_JOB_SWAP.replace(GMS_WORN_TIME, NO_TIME),
                WvsContext.scriptEquip(ops, (byte) 0x2A));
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
