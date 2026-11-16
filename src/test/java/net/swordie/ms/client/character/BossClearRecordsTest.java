package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** The Normal Hilla clear record (3649) as the GMS server leaves it after the first clear of the day. */
public class BossClearRecordsTest {

    private static final String GMS_AFTER_FIRST_CLEAR =
            "mobDead=1;lasttime=2026/11/10 06:22:57;validClearCount=1;mobid=8870000;count=1;partyCount=1";

    private static Set<String> pairs(String value) {
        return Arrays.stream(value.split(";")).collect(Collectors.toSet());
    }

    @Test
    public void theFirstClearHasTheKeysGmsKeeps() {
        Assert.assertEquals(pairs(GMS_AFTER_FIRST_CLEAR),
                pairs(BossClearRecords.clearValue(8870000, 1, 1, "2026/11/10 06:22:57")));
    }

    @Test
    public void aLaterClearRaisesBothCounts() {
        Assert.assertEquals(pairs("mobDead=1;lasttime=2026/09/23 00:10:23;validClearCount=2;mobid=9601938;count=2;partyCount=1"),
                pairs(BossClearRecords.clearValue(9601938, 2, 1, "2026/09/23 00:10:23")));
    }
}
