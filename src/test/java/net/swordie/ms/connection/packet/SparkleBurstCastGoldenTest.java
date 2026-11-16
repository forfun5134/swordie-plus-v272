package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Test;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.SparkleBurstStage;
import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

/** The only packet GMS sends to the caster for the Sparkle Burst cast besides the cooltime: the stage buff (mask, count and skill id), no summon and no force atom. */
public class SparkleBurstCastGoldenTest {

    @Test
    public void sparkleBurstCastMatchesGms() {
        TemporaryStatManager tsm = new TemporaryStatManager(mock(Char.class));
        Option o = new Option(1, 400051011, 30000);
        o.setInMillis(true);
        tsm.putCharacterStatValue(SparkleBurstStage, o);
        String expected = ("A5000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000100000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000000000000000000000000000000"
                        + "00000100434BD817");
        String actual = PacketBytes.hex(WvsContext.temporaryStatSet(tsm)).replace(" ", "");
        assertEquals(expected, actual.substring(0, expected.length()));
    }
}
