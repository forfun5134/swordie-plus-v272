package net.swordie.ms.world.shop;

import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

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
}
