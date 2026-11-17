package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * star_force_blue_max_stars: an equip at its max stars loses AmazingHyperUpgradeChecked (the client draws its stars
 * blue) only while the world of the character holding it has the setting on.
 */
public class StarForceMaxStarColourTest {
    private static final int HAT = 1002141; // a template only this test puts in ItemData
    private static final short LEVEL = 150; // 30 stars
    private static final short CHECKED = (short) ItemState.AmazingHyperUpgradeChecked.getVal();

    @Rule
    public StandInDatabase db = new StandInDatabase(); // ItemConstants reads the database as it loads

    private EquipItemInfo previousTemplate;

    @Before
    public void template() {
        EquipItemInfo template = new EquipItemInfo();
        template.setItemId(HAT);
        template.setrLevel(LEVEL);
        template.setTuc((short) 7);
        template.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        previousTemplate = ItemData.getEquips().put(HAT, template);
    }

    @After
    public void restore() {
        if (previousTemplate == null) {
            ItemData.getEquips().remove(HAT);
        } else {
            ItemData.getEquips().put(HAT, previousTemplate);
        }
        FeatureOverrides.clear();
    }

    @Test
    public void offByDefaultAndInEveryPreset() {
        assertEquals(Boolean.FALSE, Feature.STAR_FORCE_BLUE_MAX_STARS.getDefaultValue());
        assertEquals("yellow on the official servers", Boolean.FALSE, Feature.STAR_FORCE_BLUE_MAX_STARS.getVanillaValue());
        assertEquals(Boolean.FALSE, ServerFeatures.Preset.SWORDIE_PLUS.getValues().get(Feature.STAR_FORCE_BLUE_MAX_STARS));
        assertEquals(Boolean.FALSE, ServerFeatures.Preset.CASUAL.getValues().get(Feature.STAR_FORCE_BLUE_MAX_STARS));
        assertEquals(Boolean.FALSE, ServerFeatures.Preset.GMS_LIKE.getValues().get(Feature.STAR_FORCE_BLUE_MAX_STARS));
        assertEquals(Boolean.FALSE, ServerFeatures.Preset.HEROIC.getValues().get(Feature.STAR_FORCE_BLUE_MAX_STARS));
    }

    @Test
    public void blueAtMaxStarsWhileOn() {
        Equip equip = heldBy(player(true));
        assertEquals(30, GameConstants.getMaxStars(equip));

        equip.setChuc((short) 29);
        assertEquals("below max the flag stays", CHECKED, equip.getHyperUpgrade());
        equip.setChuc((short) 30);
        assertEquals("as before the setting: max stars clear the flag", 0, equip.getHyperUpgrade());
    }

    @Test
    public void yellowAtMaxStarsWhileOff() {
        Equip equip = heldBy(player(false));

        equip.setChuc((short) 30);
        assertEquals("the flag stays at max stars", CHECKED, equip.getHyperUpgrade());
    }

    @Test
    public void turningItOffGivesTheFlagBack() {
        Equip equip = heldBy(player(true));
        equip.setChuc((short) 30);
        assertEquals(0, equip.getHyperUpgrade());

        equip.setInventory(player(false).getEquipInventory());
        equip.recalcEnchantmentStats(); // as Char.initEquips does at login
        assertEquals(CHECKED, equip.getHyperUpgrade());
    }

    @Test
    public void heldByNoOneFollowsTheServerDefault() {
        Equip equip = newEquip();
        equip.setChuc((short) 30);
        assertEquals(CHECKED, equip.getHyperUpgrade());
    }

    @Test
    public void turningItOnTakesTheFlag() {
        Equip equip = heldBy(player(false));
        equip.setChuc((short) 30);
        assertEquals(CHECKED, equip.getHyperUpgrade());

        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.STAR_FORCE_BLUE_MAX_STARS, true));
        equip.recalcEnchantmentStats();
        assertEquals(0, equip.getHyperUpgrade());
    }

    private static Char player(boolean blueStars) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.STAR_FORCE_BLUE_MAX_STARS, blueStars));
        return WorldTestUtil.player(WorldType.Normal, WorldId.Bera);
    }

    private static Equip heldBy(Char chr) {
        Equip equip = newEquip();
        equip.setInventory(chr.getEquipInventory());
        return equip;
    }

    private static Equip newEquip() {
        Equip equip = ItemData.getEquipDeepCopy(HAT, false, (short) 0, ServerFeatures.forServer());
        assertEquals("a new equip has the flag", CHECKED, equip.getHyperUpgrade());
        return equip;
    }
}
