package net.swordie.ms.world;

import org.junit.Assert;
import org.junit.Test;

/**
 * What decides whether a restart or a shutdown may go ahead, and what players are told. Starting either for real ends
 * the JVM, so that part is checked on a running server.
 */
public class RestartManagerTest {

    @Test
    public void aRestartWithNothingToBringTheServerBackIsRefusedAndNamesTheScript() {
        String refusal = RestartManager.refusal(false, false);

        Assert.assertNotNull(refusal);
        Assert.assertTrue(refusal, refusal.contains("Start Server.bat"));
        Assert.assertFalse(refusal, refusal.contains("Start Test Server.bat"));
    }

    @Test
    public void aRestartWithTheLoopGoesAhead() {
        Assert.assertNull(RestartManager.refusal(false, true));
    }

    @Test
    public void aShutdownNeedsNothingToBringTheServerBack() {
        Assert.assertNull(RestartManager.refusal(true, false));
        Assert.assertNull(RestartManager.refusal(true, true));
    }

    @Test
    public void playersAreToldWhichOneIsComing() {
        Assert.assertEquals("[Notice] The server restarts in 10 minutes. Everything is saved first.",
                RestartManager.notice(false, 600));
        Assert.assertEquals("[Notice] The server shuts down in 10 minutes. Everything is saved first.",
                RestartManager.notice(true, 600));
        Assert.assertEquals("[Notice] The server shuts down in 30 seconds. Everything is saved first.",
                RestartManager.notice(true, 30));
    }

    @Test
    public void aShutdownSaysHowTheServerComesBack() {
        Assert.assertEquals("[Notice] The server is restarting now. Back in a minute or two.",
                RestartManager.goingDownNotice(false));
        Assert.assertEquals("[Notice] The server is shutting down now.", RestartManager.goingDownNotice(true));
    }
}
