package net.swordie.ms.connection.packet.field;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.union.Union;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;

/** The info window's Legion power is the Legion's raid power, whichever of the ten stat presets is active. */
public class CharacterInfoLegionPowerTest {

    private static final long POWER = 123_456_789L;
    private static final int PRESETS = 10;

    @Test
    public void everyPresetShowsTheLegionsPower() {
        Char chr = Mockito.mock(Char.class);
        Union union = Mockito.mock(Union.class);
        Mockito.when(chr.getUnion()).thenReturn(union);
        Mockito.when(union.getUnionPower(chr)).thenReturn(POWER);
        for (int preset = 0; preset < PRESETS; preset++) {
            Mockito.when(union.getActivePreset()).thenReturn(preset);
            assertEquals("preset " + preset, POWER, FieldPacket.legionPower(chr));
        }
    }

    @Test
    public void noLegionIsZeroAndAHugePowerStaysAnInt() {
        Char chr = Mockito.mock(Char.class);
        assertEquals(0, FieldPacket.legionPower(chr));
        Union union = Mockito.mock(Union.class);
        Mockito.when(chr.getUnion()).thenReturn(union);
        Mockito.when(union.getUnionPower(chr)).thenReturn(Long.MAX_VALUE);
        assertEquals(Integer.MAX_VALUE, FieldPacket.legionPower(chr));
    }
}
