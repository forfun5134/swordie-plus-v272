package net.swordie.ms.handlers.user;

import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.TransferInfo;
import net.swordie.ms.world.World;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * A migrate in that arrives before the login connection it came from has closed waits for that close (state Removed),
 * and only then takes the character: a wake of the wait without the close goes on waiting, the time runs out on the
 * full wait, and an interrupt never lets the character in.
 */
public class MigrateInWaitTest {

    private static final int WORLD = 52;
    private static final int CHANNEL = 2;
    private static final int CHAR_ID = 288;
    private static final String IP = "test";

    private Client newClient;
    private Client loginClient;
    private User user;
    private Channel channel;
    private Server server;
    private TransferInfo info;

    @Before
    public void setUp() {
        newClient = mock(Client.class);
        when(newClient.getIP()).thenReturn(IP);
        loginClient = mock(Client.class);
        when(loginClient.getIP()).thenReturn(IP);
        when(loginClient.hasCorrectMachineID(any())).thenReturn(true);
        user = mock(User.class);
        when(loginClient.getUser()).thenReturn(user);
        channel = mock(Channel.class);
        when(channel.getChannelId()).thenReturn(CHANNEL);
        World world = mock(World.class);
        when(world.getChannelById(CHANNEL)).thenReturn(channel);
        info = new TransferInfo(loginClient, user, null, channel);
        server = mock(Server.class);
        when(server.getTransferInfo(anyInt(), anyInt())).thenReturn(info);
        when(server.getWorldById(WORLD)).thenReturn(world);
    }

    @Test
    public void aWakeWithoutTheCloseWaitsOnUntilTheLoginConnectionCloses() throws Exception {
        Thread loginSide = new Thread(() -> {
            pause(100);
            synchronized (info.getState()) {
                info.getState().notifyAll();
            }
            pause(300);
            info.setState(TransferInfo.State.Removed);
        });
        MigrationHandler.Transfer transfer;
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            loginSide.start();
            transfer = MigrationHandler.acceptTransfer(newClient, WORLD, CHAR_ID, new byte[16], 5000);
        }
        loginSide.join();
        assertNotNull(transfer);
        assertEquals(CHANNEL, transfer.channelId());
        assertEquals(TransferInfo.State.Complete, info.getState().getState());
        verify(newClient, never()).close();
        verify(channel).removeClientFromTransfer(CHAR_ID);
        verify(server).addUser(user);
    }

    @Test
    public void aWakeWithoutTheCloseDoesNotEndTheWaitEarly() throws Exception {
        Thread loginSide = new Thread(() -> {
            pause(50);
            synchronized (info.getState()) {
                info.getState().notifyAll();
            }
        });
        long start = System.nanoTime();
        MigrationHandler.Transfer transfer;
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            loginSide.start();
            transfer = MigrationHandler.acceptTransfer(newClient, WORLD, CHAR_ID, new byte[16], 400);
        }
        long waitedMs = (System.nanoTime() - start) / 1_000_000;
        loginSide.join();
        assertNull(transfer);
        assertTrue("waited " + waitedMs + " ms", waitedMs >= 400);
        assertEquals(TransferInfo.State.Initial, info.getState().getState());
        verify(newClient).close();
        verify(server, never()).addUser(any());
    }

    @Test
    public void anInterruptedWaitNeverLetsTheCharacterIn() {
        MigrationHandler.Transfer transfer;
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            Thread.currentThread().interrupt();
            transfer = MigrationHandler.acceptTransfer(newClient, WORLD, CHAR_ID, new byte[16], 5000);
        } finally {
            assertTrue(Thread.interrupted());
        }
        assertNull(transfer);
        assertEquals(TransferInfo.State.Initial, info.getState().getState());
        verify(newClient).close();
        verify(server, never()).addUser(any());
    }

    @Test
    public void aClosedLoginConnectionIsTakenWithoutWaiting() {
        info.setState(TransferInfo.State.Removed);
        MigrationHandler.Transfer transfer;
        try (MockedStatic<Server> servers = mockStatic(Server.class)) {
            servers.when(Server::getInstance).thenReturn(server);
            transfer = MigrationHandler.acceptTransfer(newClient, WORLD, CHAR_ID, new byte[16], 5000);
        }
        assertNotNull(transfer);
        verify(newClient, never()).close();
    }

    private static void pause(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
