package net.swordie.ms.tools;

import org.junit.Test;

import static org.junit.Assert.*;

/** The roll harness rolls with one named world's settings: there is no server-wide set to fall back on. */
public class RollTestWorldTest {
    private static final int KRONOS = 45;

    @Test
    public void theWorldIsNamedByNumber() {
        assertEquals(KRONOS, RollTest.worldId(new String[]{"--server", "1000", "--world", "45"}));
        assertEquals(0, RollTest.worldId(new String[]{"--world", "0"}));
    }

    @Test
    public void withoutAWorldItDoesNotRoll() {
        for (String[] argv : new String[][]{{}, {"1000"}, {"--server", "1000"}, {"1000", "--world"}}) {
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> RollTest.worldId(argv));
            assertTrue(e.getMessage(), e.getMessage().startsWith("RollTest needs --world <id>"));
        }
    }

    @Test
    public void aWorldThatIsNotANumberIsAUsageError() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> RollTest.worldId(new String[]{"--world", "Bera"}));
        assertTrue(e.getMessage(), e.getMessage().startsWith("RollTest needs --world <id>"));
        assertTrue(e.getMessage(), e.getMessage().endsWith("Got \"Bera\"."));
    }
}
