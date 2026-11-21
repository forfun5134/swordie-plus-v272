package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.scripts.ScriptManagerImpl;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** New Recruit Missions, window 1803: the button and reward tables from the v272 client's UI.wz, and the records. */
public class NewRecruitMissionsTest {

    /** GMS 2026-11-19 14:51:49: the window's mission cards, six rows, 23 All + 12 Lethe reward lines. */
    @Test
    public void rewardTableMatchesTheWindow() {
        List<NewRecruitMissions.Reward> rewards = NewRecruitMissions.rewards();
        assertEquals(35, rewards.size());
        assertEquals(23, rewards.stream().filter(r -> !r.lethe()).count());
        assertEquals(12, rewards.stream().filter(r -> r.lethe()).count());

        NewRecruitMissions.Reward r1 = NewRecruitMissions.reward("r1");
        assertEquals(1, r1.mission());
        assertEquals(2450229, r1.itemId());
        assertEquals(2, r1.count());
        assertEquals(4000, r1.button());

        NewRecruitMissions.Reward r23 = NewRecruitMissions.reward("r23");
        assertEquals(1, r23.mission());
        assertEquals(2639829, r23.itemId());
        assertEquals(5060, r23.button());

        NewRecruitMissions.Reward a12 = NewRecruitMissions.reward("a12");
        assertEquals(6, a12.mission());
        assertEquals(2833509, a12.itemId());
        assertEquals(6011, a12.button());

        Set<Integer> buttons = rewards.stream().map(NewRecruitMissions.Reward::button).collect(Collectors.toSet());
        assertEquals(rewards.size(), buttons.size());
    }

    /** buttonQ/buttonN ids from UIWindowEvent2.img/2606newCharacterMission. */
    @Test
    public void missionTableMatchesTheClaimButtons() {
        List<NewRecruitMissions.Mission> missions = NewRecruitMissions.missions();
        assertEquals(6, missions.size());
        assertEquals(1002, missions.get(0).allClaimButton());
        assertEquals(1008, missions.get(0).letheClaimButton());
        assertEquals(6016, missions.get(5).allClaimButton());
        assertEquals(6021, missions.get(5).letheClaimButton());
        for (int i = 1; i < missions.size(); i++) {
            assertEquals(i + 1, missions.get(i).number());
        }
    }

    /** Opening the window unlocks 103126's track and marks the missions its level conditions meet. */
    @Test
    public void openUnlocksTheTrackAndMarksCompletedMissions() {
        Player chr = new Player();
        chr.level(250);

        NewRecruitMissions.open(chr);

        assertEquals("1", chr.records.get("103126:new"));
        assertNull(chr.records.get("103126:lethe"));
        assertEquals("1", chr.records.get("600560:s"));
        assertEquals("1", chr.records.get("600560:q1"));
        assertEquals("1", chr.records.get("600560:q2"));
        assertEquals("1", chr.records.get("600560:q3"));
        assertNull(chr.records.get("600560:q4"));
        assertNull(chr.records.get("600560:q5"));
        assertNull(chr.records.get("600560:q6"));
    }

    /** A claimed mission keeps its q=2 and an already complete one stays q=1. */
    @Test
    public void openDoesNotResetClaimedMissions() {
        Player chr = new Player();
        chr.level(250);
        chr.records.put("600560:q1", "2");

        NewRecruitMissions.open(chr);
        assertEquals("2", chr.records.get("600560:q1"));

        NewRecruitMissions.open(chr);
        assertEquals("1", chr.records.get("600560:q2"));
    }

    /** Lethe characters also get 103126 lethe=1 and the n rows. */
    @Test
    public void letheJobGetsTheLetheTrack() {
        Player chr = new Player();
        chr.level(250);
        chr.job(JobConstants.JobEnum.LETHE_1.getJobId());

        NewRecruitMissions.open(chr);

        assertEquals("1", chr.records.get("103126:lethe"));
        assertEquals("1", chr.records.get("600560:n1"));
        assertEquals("1", chr.records.get("600560:n3"));
        assertNull(chr.records.get("600560:n4"));
    }

    /**
     * GMS 2026-11-19 14:51:58: claiming a mission sets its q key to 2 and its reward lines to 1; the line buttons
     * then grant their items.
     */
    @Test
    public void claimMissionUnlocksItsRewardLines() {
        Player chr = new Player();
        chr.records.put("600560:q1", "1");

        assertTrue(NewRecruitMissions.onButton(chr, NewRecruitMissions.WINDOW, 1002));

        assertEquals("2", chr.records.get("600560:q1"));
        assertEquals("1", chr.records.get("600561:r1"));
        assertEquals("1", chr.records.get("600561:r2"));
        assertEquals("1", chr.records.get("600561:r3"));
        assertEquals("1", chr.records.get("600561:r23"));
        assertNull(chr.records.get("600561:r4"));
    }

    /** A line click before its mission is claimed does nothing (GMS: "There is no reward to receive."). */
    @Test
    public void rewardClickBeforeTheMissionClaimIsIgnored() {
        Player chr = new Player();
        chr.records.put("600560:q1", "1");

        assertTrue(NewRecruitMissions.onButton(chr, NewRecruitMissions.WINDOW, 4000));

        assertNull(chr.records.get("600561:r1"));
    }

    @Test
    public void otherWindowsAndButtonsAreNotHandled() {
        Player chr = new Player();
        assertFalse(NewRecruitMissions.onButton(chr, 1799, 1002));
        assertFalse(NewRecruitMissions.onButton(chr, NewRecruitMissions.WINDOW, 9999));
    }

    /** The BOSS cards: Chaos Vellum and the Easy Lucid reward box complete missions 5 and 6. */
    @Test
    public void bossKillsCompleteTheirMissions() {
        Player chr = new Player();

        NewRecruitMissions.onBossKilled(chr, BossConstants.VELLUM_CHAOS);
        assertEquals("1", chr.records.get("600560:q5"));
        assertNull(chr.records.get("600560:q6"));

        NewRecruitMissions.onBossKilled(chr, BossConstants.LUCID_REWARD_BOX_EASY);
        assertEquals("1", chr.records.get("600560:q6"));

        chr.records.put("600560:q1", "1");
        NewRecruitMissions.onBossKilled(chr, 100100);
        assertEquals("1", chr.records.get("600560:q1"));
        assertNull(chr.records.get("600560:q2"));
    }

    private static class Player extends Char {
        final Map<String, String> records = new HashMap<>();
        final RecordingScriptManager scripts;

        Player() {
            setAvatarData(new AvatarData());
            getAvatarData().setCharacterStat(new CharacterStat(true));
            setQuestManager(new QuestManager(this));
            scripts = new RecordingScriptManager(this);
        }

        void level(int level) {
            getAvatarData().getCharacterStat().setLevel(level);
        }

        void job(int job) {
            getAvatarData().getCharacterStat().setJob(job);
        }

        @Override
        public ScriptManagerImpl getScriptManager() {
            return scripts;
        }
    }

    private static class RecordingScriptManager extends ScriptManagerImpl {
        private final Map<String, String> records;

        RecordingScriptManager(Player chr) {
            super(chr);
            this.records = chr.records;
        }

        @Override
        public String getQRValue(int questId, String questKey) {
            // the production manager returns null for a key the record does not have yet
            return records.get(questId + ":" + questKey);
        }

        @Override
        public void setQRValue(int questId, String key, String value) {
            records.put(questId + ":" + key, value);
        }

        @Override
        public void setQRValue(int questId, String qrValue) {
            records.put(questId + ":", qrValue);
        }

        @Override
        public void setQuestEx(int questId, Map<?, ?> values) {
            values.forEach((key, value) -> records.put(questId + ":" + key, String.valueOf(value)));
        }
    }
}
