package net.swordie.ms.handlers;

import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertNull;

public class MachineIdPrefixTest {

    @Test
    public void hwidWins() {
        assertArrayEquals(new byte[]{(byte) 0xF0, 0x57, (byte) 0xA6, (byte) 0x9A, 0x6E, 0x64, 0x02, (byte) 0xD3,
                        (byte) 0xCE, (byte) 0xC8},
                LoginHandler.machineIdPrefixOf("F057A69A6E64_02D3CEC8", "02-11-22-33-44-55"));
    }

    @Test
    public void emptyHwidFallsBackToFirstNonZeroMac() {
        assertArrayEquals(new byte[]{0x02, 0x00, 0x5E, 0x10, 0x20, (byte) 0xAB},
                LoginHandler.machineIdPrefixOf("", "00-00-00-00-00-00, 02-00-5E-10-20-AB, 06-00-5E-30-40-CD"));
    }

    @Test
    public void nothingUsableIsNull() {
        assertNull(LoginHandler.machineIdPrefixOf("", "00-00-00-00-00-00"));
        assertNull(LoginHandler.machineIdPrefixOf("", null));
        assertNull(LoginHandler.machineIdPrefixOf(null, "not a mac"));
    }
}
