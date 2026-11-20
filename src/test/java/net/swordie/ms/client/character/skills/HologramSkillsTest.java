package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.util.Position;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Hologram skills' levels and activations as GMS v272 has them (gms-1112-v272-friend1112c Quanah World Bosses). */
public class HologramSkillsTest {

    private static Equip withOptions(Integer... options) {
        Equip equip = new Equip();
        equip.getJewelOptions().setSkillOptions(List.of(options));
        return equip;
    }

    /** 22:22:59.973: the top with 4, 7, 9 for the one with 7, 3; Snipe gone, Chain Lightning at level 2 from 22:25:08. */
    @Test
    public void wornOptionsGiveTheLevels() {
        List<Item> before = List.of(withOptions(2), withOptions(11, 4), withOptions(7, 3), withOptions(5, 12, 4));
        Map<Integer, Integer> levels = HologramSkills.levels(before);
        Assert.assertEquals(1, (int) levels.get(80013192));
        Assert.assertEquals(1, (int) levels.get(80013194));
        Assert.assertEquals(2, (int) levels.get(80013196));
        Assert.assertEquals(1, (int) levels.get(80013200));
        List<Item> after = List.of(withOptions(2), withOptions(11), withOptions(4, 7, 9), withOptions(5, 12, 4));
        levels = HologramSkills.levels(after);
        Assert.assertNull(levels.get(80013194));
        Assert.assertEquals(2, (int) levels.get(80013196));
    }

    @Test
    public void anEquipmentSkillStopsAtLevelThree() {
        Map<Integer, Integer> levels = HologramSkills.levels(List.of(withOptions(2), withOptions(2), withOptions(2),
                withOptions(2)));
        Assert.assertEquals(3, (int) levels.get(80013192));
    }

    /** 22:13:46.625: Raging Blow and Chain Lightning in one packet, at the character, facing 0. */
    @Test
    public void baseActivationsAsGmsSendsThem() {
        Position at = new Position(1024, 61);
        assertBytes("A205A2E7C40402000000000088E7C404"
                        + "000400003D0000000000000000000100"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000000000008C"
                        + "E7C404000400003D0000000000000000"
                        + "00010000000200000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000000000",
                FieldPacket.registerExtraSkill(HologramSkills.ACTIVATION_SKILL, List.of(
                        HologramSkills.activation(80013192, at, false, 0),
                        HologramSkills.activation(80013196, at, false, 2))));
    }

    /** 22:13:44.683: Worldreaver after a Raging Blow hit, data index 5. */
    @Test
    public void anEnhancedActivationAsGmsSendsIt() {
        assertBytes("A205A2E7C40401000000000089E7C404"
                        + "FF0000003D0000000000000000000100"
                        + "00000500000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "0000000000000000000000",
                FieldPacket.registerExtraSkill(HologramSkills.ACTIVATION_SKILL, List.of(
                        HologramSkills.activation(80013193, new Position(255, 61), false, 5))));
    }

    /** Etc.wz GL_QuanahDungeon codes 16-20 and Skill.wz 80013218's projections. */
    @Test
    public void eachSimulationProgramHasItsProjection() {
        Assert.assertEquals(80013260, HologramSkills.projectionOf(80013259));
        Assert.assertEquals(80013262, HologramSkills.projectionOf(80013261));
        Assert.assertEquals(80013266, HologramSkills.projectionOf(80013265));
        Assert.assertEquals(80013268, HologramSkills.projectionOf(80013267));
        Assert.assertEquals(80013270, HologramSkills.projectionOf(80013269));
        Assert.assertEquals(0, HologramSkills.projectionOf(80013272));
    }
}
