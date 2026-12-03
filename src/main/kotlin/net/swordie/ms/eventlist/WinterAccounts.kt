package net.swordie.ms.eventlist

import net.swordie.ms.world.events.RunRewards.RewardValue
import org.apache.logging.log4j.LogManager
import java.sql.Connection
import java.sql.SQLException
import java.util.function.Function

/**
 * Winter Countdown's account rows, each change in its own transaction with the row locked: what a change decides is
 * written before anything is given, so two characters or two packets of one account never both get a gift.
 *
 * Package-private in the Java; public here, because the Java tests name it. Its records keep the record accessors
 * (`progress()`, `written()`, `result()`) the commands and tests read.
 */
class WinterAccounts(private val connections: Connections) {

    fun interface Connections {
        @Throws(SQLException::class)
        fun open(): Connection
    }

    /** @param write whether the changed copy is written; result what the caller does after the commit */
    class Decision<T> constructor(private val changed: Boolean, private val payload: T) {
        fun write(): Boolean = changed

        fun result(): T = payload

        companion object {
            fun <T> keep(result: T): Decision<T> = Decision(false, result)

            fun <T> write(result: T): Decision<T> = Decision(true, result)
        }
    }

    /**
     * @param progress the row as committed (or as it was when nothing was written)
     * @param written  whether the change's own decision was committed, not only things it carried along
     */
    class Done<T> constructor(
        private val row: WinterProgress,
        private val committed: Boolean,
        private val value: T,
    ) {
        fun progress(): WinterProgress = row

        fun written(): Boolean = committed

        fun result(): T = value
    }

    /** What a written change adds to its own transaction, with the change's result. */
    fun interface AlsoWrite<T> {
        @Throws(SQLException::class)
        fun write(con: Connection, result: T)
    }

    private fun interface Work<T> {
        @Throws(SQLException::class)
        fun run(con: Connection): T
    }

    /** @return the account's row, or null when it doesn't take part */
    @Throws(SQLException::class)
    fun load(accountId: Int): WinterProgress? = connections.open().use { con ->
        con.autoCommit = true
        WinterCountdownStore.read(con, accountId, false)
    }

    /** @return the reward of every slot in the world: the client's, each changed slot with the world's value */
    @Throws(SQLException::class)
    fun rewards(worldId: Int): Map<Int, RewardValue> = connections.open().use { con ->
        con.autoCommit = true
        WinterRewardStore.effective(con, worldId)
    }

    /** @return the account's row, added now unless it had one */
    @Throws(SQLException::class)
    fun join(accountId: Int, stamp: Long, nowMs: Long): WinterProgress? = inTransaction { con ->
        WinterCountdownStore.join(con, accountId, stamp, nowMs)
        WinterCountdownStore.read(con, accountId, false)
    }

    /** @return whether the account had a row */
    @Throws(SQLException::class)
    fun delete(accountId: Int): Boolean = inTransaction { con -> WinterCountdownStore.delete(con, accountId) }

    /**
     * Runs the change on a copy of the locked row and writes the copy when it says so.
     *
     * @return null when the account doesn't take part; nothing was written
     */
    @Throws(SQLException::class)
    fun <T> change(accountId: Int, nowMs: Long, change: Function<WinterProgress, Decision<T>>): Done<T>? =
        change(accountId, nowMs, change) { _, _ -> }

    /** @param also written after the row, in its transaction, when the change writes */
    @Throws(SQLException::class)
    fun <T> change(
        accountId: Int,
        nowMs: Long,
        change: Function<WinterProgress, Decision<T>>,
        also: AlsoWrite<T>,
    ): Done<T>? = inTransaction { con ->
        val locked = WinterCountdownStore.read(con, accountId, true) ?: return@inTransaction null
        val next = locked.copy()
        val decision = change.apply(next)
        if (!decision.write()) {
            return@inTransaction Done(locked, false, decision.result())
        }
        WinterCountdownStore.write(con, next, nowMs)
        also.write(con, decision.result())
        Done(next, true, decision.result())
    }

    /** The commit decides: a connection that fails to close after it is logged, not reported as unsaved. */
    @Throws(SQLException::class)
    private fun <T> inTransaction(work: Work<T>): T {
        val con = connections.open()
        val outcome: T
        try {
            con.autoCommit = false
            outcome = work.run(con)
            con.commit()
        } catch (e: SQLException) {
            closeAfterFailure(con, e)
            throw e
        } catch (e: RuntimeException) {
            closeAfterFailure(con, e)
            throw e
        }
        try {
            con.close()
        } catch (e: SQLException) {
            log.warn("[Winter Countdown] a connection didn't close after its commit: " + e)
        }
        return outcome
    }

    private fun closeAfterFailure(con: Connection, e: Exception) {
        try {
            con.rollback()
        } catch (rollback: SQLException) {
            e.addSuppressed(rollback)
        }
        try {
            con.close()
        } catch (close: SQLException) {
            e.addSuppressed(close)
        }
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
