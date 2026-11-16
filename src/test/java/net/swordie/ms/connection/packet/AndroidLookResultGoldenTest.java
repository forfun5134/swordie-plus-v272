package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class AndroidLookResultGoldenTest {
    private static final int OWNER = 0x009659B8;
    private static final String LOOK_START = "000B00000000 0F630000 9C010000 00 B28F0000";

    @Test
    public void otherLook() {
        AvatarLook look = new AvatarLook(true);
        look.setGender(0);
        look.setSkin(11);
        look.setEncodedFace(0x630F);
        look.setJob(412);
        look.setEncodedHair(0x8FB2);
        look.setEarStyle(EarStyle.Normal);
        OutPacket packet = AndroidPacket.otherLook(OWNER, look);
        String expected = ("A102 01000000 B8599600 " + LOOK_START).replace(" ", "");
        assertEquals(expected, PacketBytes.hex(packet).replace(" ", "").substring(0, expected.length()));
    }
}
