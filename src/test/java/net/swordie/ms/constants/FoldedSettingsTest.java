package net.swordie.ms.constants;

import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.life.drop.CubeDrops;
import net.swordie.ms.life.drop.DropInfo;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** Settings folded into another one leave one way to turn each thing off, and the descriptions say how they relate. */
public class FoldedSettingsTest {
    private static final int ORDINARY_MOB = 100100;
    private static final int MOB_LEVEL = 150;

    @Test
    public void theFoldedSwitchesAreGone() {
        for (String key : List.of("cube_flame_drops", "cmd_burning", "cmd_stats")) {
            assertNull(key, Feature.getByKey(key));
        }
    }

    @Test
    public void theCubeAndFlameChanceAloneTurnsMonsterCubesOnAndOff() {
        Set<DropInfo> on = new HashSet<>();
        CubeDrops.add(on, ORDINARY_MOB, MOB_LEVEL, false, false,
                FeatureOverrides.worldValues(Map.of(Feature.MOB_CUBE_FLAME_CHANCE, 2)));
        assertEquals(2, on.size());
        Set<DropInfo> off = new HashSet<>();
        CubeDrops.add(off, ORDINARY_MOB, MOB_LEVEL, false, false,
                FeatureOverrides.worldValues(Map.of(Feature.MOB_CUBE_FLAME_CHANCE, 0)));
        assertTrue(off.isEmpty());
        assertTrue(Feature.MOB_CUBE_FLAME_CHANCE.getDescription().contains("0 = none"));
    }

    @Test
    public void pieceBoxesAreTurnedOffByTheirChanceOnly() {
        List<String> problems = new ArrayList<>();
        Map<Feature, Object> values = ServerFeatures.resolve(ServerFeatures.Preset.SWORDIE_PLUS,
                Map.of("piece_boxes", "0", "piece_box_chance", "0"), problems);
        assertEquals(problems.toString(), 1, problems.size());
        assertEquals(1, Feature.PIECE_BOXES.getMin());
        assertEquals(Feature.PIECE_BOXES.getDefaultValue(), values.get(Feature.PIECE_BOXES));
        assertEquals(0, values.get(Feature.PIECE_BOX_CHANCE));
        assertTrue(Feature.PIECE_BOX_CHANCE.getDescription().contains("0 = none"));
        assertTrue(Feature.PIECE_BOXES.getDescription().contains("Piece box chance to 0"));
    }

    @Test
    public void relatedSettingsSayHowTheyRelate() {
        assertTrue(Feature.FAMILIAR_SUMMON_GAUGE.getDescription()
                .contains("Only matters while " + Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE.getLabel() + " is off"));
        String luck = Feature.LUCK_BOOST.getDescription();
        assertTrue(luck, luck.contains(Feature.SCROLLS_ALWAYS_SUCCEED.getLabel())
                && luck.contains(Feature.STAR_FORCE_ALWAYS_SUCCEEDS.getLabel()));
        String vac = Feature.ITEM_VAC.getDescription();
        assertTrue(vac, vac.contains(Feature.AUTO_LOOT.getLabel()) && vac.contains(Feature.AUTO_LOOT_BOSS.getLabel()));
    }

    @Test
    public void everyOnlyMattersWhileNamesASetting() {
        Set<String> labels = new HashSet<>();
        for (Feature f : Feature.values()) {
            labels.add(f.getLabel());
        }
        Pattern p = Pattern.compile("Only matters while (.+?) (?:is|are) (?:on|off)");
        List<String> wrong = new ArrayList<>();
        for (Feature f : Feature.values()) {
            Matcher m = p.matcher(f.getDescription());
            while (m.find()) {
                for (String name : m.group(1).split(" or ")) {
                    if (!labels.contains(name)) {
                        wrong.add(f.getKey() + ": " + name);
                    }
                }
            }
        }
        assertTrue(wrong.toString(), wrong.isEmpty());
    }

    @Test
    public void heroicPresetLeavesMonsterCubesOn() {
        Map<Feature, Object> heroic = ServerFeatures.Preset.HEROIC.getValues();
        assertEquals(Feature.MOB_CUBE_FLAME_CHANCE.getDefaultValue(), heroic.get(Feature.MOB_CUBE_FLAME_CHANCE));
        assertFalse(ServerFeatures.preservedHeroicDropFeatures().isEmpty());
    }
}
