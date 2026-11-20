package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.QuestData;
import net.swordie.orm.dao.GuildDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Guild weekly mission (contents page list 3), at GMS v272's scale. Members count monster kills near their level
 * (huntPoint) and boss points from boss clears (bossPoint); every HUNT_KILLS_PER_POINT kills and every
 * BOSS_POINTS_PER_POINT boss points make one mission point, up to MEMBER_WEEK_CAP a member. The guild's weekly total
 * fills the contents page gauge against GUILD_WEEK_GOAL. When a new week starts, the week before is settled: its
 * total is kept as last week's result, the highest reward step reached gives the guild GP and the total earns
 * Noblesse SP (GuildNoblesse). Weeks start Thursday 00:00 (GuildContents.WEEK_START).
 */
public class GuildMission {

    private static final Logger log = LogManager.getLogger();

    /** Erel Light.txt / lethe 3.txt / lethe 6.txt: huntPoint 5001, 10000 and 15001 each bring one mission point. */
    public static final int HUNT_KILLS_PER_POINT = 5_000;
    public static final int HUNT_LEVEL_RANGE = 20;
    /** Erel Light.txt 18:57:45.062 / 19:01:55.535: bossPoint 60 brings none, 120 brings one. */
    public static final int BOSS_POINTS_PER_POINT = 80;
    /** GUILD_CONTENTS_TABLE's first int (Erel Light.txt 18:52:48.327); no member above it in the contents ranking. */
    public static final int MEMBER_WEEK_CAP = 10;
    public static final int BOSS_WEEK_CAP = MEMBER_WEEK_CAP * BOSS_POINTS_PER_POINT;
    /** GUILD_CONTENTS_TABLE list 3 gauge maximum (Erel Light.txt 18:52:48.327). */
    public static final int GUILD_WEEK_GOAL = 200;
    /** Boss points per boss clear: {boss level from, points}; GMS gives 60 for the level-210 Lotus and Damien. */
    public static final int[][] BOSS_POINTS = {{0, 15}, {150, 30}, {200, 60}, {240, 90}, {260, 150}};
    /** Reward when a week is settled: {guild total reached, GP}; the highest step reached pays. */
    public static final int[][] GP_REWARDS = {{40, 2_000}, {100, 5_000}, {GUILD_WEEK_GOAL, 10_000}};

    /** What a kill or a boss clear changed for the member; NONE changes nothing the client shows. */
    record Gain(int kills, int bossPoints, int missionPoints, boolean bossCapHit, boolean memberCapHit) {
        static final Gain NONE = new Gain(0, 0, 0, false, false);
    }

    /** The client reads huntPoint/bossPoint from this QuestEx while its "d" (yyyyMMddHHmm) is inside the week. */
    public static final int QUEST_EX = 100813;
    private static final DateTimeFormatter QUEST_DATE = DateTimeFormatter.ofPattern("yyyyMMddHHmm");

    public static int getBossPoints(int level) {
        int points = 0;
        for (int[] step : BOSS_POINTS) {
            if (level >= step[0]) {
                points = step[1];
            }
        }
        return points;
    }

    public static int getGpReward(int total) {
        int gp = 0;
        for (int[] step : GP_REWARDS) {
            if (total >= step[0]) {
                gp = step[1];
            }
        }
        return gp;
    }

    /** A member's mission points from the week's kills and boss points. */
    public static int missionPoints(GuildMember gm) {
        long points = (long) gm.getMissionHunt() + gm.getMissionBoss() / BOSS_POINTS_PER_POINT;
        return (int) Math.min(MEMBER_WEEK_CAP, points);
    }

    /** Guild total this week. */
    public static int getWeekPoints(Guild guild) {
        long sum = 0;
        for (GuildMember gm : guild.getMembers()) {
            sum += gm.getMissionPoints();
        }
        return (int) Math.min(Integer.MAX_VALUE, sum);
    }

    /**
     * Settles every finished week not settled yet: rewards each week's total and keeps the total of the week just
     * before this one as last week's result. Runs before any member's points roll over to a new week.
     */
    public static void settle(Guild guild) {
        int cur = GuildContents.currentWeekStart();
        int gp = 0;
        int sp = 0;
        int lastTotal;
        int prevWeek = GuildContents.dateInt(GuildContents.weekStartDate().minusWeeks(1));
        synchronized (guild) {
            int checked = GuildContents.weekOf(guild.getMissionCheckedWeek());
            if (checked == cur) {
                return;
            }
            Map<Integer, Integer> totals = new TreeMap<>();
            for (GuildMember gm : guild.getMembers()) {
                int week = GuildContents.weekOf(gm.getMissionWeek());
                if (week > 0 && week >= checked && week < cur) {
                    totals.merge(week, missionPoints(gm), Integer::sum);
                }
            }
            for (int total : totals.values()) {
                gp += getGpReward(total);
                sp += GuildNoblesse.spForMissionPoints(total);
            }
            lastTotal = totals.getOrDefault(prevWeek, 0);
            guild.setMissionCheckedWeek(cur);
            guild.setMissionLastPoints(lastTotal);
            GuildNoblesse.credit(guild, sp);
        }
        if (gp > 0) {
            guild.addGgpNow(gp);
        }
        saveSettled(guild, cur);
        if (gp > 0) {
            guild.queueSync(null, true, false);
            guild.broadcast(UserLocal.chatMsg(ChatType.Notice2, String.format(
                    "[Guild] Weekly mission settled (last week: %,d points). The guild gets %,d GP.", lastTotal, gp)));
        }
        if (sp > 0) {
            guild.broadcast(UserLocal.chatMsg(ChatType.Notice2, String.format(
                    "[Guild] The weekly mission brings the guild %d Noblesse SP.", sp)));
        }
    }

    /**
     * The settled week and the Noblesse SP it brought are one guilds row, saved together: a restart can't settle the
     * week again for a second grant, nor keep the week without its SP.
     */
    private static void saveSettled(Guild guild, int week) {
        if (guild.getId() == 0) {
            return;
        }
        try {
            ((GuildDao) SworDaoFactory.getByClass(Guild.class)).saveOrUpdate(guild);
        } catch (DatabaseException e) {
            log.error("Guild {}: the weekly mission settle of week {} was not saved (Noblesse SP {})", guild.getId(),
                    week, guild.getNoblesseSp(), e);
        }
    }

    /** Hunting and boss points for a kill the character took part in. */
    public static void onMobKill(Char chr, Mob mob) {
        Guild guild = chr.getGuild();
        if (guild == null) {
            return;
        }
        GuildMember gm = guild.getMemberByCharID(chr.getId());
        if (gm == null) {
            return;
        }
        Gain gain;
        if (mob.isBoss()) {
            if (!MobConstants.isBossClearNxMob(mob.getTemplateId())) {
                return;
            }
            gain = addBossPoints(guild, gm, getBossPoints(mob.getLevel()));
        } else if (Math.abs(mob.getLevel() - chr.getLevel()) <= HUNT_LEVEL_RANGE) {
            gain = addKill(guild, gm);
        } else {
            return;
        }
        if (gain.equals(Gain.NONE)) {
            return;
        }
        updateQuestEx(chr, gm);
        for (OutPacket out : messages(gain)) {
            chr.write(out);
        }
    }

    /**
     * The contents messages after the huntPoint/bossPoint record, in GMS's order: boss points then a refresh, a refresh
     * then the mission point (Erel Light.txt 19:01:55.535: 11, 10, 10, 12; lethe 3.txt 20:16:05.614: 10, 12). A kill
     * alone sends only the record, as GMS does on every kill (2234 Channel 1.txt 23:53:26.825, huntPoint 1, 2, 3...).
     */
    static List<OutPacket> messages(Gain gain) {
        List<OutPacket> out = new ArrayList<>();
        if (gain.bossPoints() > 0) {
            out.add(GuildContents.bossPointsMessage(gain.bossPoints()));
            out.add(GuildContents.missionRefresh());
        }
        if (gain.missionPoints() > 0) {
            out.add(GuildContents.missionRefresh());
            out.add(GuildContents.missionPointsMessage(gain.missionPoints()));
        }
        if (gain.bossCapHit()) {
            out.add(GuildContents.bossLimitMessage());
        }
        if (gain.memberCapHit()) {
            out.add(GuildContents.missionLimitMessage());
        }
        return out;
    }

    /** One kill toward the member's next hunting point; kills keep counting after the member's cap, as huntPoint. */
    static Gain addKill(Guild guild, GuildMember gm) {
        settle(guild);
        synchronized (guild) {
            gm.rollMissionWeek(GuildContents.currentWeekStart());
            int before = missionPoints(gm);
            gm.setMissionKills(gm.getMissionKills() + 1);
            if (gm.getMissionKills() >= HUNT_KILLS_PER_POINT) {
                gm.setMissionKills(0);
                gm.setMissionHunt(gm.getMissionHunt() + 1);
            }
            return gain(gm, 1, 0, before, false);
        }
    }

    static Gain addBossPoints(Guild guild, GuildMember gm, int points) {
        if (points <= 0) {
            return Gain.NONE;
        }
        settle(guild);
        synchronized (guild) {
            gm.rollMissionWeek(GuildContents.currentWeekStart());
            int gained = Math.min(points, BOSS_WEEK_CAP - gm.getMissionBoss());
            if (gained <= 0) {
                return Gain.NONE;
            }
            int before = missionPoints(gm);
            gm.setMissionBoss(gm.getMissionBoss() + gained);
            return gain(gm, 0, gained, before, gm.getMissionBoss() >= BOSS_WEEK_CAP);
        }
    }

    private static Gain gain(GuildMember gm, int kills, int bossPoints, int before, boolean bossCapHit) {
        int after = missionPoints(gm);
        return new Gain(kills, bossPoints, after - before, bossCapHit, after > before && after >= MEMBER_WEEK_CAP);
    }

    /** Kills this week, as the contents page's huntPoint counts them. */
    public static int huntKills(GuildMember gm) {
        long kills = (long) gm.getMissionHunt() * HUNT_KILLS_PER_POINT + gm.getMissionKills();
        return (int) Math.min(Integer.MAX_VALUE, kills);
    }

    /** The contents page's own hunting/boss numbers. */
    public static void updateQuestEx(Char chr, GuildMember gm) {
        QuestManager qm = chr.getQuestManager();
        if (qm == null) {
            return;
        }
        Quest quest = qm.getQuestById(QUEST_EX);
        if (quest == null) {
            quest = QuestData.createQuestFromId(QUEST_EX);
            qm.addQuest(quest);
        }
        quest.setProperty("d", net.swordie.ms.util.FileTime.clientNow().format(QUEST_DATE)); // the client's clock
        quest.setProperty("huntPoint", huntKills(gm));
        quest.setProperty("bossPoint", gm.getMissionBoss());
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
    }
}
