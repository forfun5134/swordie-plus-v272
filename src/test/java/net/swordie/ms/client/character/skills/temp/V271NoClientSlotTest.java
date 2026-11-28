package net.swordie.ms.client.character.skills.temp;

import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/** Stats the v272 client has no index for stay out of the mask, and their neighbours keep theirs. */
public class V271NoClientSlotTest {

    @Test
    public void statsWithoutSlotSendNothing() {
        for (CharacterTemporaryStat cts : V271LocalStats.UNSLOTTED_STATS) {
            Assert.assertFalse(cts + " is sent", V271LocalStats.isSent(cts));
            Assert.assertEquals(cts + " has an index", -1, V271LocalStats.getIndex(cts));
            int[] mask = V271LocalStats.getMask(List.of(cts));
            for (int word : mask) {
                Assert.assertEquals(cts + " sets a mask bit", 0, word);
            }
        }
    }

    @Test
    public void neighboursKeepTheirBits() {
        Assert.assertEquals(721, V271LocalStats.getIndex(WeaponAura));
        Assert.assertEquals(722, V271LocalStats.getIndex(ManaOverload));
        Assert.assertEquals(882, V271LocalStats.getIndex(MuscleMemoryFinale));
        Assert.assertEquals(883, V271LocalStats.getIndex(EgoWeaponAlpha));
    }
}
