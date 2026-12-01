package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Test;

import java.io.StringReader;
import java.util.HexFormat;
import java.util.List;

import static org.junit.Assert.*;

public class BeautyCatalogTest {
    private static final BeautyCatalog.Styles STYLES = new BeautyCatalog.Styles() {
        public List<Integer> all(boolean hair) { return hair ? List.of(30020, 30000, 31000, 32000, 30020) : List.of(20000, 21000, 22000); }
        public boolean exists(int style) { return List.of(30000, 30020, 31000, 32000, 39000, 20000, 21000, 22000).contains(style); }
    };

    private BeautyCatalog parse(String config) throws Exception {
        return BeautyCatalog.read(new StringReader(config), 0x0807060504030201L, STYLES);
    }

    @Test public void curatedListsRetainOrderDeduplicateAndAreImmutable() throws Exception {
        var catalog = parse("5150040.male=30020,30000,30020\n5150040.female=31000\n");
        assertEquals(List.of(30020, 30000), catalog.find(5150040).male());
        assertEquals(List.of(31000), catalog.find(5150040).female());
        assertThrows(UnsupportedOperationException.class, () -> catalog.find(5150040).male().add(30000));
    }

    @Test public void allFiltersByClientGenderAndKeepsUnisexStylesInBothLists() throws Exception {
        var catalog = parse("5152053.male=all\n5152053.female=all\n5150040.male=all\n5150040.female=\n");
        assertEquals(List.of(5150040, 5152053), catalog.entries().stream().map(BeautyCatalog.Entry::couponId).toList());
        assertEquals(List.of(20000, 22000), catalog.find(5152053).male());
        assertEquals(List.of(21000, 22000), catalog.find(5152053).female());
        assertEquals(List.of(30020, 30000, 32000), catalog.find(5150040).male());
        assertTrue(catalog.find(5150040).female().isEmpty());
        var hair = parse("5150040.male=all\n5150040.female=all\n").find(5150040);
        assertEquals(List.of(31000, 32000), hair.female());
    }

    @Test public void genderMatchesAllEntriesInBothClientJumpTablesAcrossEveryIdRange() {
        int[] hairGenders = {0, 1, 2, 0, 1, 0, 0, 1, 1, 2};
        int[] faceGenders = {0, 1, 2, 0, 1, 0, 1, 0, 1, 2};
        for (int range : new int[]{30000, 40000, 60000, 70000}) {
            for (int block = 0; block < 10; block++) {
                assertEquals(hairGenders[block], BeautyCatalog.styleGender(range + block * 1000 + 7));
            }
        }
        for (int range : new int[]{20000, 50000, 80000}) {
            for (int block = 0; block < 10; block++) {
                assertEquals(faceGenders[block], BeautyCatalog.styleGender(range + block * 1000 + 123));
            }
        }
    }

    @Test public void rejectsInvalidAppearanceKindsMissingDataAndIncompleteConfiguration() {
        for (String config : List.of(
                "5150040.male=20000\n5150040.female=31000",
                "5152053.male=30000\n5152053.female=21000",
                "5150040.male=39990\n5150040.female=31000",
                "5150040.male=30000", "5150040.male=bad\n5150040.female=31000",
                "5150040.other=30000", "2000000.male=30000\n2000000.female=31000",
                "5150040.male=31000\n5150040.female=31000",
                "5150040.male=30000\n5150040.female=30000",
                "5152053.male=21000\n5152053.female=21000",
                "5152053.male=20000\n5152053.female=20000",
                "5150040.male=32000,39000\n5150040.female=39000,32000")) {
            assertThrows(config, IllegalArgumentException.class, () -> parse(config));
        }
    }

    @Test public void fullCatalogMatchesTheClientDecoderIncludingBothGenderGroups() throws Exception {
        var catalog = parse("5150040.male=30000\n5150040.female=31000\n");
        // Format fixture from the v271.5 decoder, not an official captured server packet.
        String record = "00000000" + "58954e00" + "00000000"
                + "00803ed5deb19d01" + "0000647763712f02"
                + "02000000"
                + "00" + "00000000" + "01000000" + "30750000" + "00000000"
                + "01" + "00000000" + "01000000" + "18790000" + "00000000";
        byte[] expected = HexFormat.of().parseHex("9b0a00" + "0102030405060708" + "01000000" + record);
        var packet = CCashShop.beautyCatalog(catalog, false);
        assertEquals(OutHeader.CASH_SHOP_BEAUTY_CATALOG_RESULT.getValue(), packet.getHeader());
        assertArrayEquals(expected, packet.getData());
        expected[2] = 1;
        assertArrayEquals(expected, CCashShop.beautyCatalog(catalog, true).getData());
        assertArrayEquals(HexFormat.of().parseHex("9c0a58954e0001" + record),
                CCashShop.beautyData(catalog, 5150040).getData());
    }

    @Test public void unknownCouponGetsAnExplicitAbsentReply() throws Exception {
        var catalog = parse("5150040.male=all\n5150040.female=all\n");
        var reply = new InPacket(CCashShop.beautyData(catalog, 5152999).getData());
        assertEquals(2716, reply.decodeShort());
        assertEquals(5152999, reply.decodeInt());
        assertEquals(0, reply.decodeByte());
        assertEquals(0, reply.getUnreadAmount());
    }
}
