package net.swordie.ms.handlers;

import net.swordie.ms.client.Client;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class MachineIdPrefixTest {

    @Test
    public void hwidWins() {
        assertArrayEquals(new byte[]{(byte) 0xF0, 0x57, (byte) 0xA6, (byte) 0x9A, 0x6E, 0x64, 0x02, (byte) 0xD3,
                        (byte) 0xCE, (byte) 0xC8},
                LoginHandler.machineIdPrefixOf("F057A69A6E64_02D3CEC8", "02-11-22-33-44-55"));
    }

    // player 44's Mac: the login listed only the Wi-Fi C6-43-FE-19-0A-0C, MIGRATE_IN started with CA 41 2F 36 A7 FF
    @Test
    public void emptyHwidLeavesTheMachineIdUnknown() {
        assertArrayEquals(new byte[0], LoginHandler.machineIdPrefixOf("", "C6-43-FE-19-0A-0C, 00-00-00-00-00-00"));
        assertArrayEquals(new byte[0], LoginHandler.machineIdPrefixOf("", null));
    }

    @Test
    public void anotherHwidShapeIsNull() {
        assertNull(LoginHandler.machineIdPrefixOf(null, "not a mac"));
        assertNull(LoginHandler.machineIdPrefixOf("garbage", "02-11-22-33-44-55"));
    }

    @Test
    public void anUnknownMachineIdPassesAndAKnownOneIsCompared() {
        byte[] migrateIn = {(byte) 0xCA, 0x41, 0x2F, 0x36, (byte) 0xA7, (byte) 0xFF, 0, 0, 0, 0x43, 0, 0, 0, 0, 0x5D, 0x71};
        Client mac = new Client(null, new byte[4], new byte[4]);
        mac.setMachineID(new byte[0]);
        assertTrue(mac.hasCorrectMachineID(migrateIn));
        Client windows = new Client(null, new byte[4], new byte[4]);
        windows.setMachineID(LoginHandler.machineIdPrefixOf("F057A69A6E64_02D3CEC8", ""));
        assertFalse(windows.hasCorrectMachineID(migrateIn));
    }
}
