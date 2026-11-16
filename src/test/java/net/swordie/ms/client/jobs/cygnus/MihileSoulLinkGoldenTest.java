package net.swordie.ms.client.jobs.cygnus;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** Soul Link's stat set against GMS bytes (Mihile Skills.txt 14:11:07.584, a level 20 Soul Link alone); the count byte before the end is the active stats, 4 there and 1 here. */
public class MihileSoulLinkGoldenTest {

    private static final int OPCODE_BYTES = 2;
    private static final int DAM_R_PER_MEMBER = 5;
    private static final int OWNER_ID = 1000;

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = OPCODE_BYTES; i < data.length; i++) {
            sb.append(String.format("%02x", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void soulLinkAloneGoesOutAsTheLinkStatOnly() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        tsm.putCharacterStatValue(CharacterTemporaryStat.MichaelSoulLink,
                Mihile.soulLinkOption(DAM_R_PER_MEMBER, 1, OWNER_ID), true);
        assertEquals(SOUL_LINK_ALONE, body(WvsContext.temporaryStatSet(tsm)));
    }

    private static final String SOUL_LINK_ALONE = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000200000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000010078e00b030000000000000000000000000005000000"
            + "01e803000000000000"
            + "000000000000000000000000000101000000000001ffffffff";
}
