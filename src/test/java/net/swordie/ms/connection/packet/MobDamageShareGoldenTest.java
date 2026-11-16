package net.swordie.ms.connection.packet;

import net.swordie.ms.life.mob.Mob;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

public class MobDamageShareGoldenTest {

    private static Mob crimsonQueen() {
        Mob mob = new Mob(8920002);
        mob.setObjectId(0x007408A9);
        return mob;
    }

    @Test
    public void inside() {
        Mob mob = crimsonQueen();
        int sharers = mob.setDamageSharer(1000001, true);
        assertEquals(1, sharers);
        assertBytes("0207A90874000101", MobPool.damageShareInfoToLocal(mob, true, sharers));
        assertBytes("0307A908740001", MobPool.damageShareInfoToRemote(mob, sharers));
    }

    @Test
    public void left() {
        Mob mob = crimsonQueen();
        mob.setDamageSharer(1000001, true);
        int sharers = mob.setDamageSharer(1000001, false);
        assertBytes("0207A90874000000", MobPool.damageShareInfoToLocal(mob, false, sharers));
        assertBytes("0307A908740000", MobPool.damageShareInfoToRemote(mob, sharers));
    }
}
