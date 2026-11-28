package net.swordie.ms.handlers.user;

import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.Mockito;

/** Which field limits refuse a USER_SKILL_USE_REQUEST, as the v272 client and GMS do. */
public class SkillFieldLimitTest {

    private static Field field(int id, long fieldLimit) {
        Field field = Mockito.mock(Field.class);
        FieldInfo info = Mockito.mock(FieldInfo.class);
        Mockito.when(field.getId()).thenReturn(id);
        Mockito.when(field.getInfo()).thenReturn(info);
        Mockito.when(info.getFieldLimit()).thenReturn(fieldLimit);
        return field;
    }

    @Test
    public void ardentmillTakesTheMovementSkillsGmsCharges() {
        // Ardentmill 910001000 and Ariant 262010001 field limits (MoveSkillOnly, no SkillLimit); GMS charged Lethe's
        // Teleport there
        Assert.assertFalse(SkillHandler.refusesCast(field(910001000, 0x1000806cL), 192001004)); // Teleport
        Assert.assertFalse(SkillHandler.refusesCast(field(262010001, 0x1605e2e8L), 192001005)); // Ascend
        Assert.assertFalse(SkillHandler.refusesCast(field(910001000, 0x1000806cL), 2001009)); // magician Flash Jump
    }

    @Test
    public void adeleCanHighRiseInTheFreeMarket() {
        // Free Market field limit (MoveSkillOnly). The client floats on the key whatever the field says, so a refused
        // High Rise left Adele in the air with no NewFlying to end it (#bug-reports)
        Assert.assertFalse(SkillHandler.refusesCast(field(910000001, 0x104120ecL), 151001004)); // High Rise
        Assert.assertFalse(SkillHandler.refusesCast(field(910000001, 0x104120ecL), 151001002)); // Jaunt
    }

    @Test
    public void aSkillLimitFieldStillRefusesCasts() {
        Assert.assertTrue(SkillHandler.refusesCast(field(302050030, 0x8422faL), 192001004));
    }

    @Test
    public void aMoveOnlyFieldStillRefusesANonMovementSkill() {
        // Meteor Shower (2121006) is no movement skill
        Assert.assertTrue(SkillHandler.refusesCast(field(910001000, 0x1000806cL), 2121006));
    }

    @Test
    public void anOpenFieldTakesCasts() {
        Assert.assertFalse(SkillHandler.refusesCast(field(100000000, 0), 2121006));
    }
}
