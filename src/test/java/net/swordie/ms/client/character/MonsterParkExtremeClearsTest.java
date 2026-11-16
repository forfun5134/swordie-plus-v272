package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;

public class MonsterParkExtremeClearsTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    @Test
    public void aClearIsSavedOnceItsConnectionHasClosed() {
        MonsterParkExtreme.recordClear(MockUtil.createPlayer(7, 3, "Hero", 260));

        Assert.assertEquals("The database saw: " + database.events, 1, database.saved.size());
        // the columns after the week: char_id, account_id, char_name
        List<Object> row = database.saved.get(0);
        Assert.assertEquals(List.of(7, 3, "Hero"), row.subList(1, row.size()));
    }

    @Test
    public void withLimitsTheWindowListsTheClearsThatCountAgainstThem() {
        Assert.assertEquals("name1=Ann;name2=Bob", MonsterParkExtreme.windowRecord(List.of("Ann", "Bob", "Cid"), false));
    }

    @Test
    public void withoutLimitsTheWindowListsNoClears() {
        Assert.assertEquals("", MonsterParkExtreme.windowRecord(List.of("Ann", "Bob"), true));
    }
}
