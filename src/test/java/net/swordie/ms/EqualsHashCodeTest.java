package net.swordie.ms;

import net.swordie.ms.client.blacklist.BlackListEntry;
import net.swordie.ms.client.character.hyperstats.HyperStatInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.social.minigamerecord.MiniGameRecord;
import org.junit.Assert;
import org.junit.Test;

/** Equal objects must hash equal, since these are used in sets and maps. */
public class EqualsHashCodeTest {

    @Test
    public void hyperStatInfo() {
        var a = new HyperStatInfo(2, 80000400, 3);
        var b = new HyperStatInfo(2, 80000400, 9);
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
        Assert.assertNotEquals(a, new HyperStatInfo(1, 80000400, 3));
    }

    @Test
    public void miniGameRecord() {
        var a = new MiniGameRecord();
        var b = new MiniGameRecord();
        a.setMiniRoomType(5);
        b.setMiniRoomType(5);
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void blackListEntryIndividualUsesCharId() {
        var a = new BlackListEntry(0, "a", "x", 10, 1);
        var b = new BlackListEntry(0, "b", "y", 10, 2);
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
        Assert.assertNotEquals(a, new BlackListEntry(0, "a", "x", 11, 1));
    }

    @Test
    public void blackListEntryGuildUsesGuildId() {
        var a = new BlackListEntry(1, "a", "x", 10, 7);
        var b = new BlackListEntry(1, "b", "y", 11, 7);
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    public void optionEqualsBySkill() {
        var a = new Option();
        var b = new Option();
        a.rOption = 100;
        b.rOption = 100;
        b.nOption = 5;
        Assert.assertEquals(a, b);
        Assert.assertEquals(a.hashCode(), b.hashCode());
        b.rOption = 101;
        Assert.assertNotEquals(a, b);
    }
}
