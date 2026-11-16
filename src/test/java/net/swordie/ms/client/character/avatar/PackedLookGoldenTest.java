package net.swordie.ms.client.character.avatar;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The 120-byte packed look, byte for byte, for looks that hit each item-type flag (overall, shield, katara, cash weapon). */
public class PackedLookGoldenTest {

    private static AvatarLook look(int weapon, int sticker, Integer... equips) {
        AvatarLook al = new AvatarLook(true);
        al.setGender(1);
        al.setSkin(2);
        al.setFace(21012);
        al.setHair(41234);
        al.setJob(112);
        al.setWeaponId(weapon);
        al.setWeaponStickerId(sticker);
        al.setHairEquips(new ArrayList<>(List.of(equips)));
        return al;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    private static void check(String expected, AvatarLook al) {
        String got = hex(al.getPackedLook120());
        if (expected.isEmpty()) {
            System.out.println("GOLDEN " + got);
            Assert.assertNotNull("no expected bytes", System.getProperty("golden.record"));
            return;
        }
        Assert.assertEquals(expected, got);
    }

    @Test
    public void overallShieldCashWeapon() {
        check("056020AA1339E87F3010002F210128800008807920C1110000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000001D",
                look(1302000, 1702224, 1002140, 1012057, 1022048, 1032024, 1122000, 1052075, 1072001, 1082002, 1102000, 1132000, 1092030));
    }

    @Test
    public void kataraNoSticker() {
        check("056020AA1339E87F3010000D20072880000880022000100000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000001D",
                look(1332000, 0, 1002140, 1012057, 1022048, 1032024, 1122000, 1042003, 1062007, 1082002, 1102000, 1132000, 1342000));
    }
}
