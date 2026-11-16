package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.challenger.ChallengerWorld;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The character list's slot block of a Challenger World: 5 slots (v272 GMS 2226 Login 22:27:10.299, SELECT_WORLD_RESULT world 52). */
public class CharacterSlotsGoldenTest {

    @Test
    public void challengerWorldShowsFiveSlots() {
        OutPacket out = new OutPacket();
        Login.encodeCharacterSlots(out, 5);
        assertBytes("00" + "05000000" + "00000000" + "01" + "01" + "05000000" + "00000000" + "FFFFFFFF", out);
    }

    @Test
    public void otherWorldsKeepTheirSlotCount() {
        Assert.assertEquals(-1, ChallengerWorld.characterSlots(-12345));
    }
}
