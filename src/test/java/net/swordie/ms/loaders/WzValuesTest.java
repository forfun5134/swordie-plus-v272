package net.swordie.ms.loaders;

import org.junit.Assert;
import org.junit.Test;

import java.time.Instant;

/** Ids and numbers read from WZ node names and string values. */
public class WzValuesTest {

    @Test
    public void namesThatAreIdsParse() {
        Assert.assertEquals(Integer.valueOf(1541), WzValues.parseInt("1541"));
        Assert.assertEquals(Integer.valueOf(-3), WzValues.parseInt("-3"));
        Assert.assertEquals(Integer.valueOf(0), WzValues.parseInt("0"));
    }

    @Test
    public void otherNamesAreNoId() {
        Assert.assertNull(WzValues.parseInt("info"));
        Assert.assertNull(WzValues.parseInt(""));
        Assert.assertNull(WzValues.parseInt(null));
        Assert.assertNull(WzValues.parseInt("-"));
        Assert.assertNull(WzValues.parseInt("12a"));
        Assert.assertNull(WzValues.parseInt("1.5"));
        Assert.assertNull(WzValues.parseInt("9999999999")); // past int
    }

    @Test
    public void decimals() {
        Assert.assertTrue(WzValues.isDecimal("0.35"));
        Assert.assertTrue(WzValues.isDecimal("-2"));
        Assert.assertTrue(WzValues.isDecimal(".5"));
        Assert.assertTrue(WzValues.isDecimal("1e3"));
        Assert.assertFalse(WzValues.isDecimal("x"));
        Assert.assertFalse(WzValues.isDecimal(""));
        Assert.assertFalse(WzValues.isDecimal(null));
    }

    @Test
    public void missingNodesGiveTheDefault() {
        Assert.assertEquals(7, WzValues.intOf(null, 7));
        Assert.assertEquals(0, WzValues.doubleOf(null), 0);
        Assert.assertEquals("", WzValues.stringOf(null));
        Assert.assertEquals(0, WzValues.intList(null).length);
        Assert.assertNull(WzValues.idOf(null));
    }

    @Test
    public void commoditySaleTimesAreUtc() {
        Assert.assertEquals(Instant.parse("2023-10-04T14:00:00Z").toEpochMilli(), WzValues.saleTime("2023100414"));
        Assert.assertEquals(Instant.parse("2026-10-07T23:59:00Z").toEpochMilli(), WzValues.saleTime("20261007/235900"));
        Assert.assertEquals(0, WzValues.saleTime(""));
        Assert.assertEquals(0, WzValues.saleTime("#DL|start#"));
    }

    @Test
    public void slashListsParse() {
        Assert.assertArrayEquals(new int[]{1, 19, 45}, WzValues.slashInts("1/19/45"));
        Assert.assertArrayEquals(new int[0], WzValues.slashInts(""));
    }
}
