package net.swordie.ms;

import org.junit.Assert;
import org.junit.Test;

/**
 * Launch tokens ("MapleStory.exe WebStart &lt;token&gt;"): what the game and the web API accept (audit F-32, Review
 * Focus 3). Upstream lets the game send a used token again from the address that first used it (going back to the
 * login screen), so that replay stays allowed.
 */
public class LaunchTokenTest {

    private static final int USER_ID = 4242;
    private static final String HERE = "127.0.0.1";

    private static String newToken(String suffix) {
        String token = "9" + Math.abs(System.nanoTime() % 1_000_000) + suffix;
        Assert.assertTrue(Server.getInstance().addLaunchToken(token, USER_ID, false, Server.LAUNCH_TOKEN_MINUTES));
        return token;
    }

    @Test
    public void aLaunchTokenIsNotAWebLoginBeforeTheGameUsesIt() {
        String token = newToken("1");

        Assert.assertEquals(0, Server.getInstance().getUserIdFromAuthToken(token, false));
    }

    @Test
    public void aLaunchTokenStartsTheGame() {
        String token = newToken("2");

        Assert.assertEquals(USER_ID, Server.getInstance().getUserIdFromAuthToken(token, true, HERE));
    }

    @Test
    public void aUsedLaunchTokenIsRefusedFromAnotherAddress() {
        String token = newToken("3");
        Server.getInstance().getUserIdFromAuthToken(token, true, HERE);

        Assert.assertEquals(Server.GAME_TOKEN_WRONG_ADDRESS,
                Server.getInstance().getUserIdFromAuthToken(token, true, "192.168.1.50"));
    }

    @Test
    public void anExpiredLaunchTokenIsRefused() {
        String token = "8" + Math.abs(System.nanoTime() % 1_000_000) + "4";
        Server.getInstance().addLaunchToken(token, USER_ID, false, -1);

        Assert.assertEquals(0, Server.getInstance().getUserIdFromAuthToken(token, true, HERE));
    }

    /** F-32: the 9-10 digit game token sat on the command line and became a 24-hour web API session once used. */
    @Test
    public void aUsedLaunchTokenIsStillNotAWebLogin() {
        String token = newToken("5");
        Server.getInstance().getUserIdFromAuthToken(token, true, HERE);

        Assert.assertEquals(0, Server.getInstance().getUserIdFromAuthToken(token, false));
    }
}
