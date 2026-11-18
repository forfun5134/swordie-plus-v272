package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.constants.BossConstants;
import org.junit.Assert;
import org.junit.Test;

/** Baldrix's helper without a running instance: it takes Normal. */
public class BaldrixInstanceHelperTest {

    private static final int NORMAL = 0;

    @Test
    public void theStagesAreTheThreePhaseMaps() {
        StagedBossHelper.Stage[] stages = new BaldrixInstanceHelper().stages();
        int[] fields = BossConstants.BALDRIX_FIELDS[NORMAL];
        Assert.assertEquals(3, stages.length);
        for (int i = 0; i < stages.length; i++) {
            Assert.assertEquals(fields[i], stages[i].fieldId());
            Assert.assertEquals(BossConstants.BALDRIX_HP[NORMAL][i], stages[i].hp());
        }
    }

    @Test
    public void phaseTwoIsFoughtThroughTheBodyLinkedToItsHpHolder() {
        int base = BossConstants.BALDRIX_BASE[NORMAL];
        StagedBossHelper.Stage phase2 = new BaldrixInstanceHelper().stages()[1];
        Assert.assertEquals(base + 14, phase2.holderId());
        Assert.assertArrayEquals(new int[]{base + 15}, phase2.forms());
    }

    @Test
    public void phasesOneAndThreeAreFoughtOnTheirHolder() {
        int base = BossConstants.BALDRIX_BASE[NORMAL];
        StagedBossHelper.Stage[] stages = new BaldrixInstanceHelper().stages();
        Assert.assertEquals(base + 1, stages[0].holderId());
        Assert.assertEquals(0, stages[0].forms().length);
        Assert.assertEquals(base + 21, stages[2].holderId());
        Assert.assertEquals(0, stages[2].forms().length);
    }
}
