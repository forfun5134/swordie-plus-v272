package net.swordie.ms.client.jobs.flora;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.life.Summon;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Illium's Elder Crystal packets as GMS v272 sends them (2234 Channel 1): each charge is SUMMONED_UPGRADE_STAGE 1712
 * (type 2, charge, state) and then SUMMONED_EFFECT 1710 type 2; the form change at 150 adds EFFECT type 3.
 */
public class ElderCrystalPacketsGoldenTest {

    private static Summon crystal(int objectId, int charge) {
        Char owner = mock(Char.class);
        when(owner.getId()).thenReturn(0x00C71409);
        Summon crystal = new Summon(-1);
        crystal.setChr(owner);
        crystal.setObjectId(objectId);
        crystal.setCount(charge);
        crystal.setState(Illium.getCrystalStateByCharge(charge));
        return crystal;
    }

    @Test
    public void chargeLikeGms() {
        Summon crystal = crystal(0x0CCA15, 129);
        assertBytes("B006 0914C700 15CA0C00 02000000 81000000 02000000", Summoned.summonUpgradeStage(crystal, 2, 0, 0));
        assertBytes("AE06 0914C700 15CA0C00 02000000", Summoned.effect(crystal, 2, 0));
    }

    @Test
    public void formChangeAtFullChargeLikeGms() {
        Summon crystal = crystal(831502, 150);
        assertBytes("B006 0914C700 0EB00C00 02000000 96000000 04000000", Summoned.summonUpgradeStage(crystal, 2, 0, 0));
        assertBytes("AE06 0914C700 0EB00C00 03000000 00000000", Summoned.effect(crystal, 3, 0));
    }

    @Test
    public void crystalSkillLikeGms() {
        Summon crystal = crystal(0x0CCA15, 129);
        assertBytes("B006 0914C700 15CA0C00 03000000", Summoned.summonUpgradeStage(crystal, 3, 0, 0));
        assertBytes("AE06 0914C700 15CA0C00 04000000 B1031109 00", Summoned.effect(crystal, 4, 152110001));
    }

    @Test
    public void stateStaysTwoFromSixtyUntilFullCharge() {
        Assert.assertEquals(1, Illium.getCrystalStateByCharge(34));
        Assert.assertEquals(2, Illium.getCrystalStateByCharge(101));
        Assert.assertEquals(2, Illium.getCrystalStateByCharge(149));
        Assert.assertEquals(4, Illium.getCrystalStateByCharge(150));
    }
}
