package net.swordie.orm.dao

import java.sql.ResultSet

/** A DAO that builds its rows from a result set. */
interface SworDao<T> {

    fun fromResultSet(resultSet: ResultSet, alias: String): T?

    fun createValueStringFromArgCount(args: Int): String {
        val sb = StringBuilder("VALUES (")
        for (i in 0 until args) {
            if (i == args - 1) {
                sb.append("?)")
            } else {
                sb.append("?, ")
            }
        }
        return sb.toString()
    }
}
