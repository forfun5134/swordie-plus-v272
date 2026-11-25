package net.swordie.ms.life.mob.boss.lucid;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.LucidFieldPacket;
import net.swordie.ms.life.mob.boss.lucid.LucidDreamBubble.Bubble;
import net.swordie.ms.life.mob.boss.lucid.LucidDreamBubble.Strip;
import net.swordie.ms.util.Position;
import org.junit.Test;

import java.util.HexFormat;
import java.util.List;
import java.util.Random;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Lucid's Dream Bubbles ride on DO_LUCID_SKILL 238 level 12, sent with her bomb (GMS 271 "Lucid Easy Phase 2
 * did not complete" 22:18:07.613 in phase 1, 22:24:29.744 in phase 2).
 */
public class LucidDreamBubbleTest {

    private static final int OPCODE_BYTES = 2;

    private static String body(OutPacket out) {
        return HexFormat.of().withUpperCase().formatHex(out.getData()).substring(OPCODE_BYTES * 2);
    }

    @Test
    public void phaseOneMatchesGms() {
        OutPacket out = LucidFieldPacket.doLucidSkillDreamBubble(List.of(
                new Bubble(new Strip(750, 44, 1290, 45), 862), new Bubble(new Strip(75, 44, 270, 45), 224)));
        assertEquals(("EE000000 0C000000 02000000 EE020000 2C000000 0A050000 2D000000 5E030000"
                + " 4B000000 2C000000 0E010000 2D000000 E0000000").replace(" ", ""), body(out));
    }

    @Test
    public void phaseTwoMatchesGms() {
        OutPacket out = LucidFieldPacket.doLucidSkillDreamBubble(List.of(
                new Bubble(new Strip(940, -850, 1090, -849), 1034), new Bubble(new Strip(1025, -150, 1270, -149), 1157),
                new Bubble(new Strip(535, -60, 685, -59), 584)));
        assertEquals(("EE000000 0C000000 03000000 AC030000 AEFCFFFF 42040000 AFFCFFFF 0A040000"
                + " 01040000 6AFFFFFF F6040000 6BFFFFFF 85040000 17020000 C4FFFFFF AD020000 C5FFFFFF 48020000")
                .replace(" ", ""), body(out));
    }

    @Test
    public void twoBubblesInPhaseOneThreeInPhaseTwoEachInsideItsStrip() {
        Random random = new Random(7);
        for (int i = 0; i < 200; i++) {
            List<Bubble> one = LucidDreamBubble.pick(true, random);
            assertEquals(2, one.size());
            assertEquals(LucidDreamBubble.P1_MIDDLE, one.get(0).strip());
            assertTrue(LucidDreamBubble.P1_ENDS.contains(one.get(1).strip()));
            List<Bubble> two = LucidDreamBubble.pick(false, random);
            assertEquals(3, two.size());
            assertEquals(LucidDreamBubble.P2_TOP, two.get(0).strip());
            assertTrue(LucidDreamBubble.P2_MIDDLE.contains(two.get(1).strip()));
            assertEquals(LucidDreamBubble.P2_LOW, two.get(2).strip());
            for (Bubble b : one) {
                assertTrue(b.x() >= b.strip().left() && b.x() <= b.strip().right());
            }
            for (Bubble b : two) {
                assertTrue(b.x() >= b.strip().left() && b.x() <= b.strip().right());
            }
        }
    }

    @Test
    public void standingOnTheFootholdUnderABubbleCounts() {
        List<Bubble> bubbles = List.of(new Bubble(new Strip(750, 44, 1290, 45), 862));
        assertTrue(LucidDreamBubble.inAny(bubbles, new Position(862, 43))); // the phase 1 floor is y 43
        assertTrue(LucidDreamBubble.inAny(bubbles, new Position(1012, 43)));
        assertFalse(LucidDreamBubble.inAny(bubbles, new Position(1013, 43)));
        assertFalse(LucidDreamBubble.inAny(bubbles, new Position(862, -200)));
    }

    @Test
    public void theBlastReachesOnlyPlayersWhoseBombBoxMeetsTheCarriers() {
        Position carrier = new Position(862, 43);
        assertTrue(LucidDreamBubble.sharesBlast(carrier, carrier));
        assertTrue(LucidDreamBubble.sharesBlast(carrier, new Position(862 + 299, 43)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, new Position(862 + 300, 43)));
        assertTrue(LucidDreamBubble.sharesBlast(carrier, new Position(862 - 299, 43)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, new Position(862 - 300, 43)));
        assertTrue(LucidDreamBubble.sharesBlast(carrier, new Position(862, 43 + 199)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, new Position(862, 43 + 200)));
        assertTrue(LucidDreamBubble.sharesBlast(carrier, new Position(862, 43 - 199)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, new Position(862, 43 - 200)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, new Position(1930, 43)));
        assertFalse(LucidDreamBubble.sharesBlast(carrier, null));
    }

    @Test
    public void aCarrierAloneInABubbleTakesHalf() {
        assertEquals(0.9, LucidDreamBubble.blastMaxHpRate(true, 1), 0);
        assertEquals(1.8, LucidDreamBubble.blastMaxHpRate(false, 1), 0);
        assertEquals(1.8, LucidDreamBubble.blastMaxHpRate(true, 2), 0);
    }
}
