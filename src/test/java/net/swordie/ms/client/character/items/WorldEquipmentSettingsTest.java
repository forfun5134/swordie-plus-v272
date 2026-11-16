package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.ItemGrade;
import net.swordie.ms.enums.ItemOptionType;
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

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

/** Equip odds and randomized equips follow the world that owns them, over one neutral template. */
public class WorldEquipmentSettingsTest {
    private static final int BERA = WorldId.Bera.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();
    private static final int HAT = 1002140; // a template only this test puts in ItemData
    private static final int COPIES = 40;
    private static final Map<Feature, Object> BERA_SETTINGS = Map.of(Feature.LUCK_BOOST, 150,
            Feature.SCROLLS_ALWAYS_SUCCEED, false, Feature.PRIME_LINE_CHANCE, 0);
    private static final Map<Feature, Object> KRONOS_SETTINGS = Map.of(Feature.LUCK_BOOST, 1000,
            Feature.SCROLLS_ALWAYS_SUCCEED, true, Feature.PRIME_LINE_CHANCE, 100);

    @Rule
    public StandInDatabase db = new StandInDatabase(); // ItemConstants reads the database as it loads

    private EquipItemInfo template;
    private EquipItemInfo previousTemplate;
    private Set<ItemOption> previousOptions;

    @Before
    public void worldsAndTemplate() {
        FeatureOverrides.setWorld(BERA, BERA_SETTINGS);
        FeatureOverrides.setWorld(KRONOS, KRONOS_SETTINGS);
        template = new EquipItemInfo();
        template.setItemId(HAT);
        template.setrLevel((short) 140);
        template.setTuc((short) 7);
        template.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
        previousTemplate = ItemData.getEquips().put(HAT, template);
        previousOptions = ItemData.equipCubeItemOptions;
        ItemData.equipCubeItemOptions = Set.of(option(10041), option(20041), option(30041), option(40041));
    }

    @After
    public void restore() {
        if (previousTemplate == null) {
            ItemData.getEquips().remove(HAT);
        } else {
            ItemData.getEquips().put(HAT, previousTemplate);
        }
        ItemData.equipCubeItemOptions = previousOptions;
        FeatureOverrides.clear();
    }

    @Test
    public void oddsAndConstructionUseOwningWorld() throws Exception {
        FeatureValues bera = ServerFeatures.forWorld(BERA);
        FeatureValues kronos = ServerFeatures.forWorld(KRONOS);

        // the legacy formula's results at luck_boost 150 and 1000, pinned from the code before it took a world
        int[] inputOdds = {7500, 2000, 400, 90, 10};
        int[] originalOdds = inputOdds.clone();
        int[] expectedBeraOdds = {6250, 3000, 600, 135, 15};
        int[] expectedKronosOdds = {0, 5000, 4000, 900, 100};
        assertArrayEquals(expectedBeraOdds, GameConstants.boostedOdds(inputOdds, bera));
        assertArrayEquals(expectedKronosOdds, GameConstants.boostedOdds(inputOdds, kronos));
        assertArrayEquals(originalOdds, inputOdds);
        assertEquals(1.5, GameConstants.luckBoost(bera), 0);
        assertEquals(10.0, GameConstants.luckBoost(kronos), 0);

        assertEquals("no chance stays no chance", 0, GameConstants.boosted(0, kronos));
        assertEquals(2, GameConstants.boosted(1, bera));
        assertEquals(10, GameConstants.boosted(1, kronos));
        assertEquals(45, GameConstants.boosted(30, bera));
        assertEquals("capped at 100%", 100, GameConstants.boosted(70, bera));
        assertEquals(450, GameConstants.boosted(300, 1000, bera));
        assertEquals(1000, GameConstants.boosted(300, 1000, kronos));
        for (int i = 0; i < COPIES; i++) {
            assertFalse(GameConstants.rollScrollSuccess(0, bera));
            assertTrue("every scroll works in Kronos", GameConstants.rollScrollSuccess(0, kronos));
            assertTrue("70% at 150% luck is a sure success", GameConstants.rollScrollSuccess(70, bera));
        }

        int legendary = ItemGrade.Legendary.getVal();
        assertEquals(100_000, ItemConstants.getPrimeLineChance(0, false, 1, legendary, bera));
        assertEquals(10_000, ItemConstants.getPrimeLineChance(0, false, 2, legendary, bera));
        assertEquals(1_000_000, ItemConstants.getPrimeLineChance(0, false, 2, legendary, kronos));
        assertEquals(90_000, ItemConstants.getTierUpChance(ItemConstants.RED_CUBE, 1, bera));
        assertEquals(600_000, ItemConstants.getTierUpChance(ItemConstants.RED_CUBE, 1, kronos));

        Map<String, String> beforeTemplate = fields(template);
        boolean beraCopyWithoutPotential = false;
        for (int i = 0; i < COPIES; i++) {
            Equip kronosCopy = ItemData.getEquipDeepCopy(HAT, true, (short) 0, kronos);
            ItemGrade grade = ItemGrade.getGradeByOption(kronosCopy.getOptionBase(0));
            assertNotEquals("luck_boost 1000 leaves no chance of no potential", ItemGrade.None, grade);
            for (int line = 1; line < 3; line++) {
                assertEquals("three lines, each of the item's rank", grade,
                        ItemGrade.getGradeByOption(kronosCopy.getOptionBase(line)));
            }
            Equip beraCopy = ItemData.getEquipDeepCopy(HAT, true, (short) 0, bera);
            beraCopyWithoutPotential |= beraCopy.getOptionBase(0) == 0;
        }
        assertTrue("62.5% of Bera's copies have no potential (none of 40 is about 1 in 10^17)",
                beraCopyWithoutPotential);
        Map<String, String> templateAfterBothCreations = fields(template);
        assertEquals(beforeTemplate, templateAfterBothCreations);

    }

    private static void award(Char chr, Equip equip) {
        chr.getEquipInventory().getItems().add(equip);
    }

    private static ItemOption option(int id) {
        ItemOption option = new ItemOption();
        option.setId(id);
        option.setOptionType(ItemOptionType.AnyEquip.getVal());
        option.setWeight(1);
        return option;
    }

    /** Every value the template holds, so a change to any of them shows. */
    private static Map<String, String> fields(EquipItemInfo info) throws IllegalAccessException {
        Map<String, String> values = new TreeMap<>();
        for (Field field : EquipItemInfo.class.getDeclaredFields()) {
            if (!Modifier.isStatic(field.getModifiers())) {
                field.setAccessible(true);
                values.put(field.getName(), String.valueOf(field.get(info)));
            }
        }
        return values;
    }
}
