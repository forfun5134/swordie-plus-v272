package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.loaders.containerclasses.MakingSkillRecipe;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.*;

public class SkillHandlerModuleProfessionTest {

    private MakingSkillRecipe.TargetElem target(int itemId, int count) {
        var target = new MakingSkillRecipe.TargetElem();
        target.setItemID(itemId);
        target.setCount(count);
        return target;
    }

    @Test
    public void checksOnlyTheSelectedResultAndItsWholeQuantity() {
        Char chr = mock(Char.class);
        when(chr.canHold(2000000, 4)).thenReturn(true);
        assertTrue(SkillHandlerModule.canHoldSelectedTarget(chr, target(2000000, 4)));
        verify(chr).canHold(2000000, 4);
        verifyNoMoreInteractions(chr);
    }

    @Test
    public void rejectsInvalidOrUnholdableOutputs() {
        Char chr = mock(Char.class);
        assertFalse(SkillHandlerModule.canHoldSelectedTarget(chr, null));
        assertFalse(SkillHandlerModule.canHoldSelectedTarget(chr, target(0, 1)));
        assertFalse(SkillHandlerModule.canHoldSelectedTarget(chr, target(2000000, 0)));
        assertFalse(SkillHandlerModule.canHoldSelectedTarget(chr, target(2000000, -1)));
        verifyNoInteractions(chr);
        when(chr.canHold(2000000, 3)).thenReturn(false);
        assertFalse(SkillHandlerModule.canHoldSelectedTarget(chr, target(2000000, 3)));
    }
    @Test
    public void mergesDuplicateIngredientsWithoutLosingCounts() {
        var recipe = new MakingSkillRecipe();
        recipe.addIngredient(4000000, 2);
        recipe.addIngredient(4000000, 3);
        recipe.addIngredient(4000001, 4);
        var ingredients = SkillHandlerModule.aggregateIngredients(recipe);
        assertEquals(2, ingredients.size());
        assertEquals(Integer.valueOf(5), ingredients.get(4000000));
        assertEquals(Integer.valueOf(4), ingredients.get(4000001));
    }

    @Test
    public void rejectsOverflowAndNegativeIngredientCounts() {
        var overflowed = new MakingSkillRecipe();
        overflowed.addIngredient(4000000, Integer.MAX_VALUE);
        overflowed.addIngredient(4000000, 1);
        assertNull(SkillHandlerModule.aggregateIngredients(overflowed));

        var negative = new MakingSkillRecipe();
        negative.addIngredient(4000000, -1);
        assertNull(SkillHandlerModule.aggregateIngredients(negative));
    }

}
