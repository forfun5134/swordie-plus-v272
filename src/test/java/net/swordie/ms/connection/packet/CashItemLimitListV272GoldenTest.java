package net.swordie.ms.connection.packet;

import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** GMS v272's answer to the Cash Shop's first request (type 53, the limits of the 16 limited items it shows). */
public class CashItemLimitListV272GoldenTest {
    private static final String NONE_BOUGHT = " 00000000 0040E0FD3B374F01 ";

    @Test
    public void limitListMatchesGms() {
        List<Integer> sns = List.of(110300036, 110300050, 110300067, 110300068, 110300093, 110300094, 110300095, 110300099, 110600042, 110600210, 130000111, 130000118, 130000120, 130000121, 130000122, 130000123);
        StringBuilder expected = new StringBuilder("6F01 01000000 03000000 10000000 ");
        for (String sn : "840B9306 920B9306 A30B9306 A40B9306 BD0B9306 BE0B9306 BF0B9306 C30B9306 6A9F9706 12A09706 EFA4BF07 F6A4BF07 F8A4BF07 F9A4BF07 FAA4BF07 FBA4BF07".split(" ")) {
            expected.append(sn).append(NONE_BOUGHT);
        }
        assertBytes(expected.toString(), CCashShop.cashItemLimitList(1, 3, sns));
    }
}
