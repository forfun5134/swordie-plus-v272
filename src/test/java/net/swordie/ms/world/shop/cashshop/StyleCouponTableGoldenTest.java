package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.util.FileTime;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static net.swordie.ms.connection.packet.PacketBytes.hex;

/**
 * STYLE_COUPON_TABLE as GMS v272 sent it on Cash Shop entry (friend v272 logs, gms-1112-v272-friend1112 Cash Shop.txt
 * 19:04:49.358, 59,725 bytes after the opcode; the same rows in all five v272 Cash Shop entries, only the load time
 * differs): resources/data/cash-style-coupons-272.tsv must give it back byte for byte.
 */
public class StyleCouponTableGoldenTest {
    private static final long GMS_LOAD_TIME = 0x01DD71F1D4C0B900L;

    @Test
    public void tableMatchesGms() throws Exception {
        Path file = Paths.get(StyleCouponTableGoldenTest.class.getResource("/cashshop/style-coupon-table-272.hex").toURI());
        String gms = "CD0A" + Files.readString(file, StandardCharsets.US_ASCII).trim().toUpperCase();
        String ours = hex(CCashShop.styleCouponTable(
                FileTime.fromEpochMillis(FileTime.fromClientFileTime(GMS_LOAD_TIME)))).replace(" ", "");
        Assert.assertEquals(gms.length(), ours.length());
        Assert.assertEquals(gms, ours);
    }
}
