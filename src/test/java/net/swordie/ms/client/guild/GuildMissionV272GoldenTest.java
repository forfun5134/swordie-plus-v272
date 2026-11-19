package net.swordie.ms.client.guild;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;

/** The guild weekly mission against GMS v272: the contents table's mission row and the point messages. */
public class GuildMissionV272GoldenTest {

    /**
     * Erel Light.txt 18:52:48.327 (GUILD_CONTENTS_TABLE): the per-member cap, then list 3 (weekly mission): one row from
     * 1900-01-01, no rank or top% steps, 1 SP per 20 points from 200 down, gauge maximum 200.
     */
    private static final String GMS_MEMBER_CAP = "0A000000";
    private static final String GMS_MISSION_ROW = "03000000" + "01000000" + "0040E0FD3B374F01" + "00000000" + "00000000"
            + "0A000000" + "C80000000A000000" + "B400000009000000" + "A000000008000000" + "8C00000007000000"
            + "7800000006000000" + "6400000005000000" + "5000000004000000" + "3C00000003000000" + "2800000002000000"
            + "1400000001000000" + "C8000000";
    /** The same packet's cap table, right after the lists. */
    private static final String GMS_CAP_TABLE = "04000000" + "00000000F0490200" + "01000000E86E0300" + "02000000DC050000"
            + "0300000010270000" + "1E0000000F000000" + "04000000" + "0F00000032000000" + "1E00000064000000"
            + "3C000000E8030000" + "64000000D0070000";

    /** Erel Light.txt 18:57:45.062: a Normal Lotus clear, GUILD_CONTENT_RANK_RESULT 11 (+60) then 10. */
    private static final String GMS_BOSS_POINTS_60 = "6B01 0B 3C000000";
    private static final String GMS_REFRESH = "6B01 0A";
    /** Erel Light.txt 19:01:55.535 (bossPoint 120) and lethe 3.txt 20:16:05.614 (huntPoint 5001): type 12, +1. */
    private static final String GMS_MISSION_POINT = "6B01 0C 01000000";
    private static final int LOTUS_DAMIEN_NORMAL_LEVEL = 210;

    private static Guild guild() {
        Guild guild = new Guild(true);
        guild.setName("Guildtest1");
        return guild;
    }

    private static GuildMember member(Guild guild) {
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(1);
        gm.setMissionWeek(GuildContents.currentWeekStart());
        guild.getMembers().add(gm);
        guild.setMissionCheckedWeek(GuildContents.currentWeekStart());
        return gm;
    }

    @Test
    public void theContentsTableCarriesGmsMissionRow() {
        String ours = PacketBytes.hex(GuildContents.contentsTable()).replace(" ", "");
        Assert.assertEquals("4E02" + GMS_MEMBER_CAP + "01000000" + GMS_MISSION_ROW + GMS_CAP_TABLE,
                ours.substring(0, 4 + 16 + GMS_MISSION_ROW.length() + GMS_CAP_TABLE.length()));
    }

    @Test
    public void pointMessagesAreGmsBytes() {
        PacketBytes.assertBytes(GMS_BOSS_POINTS_60, GuildContents.bossPointsMessage(60));
        PacketBytes.assertBytes(GMS_REFRESH, GuildContents.missionRefresh());
        PacketBytes.assertBytes(GMS_MISSION_POINT, GuildContents.missionPointsMessage(1));
    }

    @Test
    public void twoLevel210BossClearsMakeOneMissionPointAsGms() {
        Guild guild = guild();
        GuildMember gm = member(guild);
        int points = GuildMission.getBossPoints(LOTUS_DAMIEN_NORMAL_LEVEL);
        Assert.assertEquals(60, points);

        GuildMission.Gain first = GuildMission.addBossPoints(guild, gm, points);
        Assert.assertEquals(new GuildMission.Gain(0, 60, 0, false, false), first);
        GuildMission.Gain second = GuildMission.addBossPoints(guild, gm, points);
        Assert.assertEquals(new GuildMission.Gain(0, 60, 1, false, false), second);
        Assert.assertEquals(120, gm.getMissionBoss());
        Assert.assertEquals(1, gm.getMissionPoints());
    }

    @Test
    public void every5000KillsMakeOneMissionPointAndHuntPointCountsKills() {
        Guild guild = guild();
        GuildMember gm = member(guild);
        int gained = 0;
        for (int kill = 1; kill <= 3 * GuildMission.HUNT_KILLS_PER_POINT + 1; kill++) {
            GuildMission.Gain gain = GuildMission.addKill(guild, gm);
            gained += gain.missionPoints();
            if (kill == GuildMission.HUNT_KILLS_PER_POINT - 1) {
                Assert.assertEquals(0, gained);
            }
            if (kill == GuildMission.HUNT_KILLS_PER_POINT) {
                Assert.assertEquals(1, gained);
            }
        }
        Assert.assertEquals(3, gained);
        Assert.assertEquals(15_001, GuildMission.huntKills(gm));
        Assert.assertEquals(3, gm.getMissionPoints());
    }

    @Test
    public void aMemberStopsAtTenPointsAndTheGuildGoalIs200() {
        Guild guild = guild();
        GuildMember gm = member(guild);
        gm.setMissionHunt(GuildMission.MEMBER_WEEK_CAP - 1);
        gm.setMissionKills(GuildMission.HUNT_KILLS_PER_POINT - 1);
        Assert.assertEquals(new GuildMission.Gain(1, 0, 1, false, true), GuildMission.addKill(guild, gm));
        Assert.assertEquals(new GuildMission.Gain(0, GuildMission.BOSS_WEEK_CAP, 0, true, false),
                GuildMission.addBossPoints(guild, gm, GuildMission.BOSS_WEEK_CAP));
        Assert.assertEquals(GuildMission.MEMBER_WEEK_CAP, gm.getMissionPoints());
        Assert.assertEquals(200, GuildMission.GUILD_WEEK_GOAL);
        Assert.assertEquals(10, GuildNoblesse.spForMissionPoints(GuildMission.GUILD_WEEK_GOAL));
    }

    private static String sequence(List<OutPacket> packets) {
        StringBuilder sb = new StringBuilder();
        for (OutPacket out : packets) {
            sb.append(PacketBytes.hex(out).replace(" ", "")).append(' ');
        }
        return sb.toString().trim();
    }

    private static String flat(String hex) {
        return hex.replace(" ", "");
    }

    /** Erel Light.txt 19:01:55.535: after the bossPoint record, 11 (+60), 10, 10, 12 (+1). */
    @Test
    public void aBossClearThatMakesAPointSendsGmsSequence() {
        Guild guild = guild();
        GuildMember gm = member(guild);
        GuildMission.addBossPoints(guild, gm, 60);
        GuildMission.Gain gain = GuildMission.addBossPoints(guild, gm, 60);
        Assert.assertEquals(String.join(" ", flat(GMS_BOSS_POINTS_60), flat(GMS_REFRESH), flat(GMS_REFRESH),
                flat(GMS_MISSION_POINT)), sequence(GuildMission.messages(gain)));
    }

    /** lethe 3.txt 20:16:05.614: the 5,000th kill sends 10 then 12 (+1); the kills before it only the huntPoint record. */
    @Test
    public void killsBeforeThe5000thSendNoContentsMessage() {
        Guild guild = guild();
        GuildMember gm = member(guild);
        for (int kill = 1; kill < GuildMission.HUNT_KILLS_PER_POINT; kill++) {
            GuildMission.Gain gain = GuildMission.addKill(guild, gm);
            Assert.assertEquals(0, gain.missionPoints());
            Assert.assertTrue(GuildMission.messages(gain).isEmpty());
        }
        GuildMission.Gain point = GuildMission.addKill(guild, gm);
        Assert.assertEquals(flat(GMS_REFRESH) + " " + flat(GMS_MISSION_POINT), sequence(GuildMission.messages(point)));
    }
}
