package net.swordie.ms.client.guild;

import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.junit.Assert.assertEquals;

/** Guild weeks turn Thursday 00:00 in the reset zone (UTC on GMS v272), also for markers saved on Monday weeks. */
public class GuildWeekTest {

    private static final int PREV_THURSDAY = 20261112, THURSDAY = 20261119;
    private static final int OLD_MONDAY = 20261116, OLD_MONDAY_BEFORE = 20261109;

    private static void at(String instant) {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse(instant), ZoneOffset.UTC));
    }

    @After
    public void restoreClock() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static Guild guild(int checkedWeek) {
        Guild guild = new Guild(true);
        guild.setName("Guildtest1");
        guild.setMissionCheckedWeek(checkedWeek);
        return guild;
    }

    private static GuildMember member(Guild guild, int charId, int missionWeek, int hunt) {
        GuildMember gm = new GuildMember(guild);
        gm.setCharID(charId);
        gm.setMissionWeek(missionWeek);
        gm.setMissionHunt(hunt);
        guild.getMembers().add(gm);
        return gm;
    }

    @Test
    public void theWeekTurnsAtThursdayMidnight() {
        at("2026-11-18T23:59:00Z");
        assertEquals(PREV_THURSDAY, GuildContents.currentWeekStart());
        at("2026-11-19T00:00:00Z");
        assertEquals(THURSDAY, GuildContents.currentWeekStart());
    }

    @Test
    public void storedKeysReadAsTheThursdayWeekHoldingThem() {
        assertEquals(0, GuildContents.weekOf(0));
        assertEquals(PREV_THURSDAY, GuildContents.weekOf(OLD_MONDAY));
        assertEquals(PREV_THURSDAY, GuildContents.weekOf(20261118));
        assertEquals(THURSDAY, GuildContents.weekOf(THURSDAY));
        assertEquals(20261105, GuildContents.weekOf(OLD_MONDAY_BEFORE));
    }

    @Test
    public void missionPointsAndSettleTurnAtThursdayMidnight() {
        at("2026-11-18T23:59:00Z");
        Guild guild = guild(PREV_THURSDAY);
        GuildMember a = member(guild, 1, PREV_THURSDAY, 10);
        member(guild, 2, PREV_THURSDAY, 10);
        GuildMission.settle(guild);
        assertEquals(10, a.getMissionPoints());
        assertEquals(0, guild.getNoblesseSp());

        at("2026-11-19T00:00:00Z");
        assertEquals(0, a.getMissionPoints());
        GuildMission.settle(guild);
        GuildMission.settle(guild);
        assertEquals(1, guild.getNoblesseSp());
        assertEquals(20, guild.getMissionLastPoints());
        assertEquals(THURSDAY, guild.getMissionCheckedWeek());
        a.rollMissionWeek(GuildContents.currentWeekStart());
        assertEquals(0, a.getMissionHunt());
    }

    /** Deployed on a Tuesday: the Monday-settled week is the running Thursday week, so nothing resets or settles. */
    @Test
    public void aDeployMidWeekKeepsThePointsSinceMonday() {
        at("2026-11-17T10:00:00Z");
        Guild guild = guild(OLD_MONDAY);
        guild.setNoblesseSp(4);
        guild.setMissionLastPoints(33);
        GuildMember a = member(guild, 1, OLD_MONDAY, 10);
        member(guild, 2, OLD_MONDAY, 10);
        member(guild, 3, OLD_MONDAY_BEFORE, 10);

        GuildMission.settle(guild);
        assertEquals(4,guild.getNoblesseSp());
        assertEquals(33, guild.getMissionLastPoints());
        assertEquals(10, a.getMissionPoints());
        a.rollMissionWeek(GuildContents.currentWeekStart());
        assertEquals(10, a.getMissionHunt());
        assertEquals(PREV_THURSDAY, a.getMissionWeek());

        at("2026-11-19T00:00:00Z");
        GuildMission.settle(guild);
        GuildMission.settle(guild);
        assertEquals(5, guild.getNoblesseSp());
        assertEquals(20, guild.getMissionLastPoints());
    }

    /** Deployed on a Friday: the Monday week ends at the Thursday just passed and settles once, at the deploy. */
    @Test
    public void aDeployAfterThursdaySettlesTheMondayWeekOnce() {
        at("2026-11-20T10:00:00Z");
        Guild guild = guild(OLD_MONDAY);
        GuildMember a = member(guild, 1, OLD_MONDAY, 10);
        member(guild, 2, OLD_MONDAY, 10);
        member(guild, 3, OLD_MONDAY_BEFORE, 10);

        GuildMission.settle(guild);
        GuildMission.settle(guild);
        assertEquals(1, guild.getNoblesseSp());
        assertEquals(20, guild.getMissionLastPoints());
        assertEquals(THURSDAY, guild.getMissionCheckedWeek());
        assertEquals(0, a.getMissionPoints());
    }

    @Test
    public void weeklyHonorFollowsTheThursdayWeek() {
        at("2026-11-17T10:00:00Z");
        Guild guild = guild(0);
        GuildMember a = member(guild, 1, 0, 0);
        a.setWeekStart(OLD_MONDAY);
        a.setRawWeekCommitment(700);
        assertEquals(700, a.getWeekCommitment());
        a.applyCommitment(300);
        assertEquals(1000, a.getWeekCommitment());
        assertEquals(PREV_THURSDAY, a.getWeekStart());

        at("2026-11-18T23:59:00Z");
        assertEquals(1000, a.getWeekCommitment());
        at("2026-11-19T00:00:00Z");
        assertEquals(0, a.getWeekCommitment());
        a.applyCommitment(50);
        assertEquals(50, a.getWeekCommitment());
    }
}
