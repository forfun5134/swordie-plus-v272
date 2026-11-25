package net.swordie.ms.life.mob.boss.lucid;

import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Lucid's Dream Bubbles, sent with her bomb as DO_LUCID_SKILL 238 level 12 (GMS 271 "Lucid Easy Phase 2 did not
 * complete" 22:18:07.613 and five more casts, "271 Easy Lucid" 17:06:09.195, "Full Clear Lucid and Will Easy Mode"
 * 16:08:20.497): two in phase 1 and three in phase 2, each a strip (left, top, right, bottom) with the bubble's x
 * somewhere in it. The strips here are the ones those ten casts use.
 */
public final class LucidDreamBubble {

    public record Strip(int left, int top, int right, int bottom) {
    }

    public record Bubble(Strip strip, int x) {
        public Position position() {
            return new Position(x, strip.top());
        }
    }

    /** MobSkill 238 level 12 special lt/rb: the bubble's box around its spot. */
    public static final Rect AREA = new Rect(-150, -210, 150, 70);
    /**
     * MobSkill 238 level 12 special lt2/rb2: the bomb's box. Another player shares the blast when the box around them
     * meets the box around the carrier (v272 client 0x1436367e0, which then reports the sharers on In 1588).
     */
    public static final Rect BOMB_AREA = new Rect(-150, -125, 150, 75);
    /** The blast deals this share of the carrier's max HP in all (maplestorywiki.net). */
    public static final double BLAST_MAX_HP_RATE = 1.8;
    /**
     * A carrier alone in a bubble takes half: GMS 271 "Lucid Easy Phase 2 did not complete" 22:18:13.054 takes 77904 HP
     * to 7791 after the client reported a bubble (2), and the blast kills at 22:24:35.200 after it reported none (1).
     */
    public static final double BUBBLE_MAX_HP_RATE = 0.9;

    // phase 1: the middle strip every cast, then the left or the right end
    static final Strip P1_MIDDLE = new Strip(750, 44, 1290, 45);
    static final List<Strip> P1_ENDS = List.of(new Strip(75, 44, 270, 45), new Strip(1620, 44, 1930, 45));
    // phase 2: the top and low strips every cast, one of three in between
    static final Strip P2_TOP = new Strip(940, -850, 1090, -849);
    static final Strip P2_RIGHT = new Strip(1025, -150, 1270, -149);
    static final Strip P2_LEFT = new Strip(0, -275, 248, -274);
    static final Strip P2_HIGH_LEFT = new Strip(150, -864, 500, -863);
    static final List<Strip> P2_MIDDLE = List.of(P2_RIGHT, P2_LEFT, P2_HIGH_LEFT);
    static final Strip P2_LOW = new Strip(535, -60, 685, -59);

    private LucidDreamBubble() {
    }

    public static List<Bubble> pick(boolean phase1, Random random) {
        List<Bubble> bubbles = new ArrayList<>();
        if (phase1) {
            bubbles.add(at(P1_MIDDLE, random));
            bubbles.add(at(P1_ENDS.get(random.nextInt(P1_ENDS.size())), random));
        } else {
            bubbles.add(at(P2_TOP, random));
            bubbles.add(at(P2_MIDDLE.get(random.nextInt(P2_MIDDLE.size())), random));
            bubbles.add(at(P2_LOW, random));
        }
        return bubbles;
    }

    private static Bubble at(Strip strip, Random random) {
        return new Bubble(strip, strip.left() + random.nextInt(strip.right() - strip.left() + 1));
    }

    public static boolean inAny(List<Bubble> bubbles, Position pos) {
        if (pos == null) {
            return false;
        }
        for (Bubble bubble : bubbles) {
            if (bubble.position().getRectAround(AREA).hasPositionInside(pos)) {
                return true;
            }
        }
        return false;
    }

    public static boolean sharesBlast(Position carrier, Position other) {
        if (carrier == null || other == null) {
            return false;
        }
        Rect a = carrier.getRectAround(BOMB_AREA);
        Rect b = other.getRectAround(BOMB_AREA);
        return Math.max(a.getLeft(), b.getLeft()) < Math.min(a.getRight(), b.getRight())
                && Math.max(a.getTop(), b.getTop()) < Math.min(a.getBottom(), b.getBottom());
    }

    /** The blast's total, as a share of the carrier's max HP, split between everyone it hits. */
    public static double blastMaxHpRate(boolean carrierInBubble, int playersHit) {
        return carrierInBubble && playersHit <= 1 ? BUBBLE_MAX_HP_RATE : BLAST_MAX_HP_RATE;
    }
}
