package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.jobs.adventurer.magician.IceLightning;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import java.lang.reflect.Method;

import static org.junit.Assert.assertEquals;

/**
 * Lightning Orb's attack request (#bug-reports: held on a Snail, no damage; the server read past the end): a GMS-client
 * USER_MELEE_ATTACK of 2221052, logged in game. It carries the orb int after the key-down int, as HEXA Lightning Orb.
 */
public class LightningOrbAttackDecodeTest {

    private static final String LOGGED = ""
            + "0000000004000000021FFFFFFFFFFCE321000100000000D8BD17BD93C6B4040000000000000000000000000000000000"
            + "004D0000008EFDFFFF000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000FFFFFFFF00000000000000000A0055736572204D656C65650000000000000000"
            + "C23B85000000000000000000000000000000000000000000000053E635E7000000000000000000000004036D4294EB06"
            + "02C23B850000000000000000005C420F000700000000000100000004048701002046008EFD48008EFD78000000000001"
            + "000000000100000036C2180000000000AE4616000000000036C21800000000000253170000000000DBE7180000000000"
            + "05310D0000000000739F0C0000000000DD11170000000000AE4616000000000036C21800000000000253170000000000"
            + "DBE718000000000005310D0000000000739F0C0000000000DD11170000000000000000006DCABD2F90E1753000013400"
            + "76FD5B008EFD460082FD00000000000000000000048701006DCABD2F0300000000000000FCC99DC801000000BE5BB08E"
            + "07000000D159A29B4D008EFD";
    private static final int SNAIL_OBJECT_ID = 0x0F425C;
    private static final int HITS = 15;
    private static final long FIRST_DAMAGE = 0x18C236;
    private static final int TICK = 0x853BC2;

    private static byte[] bytes(String hex) {
        byte[] b = new byte[hex.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
        }
        return b;
    }

    private static Object call(String name, Object... args) throws Exception {
        for (Method m : AttackHandler.class.getDeclaredMethods()) {
            if (m.getName().equals(name) && m.getParameterCount() == args.length) {
                m.setAccessible(true);
                return m.invoke(null, args);
            }
        }
        throw new NoSuchMethodException(name);
    }

    @Test
    public void theLoggedRequestDecodesToTheEnd() throws Exception {
        InPacket in = new InPacket(bytes(LOGGED));
        InHeader h = InHeader.USER_MELEE_ATTACK;
        Char chr = new Char();
        // the steps of AttackHandler#handleAttack, in its order
        AttackInfo ai = (AttackInfo) call("newAttackInfo", in, h);
        call("decodeAttackSkill", chr, in, ai, h);
        assertEquals(IceLightning.LIGHTNING_ORB, ai.skillId);
        call("decodeSkillExtras", in, ai, h, ai.skillId);
        call("decodeAttackAction", in, ai, h, ai.skillId);
        assertEquals(TICK, ai.tick);
        call("decodeBeforeTargets", in, ai, h, ai.skillId, false);
        call("decodeMobAttacks", in, ai, h, ai.skillId);
        call("decodeMeleeAttackTail", chr, in, ai, ai.skillId);

        assertEquals(1, ai.mobAttackInfo.size());
        MobAttackInfo mai = ai.mobAttackInfo.get(0);
        assertEquals(SNAIL_OBJECT_ID, mai.mobId);
        assertEquals(HITS, mai.damages.length);
        assertEquals(FIRST_DAMAGE, mai.damages[0]);
        assertEquals(0, in.getUnreadAmount());
    }
}
