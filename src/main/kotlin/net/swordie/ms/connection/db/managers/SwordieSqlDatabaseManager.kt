package net.swordie.ms.connection.db.managers

import net.swordie.ms.connection.db.BatchQueryHolder
import net.swordie.ms.connection.db.DatabaseException
import net.swordie.ms.connection.db.QueryHolder
import net.swordie.ms.connection.db.UnitOfWork
import net.swordie.ms.util.PerfLog
import net.swordie.orm.connection.HikariCPDataSource
import net.swordie.orm.dao.SworDao
import net.swordie.orm.dao.SworDaoFactory
import net.swordie.orm.util.ScriptRunner
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.FileReader
import java.io.IOException
import java.sql.Connection
import java.sql.SQLException
import java.sql.Statement

/**
 * The one database backend: MySQL through HikariCP, with every statement timed into [PerfLog] under "db".
 *
 * The comments that matter are kept with the code: a failed batch is rolled back and its rows stay "changed" so the
 * next save writes them again (a failure is never allowed to look like a save).
 */
class SwordieSqlDatabaseManager : IDatabaseManager {

    override fun init(dbClasses: Array<Class<*>>) {
        HikariCPDataSource.init()
        SworDaoFactory.init()
    }

    override fun sendHeartBeat() {
    }

    override fun saveToDB(obj: Any) {
        throw UnsupportedOperationException("Use daos")
    }

    override fun deleteFromDB(obj: Any) {
        throw UnsupportedOperationException("Use daos")
    }

    override fun getObjFromDB(clazz: Class<*>, id: Int): Any? {
        throw UnsupportedOperationException("Use daos")
    }

    override fun getObjFromDB(clazz: Class<*>, name: String): Any? {
        throw UnsupportedOperationException("Use daos")
    }

    override fun getObjFromDB(clazz: Class<*>, columnName: String, value: Any?): Any? {
        throw UnsupportedOperationException("Use daos")
    }

    override fun getObjListFromDB(clazz: Class<*>): Any? {
        throw UnsupportedOperationException("Use daos")
    }

    override fun getObjListFromDB(clazz: Class<*>, columnName: String, value: Any?): Any? {
        throw UnsupportedOperationException("Use daos")
    }

    override fun executeSelect(dao: SworDao<*>, query: String, alias: String, vararg args: Any?): List<Any> {
        val perf = PerfLog.start()
        try {
            return executeSelect0(dao, query, alias, *args)
        } finally {
            PerfLog.end("db", PerfLog.sqlLabel(query), perf)
        }
    }

    private fun executeSelect0(dao: SworDao<*>, query: String, alias: String, vararg args: Any?): List<Any> {
        val objs = ArrayList<Any>()
        try {
            UnitOfWork.connection().use { con ->
                con.prepareStatement(query).use { stmt ->
                    stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
                    for (i in args.indices) {
                        stmt.setObject(i + 1, args[i]) // sql starts at 1
                    }
                    stmt.executeQuery().use { resultSet ->
                        while (resultSet.next()) {
                            dao.fromResultSet(resultSet, alias)?.let { objs.add(it) }
                        }
                    }
                    con.commit()
                }
            }
        } catch (e: SQLException) {
            throw failure("select", query, e)
        }
        return objs
    }

    override fun executeQuery(query: String, vararg args: Any?): Long {
        val perf = PerfLog.start()
        try {
            return executeQuery0(query, *args)
        } finally {
            PerfLog.end("db", PerfLog.sqlLabel(query), perf)
        }
    }

    private fun executeQuery0(query: String, vararg args: Any?): Long {
        var id = 0L
        try {
            UnitOfWork.connection().use { con ->
                con.prepareStatement(query, Statement.RETURN_GENERATED_KEYS).use { stmt ->
                    stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
                    for (i in args.indices) {
                        stmt.setObject(i + 1, args[i]) // sql starts at 1
                    }
                    stmt.executeUpdate()
                    stmt.generatedKeys.use { generatedKeys ->
                        if (generatedKeys.next()) {
                            id = generatedKeys.getLong(1)
                        }
                    }
                    con.commit()
                }
            }
        } catch (e: SQLException) {
            throw failure("query", query, e)
        }
        return id
    }

    override fun executeUpdate(query: String, vararg args: Any?): Int {
        val perf = PerfLog.start()
        try {
            UnitOfWork.connection().use { con ->
                con.prepareStatement(query).use { stmt ->
                    stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
                    for (i in args.indices) {
                        stmt.setObject(i + 1, args[i]) // sql starts at 1
                    }
                    val rows = stmt.executeUpdate()
                    con.commit()
                    return rows
                }
            }
        } catch (e: SQLException) {
            throw failure("update", query, e)
        } finally {
            PerfLog.end("db", PerfLog.sqlLabel(query), perf)
        }
    }

    override fun executeFile(file: File): Boolean {
        return try {
            HikariCPDataSource.getConnection().use { con ->
                FileReader(file.path).use { reader ->
                    val scriptRunner = ScriptRunner(con, false, true)
                    scriptRunner.runScript(reader)
                }
                con.commit()
            }
            true
        } catch (e: SQLException) {
            log.error("SwordieSqlDatabaseManager.executeFile", e)
            false
        } catch (e: IOException) {
            log.error("SwordieSqlDatabaseManager.executeFile", e)
            false
        }
    }

    override fun executeBatchQuery(batchQueryHolder: BatchQueryHolder<*>) {
        if (batchQueryHolder.isEmpty()) {
            return
        }
        val perf = PerfLog.start()
        try {
            executeBatchQuery0(batchQueryHolder)
        } finally {
            PerfLog.end(
                "db",
                "batch " + PerfLog.sqlLabel(
                    if (batchQueryHolder.hasInserts()) batchQueryHolder.getInsertString() else batchQueryHolder.getUpdateString()
                ),
                perf,
            )
        }
    }

    private fun executeBatchQuery0(batchQueryHolder: BatchQueryHolder<*>) {
        if (UnitOfWork.active()) {
            executeBatchInUnit(batchQueryHolder)
            return
        }

        // Inserts and updates are each committed on their own, and a row only counts as saved (its hash is stored) once
        // its batch went through. A failed batch is rolled back and its rows stay "changed", so the next save writes
        // them again instead of the change being lost; the caller then gets a DatabaseException.
        var error: SQLException? = null
        try {
            UnitOfWork.connection().use { con ->
                if (batchQueryHolder.hasInserts()) {
                    val list = batchQueryHolder.getInsertQueryInfo()
                    try {
                        insertBatch(con, list)
                        con.commit()
                        for (queryHolder in list) {
                            queryHolder.setLastSavedHash()
                        }
                    } catch (e: SQLException) {
                        log.error(
                            "[INSERT] SQLException, the rows will be written again on the next save: "
                                + batchQueryHolder.getInsertQueryInfo(), e,
                        )
                        rollback(con)
                        for (queryHolder in list) {
                            queryHolder.unassignId()
                            queryHolder.failed()
                        }
                        error = e
                    }
                }

                if (batchQueryHolder.hasUpdates()) {
                    val list = batchQueryHolder.getUpdateQueryInfo()
                    try {
                        updateBatch(con, list, batchQueryHolder.getUpdateString())
                        con.commit()
                        for (queryHolder in list) {
                            queryHolder.setLastSavedHash()
                        }
                    } catch (e: SQLException) {
                        log.error(
                            "[UPDATE] SQLException, the rows will be written again on the next save: "
                                + batchQueryHolder.getUpdateQueryInfo(), e,
                        )
                        rollback(con)
                        error = e
                    }
                }
            }
        } catch (e: SQLException) {
            log.error("SQLException: $batchQueryHolder", e)
            // no connection: nothing was written
            for (queryHolder in batchQueryHolder.getInsertQueryInfo()) {
                queryHolder.failed()
            }
            error = e
        }
        if (error != null) {
            throw batchFailure(batchQueryHolder, error)
        }
    }

    private fun executeBatchInUnit(batchQueryHolder: BatchQueryHolder<*>) {
        val inserts = batchQueryHolder.getInsertQueryInfo()
        val updates = batchQueryHolder.getUpdateQueryInfo()
        UnitOfWork.onRollback {
            for (queryHolder in inserts) {
                queryHolder.unassignId()
                queryHolder.failed()
            }
        }
        UnitOfWork.afterCommit {
            for (queryHolder in inserts) {
                queryHolder.setLastSavedHash()
            }
            for (queryHolder in updates) {
                queryHolder.setLastSavedHash()
            }
        }
        try {
            val con = UnitOfWork.connection()
            if (batchQueryHolder.hasInserts()) {
                insertBatch(con, inserts)
            }
            if (batchQueryHolder.hasUpdates()) {
                updateBatch(con, updates, batchQueryHolder.getUpdateString())
            }
        } catch (e: SQLException) {
            log.error("[BATCH] SQLException, the whole save is rolled back: $batchQueryHolder", e)
            throw batchFailure(batchQueryHolder, e)
        }
    }

    @Throws(SQLException::class)
    private fun insertBatch(con: Connection, list: List<QueryHolder<*>>) {
        con.prepareStatement(list[0].getQuery(), Statement.RETURN_GENERATED_KEYS).use { stmt ->
            stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
            for (queryHolder in list) {
                var i = 1 // sql starts at 1
                for (arg in queryHolder.getArgs() ?: arrayOfNulls<Any?>(0)) {
                    stmt.setObject(i++, arg)
                }
                stmt.addBatch()
            }
            stmt.executeBatch()

            stmt.generatedKeys.use { keys ->
                for (queryHolder in list) {
                    if (!queryHolder.needsId()) {
                        continue // ids assigned by the server (items, familiars, ...): no generated key
                    }
                    if (keys.next()) {
                        queryHolder.assignId(keys.getLong(1))
                    } else {
                        log.error("No more keys for $queryHolder!")
                    }
                }
            }
        }
    }

    @Throws(SQLException::class)
    private fun updateBatch(con: Connection, list: List<QueryHolder<*>>, query: String) {
        con.prepareStatement(query).use { stmt ->
            stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
            for (queryHolder in list) {
                var i = 1 // sql starts at 1
                for (arg in queryHolder.getArgs() ?: arrayOfNulls<Any?>(0)) {
                    stmt.setObject(i++, arg)
                }
                stmt.addBatch()
            }
            stmt.executeBatch()
        }
    }

    /** Logs a failed statement once and hands the caller an unchecked exception, so a failed write never looks done. */
    private fun failure(kind: String, query: String, e: SQLException): DatabaseException {
        val label = PerfLog.sqlLabel(query)
        log.error("[DB] $kind failed: $label", e)
        return DatabaseException("$kind failed: $label: ${e.message}", e)
    }

    private fun batchFailure(batchQueryHolder: BatchQueryHolder<*>, error: SQLException): DatabaseException {
        val label = PerfLog.sqlLabel(
            if (batchQueryHolder.hasInserts()) batchQueryHolder.getInsertString() else batchQueryHolder.getUpdateString()
        )
        return DatabaseException("batch failed: $label: ${error.message}", error)
    }

    override fun executeInsert(query: String, vararg args: Any?): Long {
        val perf = PerfLog.start()
        try {
            return executeInsert0(query, *args)
        } finally {
            PerfLog.end("db", PerfLog.sqlLabel(query), perf)
        }
    }

    private fun executeInsert0(query: String, vararg args: Any?): Long {
        var res = 0L
        try {
            UnitOfWork.connection().use { con ->
                con.prepareStatement(query, Statement.RETURN_GENERATED_KEYS).use { stmt ->
                    stmt.queryTimeout = IDatabaseManager.QUERY_TIMEOUT_SECONDS
                    for (i in args.indices) {
                        stmt.setObject(i + 1, args[i]) // sql starts at 1
                    }
                    stmt.executeUpdate()
                    stmt.generatedKeys.use { resultSet ->
                        if (resultSet.next()) {
                            res = resultSet.getLong(1)
                        }
                    }
                    con.commit()
                }
            }
        } catch (e: SQLException) {
            throw failure("insert", query, e)
        }
        return res
    }

    private companion object {
        val log = LogManager.getLogger()

        fun rollback(con: Connection) {
            try {
                con.rollback()
            } catch (e: SQLException) {
                log.error("Rollback failed", e)
            }
        }
    }
}
