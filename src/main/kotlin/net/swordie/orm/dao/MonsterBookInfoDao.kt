package net.swordie.orm.dao

import net.swordie.ms.client.character.cards.MonsterBookInfo
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.db.UnitOfWork
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** The monster book's set and cover. */
class MonsterBookInfoDao : SworDao<MonsterBookInfo> {

    fun saveOrUpdate(monsterBookInfo: MonsterBookInfo?) {
        if (monsterBookInfo == null) {
            return
        }
        val needsId = monsterBookInfo.getId() == 0L

        val query = if (needsId) {
            "INSERT INTO monsterbookinfos(" +
                "setID, " +
                "coverID, " +
                "id " +
                ") VALUES (?, ?, ?)"
        } else {
            "UPDATE monsterbookinfos SET " +
                "setID = ?," +
                "coverID = ?" +
                " WHERE ID = ?"
        }
        val id = DatabaseManager.executeQuery(
            query,
            monsterBookInfo.getSetID(),
            monsterBookInfo.getCoverID(),
            monsterBookInfo.getId()
        )
        if (needsId) {
            monsterBookInfo.setId(id)
            UnitOfWork.onRollback { monsterBookInfo.setId(0) }
        }
    }

    fun delete(monsterBookInfo: MonsterBookInfo?) {
        if (monsterBookInfo == null || monsterBookInfo.getId() == 0L) {
            log.debug("Trying to delete object $monsterBookInfo that is null or has id 0")
            return
        }
        DatabaseManager.executeQuery("DELETE FROM monsterbookinfos WHERE ID = ?", monsterBookInfo.getId())
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): MonsterBookInfo? {
        var mbi: MonsterBookInfo? = null

        try {
            mbi = MonsterBookInfo(false)
            mbi.setId(resultSet.getInt("$alias.id").toLong())
        } catch (e: SQLException) {
            log.error("MonsterBookInfoDao.fromResultSet", e)
        }

        return mbi
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
