package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.jobs.resistance.WildHunter;
import net.swordie.ms.connection.InPacket;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.Assert.*;

public class LureBeaconRequestTest {
    @Test public void readsSignedPlacementAndFacingWithEitherOptionFlag() {
        // Client 0x1455c8609 writes short x/y + facing after the common skill-use info.
        // These are format fixtures, not recorded packets.
        for (boolean optionBit : new boolean[]{false, true}) {
            for (boolean left : new boolean[]{false, true}) {
                byte[] body = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN)
                        .putShort((short) -625).putShort((short) -50).put((byte) (left ? 1 : 0))
                        .put(new byte[]{0, 0, 99}).array();
                var packet = new InPacket(body);
                var info = new SkillUseInfo();
                SkillHandler.decodePlacementTail(WildHunter.LURE_BEACON, optionBit, info, packet);
                assertEquals(-625, info.targetPosition.getX());
                assertEquals(-50, info.targetPosition.getY());
                assertEquals(left, info.isLeft);
                assertEquals("Leave the remaining skill-specific bytes alone", 3, packet.getUnreadAmount());
                assertEquals(0, packet.decodeByte());
            }
        }
    }

    @Test public void readsTheTailGmsSends() {
        // Wild Hunter Skills.txt 12:37:54.667, option 0: the beacon came up at (102, -336) facing right
        var packet = new InPacket(new byte[]{0x66, 0x00, (byte) 0xB0, (byte) 0xFE, 0x00, 0x00, 0x00,
                (byte) 0xFF, (byte) 0xFF, (byte) 0xFF, (byte) 0xFF});
        var info = new SkillUseInfo();
        SkillHandler.decodePlacementTail(WildHunter.LURE_BEACON, false, info, packet);
        assertEquals(102, info.targetPosition.getX());
        assertEquals(-336, info.targetPosition.getY());
        assertFalse(info.isLeft);
        assertEquals(6, packet.getUnreadAmount());
    }

    @Test public void otherSkillsKeepTheirExistingTailLayout() {
        for (boolean optionBit : new boolean[]{false, true}) {
            var packet = new InPacket(new byte[]{1, 2, 3, 4, 5});
            var info = new SkillUseInfo();
            SkillHandler.decodePlacementTail(WildHunter.TRAP_SEED, optionBit, info, packet);
            assertNull(info.targetPosition);
            assertEquals(optionBit ? 1 : 5, packet.getUnreadAmount());
        }
    }
}
