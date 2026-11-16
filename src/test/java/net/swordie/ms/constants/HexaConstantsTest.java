package net.swordie.ms.constants;

import org.junit.Assert;
import org.junit.Test;

/** HEXA node costs from resources/data/hexa-node-costs.tsv. */
public class HexaConstantsTest {

    @Test
    public void activationByNodeType() {
        Assert.assertEquals(5, HexaConstants.getActivateSolErda(0));
        Assert.assertEquals(125, HexaConstants.getActivateFragments(3));
        Assert.assertEquals(Integer.MAX_VALUE, HexaConstants.getActivateSolErda(4));
    }

    @Test
    public void upgradesRunToLevel30() {
        Assert.assertEquals(1, HexaConstants.getUpgradeSolErda(0, 1));
        Assert.assertEquals(750, HexaConstants.getUpgradeFragments(3, 29));
        Assert.assertEquals(Integer.MAX_VALUE, HexaConstants.getUpgradeFragments(3, 30));
        Assert.assertEquals(Integer.MAX_VALUE, HexaConstants.getUpgradeSolErda(0, 0));
        Assert.assertEquals(30, HexaConstants.getMaxNodeLevel(0));
        Assert.assertEquals(0, HexaConstants.getMaxNodeLevel(9));
    }

    @Test
    public void subTypesHaveTheirOwnRowsForAnyNodeType() {
        Assert.assertEquals(4, HexaConstants.getActivateSolErda(2, 1));
        Assert.assertEquals(90, HexaConstants.getActivateFragments(0, 1));
        Assert.assertEquals(450, HexaConstants.getUpgradeFragments(1, 1, 29));
        Assert.assertEquals(30, HexaConstants.getSubTypeMaxLevel(1));
        Assert.assertEquals(0, HexaConstants.getSubTypeMaxLevel(0));
        Assert.assertEquals(7, HexaConstants.getActivateSolErda(0, 2));
        Assert.assertEquals(Integer.MAX_VALUE, HexaConstants.getActivateSolErda(0, 3));
        Assert.assertEquals(5, HexaConstants.getActivateSolErda(0, 0)); // subtype 0 = by node type
    }
}
