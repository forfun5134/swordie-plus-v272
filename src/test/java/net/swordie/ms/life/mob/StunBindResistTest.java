package net.swordie.ms.life.mob;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * v272 String.wz: nine bind skills say "Enemies hit by this will resist stuns for 90 seconds" (Binding Darkness: "both
 * bosses and regular monsters"). Any other stun or freeze is another matter: GMS stuns the same ordinary mob again within seconds
 * (43 stun repeats at 0.5 to 5.7 s in the Kaiser and Angelic Buster logs, 42 more freeze re-sets within 90 s), so only a boss keeps the 60 s cooldown after one.
 */
public class StunBindResistTest {
    private static final int ORDINARY = 8641000;
    private static final int BOSS = 8880142;
    private static final int BIND = 31121006; // Binding Darkness
    private static final int OTHER_FREEZE = 33121042;
    private static final int STUN = 1111008;

    private Field field;

    @Before
    public void aField() {
        field = new Field(450004150) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
            }
        };
        MobData.addMob(new MobInfo(ORDINARY));
        MobInfo boss = new MobInfo(BOSS);
        boss.setBoss(true);
        MobData.addMob(boss);
    }

    private Mob mob(int id) {
        Mob mob = new Mob(id);
        mob.setObjectId(1);
        mob.setMaxHp(1000);
        mob.setHp(1000);
        mob.setField(field);
        return mob;
    }

    private static boolean apply(Mob mob, MobStat stat, int skill) {
        MobTemporaryStat mts = mob.getTemporaryStat();
        mts.removeMobStat(stat);
        mts.addStatOptionsAndBroadcast(new Char(), stat, new Option(1, skill, 1));
        return mts.hasCurrentMobStat(stat);
    }

    @Test
    public void aListedBindMakesAnOrdinaryMobResistBindsAndStuns() {
        Mob mob = mob(ORDINARY);
        assertTrue(apply(mob, MobStat.Freeze, BIND));
        assertFalse(apply(mob, MobStat.Freeze, BIND));
        assertFalse(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void aStunFromTheNineListedSkillsAlsoStartsTheNinetySeconds() {
        Mob mob = mob(ORDINARY);
        assertTrue(apply(mob, MobStat.Stun, 27121052));
        assertFalse(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void anotherFreezeLeavesAnOrdinaryMobNoResist() {
        Mob mob = mob(ORDINARY);
        assertTrue(apply(mob, MobStat.Freeze, OTHER_FREEZE));
        assertTrue(apply(mob, MobStat.Freeze, OTHER_FREEZE));
        assertTrue(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void anotherFreezeGivesABossTheSixtySecondResist() {
        Mob mob = mob(BOSS);
        assertTrue(apply(mob, MobStat.Freeze, OTHER_FREEZE));
        assertFalse(apply(mob, MobStat.Freeze, OTHER_FREEZE));
        assertFalse(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void aListedBindMakesABossResistBindsAndStuns() {
        Mob mob = mob(BOSS);
        assertTrue(apply(mob, MobStat.Freeze, BIND));
        assertFalse(apply(mob, MobStat.Freeze, BIND));
        assertFalse(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void theBindResistLastsNinetySeconds() {
        assertEquals(90_000, MobTemporaryStat.BIND_RESIST);
    }

    @Test
    public void anOrdinaryMobCanBeStunnedAgainAtOnce() {
        Mob mob = mob(ORDINARY);
        assertTrue(apply(mob, MobStat.Stun, STUN));
        assertTrue(apply(mob, MobStat.Stun, STUN));
    }

    @Test
    public void aStunnedBossResistsStunsAndBinds() {
        Mob mob = mob(BOSS);
        assertTrue(apply(mob, MobStat.Stun, STUN));
        assertFalse(apply(mob, MobStat.Stun, STUN));
        assertFalse(apply(mob, MobStat.Freeze, BIND));
    }
}
