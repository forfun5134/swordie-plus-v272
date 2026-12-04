package net.swordie.ms.client.character.events

import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.time.Instant

/**
 * A character's Item Burning Plus state as committed: its box or equipment per run and the bindings of each body part
 * to an item row. Read from the database once per login (channel entry asks before the character data goes out) and
 * changed in memory only after a commit. Never saved from here: the progress and binding tables are the record.
 */
class ItemBurningProgress(private val characterId: Int) {

    /** the box was handed out and isn't opened yet */
    enum class State {
        /** the box was handed out and isn't opened yet */
        BOX,

        /** the box was opened: the equipment is out */
        ACTIVE,

        /** the equipment's time is over: the items are gone and Zero's weapons have their own values back */
        EXPIRED,

        /** Zero's weapons lost the set effect early (Fusion Anvil, Soul Enchanter): they never carry it again */
        RELEASED
    }

    enum class Kind {
        /** an item the box made */
        ISSUED,

        /** a slot whose worn Zero weapon counts toward the Challenger set (the weapon itself never changes) */
        OVERLAY
    }

    /**
     * @param boxItemSn the row id of the box handed out
     * @param setId     the Challenger set issued, 0 before the box is opened
     * @param expiresAt when the equipment (and the unopened box) expire, fixed when the box was handed out
     */
    @JvmRecord
    data class Participation(
        val runId: Long,
        val characterId: Int,
        val userId: Int,
        val worldId: Int,
        val state: State,
        val stage: Int,
        val boxItemSn: Long,
        val setId: Int,
        val expiresAt: Instant
    )

    /**
     * @param slot     the body part
     * @param itemSn   the item row id
     * @param snapshot for a Zero overlay, the previous weapon set record restored when the overlay ends
     */
    @JvmRecord
    data class Binding(
        val runId: Long,
        val characterId: Int,
        val slot: Int,
        val kind: Kind,
        val itemSn: Long,
        val itemTemplate: Int,
        val stage: Int,
        val state: State,
        val snapshot: String,
        val expiresAt: Instant
    ) {
        fun active(): Boolean = state == State.ACTIVE
    }

    /**
     * @param crests  per run, the Challenge Crests the character holds (credited minus what stages spent)
     * @param ignitia per run, the body parts an Ignitia key lit
     */
    /** What one read of the character's rows holds; only the companion's [read] hands it out. */
    class Loaded internal constructor(
        val participations: List<Participation>,
        val bindings: List<Binding>,
        val crests: Map<Long, Int>,
        val ignitia: Map<Long, Set<Int>>
    ) {
        companion object {
            @JvmField
            val EMPTY = Loaded(emptyList(), emptyList(), emptyMap(), emptyMap())
        }
    }

    @Volatile
    private var loaded: Loaded? = null

    fun characterId(): Int = characterId

    fun participations(): List<Participation> = loaded().participations

    fun participation(runId: Long): java.util.Optional<Participation> =
        participations().firstOrNull { it.runId == runId }.let { java.util.Optional.ofNullable(it) }

    /** @return every binding, active or not */
    fun bindings(): List<Binding> = loaded().bindings

    fun bindings(runId: Long): List<Binding> = bindings().filter { it.runId == runId }

    /** @return whether an issued piece's active binding names this item row (Zero's own weapons are never bound) */
    fun binds(itemSn: Long): Boolean {
        if (itemSn <= 0) {
            return false
        }
        val l = loaded ?: loaded()
        for (b in l.bindings) {
            if (b.active() && b.kind == Kind.ISSUED && b.itemSn == itemSn) {
                return true
            }
        }
        return false
    }

    fun isLoaded(): Boolean = loaded != null

    private fun loaded(): Loaded {
        val res = loaded
        if (res != null) {
            return res
        }
        if (characterId == 0) {
            loaded = Loaded.EMPTY
            return Loaded.EMPTY
        }
        try {
            HikariCPDataSource.getConnection().use { con ->
                val read = read(con, characterId)
                con.rollback()
                loaded = read
                return read
            }
        } catch (e: SQLException) {
            // read again on the next question; meanwhile only the pieces' own data (trade, drop) holds them
            log.error("[Burning events] Could not read the Item Burning state of character $characterId", e)
            return Loaded.EMPTY
        } catch (e: RuntimeException) {
            log.error("[Burning events] Could not read the Item Burning state of character $characterId", e)
            return Loaded.EMPTY
        }
    }

    /** @return the Challenge Crests the character holds in the run */
    fun crests(runId: Long): Int = loaded().crests[runId] ?: 0

    /** @return the body parts an Ignitia key lit in the run */
    fun ignitia(runId: Long): Set<Int> = loaded().ignitia[runId] ?: emptySet()

    /** @return the participation whose equipment is out now, if any (one per character) */
    fun current(): java.util.Optional<Participation> =
        participations().filter { it.state == State.ACTIVE }.lastOrNull().let { java.util.Optional.ofNullable(it) }

    /** After a commit: the character holds this state of the run now. */
    @Synchronized
    fun publish(participation: Participation, runBindings: List<Binding>) {
        val current = loaded()
        val ps = ArrayList(current.participations.filter { it.runId != participation.runId })
        ps.add(participation)
        val bs = ArrayList(current.bindings.filter { it.runId != participation.runId })
        bs.addAll(runBindings)
        loaded = Loaded(ps.toList(), bs.toList(), current.crests, current.ignitia)
    }

    /** After a commit: the character holds this many Challenge Crests in the run. */
    @Synchronized
    fun publishCrests(runId: Long, crests: Int) {
        val current = loaded()
        val cs = HashMap(current.crests)
        cs[runId] = crests
        loaded = Loaded(current.participations, current.bindings, cs.toMap(), current.ignitia)
    }

    /** After a commit: these body parts carry Ignitia in the run. */
    @Synchronized
    fun publishIgnitia(runId: Long, slots: Set<Int>) {
        val current = loaded()
        val is_ = HashMap(current.ignitia)
        is_[runId] = slots.toSet()
        loaded = Loaded(current.participations, current.bindings, current.crests, is_.toMap())
    }

    /** Forgets what was read, so the next question reads the committed state again. */
    internal fun forget() {
        loaded = null
    }

    companion object {
        private val log = LogManager.getLogger(ItemBurningProgress::class.java)

        const val PROGRESS_TABLE = "burning_event_item_progress"
        const val BINDINGS_TABLE = "burning_event_item_bindings"
        const val PROOFS_TABLE = "burning_event_item_boss_proofs"
        const val CREST_WEEKS_TABLE = "burning_event_item_crest_weeks"
        const val STAGE_CLAIMS_TABLE = "burning_event_item_stage_claims"
        const val KEYS_TABLE = "burning_event_item_keys"

        @JvmStatic
        @Throws(SQLException::class)
        fun read(con: Connection, characterId: Int): Loaded {
            val ps = ArrayList<Participation>()
            con.prepareStatement(
                "SELECT run_id, character_id, user_id, world_id, state, stage, " +
                        "box_item_sn, set_id, expires_at_ms FROM $PROGRESS_TABLE WHERE character_id = ? " +
                        "ORDER BY run_id"
            ).use { s ->
                s.setInt(1, characterId)
                s.executeQuery().use { rs ->
                    while (rs.next()) {
                        ps.add(participation(rs))
                    }
                }
            }
            val bs = ArrayList<Binding>()
            con.prepareStatement(
                "SELECT run_id, character_id, slot, kind, item_sn, " +
                        "item_template, stage, state, snapshot, expires_at_ms FROM $BINDINGS_TABLE" +
                        " WHERE character_id = ? ORDER BY run_id, slot"
            ).use { s ->
                s.setInt(1, characterId)
                s.executeQuery().use { rs ->
                    while (rs.next()) {
                        bs.add(binding(rs))
                    }
                }
            }
            return Loaded(ps.toList(), bs.toList(), crests(con, characterId), ignitia(con, characterId))
        }

        /** @return per run, the crests credited over every week minus those the claimed stages spent */
        @Throws(SQLException::class)
        private fun crests(con: Connection, characterId: Int): Map<Long, Int> {
            val res = HashMap<Long, Int>()
            con.prepareStatement(
                "SELECT run_id, SUM(credited) FROM $CREST_WEEKS_TABLE" +
                        " WHERE character_id = ? GROUP BY run_id"
            ).use { s ->
                s.setInt(1, characterId)
                s.executeQuery().use { rs ->
                    while (rs.next()) {
                        res.merge(rs.getLong(1), rs.getInt(2)) { a, b -> a + b }
                    }
                }
            }
            con.prepareStatement(
                "SELECT run_id, SUM(crests_spent) FROM $STAGE_CLAIMS_TABLE" +
                        " WHERE character_id = ? GROUP BY run_id"
            ).use { s ->
                s.setInt(1, characterId)
                s.executeQuery().use { rs ->
                    while (rs.next()) {
                        res.merge(rs.getLong(1), -rs.getInt(2)) { a, b -> a + b }
                    }
                }
            }
            return res.toMap()
        }

        @Throws(SQLException::class)
        private fun ignitia(con: Connection, characterId: Int): Map<Long, Set<Int>> {
            val res = HashMap<Long, MutableSet<Int>>()
            con.prepareStatement(
                "SELECT run_id, slot FROM $KEYS_TABLE" +
                        " WHERE character_id = ?"
            ).use { s ->
                s.setInt(1, characterId)
                s.executeQuery().use { rs ->
                    while (rs.next()) {
                        res.computeIfAbsent(rs.getLong(1)) { java.util.TreeSet() }.add(rs.getInt(2))
                    }
                }
            }
            val frozen = HashMap<Long, Set<Int>>()
            res.forEach { (run, slots) -> frozen[run] = slots.toSet() }
            return frozen.toMap()
        }

        @JvmStatic
        @Throws(SQLException::class)
        fun participation(rs: ResultSet): Participation = Participation(
            rs.getLong(1), rs.getInt(2), rs.getInt(3), rs.getInt(4), State.valueOf(rs.getString(5)),
            rs.getInt(6), rs.getLong(7), rs.getInt(8), Instant.ofEpochMilli(rs.getLong(9))
        )

        @JvmStatic
        @Throws(SQLException::class)
        fun binding(rs: ResultSet): Binding = Binding(
            rs.getLong(1), rs.getInt(2), rs.getInt(3), Kind.valueOf(rs.getString(4)), rs.getLong(5),
            rs.getInt(6), rs.getInt(7), State.valueOf(rs.getString(8)), rs.getString(9),
            Instant.ofEpochMilli(rs.getLong(10))
        )
    }
}
