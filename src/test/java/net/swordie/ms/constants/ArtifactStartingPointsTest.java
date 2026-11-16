package net.swordie.ms.constants;

import net.swordie.ms.world.WorldConfig;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.settings.WorldFeatureService;
import net.swordie.ms.world.settings.WorldFeatureStore;
import net.swordie.ms.world.settings.WorldInventory;
import org.junit.Test;
import java.sql.SQLException;
import java.util.*;
import static org.junit.Assert.*;

public class ArtifactStartingPointsTest {
    @Test public void launcherDefinitionDefaultsToOfficialAndValidatesLevelOneCapacity() {
        var feature=ServerFeatures.Feature.getByKey("heroic_artifact_starting_points");
        assertNotNull("Launcher setting must be discoverable",feature);
        assertEquals(ServerFeatures.Type.INT,feature.getType());
        assertEquals(0,feature.getDefaultValue());assertEquals(0,feature.getVanillaValue());
        assertFalse(feature.isRestartRequired());
        assertEquals(10100,feature.parse("10100"));
        for(String invalid:List.of("-1","10101","1.5","2147483648"))assertNull(invalid,feature.parse(invalid));
        // one world set up from the defaults: its reset value is the export's default for the world setting
        var defaults=new FeatureValues(FeatureOverrides.worldScope(ServerFeatures.defaults()));
        var world=new WorldFeatureService(()->{throw new SQLException("no database");});
        world.load(Map.of(1,new WorldFeatureStore.Profile(1,WorldFeatureStore.Origin.LEGACY,null,
                WorldFeatureStore.CATALOGUE_REVISION,0,defaults,defaults)),new WorldInventory.Snapshot(
                Map.of(1,new WorldConfig.Descriptor(1,"Bera",WorldType.Normal,true,2)),Set.of()));
        var definitions=DefinitionsExport.definitions(world).getJSONArray("features");
        var exported=definitions.toList().stream().map(row->(Map<?,?>)row)
                .filter(row->feature.getKey().equals(row.get("key"))).findFirst().orElseThrow();
        assertEquals("int",exported.get("type"));assertEquals("0",exported.get("default"));
        assertEquals("world",exported.get("scope"));
        assertEquals("0",exported.get("vanilla"));assertEquals(10100,exported.get("max"));
        assertEquals(ServerFeatures.Category.ACCOUNTS.name(),exported.get("category"));
    }

    @Test public void savedStartingPointsSurvivePresetsButMissingOrInvalidUsesZero() {
        var feature=ServerFeatures.Feature.getByKey("heroic_artifact_starting_points");
        assertNotNull(feature);
        for(var preset:ServerFeatures.Preset.values()) {
            assertEquals(0,ServerFeatures.resolve(preset,Map.of(),new ArrayList<>()).get(feature));
            assertEquals(500,ServerFeatures.resolve(preset,Map.of(feature.getKey(),"500"),new ArrayList<>()).get(feature));
            var problems=new ArrayList<String>();
            assertEquals(0,ServerFeatures.resolve(preset,Map.of(feature.getKey(),"-1"),problems).get(feature));
            assertEquals(1,problems.size());
        }
    }
}
