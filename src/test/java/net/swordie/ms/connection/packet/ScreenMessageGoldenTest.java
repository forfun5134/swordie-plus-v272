package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class ScreenMessageGoldenTest {

    @Test
    public void fameBuffNotice() {
        assertBytes("93013900596F752077696C6C20626520676976656E2061206275666620666F72"
                + "2072616973696E6720526F6666614465786C734E4C27732046616D652E",
                WvsContext.screenMessage("You will be given a buff for raising RoffaDexlsNL's Fame."));
    }
}
