package net.swordie.orm.dao

import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** Reads one int of a row, boxed so a missing column can be told from a 0. */
class IntegerDao(private val columnName: String) : SworDao<Int> {

    override fun fromResultSet(resultSet: ResultSet, alias: String): Int? {
        var i: Int? = null

        try {
            i = resultSet.getInt("$alias.$columnName")
        } catch (e: SQLException) {
            log.error("IntegerDao.fromResultSet", e)
        }

        return i
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
