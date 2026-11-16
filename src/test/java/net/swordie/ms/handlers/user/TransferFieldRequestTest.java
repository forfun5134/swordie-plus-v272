package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.field.Field;
import org.junit.Test;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** USER_TRANSFER_FIELD_REQUEST: back from the Cash Shop when empty, a portal by name otherwise. */
public class TransferFieldRequestTest {

    private static byte[] portalRequest(String name) {
        byte[] text = name.getBytes(StandardCharsets.US_ASCII);
        byte[] out = new byte[1 + 1 + 4 + 2 + text.length];
        out[6] = (byte) text.length;
        System.arraycopy(text, 0, out, 8, text.length);
        return out;
    }

    @Test
    public void anEmptyRequestLeavesTheCashShop() {
        Client c = mock(Client.class);
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(c.getChr()).thenReturn(chr);
        when(c.getChannelInstance()).thenReturn(mock(Channel.class));
        MigrationHandler.handleUserTransferFieldRequest(c, new InPacket(new byte[0]));
        verify(chr).setInCashShop(false);
        verify(chr).setChangingChannel(true);
    }

    @Test
    public void aPortalThatIsNotThereAnswersTheClient() {
        Client c = mock(Client.class);
        Char chr = mock(Char.class);
        Field field = mock(Field.class);
        FieldInfo info = mock(FieldInfo.class);
        when(c.getChr()).thenReturn(chr);
        when(chr.getField()).thenReturn(field);
        when(field.getInfo()).thenReturn(info);
        when(info.getPortalByName(anyString())).thenReturn(null);
        MigrationHandler.handleUserTransferFieldRequest(c, new InPacket(portalRequest("out00")));
        verify(chr).chatMessage("This portal seems to lead to nowhere...");
        verify(chr).dispose();
    }
}
