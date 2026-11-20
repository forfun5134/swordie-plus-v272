package net.swordie.ms.connection.packet;

import net.swordie.ms.client.jobs.cygnus.DawnWarrior;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * Impaling Rays' mark going off as GMS answers MOB_EXPLOSION_START (Dawn Warrior Skills.txt 14:05:41.274, 5 of 5 marks):
 * EXPLOSION_ATTACK with the monster's position and a last int of 0, then the SkillSpecial effect of 11121013 at the same
 * position with Impaling Rays' level (30). Opcodes in v272 numbering.
 */
public class ImpalingRaysExplosionGoldenTest {

    private static final int MOB_ID = 9389309;
    private static final Position MOB_POS = new Position(-85, -236);
    private static final int IMPALING_RAYS_LEVEL = 30;

    @Test
    public void explosionAttackMatchesGms() {
        assertBytes("1A05" + "75B1A900" + "ABFFFFFF" + "14FFFFFF" + "FD448F00" + "00000000",
                UserLocal.explosionAttack(DawnWarrior.IMPALING_RAYS_EXPLOSION, MOB_POS, MOB_ID, 0));
    }

    @Test
    public void explosionEffectMatchesGms() {
        assertBytes("EF04" + "0A" + "75B1A900" + "ABFFFFFF" + "14FFFFFF" + "1E000000" + "FFFFFFFF",
                UserPacket.effect(DawnWarrior.impalingRaysExplosionEffect(MOB_POS, IMPALING_RAYS_LEVEL)));
    }
}
