package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The effect that runs a skill's client object: Call of Unity, [Order] Standby and Heir of the Divine. */
public class SkillObjectEffectGoldenTest {

    @Test
    public void callOfUnity() {
        assertBytes("EF04 6B 30B78202", UserPacket.effect(Effect.skillObjectEffect(42121008)));
    }

    @Test
    public void orderStandby() {
        assertBytes("EF04 6B 1D908202", UserPacket.effect(Effect.skillObjectEffect(42111005)));
    }

    @Test
    public void heirOfTheDivine() {
        assertBytes("EF04 6B 901E700A 01 01 00", UserPacket.effect(Effect.moXuanEffect(175120016, 1, 1, 0)));
    }
}
