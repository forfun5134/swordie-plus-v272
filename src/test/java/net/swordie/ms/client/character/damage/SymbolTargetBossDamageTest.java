package net.swordie.ms.client.character.damage;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SymbolTargetData;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * v272 Character.wz AuthenticForce/01714000.img and 01714001.img info/specificTarget_bdR: from symbol Lv. 11 the
 * Grand Sacred Symbols give +20% damage on Baldrix (Tallahart) and Jupiter (Geardock).
 */
public class SymbolTargetBossDamageTest {

    private static final int TALLAHART = 1714000;
    private static final int GEARDOCK = 1714001;
    private static final int BALDRIX = 8881600;
    private static final int BALDRIX_LONG_ID = 8881608;
    private static final int JUPITER = 8882000;
    private static final int MAGICIAN = 212;

    @Before
    public void v272Data() {
        Assume.assumeTrue("no v272 Character.wz in " + ServerConstants.WZ_DIR, SymbolTargetData.get(TALLAHART) != null);
    }

    @Test
    public void theDataNamesTheBossesAndTheLevel() {
        SymbolTargetData.Target tallahart = SymbolTargetData.get(TALLAHART);
        assertEquals(20, tallahart.bossDamage());
        assertEquals(11, tallahart.symbolLevel());
        assertTrue(tallahart.mobs().contains(BALDRIX));
        assertTrue(tallahart.mobs().contains(BALDRIX_LONG_ID));
        SymbolTargetData.Target geardock = SymbolTargetData.get(GEARDOCK);
        assertNotNull(geardock);
        assertTrue(geardock.mobs().contains(JUPITER));
    }

    @Test
    public void peekAnswersOnceTheDataIsRead() {
        assertNotNull(SymbolTargetData.peek(TALLAHART));
    }

    private static Char wearing(int itemId, int level) {
        Equip symbol = new Equip();
        symbol.setItemId(itemId);
        symbol.initSymbolStats(level, 0, (short) MAGICIAN);
        Inventory worn = mock(Inventory.class);
        when(worn.getItems()).thenReturn(List.<Item>of(symbol));
        Char chr = mock(Char.class);
        when(chr.getEquippedInventory()).thenReturn(worn);
        when(chr.getTotalStat(any(BaseStat.class))).thenReturn(0);
        return chr;
    }

    private static Mob boss(int templateId) {
        Mob mob = mock(Mob.class);
        when(mob.getTemplateId()).thenReturn(templateId);
        when(mob.isBoss()).thenReturn(true);
        return mob;
    }

    @Test
    public void levelElevenAddsTwentyPercentOnItsBossOnly() {
        assertEquals(20, DamageCalc.getSymbolTargetBossDamage(wearing(TALLAHART, 11), boss(BALDRIX)));
        assertEquals(0, DamageCalc.getSymbolTargetBossDamage(wearing(TALLAHART, 10), boss(BALDRIX)));
        assertEquals(0, DamageCalc.getSymbolTargetBossDamage(wearing(TALLAHART, 11), boss(JUPITER)));
        assertEquals(20, DamageCalc.getSymbolTargetBossDamage(wearing(GEARDOCK, 11), boss(JUPITER)));
    }

    @Test
    public void theBonusCountsInAHit() {
        DamageCalc calc = new DamageCalc(wearing(TALLAHART, 11), 1, 2, 3);
        assertEquals(1200, calc.applyHitBonuses(boss(BALDRIX), 0, 1, 1000));
        assertEquals(1000, calc.applyHitBonuses(boss(JUPITER), 0, 1, 1000));
    }
}
