package net.swordie.ms.client.character.achievement;

import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;

/** Maple Crest shows the account's current rank unless the player picked another. */
public class MapleCrestTest {

    /** Etc AchievementInfo Insignia: 1 Bronze, 3 Gold, 6 Master */
    private static final int BRONZE = 1, GOLD = 3, MASTER = 6;
    private static final byte OWNED = 1, SHOWN = 2;

    private static MapleAchievements.Rec insignia(byte status, long value) {
        MapleAchievements.Rec r = new MapleAchievements.Rec();
        r.status = status;
        r.value = value;
        return r;
    }

    @Test
    public void theBestOwnedRankIsShownOverAnAutomaticBronze() {
        Map<Integer, MapleAchievements.Rec> st = new HashMap<>();
        st.put(BRONZE, insignia(SHOWN, 0));
        st.put(GOLD, insignia(OWNED, 0));
        assertEquals(GOLD, MapleAchievements.insigniaToShow(st));
    }

    @Test
    public void aRankThePlayerPickedStaysShown() {
        Map<Integer, MapleAchievements.Rec> st = new HashMap<>();
        st.put(BRONZE, insignia(SHOWN, 1));
        st.put(GOLD, insignia(OWNED, 0));
        st.put(MASTER, insignia(OWNED, 0));
        assertEquals(BRONZE, MapleAchievements.insigniaToShow(st));
    }

    @Test
    public void noRankNoCrest() {
        assertEquals(0, MapleAchievements.insigniaToShow(new HashMap<>()));
    }
}
