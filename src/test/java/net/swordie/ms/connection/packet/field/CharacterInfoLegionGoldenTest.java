package net.swordie.ms.connection.packet.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.connection.OutPacket;
import org.junit.Test;
import org.mockito.Mockito;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The info window's Legion int is 0 as GMS sends it, whichever of the ten stat presets is active and however big the Legion. */
public class CharacterInfoLegionGoldenTest {

    /** GMS 272 1111-night 2234 Channel 1.txt 23:55:03.080 (Hero, guild 300ByDawn): alliance, guild, Mu Lung floor, string, Legion int */
    private static final String GMS = "0000" + "0900" + "33303042794461776E" + "00000000" + "0000" + "00000000";
    private static final long POWER = 123_456_789L;
    private static final int PRESETS = 10;

    private static Char chr() {
        Char chr = Mockito.mock(Char.class);
        Guild guild = Mockito.mock(Guild.class);
        Mockito.when(guild.getName()).thenReturn("300ByDawn");
        Mockito.when(chr.getGuild()).thenReturn(guild);
        return chr;
    }

    private static OutPacket encode(Char chr) {
        OutPacket outPacket = new OutPacket();
        FieldPacket.encodeInfoNames(outPacket, chr);
        return outPacket;
    }

    @Test
    public void everyPresetSendsZeroAsGms() {
        Char chr = chr();
        Union union = Mockito.mock(Union.class);
        Mockito.when(chr.getUnion()).thenReturn(union);
        Mockito.when(union.getUnionPower(chr)).thenReturn(POWER);
        Mockito.when(union.getUnionLevel()).thenReturn(10_650);
        for (int preset = 0; preset < PRESETS; preset++) {
            Mockito.when(union.getActivePreset()).thenReturn(preset);
            assertBytes(GMS, encode(chr));
        }
    }

    @Test
    public void noLegionOrAHugePowerSendsZeroAsGms() {
        Char chr = chr();
        assertBytes(GMS, encode(chr));
        Union union = Mockito.mock(Union.class);
        Mockito.when(chr.getUnion()).thenReturn(union);
        Mockito.when(union.getUnionPower(chr)).thenReturn(Long.MAX_VALUE);
        assertBytes(GMS, encode(chr));
    }
}
