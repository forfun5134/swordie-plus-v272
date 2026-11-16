package net.swordie.ms.client.character.potential;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.CharPotGrade;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import org.junit.Assert;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;

/**
 * Circulators with a set rank (Item.wz 0270 condition + String Consume "reset ... to Legendary/Unique"; the client's
 * confirmation names the rank for 2702002 and 2702006) and the value-only ones (Chaos, Black). Lines 2 and 3 roll below
 * the Ability rank, as in every GMS Honor EXP reset (Evan Inner Ability Reset 20:33:42).
 */
public class CirculatorRollTest {

    private static final int LEGENDARY_CIRCULATOR = 2702006;
    private static final int UNIQUE_CIRCULATOR = 2702002;
    private static final int BLACK_CIRCULATOR = 2702007;

    private static Char charWithLines(byte grade) {
        Char chr = new Char();
        chr.setPotentials(new HashSet<>());
        for (byte key = 1; key <= 3; key++) {
            chr.getPotentials().add(new CharacterPotential(0, key, 70000000 + key, grade * 10 + 1, grade));
        }
        return chr;
    }

    @Test
    public void legendaryCirculatorPutsLineOneAtLegendary() {
        Char chr = charWithLines((byte) CharPotGrade.Epic.ordinal());

        List<CharacterPotential> lines = chr.getPotentialMan().rollCirculator(0, LEGENDARY_CIRCULATOR, null);

        Assert.assertEquals(3, lines.size());
        Assert.assertEquals(CharPotGrade.Legendary.ordinal(), lines.get(0).getGrade());
        for (CharacterPotential line : lines.subList(1, 3)) {
            Assert.assertTrue(line.getGrade() == CharPotGrade.Epic.ordinal() || line.getGrade() == CharPotGrade.Unique.ordinal());
        }
    }

    @Test
    public void linesTwoAndThreeAreBelowTheAbilityRank() {
        for (int i = 0; i < 200; i++) {
            Assert.assertEquals(CharPotGrade.Rare.ordinal(), CharacterPotentialMan.rollLowerLineGrade((byte) CharPotGrade.Epic.ordinal()));
            byte unique = CharacterPotentialMan.rollLowerLineGrade((byte) CharPotGrade.Unique.ordinal());
            Assert.assertTrue(unique == CharPotGrade.Rare.ordinal() || unique == CharPotGrade.Epic.ordinal());
            Assert.assertEquals(CharPotGrade.Rare.ordinal(), CharacterPotentialMan.rollLowerLineGrade((byte) CharPotGrade.Rare.ordinal()));
        }
    }

    @Test
    public void uniqueCirculatorPutsLineOneAtUnique() {
        Char chr = charWithLines((byte) CharPotGrade.Rare.ordinal());

        List<CharacterPotential> lines = chr.getPotentialMan().rollCirculator(0, UNIQUE_CIRCULATOR, null);

        Assert.assertEquals(CharPotGrade.Unique.ordinal(), lines.get(0).getGrade());
        for (CharacterPotential line : lines.subList(1, 3)) {
            Assert.assertTrue(line.getGrade() < CharPotGrade.Unique.ordinal());
        }
    }

    @Test
    public void blackCirculatorKeepsRankAndAbilities() {
        byte legendary = (byte) CharPotGrade.Legendary.ordinal();
        Char chr = charWithLines(legendary);

        List<CharacterPotential> lines = chr.getPotentialMan().rollCirculator(0, BLACK_CIRCULATOR, null);

        for (CharacterPotential line : lines) {
            Assert.assertEquals(70000000 + line.getKey(), line.getSkillID());
            Assert.assertEquals(legendary, line.getGrade());
            Assert.assertTrue(line.getSlv() > 30 && line.getSlv() <= 40);
        }
    }

    @Test
    public void conditionLimitsTheRanks() {
        ItemInfo legendary = new ItemInfo();
        legendary.setConditionMinGrade(0);
        legendary.setConditionMaxGrade(2);

        Assert.assertTrue(legendary.allowsGrade(CharPotGrade.Unique.ordinal()));
        Assert.assertFalse(legendary.allowsGrade(CharPotGrade.Legendary.ordinal()));
        Assert.assertTrue(new ItemInfo().allowsGrade(CharPotGrade.Legendary.ordinal()));
    }
}
