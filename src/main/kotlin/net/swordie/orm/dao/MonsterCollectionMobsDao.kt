package net.swordie.orm.dao

import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** Which monster collection entries the database holds (monster_collection). */
class MonsterCollectionMobsDao : SworDao<Int> {

    fun saveOrUpdate(monsterCollectionmobInfo: MonsterCollectionMobInfo?) {
        if (monsterCollectionmobInfo == null) {
            return
        }
        val needsId = monsterCollectionmobInfo.getId() == 0L

        val query = if (needsId) {
            "INSERT INTO monster_collection(" +
                "mobID, " +
                "region, " +
                "session, " +
                "mc_group, " +
                "position, " +
                "id " +
                ") VALUES (?, ?, ?, ?, ?, ?)"
        } else {
            "UPDATE monster_collection SET " +
                "mobID = ?," +
                "region = ?," +
                "session = ?," +
                "mc_group = ?," +
                "position = ?" +
                " WHERE ID = ?"
        }
        val id = DatabaseManager.executeQuery(
            query,
            monsterCollectionmobInfo.getMobID(),
            monsterCollectionmobInfo.getRegion(),
            monsterCollectionmobInfo.getSession(),
            monsterCollectionmobInfo.getGroupId(),
            monsterCollectionmobInfo.getGroupPosition(),
            monsterCollectionmobInfo.getId()
        )
        if (needsId) {
            monsterCollectionmobInfo.setId(id)
        }
    }

    fun delete(monsterCollectionmobInfo: MonsterCollectionMobInfo?) {
        if (monsterCollectionmobInfo == null || monsterCollectionmobInfo.getId() == 0L) {
            log.debug("Trying to delete object $monsterCollectionmobInfo that is null or has id 0")
            return
        }
        DatabaseManager.executeQuery("DELETE FROM monster_collection WHERE ID = ?", monsterCollectionmobInfo.getId())
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): Int? {
        var mobId: Int? = null

        try {
            mobId = resultSet.getInt("$alias.mobid")
        } catch (e: SQLException) {
            log.error("MonsterCollectionMobsDao.fromResultSet", e)
        }

        return mobId
    }

    companion object {
        const val NAME: String = "MonsterCollectionMobsDao"

        private val log = LogManager.getLogger()
    }
}
