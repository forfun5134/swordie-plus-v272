package net.swordie.ms.constants;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

/** Combo Kill orbs give 5, 7 and 10 times one EXP amount, as every orb of one hunt in the v272 logs does. */
public class ComboKillOrbExpTest {

    private static final double EPSILON = 1e-9;
    private static final int NO_EXP_RATE = 1;
    private static final int DOUBLE_EXP_RATE = 2;
    private static final long LIMINA_ORB_BASE = 174_270;
    private static final long LIMINA_BLUE = 871_350, LIMINA_PURPLE = 1_219_890, LIMINA_RED = 1_742_700;

    private static double modifier(int orb, int expRate) {
        return GameConstants.getExpOrbExpModifierById(orb, expRate);
    }

    @Test
    public void orbsGiveTheGmsSharesOfTheMonstersExp() {
        assertEquals(LIMINA_BLUE, Math.round(LIMINA_ORB_BASE * modifier(GameConstants.BLUE_EXP_ORB_ID, NO_EXP_RATE)));
        assertEquals(LIMINA_PURPLE, Math.round(LIMINA_ORB_BASE * modifier(GameConstants.PURPLE_EXP_ORB_ID, NO_EXP_RATE)));
        assertEquals(LIMINA_RED, Math.round(LIMINA_ORB_BASE * modifier(GameConstants.RED_EXP_ORB_ID, NO_EXP_RATE)));
        assertEquals(GameConstants.GOLD_EXP_ORB_MULT, modifier(GameConstants.GOLD_EXP_ORB_ID, NO_EXP_RATE), EPSILON);
    }

    @Test
    public void orbsScaleWithTheExpRateAndTheComboOrbRate() {
        double rate = ServerRates.getComboOrbExpRate();
        try {
            assertEquals(GameConstants.BLUE_EXP_ORB_MULT * DOUBLE_EXP_RATE,
                    modifier(GameConstants.BLUE_EXP_ORB_ID, DOUBLE_EXP_RATE), EPSILON);
            ServerRates.putActive(ServerRates.Rate.COMBO_ORB_EXP, 0);
            assertEquals(0, modifier(GameConstants.RED_EXP_ORB_ID, NO_EXP_RATE), EPSILON);
        } finally {
            ServerRates.putActive(ServerRates.Rate.COMBO_ORB_EXP, rate);
        }
    }
}
