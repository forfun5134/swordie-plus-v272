package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;

/** Honor EXP stays between 0 and 9,999,999, however much is added or taken. */
public class HonorExpCapTest {
    @Rule public final StandInDatabase database = new StandInDatabase();

    @Test
    public void honorExpStopsAtItsCap() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setHonorExp(9_999_000);
        chr.setHonorExp((long) chr.getHonorExp() + 5_000);
        Assert.assertEquals(Char.MAX_HONOR_EXP, chr.getHonorExp());
        chr.setHonorExp((long) Integer.MAX_VALUE + 10);
        Assert.assertEquals(Char.MAX_HONOR_EXP, chr.getHonorExp());
        chr.setHonorExp(-50);
        Assert.assertEquals(0, chr.getHonorExp());
    }
}
