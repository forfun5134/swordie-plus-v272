package net.swordie.ms.client.character.avatar;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

/**
 * The look's weapon block (sticker, weapon, sub weapon, ear, hue, two bytes, weapon motion, 9 part flags), byte for
 * byte against a GMS USER_ENTER_FIELD of a cane with a cash weapon on gun motion.
 */
public class WeaponMotionLookGoldenTest {

    private static final String GMS_WEAPON_BLOCK = "4AFD1900E5C81400ADA114000000000000000000000003000000010101010101010101";
    private static final int EMPTY_LOOK_PREFIX = 22;

    private static String hex(byte[] data, int from, int len) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < from + len; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void gunMotionOnCashWeapon() {
        AvatarLook al = new AvatarLook(true);
        al.setGender(1);
        al.setJob(2412);
        al.setEarStyle(EarStyle.Normal);
        al.setWeaponStickerId(1703242);
        al.setWeaponId(1362149);
        al.setSubWeaponId(1352109);
        al.setWeaponMotion(3);
        OutPacket out = new OutPacket();
        al.encode(out);
        byte[] data = out.getData();
        Assert.assertEquals(GMS_WEAPON_BLOCK, hex(data, EMPTY_LOOK_PREFIX, GMS_WEAPON_BLOCK.length() / 2));
    }

    @Test
    public void motionSurvivesTheLookCopy() {
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        al.setWeaponMotion(2);
        Assert.assertEquals(2, al.deepCopy().getWeaponMotion());
    }

    @Test
    public void onlyTheFourListMotionsAreValid() {
        Assert.assertTrue(WeaponMotion.isValid(0));
        Assert.assertTrue(WeaponMotion.isValid(3));
        Assert.assertFalse(WeaponMotion.isValid(4));
        Assert.assertFalse(WeaponMotion.isValid(-1));
        Assert.assertEquals("use=3", WeaponMotion.recordValue(3));
    }
}
