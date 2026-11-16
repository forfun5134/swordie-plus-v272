package net.swordie.ms.life.drop;

import net.swordie.ms.life.drop.EquipDropCatalog.Entry;
import net.swordie.ms.life.drop.EquipDropCatalog.Kind;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * A monster drops the catalog equipment of its level band (its level plus or minus 10), and only to a killer within
 * 10 levels of it.
 */
public class EquipDropCatalogTest {

    private static List<Entry> tiers(int... tiers) {
        List<Entry> entries = new ArrayList<>();
        for (int i = 0; i < tiers.length; i++) {
            entries.add(new Entry(1_000_000 + i, Kind.ARMOR, tiers[i], 0));
        }
        return entries;
    }

    private static List<Integer> tiersOf(List<Entry> entries) {
        return entries.stream().map(Entry::tier).sorted().collect(Collectors.toList());
    }

    @Test
    public void aLevel60MonsterCoversTiers50To70() {
        Assert.assertEquals(List.of(50, 60, 70), tiersOf(EquipDropCatalog.bracket(tiers(40, 50, 60, 70, 80), 60)));
    }

    @Test
    public void aLevel50MonsterIncludesBothEnds() {
        Assert.assertEquals(List.of(40, 60), tiersOf(EquipDropCatalog.bracket(tiers(20, 40, 60, 80), 50)));
    }

    @Test
    public void aLevel155MonsterHasNoBracket() {
        Assert.assertTrue(EquipDropCatalog.bracket(tiers(120, 130, 140), 155).isEmpty());
    }

    @Test
    public void aLevel0MonsterHasNoBracket() {
        Assert.assertTrue(EquipDropCatalog.bracket(tiers(20, 40), 0).isEmpty());
    }

    @Test
    public void tenLevelsAwayStillCounts() {
        Assert.assertTrue(EquipDropCatalog.inLevelGap(70, 60));
        Assert.assertTrue(EquipDropCatalog.inLevelGap(50, 60));
    }

    @Test
    public void elevenLevelsAwayDoesNot() {
        Assert.assertFalse(EquipDropCatalog.inLevelGap(71, 60));
        Assert.assertFalse(EquipDropCatalog.inLevelGap(49, 60));
    }
}
