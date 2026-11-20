package net.swordie.ms.connection.packet;

import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Mob packets several boss fights share. */
public class MobBossPacketGoldenTest {

    private static Mob mob(int templateId, int objectId) {
        Mob mob = new Mob(templateId);
        mob.setObjectId(objectId);
        return mob;
    }

    @Test
    public void stunImmuneMessageMatchesGms() {
        assertBytes("E40510C983012AE88300", MobPool.stunImmuneMessage(mob(8644650, 25413904)));
    }

    private static Mob registered(int templateId, int objectId, int damagedByMob) {
        MobInfo info = new MobInfo(templateId);
        info.setDamagedByMob(damagedByMob);
        MobData.addMob(info);
        return mob(templateId, objectId);
    }

    @Test
    public void damagedByMobCarriesHpForDamagedByMobMobs() {
        Mob shrineGuard = registered(9400059, 14453200, 1);
        shrineGuard.setMaxHp(44460000);
        shrineGuard.setHp(44444697);
        assertBytes("DE06D089DC0001C73B000000000000192CA60200000000E067A60200000000",
                MobPool.damaged(shrineGuard, 15303));
    }

    @Test
    public void healIsANegativeDamageWithoutHp() {
        Mob boss = registered(8850011, 10599130, 0);
        boss.setMaxHp(1_000_000_000L);
        boss.setHp(900_000_000L);
        assertBytes("DE06DABAA10001ECBC2DFEFFFFFFFF", MobPool.healed(boss, 30556948));
    }

    /** GMS v272: int skill, short, byte, int, then the end time the v272 client reads last (0x143fd5721). */
    @Test
    public void mobHealSkillLandsAsGms() {
        assertBytes("DD068B489100 72000900 0000 00 00000000 FFFFFFFF", MobPool.mobSkillAffected(mob(8850011, 9521291), 114, 9));
    }

    @Test
    public void suspendResetMatchesGms() {
        assertBytes("DC06A371CC0001", MobPool.suspendReset(mob(8800102, 13398435)));
    }
}
