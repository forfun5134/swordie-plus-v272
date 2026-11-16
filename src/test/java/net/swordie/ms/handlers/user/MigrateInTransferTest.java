package net.swordie.ms.handlers.user;

import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** A migrate in nobody expected (no transfer waiting) closes the connection and goes no further. */
public class MigrateInTransferTest {

    @Test
    public void aMigrateWithoutATransferIsClosed() {
        Client client = mock(Client.class);
        Server server = mock(Server.class);
        when(server.getTransferInfo(anyInt(), anyInt())).thenReturn(null);
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            assertNull(MigrationHandler.acceptTransfer(client, 0, 1, new byte[16]));
        }
        verify(client).close();
    }
}
