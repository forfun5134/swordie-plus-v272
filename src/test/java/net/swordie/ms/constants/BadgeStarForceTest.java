package net.swordie.ms.constants;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.enums.EnchantStat;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * GMS: Star Force on the pottable badges (Ghost Ship Exorcist 1182060, Sengoku Hakase 1182273) adds stats per star
 * but no ATT or Magic ATT, unlike armor from 16 stars. Inspector's Mapae (1182311) is the exception: its stars add
 * ATT. All three go up to 22 stars.
 */
public class BadgeStarForceTest {
    @Test
    public void legacyBadgesSkipTheArmorAttTable() throws Exception {
        String src = Files.readString(Path.of("src/main/java/net/swordie/ms/constants/GameConstants.java"));
        assertTrue(src.contains("} else if (!ItemConstants.isNoStarForceAttBadge(itemId)) {"));
        assertTrue(ItemConstants.isNoStarForceAttBadge(1182060));
        assertTrue(ItemConstants.isNoStarForceAttBadge(1182273));
    }

    @Test
    public void inspectorsMapaeKeepsItsAtt() {
        assertTrue(ItemConstants.isBadge(ItemConstants.INSPECTORS_MAPAE));
        assertFalse(ItemConstants.isNoStarForceAttBadge(ItemConstants.INSPECTORS_MAPAE));
        assertFalse(ItemConstants.isNoStarForceAttBadge(1004422)); // armor
    }

    @Test
    public void pottableBadgesGoTo22Stars() {
        assertEquals(22, ItemConstants.getItemStarLimit(1182060));
        assertEquals(22, ItemConstants.getItemStarLimit(1182273));
        assertEquals(22, ItemConstants.getItemStarLimit(ItemConstants.INSPECTORS_MAPAE));
    }

    private static int totalBoost(int itemId, EnchantStat stat) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        equip.setiIncReq((short) 160); // the star force band comes from the required level
        int total = 0;
        for (short chuc = 0; chuc < 22; chuc++) {
            total += GameConstants.getEquipStatBoost(equip, stat, chuc);
        }
        return total;
    }

    @Test
    public void legacyBadgeStarsAddStatsButNoAtt() {
        for (int badge : new int[]{1182060, 1182273}) {
            assertEquals(0, totalBoost(badge, EnchantStat.PAD));
            assertEquals(0, totalBoost(badge, EnchantStat.MAD));
            assertTrue(totalBoost(badge, EnchantStat.STR) > 0);
        }
    }

    @Test
    public void mapaeAndArmorStarsStillAddAtt() {
        assertTrue(totalBoost(ItemConstants.INSPECTORS_MAPAE, EnchantStat.PAD) > 0);
        assertTrue(totalBoost(1004422, EnchantStat.PAD) > 0);
    }
}
