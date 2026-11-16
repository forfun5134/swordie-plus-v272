package net.swordie.ms.handlers.life;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.ShopDlg;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * What the v271 Crystal Collector reads before it prices a crystal. It refuses on its own, with no request to
 * the server, so a wrong record or period only shows as "That item can no longer be sold." or "0 Mesos".
 */
public class CrystalCollectorTest {
    /** SHOP_COLLECTOR_INIT: the header and the fields before the price period count. */
    private static final int PERIOD_COUNT_OFFSET = 32;
    private static final WorldId WORLD = WorldId.Bera;

    @Before
    public void worldSettings() {
        FeatureOverrides.setWorld(WORLD.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    /** A character whose account is in the world, so its prices are that world's. */
    private static Char player() {
        Account account = new Account(0, WORLD.getVal());
        Char chr = new Char();
        chr.setAccount(account);
        return chr;
    }

    /** The client prices a crystal only from the listed periods (0x140C56530); the one after the list goes elsewhere. */
    @Test
    public void listedPeriodsCoverACrystalDroppedToday() {
        ByteBuffer data = ByteBuffer.wrap(ShopDlg.shopCollectorInit(player()).getData()).order(ByteOrder.LITTLE_ENDIAN);
        data.position(PERIOD_COUNT_OFFSET);
        int listed = data.getInt();
        OutPacket encodedNow = new OutPacket();
        encodedNow.encodeFT(FileTime.currentTime());
        long today = ByteBuffer.wrap(encodedNow.getData()).order(ByteOrder.LITTLE_ENDIAN).getLong();
        boolean covered = false;
        for (int period = 0; period < listed; period++) {
            long start = data.getLong();
            long end = data.getLong();
            covered |= start <= today && today < end;
            int crystals = data.getInt();
            data.position(data.position() + crystals * 16); // int name, long price, int icon
        }
        assertTrue("a crystal dropped today has a listed price", covered);
    }

    @Test
    public void thePeriodAfterTheListIsTheCurrentOne() {
        ByteBuffer data = ByteBuffer.wrap(ShopDlg.shopCollectorInit(player()).getData()).order(ByteOrder.LITTLE_ENDIAN);
        data.position(PERIOD_COUNT_OFFSET);
        int listed = data.getInt();
        long lastListedStart = 0;
        for (int period = 0; period < listed; period++) {
            lastListedStart = data.getLong();
            data.getLong();
            int crystals = data.getInt();
            data.position(data.position() + crystals * 16);
        }
        assertEquals(lastListedStart, data.getLong());
        data.getLong();
        int crystals = data.getInt();
        data.position(data.position() + crystals * 16);
        assertFalse("nothing follows the current period", data.hasRemaining());
    }

}
