package net.swordie.ms.client.character.avatar;

import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;

/**
 * Class ears in the character list and the field: GMS v272 sends the ear style (Mercedes 1, Adele 3) and 0 for the
 * draw-elf-ear byte (SELECT_WORLD_RESULT, Login log 1618: Mercedes 2312 style 1, Adele 15110 style 3; the same in
 * USER_ENTER_FIELD).
 */
public class ClassEarsLookTest {

    private static byte[] encode(EarStyle style, boolean drawElfEar) {
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(style);
        al.setDrawElfEar(drawElfEar);
        OutPacket out = new OutPacket();
        al.encode(out);
        return out.getData();
    }

    @Test
    public void drawElfEarIsNeverSent() {
        Assert.assertArrayEquals(encode(EarStyle.Elf, false), encode(EarStyle.Elf, true));
    }

    @Test
    public void earStyleIsSent() {
        Assert.assertFalse(Arrays.equals(encode(EarStyle.Elf, false), encode(EarStyle.Normal, false)));
        Assert.assertFalse(Arrays.equals(encode(EarStyle.Flora2, false), encode(EarStyle.Flora, false)));
    }
}
