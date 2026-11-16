package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** An equip added to the inventory, byte for byte as GMS v272 sends it (2026-11-11, Channel 1). */
public class EquipRecordGoldenTest {

    private static Equip equip(int itemId, long serial, InvType invType) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setId(serial);
        equip.setInvType(invType);
        equip.setBaseStat(EquipBaseStat.cuttable, 0xFF);
        equip.setBaseStat(EquipBaseStat.hyperUpgrade, 0x100);
        return equip;
    }

    private static void stats(Equip equip, EquipBaseStat[] stats, int... values) {
        for (int i = 0; i < stats.length; i++) {
            equip.setBaseStat(stats[i], values[i]);
        }
    }

    private static void assertAdded(String gms, short slot, Equip equip) {
        assertBytes(gms, WvsContext.inventoryOperation(false, false, InventoryOperation.Add, slot, (short) 0, 0, equip));
    }

    /** 20:02:32.746 */
    @Test
    public void aDroppedEquip() {
        Equip equip = equip(1143589, 0x710FF579D91BD377L, InvType.EQUIP);
        equip.setBaseStat(EquipBaseStat.iMAD, 3);
        assertAdded("96000000010000000000011A00012573110000008005BB46E61702FFFFFFFF0180000000030000001400FF0001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF77D31BD979F50F710040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000",
                (short) 26, equip);
    }

    /** 20:15:10.913: the expiry stays in the item head, the cash option block keeps its zero date */
    @Test
    public void anEquipWithAnExpiry() {
        Equip equip = equip(1143431, 0x710FF579D91BD5ADL, InvType.EQUIP);
        equip.setDateExpire(new FileTime(0xE7E0E98001DD8126L, true));
        stats(equip, new EquipBaseStat[]{EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt, EquipBaseStat.iLuk,
                EquipBaseStat.iMaxHP, EquipBaseStat.iMaxMP, EquipBaseStat.iPAD, EquipBaseStat.iMAD}, 3, 3, 3, 3, 150, 150, 3, 3);
        assertAdded("96000000010000000000011B0001877211000080E9E0E72681DD01FFFFFFFF01FF0000000300030003000300960096000300030000001400FF0001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFFADD51BD979F50F710040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000",
                (short) 27, equip);
    }

    /** 20:24:11.008: a cash equip has its serial in the head and none in the body */
    @Test
    public void aCashEquip() {
        Equip equip = equip(1005942, 0x55AA9L, InvType.DEC);
        equip.setCash(true);
        assertAdded("960000000100000000000601000176590F0001A95A050000000000008005BB46E61702FFFFFFFF010000000000001400FF0001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFF0040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000",
                (short) 1, equip);
    }

    /** 20:26:51.904: upgrade slots, the special attribute and a bonus stat value */
    @Test
    public void anEquipWithUpgradeSlotsAndBonusStats() {
        Equip equip = equip(1082594, 0x710FF579D91BD7D7L, InvType.EQUIP);
        stats(equip, new EquipBaseStat[]{EquipBaseStat.iStr, EquipBaseStat.iDex, EquipBaseStat.iInt, EquipBaseStat.iLuk,
                EquipBaseStat.iMaxHP, EquipBaseStat.iDEF, EquipBaseStat.tuc, EquipBaseStat.specialAttribute},
                52, 52, 5, 5, 1440, 50, 8, 8);
        equip.setBaseStat(EquipBaseStat.exGradeOption, 0x1837B86334L);
        assertAdded("9600000001000000000001270001E284100000008005BB46E61702FFFFFFFF011F0100003400340005000500A005320001021C00080800FF3463B837180000000001000000000000000000000000000000000000000000000000000000000000000000FFFFFFFFFFFFD7D71BD979F50F710040E0FD3B374F0100000000000000000040E0FD3B374F01000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000FF7F0000FF7F0000FF7F0000FF7F0000000000000000FFFF008005BB46E617020040E0FD3B374F01008005BB46E6170200000000000000000000000000000000000000000000000000000000000000000000000000000000",
                (short) 39, equip);
    }
}
