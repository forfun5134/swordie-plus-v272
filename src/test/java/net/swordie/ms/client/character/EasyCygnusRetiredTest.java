package net.swordie.ms.client.character;

import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** GMS v272 has no Easy Cygnus: the boss window (BossParty.img) lists Cygnus Normal only. */
public class EasyCygnusRetiredTest {
    private static final int CYGNUS = 12;
    private static final int EASY_CYGNUS_MOB = 8850111;

    @Test
    public void theBossWindowHasNoEasyCygnusEntry() {
        long easy = DataTable.read("boss-ui-entries").rows().stream()
                .filter(r -> r.i("boss") == CYGNUS && r.i("difficulty") == 0).count();
        long normal = DataTable.read("boss-ui-entries").rows().stream()
                .filter(r -> r.i("boss") == CYGNUS && r.i("difficulty") == 1).count();
        assertEquals(0, easy);
        assertEquals(1, normal);
    }

    @Test
    public void theBossListOffersCygnusNormalOnly() {
        assertFalse(BossReadinessModule.getBosses().stream()
                .anyMatch(b -> b.name.equals("Cygnus") && b.difficulty.equals("Easy")));
        assertTrue(BossReadinessModule.getBosses().stream()
                .anyMatch(b -> b.name.equals("Cygnus") && b.difficulty.equals("Normal")));
    }

    @Test
    public void noBossCooldownCountsTheEasyCygnusMob() {
        assertTrue(BossCooldown.CygnusEasy.getTemplateIds().isEmpty());
        for (BossCooldown bc : BossCooldown.values()) {
            assertFalse(bc.name(), bc.getTemplateIds().contains(EASY_CYGNUS_MOB));
        }
    }
}
