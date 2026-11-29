package net.swordie.ms.life.drop;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.DataTable;
import org.junit.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class RareDropEffectTest {
    private static final int MARK_OF_DESTRUCTION = 2644202;
    private static final int EXCEPTIONAL_HAMMER_EYE_ACC = 2644206;
    private static final int LAST_EXCEPTIONAL_HAMMER = 2644208;
    private static final int RED_POTION = 2000000;
    private static final int GRAVITY_MODULE_NEXT_TO_THE_MARK = 2644201;
    private static final int MOB = 8880000;

    @Test
    public void theTableLightsItsSingleIdsAndWholeRanges() {
        assertTrue(RareDropEffect.shows(MARK_OF_DESTRUCTION));
        assertTrue(RareDropEffect.shows(EXCEPTIONAL_HAMMER_EYE_ACC));
        assertTrue(RareDropEffect.shows(LAST_EXCEPTIONAL_HAMMER));
        assertFalse(RareDropEffect.shows(GRAVITY_MODULE_NEXT_TO_THE_MARK));
        assertFalse(RareDropEffect.shows(RED_POTION));
    }

    @Test
    public void aRangeBelowItsStartIsSkipped() throws IOException {
        Path file = Files.createTempFile(RareDropEffect.TABLE, ".tsv");
        try {
            Files.writeString(file, "from\tto\tnote\n10\t12\tthree\n20\t\tone\n30\t25\tbackwards\n");
            assertEquals(Set.of(10, 11, 12, 20), RareDropEffect.items(DataTable.read(file, RareDropEffect.TABLE)));
        } finally {
            Files.delete(file);
        }
    }

    @Test
    public void aKillPlaysItsRewardBurstOnce() {
        Mob mob = new Mob(MOB);
        assertTrue(mob.claimRewardEffect());
        assertFalse(mob.claimRewardEffect());
    }
}
