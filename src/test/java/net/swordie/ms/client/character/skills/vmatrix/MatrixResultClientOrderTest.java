package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Test;

/** The 272 client reads type 3 of this result as one int after type and code; no GMS packet of it exists yet. */
public class MatrixResultClientOrderTest {

    private static final int CORE = 0x12345678;

    @Test
    public void extendResultCarriesTheCoreAsClientOrderStaticOnly() {
        PacketBytes.assertBytes("F901 03000000 00000000 78563412", V271Matrix.result(V271Matrix.REQ_SPECIAL_EXTEND, 0, CORE));
    }

    @Test
    public void resetResultHasNoBody() {
        PacketBytes.assertBytes("F901 06000000 00000000", V271Matrix.result(V271Matrix.REQ_RESET, 0));
    }
}
