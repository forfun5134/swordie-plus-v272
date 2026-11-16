package net.swordie.ms.client.jobs;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.life.mob.Mob;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;

/**
 * Every skill id Ark names, used as an attack on one monster (Ark.handleAttack, then the shared Job part) on the
 * stand-in character of {@link JobSkillCastPinTest}: every call in one digest, pinned before the method was split.
 */
public class ArkAttackPinTest {

    private static final int MOB_OBJECT_ID = 5000001;
    private static final long DAMAGE = 1234;

    @Test
    public void everyArkAttackAsBefore() throws Exception {
        assertEquals(PINNED, JobSkillCastPinTest.useAll(Ark.class, true, (job, chr, tsm, id, standIns) -> {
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
        }));
    }

    private static final String PINNED = "107 a200b906e913a5e24368cefc60a24ae70ed40c984d732595b927dc635ec2c167";
}
