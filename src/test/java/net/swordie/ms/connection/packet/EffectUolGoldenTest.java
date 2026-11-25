package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The full path effect (EFFECT type 38) as GMS sends it. */
public class EffectUolGoldenTest {

    /** Exit Luxe Sauna.txt 19:53:15.483 (v271): path, flip 0, duration 2000, type 5, byte 1, then the int -1. */
    @Test
    public void fullPathEffectMatchesGms() {
        assertBytes("EF04 26 2900 " + hex("Effect/CharacterEff.img/eventEff/vipSauna") + " 00 D0070000 05000000 01 FFFFFFFF",
                UserPacket.effect(Effect.effectFromWZ("Effect/CharacterEff.img/eventEff/vipSauna", false, 2000, 5, 0)));
    }

    private static String hex(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            b.append(String.format("%02X", (int) c));
        }
        return b.toString();
    }
}
