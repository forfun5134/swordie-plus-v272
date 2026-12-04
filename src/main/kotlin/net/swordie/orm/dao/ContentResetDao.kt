package net.swordie.orm.dao

import net.swordie.ms.client.dailies.ContentReset
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.db.converters.FileTimeConverter
import net.swordie.ms.enums.DailyEntry
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** The daily content cooldowns (contentcooldowns). */
class ContentResetDao : SworDao<ContentReset> {

    fun saveOrUpdate(contentReset: ContentReset?) {
        if (contentReset == null) {
            return
        }
        val needsId = contentReset.getId() == 0L

        val query = if (needsId) {
            "INSERT INTO contentcooldowns(" +
                "content, " +
                "startDate, " +
                "id " +
                ") VALUES (?, ?, ?)"
        } else {
            "UPDATE contentcooldowns SET " +
                "content = ?," +
                "startDate = ?" +
                " WHERE id = ?"
        }
        val id = DatabaseManager.executeQuery(
            query,
            contentReset.getDailyEntry().toString(),
            FileTimeConverter.toDbColumn(contentReset.getStartDate()),
            contentReset.getId()
        )

        if (needsId) {
            contentReset.setId(id)
        }
    }

    fun delete(contentReset: ContentReset?) {
        if (contentReset == null || contentReset.getId() == 0L) {
            log.debug("Trying to delete object $contentReset that is null or has id 0")
            return
        }
        DatabaseManager.executeQuery("DELETE FROM contentcooldowns WHERE id = ?", contentReset.getId())
    }

    fun getList(): List<ContentReset> {
        val objs = DatabaseManager.executeSelect(this, "SELECT * FROM contentcooldowns cr", "cr")
        val crs = ArrayList<ContentReset>()
        for (obj in objs) {
            if (obj != null) {
                crs.add(obj as ContentReset)
            }
        }
        return crs
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): ContentReset? {
        var cr: ContentReset? = null
        try {
            cr = ContentReset()
            cr.setId(resultSet.getLong("$alias.id"))
            cr.setDailyEntry(DailyEntry.valueOf(resultSet.getString("$alias.content")))
            cr.setStartDate(FileTimeConverter.fromDbColumn(resultSet.getTimestamp("$alias.startDate")))
            cr.setLastSavedHash()
        } catch (e: SQLException) {
            log.error("ContentResetDao.fromResultSet", e)
        }

        return cr
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
