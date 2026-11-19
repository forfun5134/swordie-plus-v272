package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.assertFalse;

public class ArcaneInstanceHelperSaveTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void aRefusedClearSchedulesNoRetry() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.ARCANE_WEEKLY_MINIGAMES, true));
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setUserId(301);
        chr.getAvatarData().getCharacterStat().setLevel(140);
        assertFalse(new ArcaneInstanceHelper().recordArcaneClear(chr, ArcaneWeekly.CONTENTS[3]));
    }

    @Test
    public void aClearOutsideAHeroicWorldSchedulesNoRetry() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        assertFalse(new ArcaneInstanceHelper().recordArcaneClear(chr, ArcaneWeekly.CONTENTS[2]));
    }
}
