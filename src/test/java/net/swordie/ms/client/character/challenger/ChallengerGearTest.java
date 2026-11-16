package net.swordie.ms.client.character.challenger;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.util.container.Tuple;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;

/** The Challenger gear against GMS v272 (gms-1113-v272-lethe-skip-arcane 2046 Channel 1 (2) 20:47:38-20:47:46, a Lethe). */
public class ChallengerGearTest {

    private static final int LETHE = 19200;

    /** 20:47:46.899: the armor's Unique lines INT +9% twice, the weapon's Boss, Ignore DEF and Magic ATT %. */
    @Test
    public void theUniqueLines() {
        assertEquals(List.of(30043, 30043), ChallengerGear.lines(LETHE, "stat,stat"));
        assertEquals(List.of(30602, 20291, 20052), ChallengerGear.lines(LETHE, "30602,20291,att"));
        assertEquals(List.of(), ChallengerGear.lines(LETHE, ""));
    }

    /** Every item but the pocket item and the secondary lasts until 2027-03-09 23:29 UTC (FILETIME 01DDCEEDFAB94600). */
    @Test
    public void theEnd() {
        assertEquals("3/9/2027 (Tue) 11:29 PM", ChallengerGear.untilText());
        ChallengerGear.Row hat = ChallengerGear.rows().get(0);
        OutPacket out = new OutPacket();
        ChallengerGear.expiry(hat).encode(out);
        assertBytes("0046B9FAEDCEDD01", out);
        assertEquals(null, ChallengerGear.expiry(ChallengerGear.rows().get(11)));
        assertEquals(13, ChallengerGear.rows().size());
    }

    /** 20:47:46.899: the second update's gain effect, the three totems, the Pink Holy Cup and the Lethe's quill. */
    @Test
    public void theSecondGainEffect() {
        assertBytes("EE04" + "0805" + "9F58120001000000" + "00" + "A058120001000000" + "00" + "A158120001000000" + "00"
                        + "6CBB110001000000" + "00" + "3C561A0001000000" + "00" + "FFFFFFFF",
                UserPacket.effect(Effect.gainQuestItem(List.of(new Tuple<>(1202335, 1), new Tuple<>(1202336, 1),
                        new Tuple<>(1202337, 1), new Tuple<>(1162092, 1), new Tuple<>(1726012, 1)))));
    }
}
