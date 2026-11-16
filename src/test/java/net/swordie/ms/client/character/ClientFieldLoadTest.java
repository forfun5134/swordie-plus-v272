package net.swordie.ms.client.character;

import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

/** The buff resend after a character-data SET_FIELD waits for the client's map-loaded report, as GMS sends it after In 266. */
public class ClientFieldLoadTest {

    @Test
    public void tasksWaitForTheReportAndRunOnceInOrder() {
        ClientFieldLoad load = new ClientFieldLoad();
        List<String> ran = new ArrayList<>();
        Assert.assertTrue(load.await(() -> ran.add("buffs")));
        Assert.assertFalse(load.await(() -> ran.add("summons")));
        Assert.assertTrue(ran.isEmpty());
        load.loaded();
        Assert.assertEquals(List.of("buffs", "summons"), ran);
        load.loaded();
        Assert.assertEquals(2, ran.size());
    }

    @Test
    public void nextWaitAfterTheReportArmsAgain() {
        ClientFieldLoad load = new ClientFieldLoad();
        load.await(() -> { });
        load.loaded();
        Assert.assertTrue(load.await(() -> { }));
    }
}
