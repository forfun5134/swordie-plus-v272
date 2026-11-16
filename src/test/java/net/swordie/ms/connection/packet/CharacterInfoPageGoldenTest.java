package net.swordie.ms.connection.packet;

import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Character Info window a Hyper Blink mission opens, GMS v272 2022 Channel 1. */
public class CharacterInfoPageGoldenTest {

    @Test
    public void pages() {
        // 20:25:29.595 stats, 20:25:31.599 Ability Point panel, 20:25:57.845 before closing it, then Ability
        assertBytes("D100 00 00000000 01000000 00", WvsContext.characterInfoLocal(1));
        assertBytes("D100 00 00000000 02000000 00", WvsContext.characterInfoLocal(2));
        assertBytes("D100 00 00000000 00000000 00", WvsContext.characterInfoLocal(0));
        assertBytes("D100 00 00000000 03000000 00", WvsContext.characterInfoLocal(3));
    }
}
