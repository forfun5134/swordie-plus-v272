package net.swordie.ms;

import net.swordie.ms.client.User;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** An account is in the game when it is logged in and its connection, or the transfer it is in, is still open. */
public class ServerIsPlayingTest {

    private static final int USER_ID = 42;

    private static User user(boolean disconnected) {
        User user = Mockito.mock(User.class);
        Mockito.when(user.getId()).thenReturn(USER_ID);
        Mockito.when(user.isClientDisconnected()).thenReturn(disconnected);
        return user;
    }

    private static Server server(boolean loggedIn, User live, User inTransfer) {
        Server server = Mockito.mock(Server.class, Mockito.CALLS_REAL_METHODS);
        Mockito.doReturn(loggedIn).when(server).isUserLoggedIn(Mockito.any());
        Mockito.doReturn(live).when(server).getUserById(USER_ID);
        Mockito.doReturn(inTransfer).when(server).getUserFromTransfer(USER_ID);
        return server;
    }

    @Test
    public void loggedInWithAnOpenConnectionOrTransfer() {
        User asked = user(false);
        assertTrue(server(true, user(false), null).isPlaying(asked));
        assertTrue(server(true, null, user(false)).isPlaying(asked));
    }

    @Test
    public void notLoggedInGoneOrDisconnected() {
        User asked = user(false);
        assertFalse(server(false, user(false), null).isPlaying(asked));
        assertFalse(server(true, null, null).isPlaying(asked));
        assertFalse(server(true, user(true), null).isPlaying(asked));
    }
}
