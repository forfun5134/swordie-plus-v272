package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.EquipBaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static net.swordie.ms.connection.packet.PacketBytes.hex;

/**
 * The jewel block of Libae's Supercharged Top (Magician) as GMS v272 sends it (gms-1112-v272-friend1112c Quanah World
 * Bosses 22:14:51.461 and 22:15:31.252: 05 03 02, then skill options 7 and 3), in the place the client reads it.
 */
public class JewelOptionsGoldenTest {

    private static final String TOP_JEWELS = "050302000000000000000000000000000000070300";
    private static final String NO_JEWELS = "000000000000000000000000000000000000000000";

    private static JewelOptions topJewels() {
        JewelOptions jewels = new JewelOptions();
        jewels.setSlots((byte) 5, (byte) 3, (byte) 2);
        jewels.setSkillOptions(List.of(7, 3));
        return jewels;
    }

    @Test
    public void theBlockIsGmsBytes() {
        OutPacket out = new OutPacket();
        topJewels().encode(out);
        Assert.assertEquals(TOP_JEWELS, hex(out).replace(" ", ""));
        Assert.assertEquals(List.of(7, 3), topJewels().getSkillOptions());
    }

    @Test
    public void theBlockSitsBeforeTheStarForceFlag() {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(1143589);
        equip.setId(0x710FF579D91BD377L);
        equip.setInvType(InvType.EQUIP);
        equip.setBaseStat(EquipBaseStat.cuttable, 0xFF);
        equip.setBaseStat(EquipBaseStat.hyperUpgrade, 0x100);
        equip.setBaseStat(EquipBaseStat.iMAD, 3);
        String plain = hex(WvsContext.inventoryOperation(false, false, InventoryOperation.Add, (short) 26, (short) 0, 0,
                equip)).replace(" ", "");
        Assert.assertTrue(plain.endsWith(NO_JEWELS + "00"));
        equip.setJewelOptions(topJewels());
        String head = plain.substring(0, plain.length() - NO_JEWELS.length() - 2);
        assertBytes(head + TOP_JEWELS + "00",
                WvsContext.inventoryOperation(false, false, InventoryOperation.Add, (short) 26, (short) 0, 0, equip));
    }

    @Test
    public void theBlockSurvivesTheDatabaseAndACopy() {
        JewelOptions jewels = topJewels();
        Assert.assertEquals(TOP_JEWELS, JewelOptions.fromDbColumn(jewels.toDbColumn()).toDbColumn());
        Assert.assertEquals(List.of(7, 3), jewels.deepCopy().getSkillOptions());
        Assert.assertEquals("", new JewelOptions().toDbColumn());
        Assert.assertTrue(JewelOptions.fromDbColumn("").isEmpty());
    }

    @Test
    public void aDropRollsOneToThreeDifferentOptions() {
        for (int i = 0; i < 200; i++) {
            JewelOptions jewels = new JewelOptions();
            jewels.rollSkillOptions();
            List<Integer> options = jewels.getSkillOptions();
            Assert.assertTrue(options.size() >= 1 && options.size() <= JewelOptions.SKILL_OPTIONS);
            Assert.assertEquals(options.size(), options.stream().distinct().count());
            Assert.assertTrue(options.stream().allMatch(o -> o >= 1 && o <= 13));
        }
        Assert.assertTrue(JewelOptions.rollsSkillOptions(1042486));
        Assert.assertFalse(JewelOptions.rollsSkillOptions(1152243));
    }
}
