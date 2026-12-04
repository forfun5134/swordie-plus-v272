package net.swordie.orm.migration

import net.swordie.ms.connection.db.DatabaseException
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.db.converters.FileTimeConverter
import net.swordie.orm.dao.SworDao
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** The migration history: one row per script that ran. */
class MigrationVersionDao : SworDao<MigrationVersion> {

    fun insert(version: MigrationVersion?) {
        if (version == null) {
            return
        }

        val query =
            "INSERT INTO " + MigrationManager.MIGRATION_HISTORY_TABLE_NAME + " (version, script_name, executed_at) values (" +
                "?, " +
                "?, " +
                "?" +
                ");"
        DatabaseManager.executeQuery(
            query,
            version.getVersion(),
            version.getScriptName(),
            FileTimeConverter.toDbColumn(version.getExecutedAt())
        )
    }

    fun getMigrationVersions(): List<MigrationVersion> {
        val objs: List<Any> = try {
            DatabaseManager.executeSelect(this, "select * from migration_history mh", "mh")
        } catch (e: DatabaseException) {
            emptyList() // no history table yet: every migration runs
        }

        val ret = ArrayList<MigrationVersion>()
        for (obj in objs) {
            if (obj != null) {
                ret.add(obj as MigrationVersion)
            }
        }

        return ret
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): MigrationVersion? {
        var migrationVersion: MigrationVersion? = null

        try {
            migrationVersion = MigrationVersion()

            migrationVersion.setVersion(resultSet.getInt("$alias.version"))
            migrationVersion.setScriptName(resultSet.getString("$alias.script_name"))
            migrationVersion.setExecutedAt(FileTimeConverter.fromDbColumn(resultSet.getTimestamp("$alias.executed_at")))
        } catch (e: SQLException) {
            log.error("MigrationVersionDao.fromResultSet", e)
        }

        return migrationVersion
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
