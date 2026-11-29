package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

/** A Burning request refused on the login screen, where the client shows no notice. */
public class BurningLoginRefusalTest {
    private static final int CHAR_ID = 7;
    private static final String REASON = "This login's Hyper Burning MAX character of this run is #bSomeone#k.";

    @Test
    public void theReasonWaitsForTheCharacterToEnterAField() {
        Char chr = MockUtil.createPlayer(CHAR_ID, CHAR_ID, "Refused", 1);
        Client login = mock(Client.class);
        chr.startCollectingChat();

        BurningModule.refuseAtLogin(login, chr, CHAR_ID, REASON);

        verify(login).write(any(OutPacket.class));
        assertEquals(List.of(), chr.stopCollectingChat());
        Client channel = mock(Client.class);
        chr.setClient(channel);
        chr.startCollectingChat();
        chr.write(new OutPacket(OutHeader.SET_FIELD));
        assertEquals(1, chr.stopCollectingChat().stream().filter(line -> line.contains(REASON)).count());
    }

    @Test
    public void aMissingCharacterIsOnlyLogged() {
        Client login = mock(Client.class);

        BurningModule.refuseAtLogin(login, null, CHAR_ID, REASON);

        verify(login, never()).write(any(OutPacket.class));
    }
}
