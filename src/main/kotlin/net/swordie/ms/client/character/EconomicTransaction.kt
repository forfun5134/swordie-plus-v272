package net.swordie.ms.client.character

import org.apache.logging.log4j.LogManager
import org.apache.logging.log4j.Logger
import java.sql.Connection
import java.sql.SQLException
import java.util.UUID

/** A scoped JDBC commit and receipt; callers own validation, snapshots and post-commit publication. */
class EconomicTransaction(private val connections: Connections) {

    fun interface Connections {
        @Throws(SQLException::class)
        fun open(): Connection
    }

    fun interface Work {
        @Throws(SQLException::class)
        fun apply(connection: Connection)
    }

    enum class Outcome {
        COMMITTED, ALREADY_COMMITTED, ROLLED_BACK, UNKNOWN
    }

    fun execute(scope: String?, operation: String?, work: Work): Outcome {
        if (scope == null || scope.isBlank() || scope.length > 128 ||
            operation == null || operation.isBlank() || operation.length > 160
        ) {
            throw IllegalArgumentException("Invalid transaction identity")
        }
        val attempt = UUID.randomUUID().toString()
        var committing = false
        val first = connections.open()
        try {
            val c = first
            c.autoCommit = false
            if (c.autoCommit) throw SQLException("Transaction requires autoCommit=false")
                try {
                    lock(c, scope)
                    if (receipt(c, scope, operation) != null) {
                        c.rollback()
                        return Outcome.ALREADY_COMMITTED
                    }
                    work.apply(c)
                    update(
                        c,
                        "INSERT INTO heroic_economic_receipts(scope_key,operation_key,attempt_id) VALUES(?,?,?)",
                        scope, operation, attempt
                    )
                    committing = true
                    c.commit()
                    return Outcome.COMMITTED
                } catch (e: SQLException) {
                    try {
                        c.rollback()
                    } catch (ignored: SQLException) {
                    }
                    log.warn(String.format("Transaction %s %s failed (committing=%s)", scope, operation, committing), e)
                    if (!committing) return Outcome.ROLLED_BACK
                } catch (e: RuntimeException) {
                    try {
                        c.rollback()
                    } catch (rollback: SQLException) {
                        e.addSuppressed(rollback)
                    }
                    throw e
                }
        } catch (e: SQLException) {
            log.warn(String.format("Transaction %s %s could not use its connection (committing=%s)", scope, operation, committing), e)
            if (!committing) return Outcome.ROLLED_BACK
        } finally {
            try {
                first.close()
            } catch (ignored: SQLException) {
            }
        }
        // The scope row serializes reconciliation behind a possibly still-running original commit.
        val second = connections.open()
        try {
            second.autoCommit = false
            lock(second, scope)
            val recorded = receipt(second, scope, operation)
            second.rollback()
            return when {
                recorded == null -> Outcome.ROLLED_BACK
                recorded == attempt -> Outcome.COMMITTED
                else -> Outcome.ALREADY_COMMITTED
            }
        } catch (e: SQLException) {
            log.warn(String.format("Transaction %s %s outcome unknown", scope, operation), e)
            return Outcome.UNKNOWN
        } finally {
            try {
                second.close()
            } catch (ignored: SQLException) {
            }
        }
    }

    companion object {
        private val log: Logger = LogManager.getLogger()

        @Throws(SQLException::class)
        private fun lock(c: Connection, scope: String) {
            update(
                c,
                "INSERT INTO heroic_economic_locks(scope_key) VALUES(?) ON DUPLICATE KEY UPDATE scope_key=scope_key",
                scope
            )
        }

        @Throws(SQLException::class)
        private fun receipt(c: Connection, scope: String, operation: String): String? =
            c.prepareStatement(
                "SELECT attempt_id FROM heroic_economic_receipts WHERE scope_key=? AND operation_key=?"
            ).let { s ->
                try {
                    s.setString(1, scope)
                    s.setString(2, operation)
                    s.executeQuery().let { r ->
                        try {
                            if (r.next()) r.getString(1) else null
                        } finally {
                            r.close()
                        }
                    }
                } finally {
                    s.close()
                }
            }

        @JvmStatic
        @Throws(SQLException::class)
        fun update(c: Connection, sql: String, vararg args: Any?): Int =
            c.prepareStatement(sql).let { s ->
                try {
                    for (i in args.indices) {
                        s.setObject(i + 1, args[i])
                    }
                    s.executeUpdate()
                } finally {
                    s.close()
                }
            }
    }
}
