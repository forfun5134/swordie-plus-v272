package net.swordie.webapi.routes;

import jakarta.ws.rs.BadRequestException;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.constants.ServerFeatures.Preset;
import net.swordie.ms.constants.ServerFeatures.Scope;
import net.swordie.ms.world.WorldType;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** Saved presets apply through the built-ins' filter; names are checked before anything is written. */
public class UserPresetsTest {

    @Test
    public void builtInPresetsListAsBeforeWithNothingSkipped() {
        for (Map<String, Object> preset : UserPresets.builtIn(WorldType.Normal)) {
            assertEquals(false, preset.get("user"));
            assertEquals(List.of(), preset.get("skipped"));
            Preset p = UserPresets.builtInNamed((String) preset.get("name"));
            assertNotNull(p);
            Map<String, String> expected = new LinkedHashMap<>();
            p.getValueTexts().forEach((key, text) -> {
                Feature f = Feature.getByKey(key);
                if (f.getScope() == Scope.WORLD && f.isApplicableTo(WorldType.Normal)) {
                    expected.put(key, text);
                }
            });
            assertEquals(p.getName(), expected, preset.get("values"));
        }
        assertTrue(UserPresets.builtIn(WorldType.Normal).stream()
                .noneMatch(p -> Preset.HEROIC.getName().equals(p.get("name"))));
        assertTrue(UserPresets.builtIn(WorldType.Reboot).stream()
                .anyMatch(p -> Preset.HEROIC.getName().equals(p.get("name"))));
    }

    @Test
    public void unknownSharedAndInvalidKeysAreSkippedAndListed() {
        Feature world = Feature.MOB_SPAWN_RATE;
        Feature shared = Feature.AUTOSAVE_MINUTES;
        Map<String, String> texts = new LinkedHashMap<>();
        texts.put(world.getKey(), world.format(world.getDefaultValue()));
        texts.put("gone", "1");
        texts.put(shared.getKey(), "5");
        texts.put(Feature.CUSTOM_EXP_CURVE.getKey(), "maybe");
        UserPresets.Applied applied = UserPresets.applied(texts, WorldType.Normal, false);
        assertEquals(Map.of(world.getKey(), world.format(world.getDefaultValue())), applied.values());
        assertEquals(List.of("gone", shared.getKey(), Feature.CUSTOM_EXP_CURVE.getKey()), applied.skipped().stream()
                .map(s -> s.get("key")).toList());
        assertEquals(List.of("UNKNOWN_SETTING", "SHARED_SETTING", "INVALID_VALUE"), applied.skipped().stream()
                .map(s -> s.get("reason")).toList());
    }

    @Test
    public void names() {
        assertEquals("Mine", UserPresets.validName("  Mine  "));
        assertEquals("x".repeat(40), UserPresets.validName("x".repeat(40)));
        assertEquals("emoji count as one", "\ud83d\ude00".repeat(40), UserPresets.validName("\ud83d\ude00".repeat(40)));
        for (Object bad : new Object[]{null, 5, "", "  ", "x".repeat(41), "a\tb", "a\u0007b"}) {
            assertThrows(String.valueOf(bad), BadRequestException.class, () -> UserPresets.validName(bad));
        }
        assertEquals(Preset.GMS_LIKE, UserPresets.builtInNamed("gms-LIKE"));
        assertNull(UserPresets.builtInNamed("Mine"));
    }
}
