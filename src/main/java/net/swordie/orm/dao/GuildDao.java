package net.swordie.orm.dao;

import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.util.Util;

import net.swordie.ms.client.alliance.Alliance;
import net.swordie.ms.client.guild.Guild;
import net.swordie.ms.client.guild.GuildMember;
import net.swordie.ms.client.guild.GuildRequestor;
import net.swordie.ms.client.guild.GuildSkill;
import net.swordie.ms.client.guild.bbs.BBSRecord;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.converters.BlobByteArrayConverter;
import net.swordie.ms.connection.db.converters.InlinedIntArrayConverter;
import net.swordie.ms.connection.db.converters.InlinedStringArrayConverter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class GuildDao implements SworDao<Guild> {

    private static final Logger log = LogManager.getLogger();

    private static final BBSRecordDao bbsRecordDao = (BBSRecordDao) SworDaoFactory.getByClass(BBSRecord.class);
    private static final GuildMemberDao guildMemberDao = (GuildMemberDao) SworDaoFactory.getByClass(GuildMember.class);
    private static final GuildRequestorDao guildRequestorDao = (GuildRequestorDao) SworDaoFactory.getByClass(GuildRequestor.class);
    private static final GuildSkillDao guildSkillDao = (GuildSkillDao) SworDaoFactory.getByClass(GuildSkill.class);

    public void saveOrUpdate(Guild guild) {
        if (guild == null) {
            return;
        }

        boolean needsId = guild.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO guilds(" +
                    "name, " +
                    "leaderID, " +
                    "worldID, " +
                    "gradeNames, " +
                    "gradePermissions, " +
                    "markBg, " +
                    "markBgColor, " +
                    "mark, " +
                    "markColor, " +
                    "maxMembers, " +
                    "notice, " +
                    "points, " +
                    "seasonPoints, " +
                    "allianceID, " +
                    "`level`, " +
                    "`rank`, " +
                    "ggp, " +
                    "appliable, " +
                    "activeTimes, " +
                    "mainActivity, " +
                    "ageGroup, " +
                    "reqLevel, " +
                    "customMark, " +
                    "missionCheckedWeek, " +
                    "missionLastPoints, " +
                    "noblesseSp, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE guilds SET " +
                    "name = ?," +
                    "leaderID = ?," +
                    "worldID = ?," +
                    "gradeNames = ?," +
                    "gradePermissions = ?," +
                    "markBg = ?," +
                    "markBgColor = ?," +
                    "mark = ?," +
                    "markColor = ?," +
                    "maxMembers = ?," +
                    "notice = ?," +
                    "points = ?," +
                    "seasonPoints = ?," +
                    "allianceID = ?," +
                    "`level` = ?," +
                    "`rank` = ?," +
                    "ggp = ?," +
                    "appliable = ?," +
                    "activeTimes = ?," +
                    "mainActivity = ?," +
                    "ageGroup = ?," +
                    "reqLevel = ?," +
                    "customMark = ?," +
                    "missionCheckedWeek = ?," +
                    "missionLastPoints = ?," +
                    "noblesseSp = ?" +
                    " WHERE ID = ?";
        }
        long id = DatabaseManager.executeQuery(query,
                guild.getName(),
                guild.getLeaderID(),
                guild.getWorldID(),
                InlinedStringArrayConverter.toDbColumn(guild.getGradeNames()),
                InlinedIntArrayConverter.toDbColumn(guild.getGradePermissions()),
                guild.getMarkBg(),
                guild.getMarkBgColor(),
                guild.getMark(),
                guild.getMarkColor(),
                guild.getMaxMembers(),
                guild.getNotice(),
                guild.getPoints(),
                guild.getSeasonPoints(),
                guild.getAllianceID(),
                guild.getLevel(),
                guild.getRank(),
                guild.getGgp(),
                guild.isAppliable(),
                guild.getActiveTimes(),
                guild.getMainActivity(),
                guild.getAgeGroup(),
                guild.getReqLevel(),
                BlobByteArrayConverter.toDbColumn(guild.getCustomMark()),
                guild.getMissionCheckedWeek(),
                guild.getMissionLastPoints(),
                guild.getNoblesseSp(),
                guild.getId()
        );
        if (needsId) {
            guild.setId((int) id);
            UnitOfWork.onRollback(() -> guild.setId(0));
        }

        guildRequestorDao.saveOrUpdate(guild, guild.getRequestors());
        guildMemberDao.saveOrUpdate(guild, guild.getMembers());
        guildSkillDao.saveOrUpdate(guild, guild.getSkills());
        bbsRecordDao.saveOrUpdate(guild, guild.getBbsRecords());
    }

    public void saveOrUpdate(Alliance alliance, Guild guild) {
        if (guild == null) {
            return;
        }
        boolean needsId = guild.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO guilds(" +
                    "name, " +
                    "leaderID, " +
                    "worldID, " +
                    "gradenames, " +
                    "gradePermissions, " +
                    "markBg, " +
                    "markBgColor, " +
                    "mark, " +
                    "markColor, " +
                    "maxMembers, " +
                    "notice, " +
                    "points, " +
                    "seasonPoints, " +
                    "`level`, " +
                    "`rank`, " +
                    "ggp, " +
                    "appliable, " +
                    "activeTimes, " +
                    "mainActivity, " +
                    "ageGroup, " +
                    "reqLevel, " +
                    "customMark, " +
                    "allianceid, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE guilds SET " +
                    "name = ?," +
                    "leaderID = ?," +
                    "worldID = ?," +
                    "gradenames = ?," +
                    "gradePermissions = ?," +
                    "markBg = ?," +
                    "markBgColor = ?," +
                    "mark = ?," +
                    "markColor = ?," +
                    "maxMembers = ?," +
                    "notice = ?," +
                    "points = ?," +
                    "seasonPoints = ?," +
                    "`level` = ?," +
                    "`rank` = ?," +
                    "ggp = ?," +
                    "appliable = ?," +
                    "activeTimes = ?," +
                    "mainActivity = ?," +
                    "ageGroup = ?," +
                    "reqLevel = ?," +
                    "customMark = ?," +
                    "allianceid = ?" +
                    " WHERE ID = ?";
        }
        long id = DatabaseManager.executeQuery(query,
                guild.getName(),
                guild.getLeaderID(),
                guild.getWorldID(),
                InlinedStringArrayConverter.toDbColumn(guild.getGradeNames()),
                InlinedIntArrayConverter.toDbColumn(guild.getGradePermissions()),
                guild.getMarkBg(),
                guild.getMarkBgColor(),
                guild.getMark(),
                guild.getMarkColor(),
                guild.getMaxMembers(),
                guild.getNotice(),
                guild.getPoints(),
                guild.getSeasonPoints(),
                guild.getLevel(),
                guild.getRank(),
                guild.getGgp(),
                guild.isAppliable(),
                guild.getActiveTimes(),
                guild.getMainActivity(),
                guild.getAgeGroup(),
                guild.getReqLevel(),
                BlobByteArrayConverter.toDbColumn(guild.getCustomMark()),
                alliance == null ? null : alliance.getId(), // getAlliance() can be null here
                guild.getId()
        );
        if (needsId) {
            guild.setId((int) id);
            UnitOfWork.onRollback(() -> guild.setId(0));
        }
    }

    public void delete(Guild guild) {
        if (guild == null || guild.getId() == 0) {
            log.debug("Trying to delete object " + guild + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM guildskill WHERE guildid = ?", guild.getId());
        // the board's posts (replies and upvotes go with them); members and requests go with the guild
        DatabaseManager.executeQuery("DELETE FROM bbs_records WHERE guildid = ?", guild.getId());
        DatabaseManager.executeQuery("DELETE FROM guilds WHERE ID = ?", guild.getId());
    }


    @Override
    public Guild fromResultSet(ResultSet resultSet, String alias) {
        Guild guild = null;

        try {
            guild = new Guild(false);
            guild.setId(resultSet.getInt(alias + ".id"));
            guild.setName(resultSet.getString(alias + ".name"));
            guild.setLeaderID(resultSet.getInt(alias + ".leaderid"));
            guild.setWorldID(resultSet.getInt(alias + ".worldid"));
            guild.setMarkBg(resultSet.getInt(alias + ".markbg"));
            guild.setMarkBgColor(resultSet.getInt(alias + ".markbgcolor"));
            guild.setMark(resultSet.getInt(alias + ".mark"));
            guild.setMarkColor(resultSet.getInt(alias + ".markcolor"));
            guild.setMaxMembers(resultSet.getInt(alias + ".maxmembers"));
            guild.setNotice(resultSet.getString(alias + ".notice"));
            guild.setPoints(resultSet.getInt(alias + ".points"));
            guild.setSeasonPoints(resultSet.getInt(alias + ".seasonpoints"));
            guild.setAllianceID(resultSet.getInt(alias + ".allianceid"));
            guild.setLevel(resultSet.getInt(alias + ".level"));
            guild.setRank(resultSet.getInt(alias + ".rank"));
            guild.setGgp(resultSet.getInt(alias + ".ggp"));
            guild.setAppliable(resultSet.getBoolean(alias + ".appliable"));
            guild.setActiveTimes(resultSet.getInt(alias + ".activeTimes"));
            guild.setMainActivity(resultSet.getInt(alias + ".mainActivity"));
            guild.setAgeGroup(resultSet.getInt(alias + ".ageGroup"));
            guild.setReqLevel(resultSet.getInt(alias + ".reqlevel"));
            guild.setCustomMark(BlobByteArrayConverter.fromDbColumn(resultSet.getBlob(alias + ".customMark")));
            guild.setMissionCheckedWeek(resultSet.getInt(alias + ".missionCheckedWeek"));
            guild.setMissionLastPoints(resultSet.getInt(alias + ".missionLastPoints"));
            guild.setNoblesseSp(resultSet.getInt(alias + ".noblesseSp"));
            guild.setGradeNames(InlinedStringArrayConverter.fromDbColumn(resultSet.getString(alias + ".gradenames")));
            guild.setGradePermissions(InlinedIntArrayConverter.fromDbColumn(resultSet.getString(alias + ".gradepermissions")));
            guild.levelToPoints();
        } catch (SQLException e) {
            log.error("GuildDao.fromResultSet", e);
        }

        return guild;
    }

    public List<Guild> listByWorld(int worldId) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM guilds g WHERE g.worldid = ?", "g", worldId);
        List<Guild> guilds = new ArrayList<>();
        for (var obj : objs) {
            if (obj != null) {
                guilds.add((Guild) obj);
            }
        }
        return guilds;
    }

    public void saveOrUpdate(Alliance alliance, Set<Guild> guilds) {
        for (var g : Util.snapshotSet(guilds)) {
            saveOrUpdate(alliance, g);
        }
    }

    /** An alliance's guilds in one world: an alliance of guilds from several worlds shows each world its own. */
    public Set<Guild> byAlliance(int allianceId, int worldId) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM guilds g " +
                        "WHERE g.allianceid = ? AND g.worldid = ?", "g", allianceId, worldId);
        Set<Guild> guilds = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                guilds.add((Guild) obj);
            }
        }
        return guilds;
    }

    /** Guilds no running world loads: no world, or one that isn't running. */
    public int countOutsideWorlds(Collection<Integer> runningWorldIds) {
        return DatabaseManager.countNullOrNotIn("guilds", "worldid", runningWorldIds);
    }

    /** Member rows of a world's guilds whose character is in another world. */
    public int countMembersInAnotherWorld(int worldId) {
        return DatabaseManager.count("SELECT COUNT(*) FROM guildmembers gm JOIN guilds g ON g.id = gm.guildid "
                + "JOIN characters c ON c.id = gm.charid JOIN accounts a ON a.id = c.accid "
                + "WHERE g.worldid = ? AND a.worldid <> g.worldid", worldId);
    }

    /** Guilds of other worlds that share an alliance with a guild of this world. */
    public int countAllianceGuildsInAnotherWorld(int worldId) {
        return DatabaseManager.count("SELECT COUNT(*) FROM guilds o WHERE o.worldid <> ? AND o.allianceid IN "
                + "(SELECT g.allianceid FROM guilds g WHERE g.worldid = ? AND g.allianceid > 0)", worldId, worldId);
    }
}
