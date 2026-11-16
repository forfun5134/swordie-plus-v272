package net.swordie.ms.connection.packet;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** MIGRATE_COMMAND: the last int is 3 on the way into the Cash Shop and 0 on the way out. */
public class MigrateCommandGoldenTest {

    private static final short CASH_SHOP_PORT = 8788;

    private static String serverIp() {
        StringBuilder sb = new StringBuilder();
        for (byte b : GameConstants.SERVER_IP) {
            sb.append(String.format("%02X", b & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void enteringTheCashShop() {
        assertBytes("1F0001" + serverIp() + "542203000000",
                ClientSocket.migrateCommand(true, CASH_SHOP_PORT, ClientSocket.MigrateTarget.CashShop));
    }

    @Test
    public void leavingTheCashShopAndChannelChanges() {
        assertBytes("1F0001" + serverIp() + "542200000000", ClientSocket.migrateCommand(true, CASH_SHOP_PORT));
    }
}
