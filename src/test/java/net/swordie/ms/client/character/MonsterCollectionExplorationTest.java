package net.swordie.ms.client.character;

import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class MonsterCollectionExplorationTest {

    private static MonsterCollectionExploration exploration() {
        var mce = new MonsterCollectionExploration(null, 80101, FileTime.fromDate(LocalDateTime.of(2026, 10, 12, 8, 42)));
        mce.setMonsterKey("80:1:1:0");
        return mce;
    }

    @Test
    public void recordIsBuiltEndThenMobKeyThenState() {
        List<String> steps = exploration().getValueSteps(true);
        assertEquals(3, steps.size());
        assertTrue(steps.get(0).matches("end=[0-9]{12}"));
        assertEquals(steps.get(0) + ";mobKey=80:1:1:0", steps.get(1));
        assertEquals(steps.get(1) + ";state=1", steps.get(2));
    }

    @Test
    public void claimedExplorationEndsInStateZero() {
        assertTrue(exploration().getValue(false).endsWith(";mobKey=80:1:1:0;state=0"));
    }
}
