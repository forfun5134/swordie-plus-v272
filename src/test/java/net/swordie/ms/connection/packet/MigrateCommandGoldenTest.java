package net.swordie.ms.connection.packet;

import net.swordie.ms.constants.GameConstants;
import org.junit.Test;

import java.net.InetAddress;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertFalse;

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

    @Test
    public void theChannelAddressLooksLikeAnOutsideServer() throws Exception {
        InetAddress address = InetAddress.getByAddress(GameConstants.SERVER_IP);
        int first = GameConstants.SERVER_IP[0] & 0xff;
        int second = GameConstants.SERVER_IP[1] & 0xff;
        int third = GameConstants.SERVER_IP[2] & 0xff;
        boolean documentationRange = (first == 192 && second == 0 && third == 2)
                || (first == 198 && second == 51 && third == 100)
                || (first == 203 && second == 0 && third == 113);
        assertFalse("the client crashes on channel entry with a loopback, private or reserved channel address",
                address.isLoopbackAddress() || address.isAnyLocalAddress() || address.isLinkLocalAddress()
                        || address.isSiteLocalAddress() || address.isMulticastAddress() || documentationRange);
    }
}
