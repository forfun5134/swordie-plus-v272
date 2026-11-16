package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.character.Char;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

import static org.mockito.Mockito.mock;

/** Erel Light's Sentinel Rise placement and the combo that gives Light's Blessing. */
public class ErelLightTest {

    private static boolean[] combo(int... attacks) {
        ErelLight erel = new ErelLight(mock(Char.class));
        boolean[] done = new boolean[attacks.length];
        for (int i = 0; i < attacks.length; i++) {
            done[i] = erel.completesRoanCombo(attacks[i]);
        }
        return done;
    }

    /** Erel Light Bossing and Skills.txt (271.5) 13:59:32.901-13:59:33.277: Spear of Lugh, Fury, Sting, then the shield. */
    @Test
    public void furyAndStingAfterSpearOfLughGiveTheShield() {
        Assert.assertArrayEquals(new boolean[]{false, false, true},
                combo(ErelLight.SPEAR_OF_LUGH, ErelLight.SHINE_FURY_OF_ROAN_TWO, ErelLight.SHINE_STING_OF_ROAN_TWO));
        Assert.assertArrayEquals(new boolean[]{false, false, true},
                combo(ErelLight.SPEAR_OF_LUGH, ErelLight.STING_OF_ROAN, ErelLight.FURY_OF_ROAN));
    }

    @Test
    public void noShieldWithoutSpearOfLughFirst() {
        Assert.assertArrayEquals(new boolean[]{false, false, false, false},
                combo(ErelLight.FURY_OF_ROAN, ErelLight.STING_OF_ROAN, ErelLight.SPEAR_OF_LUGH, ErelLight.FURY_OF_ROAN));
    }

    @Test
    public void theComboStartsOverAfterTheShield() {
        Assert.assertArrayEquals(new boolean[]{false, false, true, false, false},
                combo(ErelLight.SPEAR_OF_LUGH, ErelLight.FURY_OF_ROAN, ErelLight.STING_OF_ROAN, ErelLight.FURY_OF_ROAN,
                        ErelLight.STING_OF_ROAN));
    }

    @Test
    public void sentinelsStandOnBothSidesNearestPairFirst() {
        // the 8 Sentinels of a cast at x 213: 123, 303, 33, 393, -57, 483, -147, 573
        Assert.assertEquals(List.of(-90, 90, -180, 180, -270, 270, -360, 360), ErelLight.sentinelOffsets(8, 90));
    }

    @Test
    public void noSentinelsWithoutACount() {
        Assert.assertTrue(ErelLight.sentinelOffsets(0, 90).isEmpty());
    }
}
