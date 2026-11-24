package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

/**
 * Story effects and the SP line as GMS v272 sends them (gms-1115-v272-bowmaster, 2026-11-15 1355 Channel 1): EFFECT
 * type 55 (ReservedEffectRepeat), type 60 (SpeechBalloon) and MESSAGE type 4 (SP gained).
 */
public class StoryEffectsV272GoldenTest {

    private static final int OPCODE_CHARS = 4;
    private static final String KEY_8 = "Map/Obj/guide.img/tutorial/key/8";
    private static final String KEY_8_HEX = "2000" + "4D61702F4F626A2F67756964652E696D672F7475746F7269616C2F6B65792F38";

    private static String body(OutPacket packet) {
        return PacketBytes.hex(packet).replace(" ", "").substring(OPCODE_CHARS);
    }

    @Test
    public void repeatedKeyEffectStartsAsGms() {
        // 13:57:34.315: at (-710, 600)
        assertEquals("37" + KEY_8_HEX + "010100" + "3AFDFFFF" + "58020000" + "FFFFFFFF",
                body(UserPacket.effect(Effect.reservedEffectRepeat(KEY_8, true, false, -710, 600, 1))));
    }

    @Test
    public void repeatedKeyEffectStopsAsGms() {
        // 13:57:41.239
        assertEquals("37" + KEY_8_HEX + "0100" + "FFFFFFFF",
                body(UserPacket.effect(Effect.reservedEffectRepeat(KEY_8, false))));
    }

    @Test
    public void repeatedEffectShownAsGms() {
        // 15:09:25.340: Effect/DirectionPL.img/effect/starforceRestoration/0 with its show flag
        String path = "Effect/DirectionPL.img/effect/starforceRestoration/0";
        String pathHex = "3400" + "4566666563742F446972656374696F6E504C2E696D672F6566666563742F73746172666F726365"
                + "526573746F726174696F6E2F30";
        assertEquals("37" + pathHex + "010101" + "00000000" + "00000000" + "FFFFFFFF",
                body(UserPacket.effect(Effect.reservedEffectRepeat(path, true, true, 0, 0, 1))));
    }

    @Test
    public void speechBalloonAsGms() {
        // 13:57:21.851: NPC 1541022 says "Excuse me..." for 1 s to character 13104878
        assertEquals("3C" + "01" + "00000000" + "00000000" + "0C00" + "457863757365206D652E2E2E" + "E8030000"
                        + "01000000" + "00000000" + "00000000" + "00000000" + "04000000" + "9E831700" + "00000000"
                        + "EEF6C700" + "FFFFFFFF",
                body(UserPacket.effect(Effect.speechBalloonForUser(true, 0, 0, "Excuse me...", 1000, 1, 0, 0, 0, 4,
                        1541022, 13104878))));
    }

    @Test
    public void speechBalloonWithLinkAndOffsetAsGms() {
        // 14:17:28.985: not normal, 10 px up, NPC 1541024
        assertEquals("3C" + "00" + "00000000" + "00000000" + "0D00" + "492077617320667261 6D656421".replace(" ", "")
                        + "D0070000" + "01000000" + "00000000" + "F6FFFFFF" + "00000000" + "04000000" + "A0831700"
                        + "00000000" + "EEF6C700" + "FFFFFFFF",
                body(UserPacket.effect(Effect.speechBalloonForUser(false, 0, 0, "I was framed!", 2000, 1, 0, -10, 0, 4,
                        1541024, 13104878))));
    }

    @Test
    public void spGainedAsGms() {
        // 14:12:55.492: 5 SP for job 400
        assertEquals("04" + "9001" + "05",
                body(WvsContext.message(MessagePacket.incSpMessage((short) 400, (byte) 5))));
    }
}
