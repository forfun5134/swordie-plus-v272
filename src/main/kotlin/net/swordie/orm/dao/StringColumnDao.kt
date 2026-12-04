package net.swordie.orm.dao

import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** Reads one string column of a row. */
class StringColumnDao(private val columnName: String) : SworDao<String> {

    override fun fromResultSet(resultSet: ResultSet, alias: String): String? {
        var string: String? = null

        try {
            string = resultSet.getString("$alias.$columnName")
        } catch (e: SQLException) {
            log.error("StringColumnDao.fromResultSet", e)
        }

        return string
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
