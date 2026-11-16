package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.enums.Stat;
import org.junit.Assert;
import org.junit.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

public class AutoAssignCapTest {

    private static Char withStats(int luk, int dex) {
        Char chr = mock(Char.class);
        when(chr.getStat(Stat.luk)).thenReturn(luk);
        when(chr.getStat(Stat.dex)).thenReturn(dex);
        return chr;
    }

    private static Map<Stat, Integer> request(int luk, int dex) {
        Map<Stat, Integer> m = new LinkedHashMap<>();
        m.put(Stat.luk, luk);
        m.put(Stat.dex, dex);
        return m;
    }

    @Test
    public void theRestPastTheCapGoesToTheCappedStat() {
        Map<Stat, Integer> m = request(9, 41);
        UserStatHandler.redirectPastClientCap(withStats(4990, 4), m);
        Assert.assertEquals(50, (int) m.get(Stat.luk));
        Assert.assertEquals(0, (int) m.get(Stat.dex));
    }

    @Test
    public void aStatAlreadyPastTheCapKeepsGrowing() {
        Map<Stat, Integer> m = request(0, 30);
        UserStatHandler.redirectPastClientCap(withStats(6000, 4), m);
        Assert.assertEquals(30, (int) m.get(Stat.luk));
        Assert.assertEquals(0, (int) m.get(Stat.dex));
    }

    @Test
    public void belowTheCapNothingChanges() {
        Map<Stat, Integer> m = request(20, 5);
        UserStatHandler.redirectPastClientCap(withStats(900, 4), m);
        Assert.assertEquals(20, (int) m.get(Stat.luk));
        Assert.assertEquals(5, (int) m.get(Stat.dex));
    }

    @Test
    public void twoStatsPastTheCapAreLeftAlone() {
        Map<Stat, Integer> m = request(10, 10);
        UserStatHandler.redirectPastClientCap(withStats(5000, 5000), m);
        Assert.assertEquals(10, (int) m.get(Stat.luk));
        Assert.assertEquals(10, (int) m.get(Stat.dex));
    }
}
