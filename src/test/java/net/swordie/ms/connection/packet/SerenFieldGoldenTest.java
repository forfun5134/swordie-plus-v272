package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.field.SerenFieldPacket;
import net.swordie.ms.connection.packet.field.SerenSunClock;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** Chosen Seren's field packets: the sun gauge and her sword strike lines (mob skill 264). */
public class SerenFieldGoldenTest {

    private static final int MOB_ID = 0x133777BE;
    private static final int MOB_ID_2 = 0x13386CE1;

    @Test
    public void sunGauge() {
        assertBytes("D608 E8030000 C8000000", SerenFieldPacket.sunGauge(200, 1000));
    }

    @Test
    public void sunGaugeNormal() {
        assertBytes("D608 B0040000 50000000", SerenFieldPacket.sunGauge(80, 1200));
    }

    @Test
    public void serenDeathScreen() {
        assertBytes("2E03 04 1B00 55492F554957696E646F77372E696D672F536572656E4465617468",
                FieldPacket.fieldEffect(FieldEffect.screen("UI/UIWindow7.img/SerenDeath")));
    }

    @Test
    public void serenDeathSound() {
        assertBytes("F904 2100 536F756E642F4669656C642E696D672F536572656E44656174682F656666656374",
                FieldPacket.playEventSound("Sound/Field.img/SerenDeath/effect"));
    }

    @Test
    public void fieldReset() {
        assertBytes("D908", SerenFieldPacket.fieldReset());
    }

    @Test
    public void levelOneEightLines() {
        assertBytes("D808 BE773713 01000000 08070000 08000000"
                + "0000000095FFFFFFAEF7FFFFC2F9FFFF0000000095FFFFFF3DFEFFFF94F5FFFF"
                + "0000000095FFFFFFD305000043F7FFFF0000000095FFFFFF010A0000D2FDFFFF"
                + "0000000095FFFFFF52080000680500000000000095FFFFFFC301000096090000"
                + "0000000095FFFFFF2DFAFFFFE70700000000000095FFFFFFFFF5FFFF58010000",
                SerenFieldPacket.skillPositions(MOB_ID, 1, 1800, MobSkillModule.serenStrikeLines(8, 35)));
    }

    @Test
    public void levelTwoTwelveLines() {
        assertBytes("D808 E16C3813 02000000 28050000 0C000000"
                + "0000000095FFFFFFD8F5FFFF95FFFFFF0000000095FFFFFF34F7FFFF81FAFFFF"
                + "0000000095FFFFFFECFAFFFFC9F6FFFF0000000095FFFFFF000000006DF5FFFF"
                + "0000000095FFFFFF14050000C9F6FFFF0000000095FFFFFFCC08000081FAFFFF"
                + "0000000095FFFFFF280A000095FFFFFF0000000095FFFFFFCC080000A9040000"
                + "0000000095FFFFFF14050000610800000000000095FFFFFF00000000BD090000"
                + "0000000095FFFFFFECFAFFFF610800000000000095FFFFFF34F7FFFFA9040000",
                SerenFieldPacket.skillPositions(MOB_ID_2, 2, 1320, MobSkillModule.serenStrikeLines(12, 0)));
    }

    @Test
    public void sunClockStart() {
        assertBytes("D708 00000000 801A0600 6C000000 6C000000 24000000 6C000000",
                SerenFieldPacket.sunClock(SerenSunClock.start(400_000, new int[]{108, 108, 36, 108})));
    }

    @Test
    public void sunClockArcs() {
        assertBytes("D708 01000000 7B000000 6C000000 1C000000 65000000 00000000",
                SerenFieldPacket.sunClock(SerenSunClock.arcs(new int[]{123, 108, 28, 101}, 0)));
    }

    @Test
    public void sunClockPause() {
        assertBytes("D708 02000000 01000000", SerenFieldPacket.sunClock(SerenSunClock.pause(true)));
        assertBytes("D708 02000000 00000000", SerenFieldPacket.sunClock(SerenSunClock.pause(false)));
    }

    @Test
    public void sunClockAngle() {
        assertBytes("D708 03000000 B2000000", SerenFieldPacket.sunClock(SerenSunClock.angle(178)));
    }
}
