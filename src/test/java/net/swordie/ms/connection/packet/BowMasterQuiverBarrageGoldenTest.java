package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.util.Position;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** A Quiver Barrage arrow flies at the spot and enemy the client asked for. */
public class BowMasterQuiverBarrageGoldenTest {

    private static final int OPCODE_CHARS = 4;

    @Test
    public void arrowCarriesTheRequestedSpotAndEnemy() {
        ForceAtomEnum fae = ForceAtomEnum.QUIVER_FULL_BURST;
        ForceAtomInfo fai = new ForceAtomInfo(0x76, fae.getInc(), 1, 6, 265, 32, 0x06d58f93, 0, 0, new Position(0, 0));
        ForceAtom fa = new ForceAtom(1000001, fae, 0, BowMaster.QUIVER_BARRAGE_ATOM, fai);
        fa.setToMob(false);
        fa.setForcedTargetPosition(new Position(226, -21));
        fa.setForcedTargetMobId(17527954);
        String expected = "0041420f0032000000000000000035fdd71701760000000000000001000000010000000600000009010000"
                + "200000000000000000000000938fd5060000000000000000000000000000e2000000ebffffff92740b01";
        assertEquals(expected,
                PacketBytes.hex(FieldPacket.createForceAtom(fa)).replace(" ", "").toLowerCase().substring(OPCODE_CHARS));
    }
}
