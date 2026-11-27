package net.swordie.ms.world.shop;

import net.swordie.ms.connection.OutPacket;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.Assert.assertTrue;

/** Shop prices above 2,147,483,647 mesos: the column is a BIGINT and the dao reads it as a long. */
public class ShopPriceBigintTest {
    @Test
    public void priceColumnAndDaoHoldALong() throws Exception {
        String sql = Files.readString(Path.of("sql/migration/V348_Shop_Price_Bigint.sql"));
        assertTrue(sql.contains("ALTER TABLE shopitems MODIFY price BIGINT"));
        String dao = Files.readString(Path.of("src/main/java/net/swordie/orm/dao/NpcShopItemDao.java"));
        assertTrue(dao.contains("nsi.setPrice(resultSet.getLong(alias + \".price\"))"));
    }

    @Test
    public void priceAboveIntFitsTheItem() {
        NpcShopItem item = new NpcShopItem();
        item.setPrice(5_000_000_000L);
        assertTrue(item.getPrice() == 5_000_000_000L);
    }

    /** The shop window takes the price as 8 bytes: a price over the int range goes out whole. */
    @Test
    public void priceAboveIntIsEncodedAs8Bytes() {
        NpcShopItem item = new NpcShopItem();
        item.setItemID(2000000);
        item.setPrice(5_000_000_000L);
        OutPacket out = new OutPacket();
        item.encode(out, 0, 0);
        byte[] expected = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                .putLong(5_000_000_000L).array();
        byte[] data = out.getData();
        boolean found = false;
        for (int i = 0; i + 8 <= data.length && !found; i++) {
            found = Arrays.equals(Arrays.copyOfRange(data, i, i + 8), expected);
        }
        assertTrue(found);
    }
}
