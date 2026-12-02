package net.swordie.ms.constants;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Alchemy request recipe classification must stay distinct from ordinary crafting. */
public class SkillConstantsProfessionTest {

    @Test
    public void recognizesEquipmentAndSpecialMaterialExtractionRecipes() {
        assertTrue(SkillConstants.isDecompositionRecipe(92049000));
        assertTrue(SkillConstants.isDecompositionRecipe(92049002));
        for (int recipe = 92049003; recipe <= 92049006; recipe++) {
            assertTrue(SkillConstants.isDecompositionRecipe(recipe));
        }
    }

    @Test
    public void synthesisAndUnrelatedRecipesAreNotDecomposition() {
        assertFalse(SkillConstants.isDecompositionRecipe(92049001));
        assertFalse(SkillConstants.isDecompositionRecipe(92049007));
        assertFalse(SkillConstants.isDecompositionRecipe(92039000));
    }
}
