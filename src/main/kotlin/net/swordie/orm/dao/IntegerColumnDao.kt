package net.swordie.orm.dao

import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** Reads one int column of a row. */
class IntegerColumnDao(private val columnName: String) : SworDao<Int> {

    override fun fromResultSet(resultSet: ResultSet, alias: String): Int? {
        var integer: Int? = null

        try {
            integer = resultSet.getInt("$alias.$columnName")
        } catch (e: SQLException) {
            log.error("IntegerColumnDao.fromResultSet", e)
        }

        return integer
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
