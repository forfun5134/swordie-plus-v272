package net.swordie.ms.client.soulcollection;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.SoulCollectionConstants;
import net.swordie.ms.loaders.SoulCollectionData;
import org.junit.BeforeClass;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** A soul's skill and page come from its Soul Collection page (Etc.wz SoulCollection.img), First Adversary's too. */
public class SoulSkillByPageTest {

    private static final int FIRST_ADVERSARY = 39;
    private static final int BEEFY_FIRST_ADVERSARY_SOUL = 2591818; // 39/soulList/0/0
    private static final int MAGNIFICENT_FIRST_ADVERSARY_SOUL = 2591826; // 39/soulList/8/0
    private static final int DOWNPOUR_OF_BLADES = 80003963; // 39/soulSkill
    private static final int DELUGE_OF_ARROWS = 80003964; // 39/soulSkillH

    @BeforeClass
    public static void page() {
        SoulCollectionData.add(BEEFY_FIRST_ADVERSARY_SOUL, FIRST_ADVERSARY, 0);
        SoulCollectionData.add(MAGNIFICENT_FIRST_ADVERSARY_SOUL, FIRST_ADVERSARY, SoulCollectionData.HIDDEN_SLOT);
        SoulCollectionData.setSkills(FIRST_ADVERSARY, DOWNPOUR_OF_BLADES, DELUGE_OF_ARROWS);
    }

    private static int soulOption(int soulItem) {
        return 1 + soulItem % ItemConstants.SOUL_ITEM_BASE_ID;
    }

    @Test
    public void aWeaponSoulFindsItsPage() {
        assertEquals(FIRST_ADVERSARY, SoulCollectionData.getSlotBySoulOption(soulOption(MAGNIFICENT_FIRST_ADVERSARY_SOUL)).boss());
        assertNull(SoulCollectionData.getSlotBySoulOption(0));
    }

    @Test
    public void theMagnificentSoulGivesThePagesHiddenSkill() {
        assertEquals(DELUGE_OF_ARROWS, SoulCollectionConstants.getSoulSkillFromSoulID(soulOption(MAGNIFICENT_FIRST_ADVERSARY_SOUL)));
        assertEquals(DOWNPOUR_OF_BLADES, SoulCollectionConstants.getSoulSkillFromSoulID(soulOption(BEEFY_FIRST_ADVERSARY_SOUL)));
    }
}
