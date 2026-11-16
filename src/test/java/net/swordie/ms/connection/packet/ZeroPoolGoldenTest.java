package net.swordie.ms.connection.packet;

import net.swordie.ms.enums.EgoEquipItemUpgradeType;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Zero weapon window replies (Lapis/Lazuli upgrade and bonus stat costs). */
public class ZeroPoolGoldenTest {

    @Test
    public void inheritanceInfo() {
        assertBytes("8F0B 0101 01000000 6E000000 A2FC1700 92D51700 02000000 00000000 00000000 00", ZeroPool.inheritanceInfo(1, 110, 1572002, 1562002, 2, 0, 0));
    }

    @Test
    public void inheritanceComplete() {
        assertBytes("900B 00", ZeroPool.inheritanceComplete(false));
    }

    @Test
    public void costResult() {
        EgoEquipItemUpgradeType bonus = EgoEquipItemUpgradeType.AddBonusStat;
        EgoEquipItemUpgradeType potential = EgoEquipItemUpgradeType.ChangePotential;
        assertBytes("8A0B 00000000 50C30000 F4010000 000000", ZeroPool.egoEquipCreateUpgradeItemCostResult(bonus, bonus.getMesoCost(), bonus.getWpCost()));
        assertBytes("8A0B 01000000 A0860100 58020000 000000", ZeroPool.egoEquipCreateUpgradeItemCostResult(potential, potential.getMesoCost(), potential.getWpCost()));
    }
}
