package net.swordie.ms.constants;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.potential.CharacterPotential;
import net.swordie.ms.enums.CharPotGrade;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The chance an Inner Ability reset raises the rank (resources/data/inner-ability-rank-up.tsv). In 198 GMS Honor EXP
 * resets (Evan Inner Ability Reset 20:33:42-20:37) the rank went up once in 63 resets at Epic and once in 123 at
 * Unique, and never down; Nexon's published table for the system is 100 / 2 / 1 % with Honor EXP and 30 / 10 % with
 * a Miracle Circulator.
 */
public class InnerAbilityRankUpChanceTest {

    private static final int MIRACLE_CIRCULATOR = 5062800;
    private static final int ROLLS = 300;
    private static final FeatureValues OFFICIAL_ODDS = FeatureOverrides.worldValues(Map.of());

    private static Char charWithLines(CharPotGrade grade) {
        Char chr = new Char();
        chr.setPotentials(new HashSet<>());
        for (byte key = 1; key <= 3; key++) {
            chr.getPotentials().add(new CharacterPotential(0, key, 70000000 + key, 1, (byte) grade.ordinal()));
        }
        return chr;
    }

    @Test
    public void honorResetsRankUpAtTheGmsRates() {
        Assert.assertEquals(100, GameConstants.getCharPotRankUpChance(CharPotGrade.Rare));
        Assert.assertEquals(2, GameConstants.getCharPotRankUpChance(CharPotGrade.Epic));
        Assert.assertEquals(1, GameConstants.getCharPotRankUpChance(CharPotGrade.Unique));
        Assert.assertEquals(0, GameConstants.getCharPotRankUpChance(CharPotGrade.Legendary));
    }

    @Test
    public void miracleCirculatorHasItsOwnRates() {
        Assert.assertEquals(30, GameConstants.getCharPotMiracleRankUpChance(CharPotGrade.Epic));
        Assert.assertEquals(10, GameConstants.getCharPotMiracleRankUpChance(CharPotGrade.Unique));
        Assert.assertEquals(0, GameConstants.getCharPotMiracleRankUpChance(CharPotGrade.Legendary));
    }

    @Test
    public void everyRankHasARow() {
        for (CharPotGrade grade : CharPotGrade.values()) {
            int honor = GameConstants.getCharPotRankUpChance(grade);
            int miracle = GameConstants.getCharPotMiracleRankUpChance(grade);
            Assert.assertTrue(grade + " honor " + honor, honor >= 0 && honor <= 100);
            Assert.assertTrue(grade + " miracle " + miracle, miracle >= honor && miracle <= 100);
        }
    }

    @Test
    public void aRareAbilityIsEpicAfterOneMiracleCirculator() {
        for (int i = 0; i < ROLLS; i++) {
            Char chr = charWithLines(CharPotGrade.Rare);
            var lines = chr.getPotentialMan().rollCirculator(0, MIRACLE_CIRCULATOR, OFFICIAL_ODDS);
            Assert.assertEquals(CharPotGrade.Epic.ordinal(), lines.get(0).getGrade());
        }
    }

    @Test
    public void aLegendaryAbilityStaysLegendary() {
        Set<Integer> ranks = new HashSet<>();
        for (int i = 0; i < ROLLS; i++) {
            Char chr = charWithLines(CharPotGrade.Legendary);
            ranks.add((int) chr.getPotentialMan().rollCirculator(0, MIRACLE_CIRCULATOR, OFFICIAL_ODDS).get(0).getGrade());
        }
        Assert.assertEquals(Set.of(CharPotGrade.Legendary.ordinal()), ranks);
    }

    @Test
    public void aResetNeverLowersTheRank() {
        for (int i = 0; i < ROLLS; i++) {
            Char chr = charWithLines(CharPotGrade.Unique);
            int rank = chr.getPotentialMan().rollCirculator(0, MIRACLE_CIRCULATOR, OFFICIAL_ODDS).get(0).getGrade();
            Assert.assertTrue(rank == CharPotGrade.Unique.ordinal() || rank == CharPotGrade.Legendary.ordinal());
        }
    }
}
