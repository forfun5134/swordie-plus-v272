package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.jobs.legend.Aran;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import org.junit.Assert;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/**
 * Aran's Combo Ability asks for its stack every ~500 ms (In 1013) and GMS answers each of the 203 requests in
 * gms-1121-friend-classes Aran.txt with Out 595 (21:55:45.995 +52ms: 00 01, 1, 21100019, 0, -1), never with 594.
 */
public class AranComboAbilityStackReplyTest {

    private static final int ARAN_4 = 2112;

    private final List<OutPacket> sent = new ArrayList<>();

    private Char aran() {
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(ARAN_4);
        return chr;
    }

    @Test
    public void comboAbilityRequestGetsTheTickResultLikeGms() {
        InPacket request = new InPacket(ByteBuffer.allocate(12).order(ByteOrder.LITTLE_ENDIAN)
                .putInt(Aran.COMBO_ABILITY).putInt(0x082D9734).putInt(-1).array());
        JobSkillHandler.handleStackOverTimeSkillIncreaseRequest(aran(), request);
        Assert.assertEquals(1, sent.size());
        assertBytes("5302 00 01 01000000 F3F54101 00000000 FFFFFFFF", sent.get(0));
    }
}
