package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;

/** One Soul Seeker cast sends every seeker in one packet, aimed at different enemies, from where the caster stands. */
public class AngelicBusterSoulSeekerGoldenTest {

    private static final int OPCODE_CHARS = 4;

    @Test
    public void castSendsBothSeekersInOnePacket() {
        ForceAtomEnum fae = ForceAtomEnum.AB_ORB;
        int createTime = 0x0B93C0A3;
        List<ForceAtomInfo> infos = List.of(
                new ForceAtomInfo(2, fae.getInc(), 17, 20, 37, 242, createTime, 0, 0, new Position()),
                new ForceAtomInfo(3, fae.getInc(), 17, 25, 48, 242, createTime, 0, 0, new Position()));
        Position castPos = new Position(-1232, 58);
        ForceAtom fa = new ForceAtom(false, 1000001, 1000001, fae, true, List.of(0x8B08DB, 0x8B08DF),
                AngelicBuster.SOUL_SEEKER_ATOM, infos, new Rect(), 0, 0, castPos, AngelicBuster.SOUL_SEEKER_ATOM,
                castPos, 0);
        String expected = "0041420f00030000000102000000db088b00df088b00df83e103"
                + "01020000000000000001000000110000001400000025000000f2000000000000000000000"
                + "0a3c0930b00000000000000000000000000"
                + "01030000000000000001000000110000001900000030000000f2000000000000000000000"
                + "0a3c0930b00000000000000000000000000"
                + "0030fbffff3a000000";
        assertEquals(expected,
                PacketBytes.hex(FieldPacket.createForceAtom(fa)).replace(" ", "").toLowerCase().substring(OPCODE_CHARS));
    }
}
