package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.time.DayOfWeek;
import java.util.List;

/**
 * A weekly clear has to outlive its connection: the pool runs with autoCommit off (HikariCPDataSource) and rolls back
 * what wasn't committed when a connection goes back to it.
 */
public class AccountWeeklyTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    @Test
    public void aWeeklyClearIsSavedOnceItsConnectionHasClosed() {
        Char chr = MockUtil.createPlayer(7, 3, "Hero", 120);

        AccountWeekly.record(chr, "epic_angler", DayOfWeek.THURSDAY);

        Assert.assertEquals("The database saw: " + database.events, 1, database.saved.size());
        // the columns after the week: content, char_id, account_id, char_name
        List<Object> row = database.saved.get(0);
        Assert.assertEquals(List.of("epic_angler", 7, 3, "Hero"), row.subList(1, row.size()));
    }
}
