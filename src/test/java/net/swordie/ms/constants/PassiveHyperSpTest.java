package net.swordie.ms.constants;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;

import java.util.Map;

/** Passive Hyper Skill points: the 9 of the "after 200" setting, or GMS's 5 (140, 150, 165, 180, 190) without it. */
public class PassiveHyperSpTest {

    private static Char player() {
        Char chr = new Char();
        chr.setAccount(new Account(301, WorldId.Bera.getVal()));
        return chr;
    }

    @After
    public void restore() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @Test
    public void withTheSettingEveryPassiveGetsAPoint() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.HYPER_SP_EVERY_PASSIVE, true));
        Assert.assertEquals(9, SkillConstants.getTotalPassiveHyperSpByLevel(player(), (short) 255));
        Assert.assertEquals(1, SkillConstants.getHyperPassiveSkillSpByLv(player(), 215));
    }

    @Test
    public void withoutItTheLastPointComesAt190AsInGms() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.HYPER_SP_EVERY_PASSIVE, false));
        Assert.assertEquals(5, SkillConstants.getTotalPassiveHyperSpByLevel(player(), (short) 190));
        Assert.assertEquals(5, SkillConstants.getTotalPassiveHyperSpByLevel(player(), (short) 255));
        Assert.assertEquals(1, SkillConstants.getHyperPassiveSkillSpByLv(player(), 165));
        Assert.assertEquals(0, SkillConstants.getHyperPassiveSkillSpByLv(player(), 215));
    }
}
