package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

/**
 * The ranking's three writes have to outlive their connections, together: a claim that isn't saved while the others are
 * would hand out the same reward again and again.
 */
public class DojoRankingSavesTest {

    private static final String PAST_WEEK = "2020-01-02";

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    @Test
    public void aFloorRecordIsSaved() {
        Assume.assumeFalse("records are refused while the ranking is being counted", DojoRanking.isCounting());
        Char chr = MockUtil.createPlayer(7, 3, "Hero", 120);
        chr.getAvatarData().getCharacterStat().setJob(112);

        DojoRanking.record(chr, 20, 300);

        Assert.assertEquals("The database saw: " + database.events, 1, database.saved.size());
        // the columns after the week: char_id, char_name, job, level, grp (0 Novice), floor, time_sec
        List<Object> row = database.saved.get(0);
        Assert.assertEquals(List.of(7, "Hero", 112, 120, 0, 20, 300), row.subList(1, row.size()));
    }

    @Test
    public void aFinishedWeekStaysSettled() {
        database.answer("SELECT COUNT(*)", List.of(1));
        database.answer("SELECT char_id, char_name, job, grp, floor, time_sec", List.of(7, "Hero", 112, 0, 20, 300));

        DojoRanking.settle(PAST_WEEK);

        Assert.assertEquals("The database saw: " + database.events, 1, database.saved.size());
        // rank_overall, rank_class, reward (the Novice #1's So Gong's Gloves and 120 Years title), week, char_id
        Assert.assertEquals(List.of(1, 1, "1082394,3700306", PAST_WEEK, 7), database.saved.get(0));
    }

    @Test
    public void aClaimedRewardStaysClaimed() throws Exception {
        Assert.assertTrue(DojoRanking.markClaimed(PAST_WEEK, 7));

        Assert.assertEquals("The database saw: " + database.events, 1, database.saved.size());
        Assert.assertEquals(List.of(PAST_WEEK, 7), database.saved.get(0));
    }
}
