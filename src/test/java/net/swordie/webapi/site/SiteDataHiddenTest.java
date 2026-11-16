package net.swordie.webapi.site;

import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.orm.dao.SworDao;
import net.swordie.webapi.RankingVisibility;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import java.util.ArrayList;
import java.util.List;

public class SiteDataHiddenTest {

    private final List<String> queries = new ArrayList<>();
    private MockedStatic<DatabaseManager> db;

    @Before
    public void setUp() {
        SiteData.clearCache();
        db = Mockito.mockStatic(DatabaseManager.class);
        db.when(() -> DatabaseManager.executeSelect(ArgumentMatchers.any(SworDao.class), ArgumentMatchers.anyString(),
                ArgumentMatchers.anyString(), ArgumentMatchers.<Object[]>any())).thenAnswer(call -> {
                    queries.add(call.getArgument(1));
                    return new ArrayList<>();
                });
    }

    @After
    public void tearDown() {
        db.close();
        SiteData.clearCache();
    }

    private void assertEveryCharacterQuerySkipsHidden() {
        List<String> characterQueries = queries.stream().filter(q -> q.contains("characterstats")
                || q.contains("guildmembers") || q.contains("characters ")).toList();
        Assert.assertFalse(characterQueries.isEmpty());
        for (String q : characterQueries) {
            Assert.assertTrue(q, q.contains(RankingVisibility.shown("c")));
            if (q.contains("ldr.name")) {
                Assert.assertTrue(q, q.contains(RankingVisibility.shown("lc") + " THEN ldr.name"));
            }
        }
    }

    @Test
    public void rankingsLeaveOutHiddenCharacters() {
        SiteData.getLevelRanking(17, null);
        SiteData.getLevelRanking(17, "Explorers");
        SiteData.getFameRanking(17);
        SiteData.getRebirthRanking(17);
        SiteData.getClassPopularity();
        SiteData.getRecentFirstClears(17);
        SiteData.getTotals();
        assertEveryCharacterQuerySkipsHidden();
    }

    @Test
    public void guildRankingNamesNoHiddenLeaderAndCountsNoHiddenMember() {
        SiteData.getGuildRanking(17);
        Assert.assertEquals(1, queries.size());
        String q = queries.get(0);
        Assert.assertTrue(q, q.contains(RankingVisibility.shown("lc") + " THEN ldr.name ELSE NULL END AS leader"));
        Assert.assertTrue(q, q.contains(RankingVisibility.shown("c")));
        assertEveryCharacterQuerySkipsHidden();
    }

    @Test
    public void aHiddenCharactersProfileIsNotFound() {
        Assert.assertNull(SiteData.getCharacter("HiddenOne"));
        assertEveryCharacterQuerySkipsHidden();
    }
}
