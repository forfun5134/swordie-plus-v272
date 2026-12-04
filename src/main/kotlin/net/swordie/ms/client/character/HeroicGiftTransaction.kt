package net.swordie.ms.client.character

import net.swordie.ms.client.character.HeroicGiftClaims.ClaimResult
import java.sql.Connection
import java.sql.SQLException

/** One durable account/world claim and its reward writes. No separate DAO commits are allowed in [Work]. */
class HeroicGiftTransaction(private val connections: Connections, private val faults: Faults) {

    fun interface Connections {
        @Throws(SQLException::class)
        fun open(): Connection
    }

    fun interface Work {
        @Throws(SQLException::class, Rejected::class)
        fun apply(connection: Connection)
    }

    fun interface Faults {
        @Throws(SQLException::class)
        fun at(point: String)
    }

    enum class Outcome {
        COMMITTED, ALREADY_CLAIMED, OUT_OF_ORDER, ROLLED_BACK, UNKNOWN
    }

    class Key(
        private val userId: Int,
        private val worldId: Int,
        private val stage: Int,
        private val acquisition: Boolean,
        private val characterId: Int,
        private val boxId: Int,
    ) {

        fun userId(): Int = userId

        fun worldId(): Int = worldId

        fun stage(): Int = stage

        fun acquisition(): Boolean = acquisition

        fun characterId(): Int = characterId

        fun boxId(): Int = boxId

        fun action(): Int = (stage - 1) * 2 + (if (acquisition) 0 else 1)

        override fun toString(): String =
            "Key[userId=$userId, worldId=$worldId, stage=$stage, acquisition=$acquisition, " +
                "characterId=$characterId, boxId=$boxId]"
    }

    class Rejected(@JvmField val reason: ClaimResult) : Exception()

    constructor(connections: Connections) : this(connections, Faults { })

    fun execute(key: Key, attempt: String, work: Work): Outcome {
        var commitStarted = false
        try {
            connections.open().use { c ->
                c.autoCommit = false
                if (c.autoCommit) {
                    throw SQLException("Gift transaction requires autoCommit=false")
                }
                try {
                    update(
                        c, "INSERT INTO heroic_gift_progress(user_id,world_id,next_action) VALUES(?,?,0) ON DUPLICATE KEY UPDATE user_id=user_id",
                        key.userId(), key.worldId()
                    )
                    faults.at("progress-created")
                    val next: Int
                    c.prepareStatement("SELECT next_action FROM heroic_gift_progress WHERE user_id=? AND world_id=? FOR UPDATE").use { s ->
                        s.setInt(1, key.userId())
                        s.setInt(2, key.worldId())
                        s.executeQuery().use { r ->
                            if (!r.next()) {
                                throw SQLException("Missing progress")
                            }
                            next = r.getInt(1)
                        }
                    }
                    if (next != key.action()) {
                        c.rollback()
                        return if (next > key.action()) Outcome.ALREADY_CLAIMED else Outcome.OUT_OF_ORDER
                    }
                    work.apply(c)
                    faults.at("rewards-written")
                    update(
                        c, "INSERT INTO heroic_gift_claims(user_id,world_id,stage,acquisition,recipient_character_id,box_id,attempt_id) VALUES(?,?,?,?,?,?,?)",
                        key.userId(), key.worldId(), key.stage(), key.acquisition(), key.characterId(), key.boxId(), attempt
                    )
                    faults.at("claim-written")
                    if (update(
                            c, "UPDATE heroic_gift_progress SET next_action=? WHERE user_id=? AND world_id=? AND next_action=?",
                            key.action() + 1, key.userId(), key.worldId(), key.action()
                        ) != 1
                    ) {
                        throw SQLException("Progress changed")
                    }
                    faults.at("progress-written")
                    faults.at("before-commit")
                    commitStarted = true
                    c.commit()
                    faults.at("after-commit")
                    return Outcome.COMMITTED
                } catch (e: Rejected) {
                    c.rollback()
                    throw e
                } catch (e: SQLException) {
                    // rollback after a failed commit is not proof that the commit failed.
                    try {
                        c.rollback()
                    } catch (ignored: SQLException) {
                    }
                    if (!commitStarted) {
                        return Outcome.ROLLED_BACK
                    }
                } catch (e: RuntimeException) {
                    // rollback after a failed commit is not proof that the commit failed.
                    try {
                        c.rollback()
                    } catch (ignored: SQLException) {
                    }
                    if (!commitStarted) {
                        return Outcome.ROLLED_BACK
                    }
                }
            }
        } catch (e: SQLException) {
            if (!commitStarted) {
                return Outcome.ROLLED_BACK
            }
        }
        return reconcile(key, attempt)
    }

    fun reconcile(key: Key, attempt: String): Outcome {
        try {
            connections.open().use { c ->
                c.autoCommit = false
                // Wait for any still-running original transaction before interpreting absence.
                update(
                    c, "INSERT INTO heroic_gift_progress(user_id,world_id,next_action) VALUES(?,?,0) ON DUPLICATE KEY UPDATE user_id=user_id",
                    key.userId(), key.worldId()
                )
                c.prepareStatement("SELECT attempt_id FROM heroic_gift_claims WHERE user_id=? AND world_id=? AND stage=? AND acquisition=?").use { s ->
                    s.setInt(1, key.userId())
                    s.setInt(2, key.worldId())
                    s.setInt(3, key.stage())
                    s.setBoolean(4, key.acquisition())
                    val result: Outcome
                    s.executeQuery().use { r ->
                        result = if (!r.next()) {
                            Outcome.ROLLED_BACK
                        } else if (attempt == r.getString(1)) {
                            Outcome.COMMITTED
                        } else {
                            Outcome.ALREADY_CLAIMED
                        }
                    }
                    c.rollback()
                    return result
                }
            }
        } catch (e: SQLException) {
            return Outcome.UNKNOWN
        }
    }

    companion object {
        @JvmStatic
        @Throws(SQLException::class)
        fun update(c: Connection, sql: String, vararg args: Any?): Int {
            c.prepareStatement(sql).use { s ->
                for (i in args.indices) {
                    s.setObject(i + 1, args[i])
                }
                return s.executeUpdate()
            }
        }
    }
}
