package net.swordie.ms.handlers.social.module;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildEmblemImage;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.client.guild.GuildPermission;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class GuildEmblemUploadTest {
    @Test public void acceptsOnlySeventeenPixelPngAndJpeg() throws Exception {
        assertTrue(GuildEmblemImage.isValid(image("png", 17)));
        assertTrue(GuildEmblemImage.isValid(image("jpg", 17)));
        assertFalse(GuildEmblemImage.isValid(image("png", 18)));
        assertFalse(GuildEmblemImage.isValid(image("gif", 17)));
        assertFalse(GuildEmblemImage.isValid(new byte[]{1, 2, 3}));
    }

    @Test public void aTruncatedUploadKeepsThePreviousEmblemAndType() throws Exception {
        var chr = mock(Char.class);
        var member = mock(GuildMember.class);
        when(member.hasPermission(GuildPermission.EditMark)).thenReturn(true);
        var guild = new Guild(false);
        guild.setLevel(10);
        byte[] previous = image("png", 17);
        guild.setCustomMark(previous);
        guild.setCustomMarkType(1);
        var truncated = ByteBuffer.allocate(7).order(ByteOrder.LITTLE_ENDIAN)
                .put((byte) 1).put((byte) 2).putInt(100).put((byte) 0).array();
        GuildModule.handleSetMark(new InPacket(truncated), chr, guild, null, member);
        assertSame(previous, guild.getCustomMark());
        assertEquals(1, guild.getCustomMarkType());
        verify(chr).chatMessage("The emblem upload was incomplete or too large.");
    }

    private static byte[] image(String format, int size) throws Exception {
        var output = new ByteArrayOutputStream();
        assertTrue(ImageIO.write(new BufferedImage(size, size, BufferedImage.TYPE_INT_RGB), format, output));
        return output.toByteArray();
    }
}
