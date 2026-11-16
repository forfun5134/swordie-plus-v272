package net.swordie.ms.enums;

import org.junit.Assert;
import org.junit.Test;

/**
 * The Maple Guide's mirror entries (Etc/ContentsGuide.img requestTypeParam) answer the Dimensional Portal slide menu
 * with these values; each leads to the Dimensional Mirror destination with the same map and its gates.
 */
public class DimensionalPortalTypeTest {

    @Test
    public void monsterParkLeadsToTheMirrorsMonsterPark() {
        Assert.assertEquals(DimensionalMirrorType.MonsterPark, DimensionalPortalType.getByVal(45).getMirrorType());
        Assert.assertEquals(105, DimensionalPortalType.getByVal(45).getMirrorType().getReqLv());
    }

    @Test
    public void guideEntriesWithAMirrorDestination() {
        Assert.assertEquals(DimensionalMirrorType.MuLungDojo, DimensionalPortalType.getByVal(1).getMirrorType());
        Assert.assertEquals(DimensionalMirrorType.GrandAthenaeum, DimensionalPortalType.getByVal(39).getMirrorType());
        Assert.assertEquals(DimensionalMirrorType.TowerOfOz, DimensionalPortalType.getByVal(43).getMirrorType());
        Assert.assertEquals(DimensionalMirrorType.Ursus, DimensionalPortalType.getByVal(47).getMirrorType());
    }

    @Test
    public void entriesWithoutAMapHaveNoDestination() {
        Assert.assertNull(DimensionalPortalType.getByVal(46).getMirrorType());
        Assert.assertNull(DimensionalPortalType.getByVal(250));
    }
}
