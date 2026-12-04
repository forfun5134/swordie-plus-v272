package net.swordie.orm.dao

import net.swordie.ms.client.character.NonCombatStatDayLimit
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.db.UnitOfWork
import net.swordie.ms.connection.db.converters.FileTimeConverter
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** The character's non-combat stat growth limits (noncombatstatdaylimit). */
class NonCombatStatDayLimitDao : SworDao<NonCombatStatDayLimit> {

    fun saveOrUpdate(nonCombatStatDayLimit: NonCombatStatDayLimit?) {
        if (nonCombatStatDayLimit == null) {
            return
        }
        val needsId = nonCombatStatDayLimit.getId() == 0

        val query = if (needsId) {
            "INSERT INTO noncombatstatdaylimit(" +
                "charisma, " +
                "charm, " +
                "insight, " +
                "will, " +
                "craft, " +
                "sense, " +
                "lastUpdateCharmByCashPR, " +
                "charmByCashPR, " +
                "id " +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        } else {
            "UPDATE noncombatstatdaylimit SET " +
                "charisma = ?," +
                "charm = ?," +
                "insight = ?," +
                "will = ?," +
                "craft = ?," +
                "sense = ?," +
                "lastUpdateCharmByCashPR = ?," +
                "charmByCashPR = ?" +
                " WHERE ID = ?"
        }
        val id = DatabaseManager.executeQuery(
            query,
            nonCombatStatDayLimit.getCharisma(),
            nonCombatStatDayLimit.getCharm(),
            nonCombatStatDayLimit.getInsight(),
            nonCombatStatDayLimit.getWill(),
            nonCombatStatDayLimit.getCraft(),
            nonCombatStatDayLimit.getSense(),
            FileTimeConverter.toDbColumn(nonCombatStatDayLimit.getLastUpdateCharmByCashPR()),
            nonCombatStatDayLimit.getCharmByCashPR(),
            nonCombatStatDayLimit.getId()
        )
        if (needsId) {
            nonCombatStatDayLimit.setId(id.toInt())
            UnitOfWork.onRollback { nonCombatStatDayLimit.setId(0) }
        }
    }

    fun delete(nonCombatStatDayLimit: NonCombatStatDayLimit?) {
        if (nonCombatStatDayLimit == null || nonCombatStatDayLimit.getId() == 0) {
            log.debug("Trying to delete object " + nonCombatStatDayLimit + " that is null or has id 0")
            return
        }
        DatabaseManager.executeQuery("DELETE FROM noncombatstatdaylimit WHERE ID = ?", nonCombatStatDayLimit.getId())
    }


    override fun fromResultSet(resultSet: ResultSet, alias: String): NonCombatStatDayLimit? {
        var ncsdl: NonCombatStatDayLimit? = null

        try {
            ncsdl = NonCombatStatDayLimit()
            ncsdl.setId(resultSet.getInt("$alias.id"))
            ncsdl.setCharisma(resultSet.getShort("$alias.charisma"))
            ncsdl.setCharm(resultSet.getShort("$alias.charm"))
            ncsdl.setInsight(resultSet.getShort("$alias.insight"))
            ncsdl.setWill(resultSet.getShort("$alias.will"))
            ncsdl.setCraft(resultSet.getShort("$alias.craft"))
            ncsdl.setSense(resultSet.getShort("$alias.sense"))
            ncsdl.setLastUpdateCharmByCashPR(FileTimeConverter.fromDbColumn(resultSet.getTimestamp("$alias.lastupdatecharmbycashpr")))
            ncsdl.setCharmByCashPR(resultSet.getByte("$alias.charmbycashpr"))
        } catch (e: SQLException) {
            log.error("NonCombatStatDayLimitDao.fromResultSet", e)
        }

        return ncsdl
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
