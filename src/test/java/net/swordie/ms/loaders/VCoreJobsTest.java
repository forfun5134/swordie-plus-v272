package net.swordie.ms.loaders;

import net.swordie.ms.jwzlib.WzProperty;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/**
 * Etc.wz VCore.img vSkill/CoreData (v272): a skill core lists its jobs (10010001 job/0 = "112"), a Boost core holds its
 * one job as the node's own value (20010000 job = 112, 20020036 job = 3212).
 */
public class VCoreJobsTest {
    private static final int HERO = 112;
    private static final long BATTLE_MAGE = 3212;

    @Test
    public void aSkillCoresJobsAreItsList() {
        WzProperty<Object> jobs = new WzProperty<>("job", null, WzProperty.Type.SUB_PROPERTY, true);
        jobs.addChild(new WzProperty<>("0", String.valueOf(HERO), WzProperty.Type.STRING));
        assertEquals(List.of(String.valueOf(HERO)), VCoreData.jobValues(jobs));
    }

    @Test
    public void aBoostCoresJobIsItsValue() {
        assertEquals(List.of(String.valueOf(HERO)),
                VCoreData.jobValues(new WzProperty<>("job", HERO, WzProperty.Type.COMPRESSED_INTEGER)));
        assertEquals(List.of(String.valueOf(BATTLE_MAGE)),
                VCoreData.jobValues(new WzProperty<>("job", BATTLE_MAGE, WzProperty.Type.COMPRESSED_LONG)));
    }

    @Test
    public void noJobNodeIsNoJob() {
        assertEquals(List.of(), VCoreData.jobValues(null));
    }
}
