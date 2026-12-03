package net.swordie.ms.connection.db.managers

import net.swordie.ms.connection.db.BatchQueryHolder
import net.swordie.ms.orm.dao.SworDao
import java.io.File

/**
 * What [net.swordie.ms.connection.db.DatabaseManager] delegates to. The Java signatures are kept exactly (`Class[]`,
 * `Class`, `Object`), because the implementation and the manager pass each other's values through unchanged.
 */
interface IDatabaseManager {

    companion object {
        @JvmField
        val QUERY_TIMEOUT_SECONDS: Int = 30
    }

    fun init(dbClasses: Array<Class<*>>)

    fun sendHeartBeat()

    fun saveToDB(obj: Any)

    fun deleteFromDB(obj: Any)

    fun getObjFromDB(clazz: Class<*>, id: Int): Any?

    fun getObjFromDB(clazz: Class<*>, name: String): Any?

    fun getObjFromDB(clazz: Class<*>, columnName: String, value: Any?): Any?

    fun getObjListFromDB(clazz: Class<*>): Any?

    fun getObjListFromDB(clazz: Class<*>, columnName: String, value: Any?): Any?

    fun executeSelect(dao: SworDao<*>, query: String, alias: String, vararg args: Any?): List<Any>

    fun executeQuery(query: String, vararg args: Any?): Long

    /** Runs an UPDATE/DELETE and returns the rows it changed; a failure throws [net.swordie.ms.connection.db.DatabaseException]. */
    fun executeUpdate(query: String, vararg args: Any?): Int

    fun executeFile(file: File): Boolean

    fun executeBatchQuery(queryHolders: BatchQueryHolder<*>)

    fun executeInsert(query: String, vararg args: Any?): Long
}
