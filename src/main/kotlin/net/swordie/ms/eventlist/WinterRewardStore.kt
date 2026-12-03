package net.swordie.ms.eventlist

import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.loaders.RewardDisplayData
import net.swordie.ms.loaders.RewardDisplayData.Slot
import net.swordie.ms.loaders.RewardDisplayData.SlotKind
import net.swordie.ms.world.events.RunRewards
import net.swordie.ms.world.events.RunRewards.Problem
import net.swordie.ms.world.events.RunRewards.Refusal
import net.swordie.ms.world.events.RunRewards.RewardValue
import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException
import java.util.Optional
import java.util.TreeMap

/**
 * Winter Countdown's rewards per world (V332): a row only where a world's slot differs from the client's. Slots 1-30
 * are the window's item slots and 31-33 its tooltip items (the two EXP coupons and the Special Gift). Every method
 * works on the caller's connection and transaction; none commits or rolls back.
 */
object WinterRewardStore {

    const val MIGRATION: String = "V332_Winter_Countdown_Rewards.sql"
    const val TABLE: String = "winter_countdown_rewards"
    const val REVISION_TABLE: String = "winter_countdown_reward_revisions"

    const val FIRST_SLOT: Int = 1
    const val LAST_SLOT: Int = 33

    private const val NO_REVISION = 0
    private const val SINGLE = 1
    private const val NO_SYMBOL = 0

    /** the window's own values, by slot: read once from the client data */
    @Volatile
    private var windowSlots: Map<Int, Slot>? = null

    /** @param current the world's revision now */
    class StaleRevisionException constructor(private val revisionNow: Int) :
        Exception("The world's Winter Countdown rewards were saved since they were read.") {

        fun current(): Int = revisionNow
    }

    /** @return the slot's place in the client's window, or empty for a number that isn't a slot */
    @JvmStatic
    fun clientSlot(slot: Int): Optional<Slot> = Optional.ofNullable(slots()[slot])

    /** @return the client's own reward for every slot, 1-33 */
    @JvmStatic
    fun defaults(): MutableMap<Int, RewardValue> {
        val res = TreeMap<Int, RewardValue>()
        for ((slot, s) in slots()) {
            res[slot] = defaultOf(s)
        }
        return res
    }

    /** @return the client's reward for the slot; a slot the client draws without text gives one */
    @JvmStatic
    fun defaultOf(slot: Slot): RewardValue {
        val text = slot.clientText()
        val count = if (text.isEmpty()) SINGLE else maxOf(SINGLE, text.toInt())
        return RewardValue(slot.clientItem(), count, NO_SYMBOL)
    }

    /** @return whether the slot draws a count in the client's window, so it can give more than one */
    @JvmStatic
    fun countShown(slot: Int): Boolean = clientSlot(slot).map { s -> s.countShown() }.orElse(false)

    /** @return the most the slot can give of the item: one where the window draws no count */
    @JvmStatic
    fun maxCount(slot: Int, item: Int): Int = if (countShown(slot)) RunRewards.maxCount(item) else SINGLE

    /** @return the world's changed slots, by slot */
    @Throws(SQLException::class)
    @JvmStatic
    fun read(con: Connection, worldId: Int): MutableMap<Int, RewardValue> {
        val res = TreeMap<Int, RewardValue>()
        con.prepareStatement("SELECT slot, item_id, count, symbol_level FROM " + TABLE + " WHERE world_id = ?").use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    res[rs.getInt(1)] = RewardValue(rs.getInt(2), rs.getInt(3), rs.getInt(4))
                }
            }
        }
        return res
    }

    /** @return every slot's reward in the world: the client's, each changed slot with the world's value */
    @Throws(SQLException::class)
    @JvmStatic
    fun effective(con: Connection, worldId: Int): MutableMap<Int, RewardValue> {
        val res = defaults()
        res.putAll(read(con, worldId))
        return res
    }

    /** @return how many times the world's rewards have been saved */
    @Throws(SQLException::class)
    @JvmStatic
    fun revision(con: Connection, worldId: Int): Int = revision(con, worldId, false)

    @Throws(SQLException::class)
    private fun revision(con: Connection, worldId: Int, lock: Boolean): Int =
        con.prepareStatement(
            "SELECT revision FROM " + REVISION_TABLE + " WHERE world_id = ?" + (if (lock) " FOR UPDATE" else "")
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.executeQuery().use { rs -> if (rs.next()) rs.getInt(1) else NO_REVISION }
        }

    /**
     * Saves the changes to the world's slots, all or none, under the world's revision lock. A value equal to the
     * client's slot leaves no row, so does a reset.
     *
     * @param changes a slot's new value, or empty to give the client's again
     * @return the world's new revision
     * @throws StaleRevisionException the revision isn't the world's now; nothing was written
     */
    @Throws(SQLException::class, StaleRevisionException::class)
    @JvmStatic
    fun save(
        con: Connection,
        worldId: Int,
        expectedRevision: Int,
        changes: Map<Int, Optional<RewardValue>>,
        actor: String,
        nowMs: Long,
    ): Int {
        con.prepareStatement("INSERT IGNORE INTO " + REVISION_TABLE + " (world_id, revision) VALUES (?, ?)").use { ps ->
            ps.setInt(1, worldId)
            ps.setInt(2, NO_REVISION)
            ps.executeUpdate()
        }
        val current = revision(con, worldId, true)
        if (current != expectedRevision) {
            throw StaleRevisionException(current)
        }
        val client = defaults()
        for ((slot, value) in changes) {
            if (value.isEmpty() || value.get() == client[slot]) {
                delete(con, worldId, slot)
            } else {
                upsert(con, worldId, slot, value.get(), actor, nowMs)
            }
        }
        con.prepareStatement("UPDATE " + REVISION_TABLE + " SET revision = ? WHERE world_id = ?").use { ps ->
            ps.setInt(1, current + SINGLE)
            ps.setInt(2, worldId)
            ps.executeUpdate()
        }
        return current + SINGLE
    }

    @Throws(SQLException::class)
    private fun delete(con: Connection, worldId: Int, slot: Int) {
        con.prepareStatement("DELETE FROM " + TABLE + " WHERE world_id = ? AND slot = ?").use { ps ->
            ps.setInt(1, worldId)
            ps.setInt(2, slot)
            ps.executeUpdate()
        }
    }

    @Throws(SQLException::class)
    private fun upsert(con: Connection, worldId: Int, slot: Int, value: RewardValue, actor: String, nowMs: Long) {
        con.prepareStatement(
            "INSERT INTO " + TABLE + " (world_id, slot, item_id, count, " +
                "symbol_level, updated_by, updated_at_ms) VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE " +
                "item_id = VALUES(item_id), count = VALUES(count), symbol_level = VALUES(symbol_level), " +
                "updated_by = VALUES(updated_by), updated_at_ms = VALUES(updated_at_ms)"
        ).use { ps ->
            ps.setInt(1, worldId)
            ps.setInt(2, slot)
            ps.setInt(3, value.item())
            ps.setInt(4, value.count())
            ps.setInt(5, value.symbolLevel())
            ps.setString(6, actor)
            ps.setLong(7, nowMs)
            ps.executeUpdate()
        }
    }

    /**
     * @return why the value can't be the slot's reward, or null. The client's own value always passes, so a slot can
     * be put back; Sol Erda belongs to Beyond, and a slot whose count the window doesn't draw gives one.
     */
    @JvmStatic
    fun check(slot: Int, value: RewardValue): Refusal? {
        val place = clientSlot(slot)
        if (place.isEmpty()) {
            return Refusal(Problem.SLOT_UNKNOWN, "$slot isn't a Winter Countdown reward slot.")
        }
        if (value == defaultOf(place.get())) {
            return null
        }
        val item = value.item()
        val itemRefusal = RunRewards.itemRefusal(item, RunRewards.SlotKind.WINTER)
        if (itemRefusal != null) {
            return itemRefusal
        }
        if (value.count() < SINGLE) {
            return Refusal(Problem.COUNT_RANGE, "A reward needs at least 1 of the item.")
        }
        val symbol = ItemConstants.isSymbol(item)
        if (value.symbolLevel() < NO_SYMBOL || !symbol && value.symbolLevel() != NO_SYMBOL) {
            return Refusal(Problem.SYMBOL_LEVEL_RANGE, "Only a symbol has a level.")
        }
        if (symbol && (value.symbolLevel() < SINGLE || value.symbolLevel() > ItemConstants.getMaxSymbolLevel(item))) {
            return Refusal(
                Problem.SYMBOL_LEVEL_RANGE,
                "That symbol is given at a level from 1 to " + ItemConstants.getMaxSymbolLevel(item) + ".",
            )
        }
        val most = maxCount(slot, item)
        if (value.count() > most) {
            return Refusal(Problem.COUNT_RANGE, "That slot gives the item in a count from 1 to $most.")
        }
        return null
    }

    private fun slots(): Map<Int, Slot> {
        var map = windowSlots
        if (map == null) {
            val built = HashMap<Int, Slot>()
            for (s in RewardDisplayData.slots()) {
                if (s.kind() == SlotKind.WINTER || s.kind() == SlotKind.WINTER_TOOLTIP) {
                    built[s.level()] = s
                }
            }
            map = java.util.Map.copyOf(built)
            windowSlots = map
        }
        return map
    }
}
