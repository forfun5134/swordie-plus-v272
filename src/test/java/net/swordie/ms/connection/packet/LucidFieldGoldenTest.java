package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.LucidFieldPacket;
import net.swordie.ms.life.mob.boss.lucid.ButterflyType;
import net.swordie.ms.life.mob.boss.lucid.FairyDust;
import net.swordie.ms.life.mob.boss.lucid.LucidSkillType;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

public class LucidFieldGoldenTest {

    private static final int CHAR_ID = 1000001;

    @Test
    public void phaseEntry() {
        assertBytes("4908 01000000 00000000", LucidFieldPacket.lucidButterflyCreated(1, List.of()));
        assertBytes("5008 00000000 00000000 00", LucidFieldPacket.lucidStatueStateChange(false, 0, false));
        assertBytes("4908 02000000 00000000", LucidFieldPacket.lucidButterflyCreated(2, List.of()));
    }

    @Test
    public void butterflyAdded() {
        assertBytes("4A08 00000000 01000000 04000000 76020000 D4FEFFFF",
                LucidFieldPacket.lucidButterflyActionAdd(1, ButterflyType.PinkMed, new Position(630, -300)));
        assertBytes("4A08 00000000 02000000 05000000 AB020000 CBFEFFFF",
                LucidFieldPacket.lucidButterflyActionAdd(2, ButterflyType.PinkSmall, new Position(683, -309)));
    }

    @Test
    public void swarm() {
        assertBytes("4A08 02000000 03000000 28000000" + "41420F00".repeat(40),
                LucidFieldPacket.lucidButterflyActionAttack(3, Collections.nCopies(40, CHAR_ID)));
    }

    @Test
    public void statues() {
        assertBytes("5008 00000000 01000000 00", LucidFieldPacket.lucidStatueStateChange(false, 1, false));
        assertBytes("5008 00000000 01000000 01", LucidFieldPacket.lucidStatueStateChange(false, 1, true));
        assertBytes("4A08 03000000", LucidFieldPacket.lucidButterflyActionRemove());
        assertBytes("5008 01000000 00", LucidFieldPacket.lucidStatueStateChange(true, 0, false));
    }

    @Test
    public void flowerTrapAndFairyDust() {
        assertBytes("4D08 EE000000 03000000 01000000 E8030000 2B000000 00",
                LucidFieldPacket.doLucidSkillFlowerTrap(LucidSkillType.FlowerTrap3, new Position(1000, 43), 1, false));
        assertBytes("4D08 EE000000 04000000 03000000 01000000 500A0000 64000000 DD000000 00000000 6E0A0000 66000000"
                        + " E4000000 02000000 790A0000 66000000 CA000000",
                LucidFieldPacket.doLucidSkillFairyDust(List.of(new FairyDust(1, 100, 221, 2640),
                        new FairyDust(0, 102, 228, 2670), new FairyDust(2, 102, 202, 2681))));
    }

    @Test
    public void easyForcedTeleport() {
        assertBytes("4D08 EE000000 0B000000 02000000", LucidFieldPacket.doLucidSkillTeleportEasy(2));
    }

    @Test
    public void welcomeBarrage() {
        assertBytes("4E08 00 0F000000 0500 4272656433 0500 4D72656432 0500 4D72656433 0800 4D79656C6C6F7731"
                        + " 0800 4D79656C6C6F7732 0800 4D79656C6C6F7733 0600 42626C756531 0600 42626C756532"
                        + " 0600 42626C756533 0500 4272656431 0500 4272656432 0700 65786365707431 0700 65786365707432"
                        + " 0700 65786365707433 0700 65786365707434",
                LucidFieldPacket.lucidStainedGlassOnOff(false, List.of("Bred3", "Mred2", "Mred3", "Myellow1",
                        "Myellow2", "Myellow3", "Bblue1", "Bblue2", "Bblue3", "Bred1", "Bred2", "except1", "except2",
                        "except3", "except4")));
        assertBytes("4A08 01000000 58020000 0CFEFFFF", LucidFieldPacket.lucidButterflyActionMove(new Position(600, -500)));
        assertBytes("5108 01", LucidFieldPacket.lucidFlyingMode(true));
        assertBytes("5208 03000000 32000000 14000000 A0860100 08000000",
                LucidFieldPacket.lucidWelcomeBarrage(3, 50, 20, 100_000, 8));
        assertBytes("5208 04000000 BE000000 0E010000 0D000000 03000000 AC0D0000 0A000000 0A000000 01000000",
                LucidFieldPacket.lucidWelcomeBarrage(4, 190, 270, 13, 3, 3500, 10, 10, 1));
        assertBytes("5208 05000000 0A000000 0F000000 14000000 28000000 A00F0000 0D000000 00000000 00000000",
                LucidFieldPacket.lucidWelcomeBarrage(5, 10, 15, 20, 40, 4000, 13, 0, 0));
        assertBytes("5208 02000000", LucidFieldPacket.lucidWelcomeBarrage(2));
        assertBytes("5008 01000000 01", LucidFieldPacket.lucidStatueStateChange(true, 0, true));
        assertBytes("5108 00", LucidFieldPacket.lucidFlyingMode(false));
        assertBytes("5208 06000000", LucidFieldPacket.lucidWelcomeBarrage(6));
    }

    @Test
    public void glassBreaksAndComesBack() {
        assertBytes("4F08 01000000 0500 4272656432", LucidFieldPacket.lucidStainedGlassBreak(List.of("Bred2")));
        assertBytes("4E08 01 01000000 0500 4272656432", LucidFieldPacket.lucidStainedGlassOnOff(true, List.of("Bred2")));
    }
}
