package net.swordie.ms.connection.db

import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.lang.reflect.InvocationTargetException
import java.lang.reflect.Proxy
import java.sql.Connection
import java.sql.SQLException

/**
 * One connection and one transaction for a group of writes on the calling thread: everything [DatabaseManager] runs
 * meanwhile uses that connection, and it all commits at the end or none of it does. What a write marks as saved
 * (hashes, removed items) waits for [afterCommit]; what it changed in memory (new ids) is put back by [onRollback], so
 * a second attempt starts clean.
 *
 * The members are `@JvmStatic`, because the Java daos call `UnitOfWork.connection()` and `UnitOfWorkTest` (same package)
 * uses `ConnectionSource` and the three-argument `run`.
 */
class UnitOfWork private constructor(con: Connection) {

    private val shared: Connection = notClosing(con)
    private val afterCommit = ArrayList<Runnable>()
    private val onRollback = ArrayList<Runnable>()

    /** Where the unit's connection comes from; a test passes its own. */
    fun interface ConnectionSource {
        @Throws(SQLException::class)
        fun open(): Connection
    }

    companion object {
        private val log = LogManager.getLogger()

        private val CURRENT: ThreadLocal<UnitOfWork> = ThreadLocal()

        @JvmStatic
        fun run(body: Runnable) {
            run(ConnectionSource { HikariCPDataSource.getConnection() }, body)
        }

        /** As [run], with the unit's connection from [source]; the tests use it to hand in a fake database. */
        @JvmStatic
        fun run(source: ConnectionSource, body: Runnable) {
            if (CURRENT.get() != null) {
                body.run()
                return
            }
            val con = open(source)
            val unit = UnitOfWork(con)
            CURRENT.set(unit)
            var committed = false
            try {
                body.run()
                con.commit()
                committed = true
            } catch (e: SQLException) {
                throw DatabaseException("commit failed: ${e.message}", e)
            } finally {
                CURRENT.remove()
                if (!committed) {
                    rollback(con)
                    runAll(unit.onRollback)
                }
                close(con)
            }
            runAll(unit.afterCommit)
        }

        private fun open(source: ConnectionSource): Connection {
            var con: Connection? = null
            try {
                con = source.open()
                con.autoCommit = false
                return con
            } catch (e: SQLException) {
                if (con != null) {
                    close(con)
                }
                throw DatabaseException("could not open a connection: ${e.message}", e)
            } catch (e: RuntimeException) {
                if (con != null) {
                    close(con)
                }
                throw e
            }
        }

        @JvmStatic
        fun active(): Boolean = CURRENT.get() != null

        /**
         * The connection for one statement: the running unit's (close, commit and rollback do nothing) or a pooled one
         * the caller closes.
         */
        @JvmStatic
        @Throws(SQLException::class)
        fun connection(): Connection = CURRENT.get()?.shared ?: HikariCPDataSource.getConnection()

        /** Runs the action once the unit has committed; at once when no unit is running. */
        @JvmStatic
        fun afterCommit(action: Runnable) {
            val unit = CURRENT.get()
            if (unit == null) {
                action.run()
            } else {
                unit.afterCommit.add(action)
            }
        }

        /** Runs the action if the unit is rolled back; never runs when no unit is running. */
        @JvmStatic
        fun onRollback(action: Runnable) {
            CURRENT.get()?.onRollback?.add(action)
        }

        private fun runAll(actions: List<Runnable>) {
            for (action in actions) {
                try {
                    action.run()
                } catch (e: RuntimeException) {
                    log.error("A step after a save's commit or rollback failed", e)
                }
            }
        }

        /** Rolls the connection back; a rollback that fails too is kept on the failure that caused it. */
        @JvmStatic
        fun rollback(con: Connection, failure: Exception) {
            try {
                con.rollback()
            } catch (e: SQLException) {
                failure.addSuppressed(e)
            }
        }

        private fun rollback(con: Connection) {
            try {
                con.rollback()
            } catch (e: SQLException) {
                log.error("Rollback failed", e)
            }
        }

        private fun close(con: Connection) {
            try {
                con.close()
            } catch (e: SQLException) {
                log.error("Could not close the save's connection", e)
            }
        }

        private fun notClosing(con: Connection): Connection = Proxy.newProxyInstance(
            Connection::class.java.classLoader,
            arrayOf<Class<*>>(Connection::class.java),
        ) { _, method, args ->
            when (method.name) {
                "close", "commit", "rollback", "setAutoCommit" -> null
                else -> try {
                    method.invoke(con, *args)
                } catch (e: InvocationTargetException) {
                    throw e.cause ?: e
                }
            }
        } as Connection
    }
}
