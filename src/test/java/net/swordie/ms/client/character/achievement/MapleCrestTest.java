package net.swordie.ms.client.character.achievement;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Maple Crest's insignia and the achievement grade behind it (Etc AchievementInfo Grade and Insignia, 272). */
public class MapleCrestTest {

    private static final int NONE = 0, BRONZE = 1, SILVER = 2, GOLD = 3, PLATINUM = 4, DIAMOND = 5, MASTER = 6;
    private static final byte OWNED = 1, SHOWN = 2;
    private static final int UNRANKED = -1;

    /** gms-1111-v272-lethe-friend 1927 Channel 1 19:27:45.594, SET_FIELD character data: the insignia block */
    private static final String GMS_INSIGNIAS = "02000000"
            + "01000000" + "02" + "10094D178A67D501"
            + "02000000" + "01" + "80875402" + "8E76DC01";
    private static final long GMS_BRONZE_TIME = 0x01D5678A174D0910L, GMS_SILVER_TIME = 0x01DC768E02548780L;

    private static Map<Integer, MapleAchievements.Rec> rows(int shown, int... owned) {
        return rows(shown, false, owned);
    }

    private static Map<Integer, MapleAchievements.Rec> picked(int shown, int... owned) {
        return rows(shown, true, owned);
    }

    private static Map<Integer, MapleAchievements.Rec> rows(int shown, boolean picked, int... owned) {
        Map<Integer, MapleAchievements.Rec> st = new HashMap<>();
        for (int id : owned) {
            MapleAchievements.Rec r = new MapleAchievements.Rec();
            r.status = id == shown ? SHOWN : OWNED;
            r.value = id == shown && picked ? MapleAchievements.PICKED : 0;
            st.put(id, r);
        }
        return st;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (byte b : data) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    @Test
    public void gradeFollowsTheScoreTable() {
        assertEquals(NONE, MapleAchievements.gradeOf(9, UNRANKED));
        assertEquals(BRONZE, MapleAchievements.gradeOf(10, UNRANKED));
        assertEquals(BRONZE, MapleAchievements.gradeOf(4999, UNRANKED));
        assertEquals(SILVER, MapleAchievements.gradeOf(5000, UNRANKED));
        assertEquals(GOLD, MapleAchievements.gradeOf(20000, UNRANKED));
        assertEquals(PLATINUM, MapleAchievements.gradeOf(30000, UNRANKED));
        assertEquals(DIAMOND, MapleAchievements.gradeOf(36000, UNRANKED));
    }

    @Test
    public void masterNeedsPlatinumAndATop100Rank() {
        assertEquals(MASTER, MapleAchievements.gradeOf(30000, 1));
        assertEquals(MASTER, MapleAchievements.gradeOf(36000, 100));
        assertEquals(PLATINUM, MapleAchievements.gradeOf(30000, 101));
        assertEquals(GOLD, MapleAchievements.gradeOf(29999, 1));
    }

    @Test
    public void aNewRankReplacesTheAutomaticBronze() {
        assertEquals(SILVER, MapleAchievements.insigniaToShow(rows(BRONZE, BRONZE, SILVER)));
        assertEquals(PLATINUM, MapleAchievements.insigniaToShow(rows(BRONZE, BRONZE, SILVER, GOLD, PLATINUM)));
        assertEquals(GOLD, MapleAchievements.insigniaToShow(rows(SILVER, BRONZE, SILVER, GOLD)));
    }

    @Test
    public void aShownRowWithoutThePickMarkFollowsTheRank() {
        assertEquals(GOLD, MapleAchievements.insigniaToShow(rows(SILVER, BRONZE, SILVER, GOLD)));
        assertEquals(SILVER, MapleAchievements.insigniaToShow(rows(BRONZE, BRONZE, SILVER)));
        assertEquals(SILVER, MapleAchievements.insigniaToShow(rows(SILVER, BRONZE, SILVER)));
    }

    @Test
    public void aRankThePlayerPickedStaysShown() {
        assertEquals(GOLD, MapleAchievements.insigniaToShow(picked(GOLD, BRONZE, SILVER, GOLD, PLATINUM)));
        assertEquals(BRONZE, MapleAchievements.insigniaToShow(picked(BRONZE, BRONZE, SILVER, GOLD)));
    }

    @Test
    public void withNoneShownTheBestOwnedIsShown() {
        assertEquals(BRONZE, MapleAchievements.insigniaToShow(rows(NONE, BRONZE)));
        assertEquals(GOLD, MapleAchievements.insigniaToShow(rows(NONE, BRONZE, SILVER, GOLD)));
    }

    @Test
    public void aPickedBronzeWithSilverOwnedEncodesAsTheGmsLoginBlock() {
        Map<Integer, MapleAchievements.Rec> st = picked(BRONZE, BRONZE, SILVER);
        st.get(BRONZE).time = FileTime.fromClientFileTime(GMS_BRONZE_TIME);
        st.get(SILVER).time = FileTime.fromClientFileTime(GMS_SILVER_TIME);
        assertEquals(BRONZE, MapleAchievements.insigniaToShow(st));
        List<Object[]> list = MapleAchievements.insigniaList(st, null);
        OutPacket out = new OutPacket();
        out.encodeInt(list.size());
        for (Object[] ins : list) {
            MapleAchievements.encodeInsignia(out, ins);
        }
        assertEquals(GMS_INSIGNIAS, hex(out.getData()));
    }

    private static String states(Map<Integer, MapleAchievements.Rec> st) {
        StringBuilder sb = new StringBuilder();
        for (Object[] ins : MapleAchievements.insigniaList(st, null)) {
            sb.append(ins[0]).append('=').append(ins[1]).append(' ');
        }
        return sb.toString().trim();
    }

    @Test
    public void theBlockShowsTheBestOwnedEvenBeforeTheRowsAreSynced() {
        assertEquals("1=1 2=2", states(rows(BRONZE, BRONZE, SILVER)));
        assertEquals("1=2 2=1", states(picked(BRONZE, BRONZE, SILVER)));
    }

    @Test
    public void onlyOneInsigniaIsEverSentShown() {
        Map<Integer, MapleAchievements.Rec> st = picked(GOLD, BRONZE, SILVER, GOLD);
        st.get(BRONZE).status = SHOWN;
        assertEquals("1=1 2=1 3=2", states(st));
    }

    @Test
    public void onlyAMasterEligibleScoreWaitsForTheFirstRankingRead() {
        MapleAchievements.Ranks before = MapleAchievements.ranks;
        try {
            MapleAchievements.ranks = MapleAchievements.Ranks.NONE;
            assertTrue(MapleAchievements.waitsForRanks(30000));
            assertFalse(MapleAchievements.waitsForRanks(29999));
            assertFalse(MapleAchievements.waitsForRanks(5000));
            MapleAchievements.ranks = new MapleAchievements.Ranks(Map.of(1, 1), Map.of());
            assertFalse(MapleAchievements.waitsForRanks(30000));
        } finally {
            MapleAchievements.ranks = before;
        }
    }

    @Test
    public void noRankNoCrest() {
        assertEquals(NONE, MapleAchievements.insigniaToShow(new HashMap<>()));
    }
}
