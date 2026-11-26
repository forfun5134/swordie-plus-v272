package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.util.container.Tuple;
import org.junit.Test;

import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

/** The 15-star Root Abyss Set Box 2637177 against GMS v272. */
public class GiftBoxesTest {

    private static final int LETHE = 19200;
    private static final int HERO = 112;
    private static final int NIGHT_LORD = 412;
    private static final List<List<Integer>> RA = List.of(
            List.of(1006425, 1006426, 1006427, 1006428, 1006429),
            List.of(1042458, 1042459, 1042460, 1042461, 1042462),
            List.of(1062296, 1062297, 1062298, 1062299, 1062300));

    /** A Lethe is offered Intelligence (INT) only, as #L3#. */
    @Test
    public void aLetheChoosesIntelligence() {
        assertEquals(List.of(GiftBoxes.PotentialStat.INT), GiftBoxes.potentialChoices(LETHE));
        assertEquals(3, GiftBoxes.PotentialStat.INT.getIndex());
        assertEquals(GiftBoxes.PotentialStat.INT, GiftBoxes.mainPotential(LETHE));
        assertEquals("Magician", GiftBoxes.EquipClass.of(LETHE).getName());
    }

    @Test
    public void onlyAStatTheMenuOffersCanBeChosen() {
        assertEquals(GiftBoxes.PotentialStat.INT, GiftBoxes.potentialChoice(LETHE, GiftBoxes.PotentialStat.INT.getIndex()));
        assertNull(GiftBoxes.potentialChoice(LETHE, GiftBoxes.PotentialStat.STR.getIndex()));
        assertNull(GiftBoxes.potentialChoice(LETHE, 0));
    }

    /** The hat, top and bottom each come with INT +6%, +3%, +3% (ItemOption 20043, 10043, 10043). */
    @Test
    public void theEpicLinesOfTheChosenStat() {
        assertEquals(20043, GiftBoxes.PotentialStat.INT.option(2));
        assertEquals(10043, GiftBoxes.PotentialStat.INT.option(1));
        assertEquals(10041, GiftBoxes.PotentialStat.STR.option(1));
        assertEquals(20044, GiftBoxes.PotentialStat.LUK.option(2));
    }

    /** The Magician pieces; other classes take their own column. */
    @Test
    public void theClassPieces() {
        assertEquals(List.of(1006426, 1042459, 1062297), GiftBoxes.classPieces(LETHE, RA));
        assertEquals(List.of(1006425, 1042458, 1062296), GiftBoxes.classPieces(HERO, RA));
        assertEquals(List.of(1006428, 1042461, 1062299), GiftBoxes.classPieces(NIGHT_LORD, RA));
    }

    /** One gain effect, the box -1 first, then the four items. */
    @Test
    public void theGainEffect() {
        List<Tuple<Integer, Integer>> shown = List.of(new Tuple<>(2637177, -1), new Tuple<>(1006426, 1),
                new Tuple<>(1042459, 1), new Tuple<>(1062297, 1), new Tuple<>(2634981, 1));
        assertBytes("EF04" + "0805" + "793D2800FFFFFFFF" + "00" + "5A5B0F0001000000" + "00" + "1BE80F0001000000" + "00"
                        + "9935100001000000" + "00" + "E534280001000000" + "00" + "FFFFFFFF",
                UserPacket.effect(Effect.gainQuestItem(shown)));
    }
}
