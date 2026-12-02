package net.swordie.ms.client.jobs;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer;
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.resistance.demon.DemonSlayer;
import net.swordie.ms.life.mob.Mob;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;

/**
 * Kaiser, Demon Slayer, Paladin and Cannoneer cast every skill id they name, and Kaiser, Demon Slayer, Fire Poison and
 * Zero use each as an attack on one monster, on the stand-in character of {@link JobSkillCastPinTest}: one digest
 * each, pinned before their skill and attack switches were split.
 */
public class ClassMovesPinTest {

    private static final int MOB_OBJECT_ID = 5000001;
    private static final long DAMAGE = 1234;

    static String attackAll(Class<? extends Job> cls) throws Exception {
        return JobSkillCastPinTest.useAll(cls, true, (job, chr, tsm, id, standIns) -> {
            Client client = standIns.make(Client.class);
            Mockito.when(client.getChr()).thenReturn(chr);
            Mockito.when(chr.isOnline()).thenReturn(true);
            AttackInfo ai = new AttackInfo();
            ai.skillId = id;
            ai.slv = 1;
            ai.hits = 1;
            MobAttackInfo mai = new MobAttackInfo();
            mai.mobId = MOB_OBJECT_ID;
            mai.damages = new long[]{DAMAGE};
            mai.mob = standIns.make(Mob.class);
            ai.mobAttackInfo.add(mai);
            ai.mobCount = 1;
            job.handleAttack(client, ai);
        });
    }

    @Test
    public void kaiserCasts() throws Exception {
        assertEquals(KAISER_CASTS, JobSkillCastPinTest.castAll(Kaiser.class, true));
    }

    @Test
    public void demonSlayerCasts() throws Exception {
        assertEquals(DEMON_SLAYER_CASTS, JobSkillCastPinTest.castAll(DemonSlayer.class, true));
    }

    @Test
    public void paladinCasts() throws Exception {
        assertEquals(PALADIN_CASTS, JobSkillCastPinTest.castAll(Paladin.class, true));
    }

    @Test
    public void cannoneerCasts() throws Exception {
        assertEquals(CANNONEER_CASTS, JobSkillCastPinTest.castAll(Cannoneer.class, true));
    }

    @Test
    public void kaiserAttacks() throws Exception {
        assertEquals(KAISER_ATTACKS, attackAll(Kaiser.class));
    }

    @Test
    public void demonSlayerAttacks() throws Exception {
        assertEquals(DEMON_SLAYER_ATTACKS, attackAll(DemonSlayer.class));
    }

    @Test
    public void firePoisonAttacks() throws Exception {
        assertEquals(FIRE_POISON_ATTACKS, attackAll(FirePoison.class));
    }

    @Test
    public void zeroAttacks() throws Exception {
        assertEquals(ZERO_ATTACKS, attackAll(Zero.class));
    }

    private static final String KAISER_CASTS = "87 2da0e22ada5621f097236d070a1ccfbe12242354cec35a3184a2d14a888a6c1e";
    private static final String DEMON_SLAYER_CASTS = "55 c9ab33c09766816b3953f3dfc1d21c54abf65a5c0f093350908f654e879c01eb";
    private static final String PALADIN_CASTS = "46 0b395c6ef108b7d6c4f2444715eb42d8fe74f33ecf9216b87e5c671db276ed36";
    private static final String CANNONEER_CASTS = "40 681e3c2e5f97d25d511b06cf522e787cb170c4c459ada00593d3c0b224081ac8";
    private static final String KAISER_ATTACKS = "87 c939040cb791d859006fd74d83cabbcd856d90d2a61fff8de9004a6f7d8ca4b9";
    private static final String DEMON_SLAYER_ATTACKS = "55 7cb6c1fa7d319d8c6f49948487268125c8617c5f80ff0c534f9b775f9ab6fa05";
    private static final String FIRE_POISON_ATTACKS = "50 6bb2db74b216e2918d8ebb5eeef2ec9d186041c0768efcfe9068679b9702dea4";
    private static final String ZERO_ATTACKS = "81 60f5d776b34d482accf84bc5a206ffa2cee109e20a7ef51cdafb0c48cd82aa0e";
}
