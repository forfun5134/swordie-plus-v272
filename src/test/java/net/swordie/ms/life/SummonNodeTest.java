package net.swordie.ms.life;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import org.junit.Assert;
import org.junit.Test;

import java.util.Set;

/** A summon is created only for a skill whose Skill.wz entry has a summon node (or is listed as accepted without one). */
public class SummonNodeTest {

    private static SkillInfo skill(boolean summonNode) {
        SkillInfo si = new SkillInfo();
        si.setSummon(summonNode);
        return si;
    }

    @Test
    public void skillWithSummonNodeSpawns() {
        Assert.assertTrue(SummonNode.canSpawn(skill(true), 5341007, Set.of()));
    }

    @Test
    public void skillWithoutSummonNodeIsRefused() {
        Assert.assertFalse(SummonNode.canSpawn(skill(false), 5341014, Set.of(12120007)));
    }

    @Test
    public void listedSkillSpawnsWithoutNode() {
        Assert.assertTrue(SummonNode.canSpawn(skill(false), 12120007, Set.of(12120007)));
    }

    @Test
    public void idThatIsNoSkillSpawns() {
        Assert.assertTrue(SummonNode.canSpawn(null, 1, Set.of()));
    }
}
