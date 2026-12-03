package net.swordie.ms.constants

import net.swordie.orm.connection.HikariCPDataSource
import org.apache.logging.log4j.LogManager
import java.sql.Connection
import java.sql.SQLException
import java.util.EnumMap

/**
 * Server rates, read from the server_rates table at startup. New values saved there
 * take effect at the next restart. A rate missing from the table (or a database error) uses its default.
 */
object ServerRates {

    private val log = LogManager.getLogger()

    const val TABLE = "server_rates"

    enum class Rate(
        private val key: String,
        private val label: String,
        private val description: String,
        private val defaultValue: Double,
        private val min: Double,
        private val max: Double,
        private val decimal: Boolean,
    ) {
        EXP("exp", "EXP rate", "Monster EXP multiplier from level 10 on.", 1.0, 1.0, 10_000.0, false),
        EXP_LOW("exp_low", "EXP rate (levels 1-9)", "Monster EXP multiplier below level 10 (beginner area).", 1.0, 1.0, 10_000.0, false),
        DROP("drop", "Drop rate", "Item drop chance multiplier.", 1.0, 1.0, 1_000.0, false),
        MESO("meso", "Meso rate", "Meso drop amount multiplier.", 1.0, 1.0, 10_000.0, false),
        NX("nx", "NX rate", "Multiplier of the NX Prepaid that monsters give (0 turns it off). A kill gives at most the most NX per kill whatever the rate.", 1.0, 0.0, 100.0, true),
        MAX_NX_PER_KILL("nx_max_kill", "Most NX per kill", "The NX Prepaid a level 275+ monster gives; the NX of every lower level scales with it. Also the most one kill gives after the NX rate. Boss clears have their own amount.", MobConstants.DEFAULT_MAX_NX_PER_KILL.toDouble(), 1.0, 10_000_000.0, false),
        COMBO_ORB_EXP("combo_orb_exp", "Combo orb EXP rate", "Multiplier of the EXP Combo Kill orbs give, on top of the EXP rate (1 = GMS: 500% to 1,100% of the monster's EXP; 0 turns it off).", 1.0, 0.0, 100.0, true),
        SPELL_TRACE("spell_trace", "Spell Trace rate", "Multiplier of the Spell Traces a drop gives, bosses included (1 = the normal amounts). How often they drop follows the drop rate.", 1.0, 0.1, 100.0, true),
        SOL_ERDA("sol_erda", "Sol Erda energy rate", "Multiplier of the Sol Erda energy from Grandis dailies and of how often Lv. 260+ Grandis monsters drop Faint Sol Erda Energy (0 turns both off). The drop also follows the drop rate.", 1.0, 0.0, 100.0, true),

        // buffed channels (BuffedChannels). These four take effect within a minute, not at the next start.
        BUFFED("buffed", "Buffed channels", "0 off, 1 always on, 2 weekends only (Friday to Sunday, Pacific time). Takes effect within a minute.", 0.0, 0.0, 2.0, false),
        BUFFED_CHANNELS("buffed_channels", "Buffed channel count", "How many channels are buffed, counting up from the first buffed channel (1 = only that channel). Takes effect within a minute.", 2.0, 1.0, 30.0, false),
        BUFFED_FIRST("buffed_first", "First buffed channel", "The first buffed channel; buffed channel count channels from it are buffed. Takes effect within a minute.", 2.0, 1.0, 30.0, false),
        BUFFED_HP("buffed_hp", "Buffed monster HP", "Monster HP multiplier on buffed channels (bosses are never buffed). Takes effect within a minute.", 2.0, 1.0, 20.0, true),
        BUFFED_EXP("buffed_exp", "Buffed monster EXP", "Monster EXP multiplier on buffed channels, on top of the EXP rate. Takes effect within a minute.", 2.0, 1.0, 20.0, true),
        ;

        fun getKey(): String = key

        fun getLabel(): String = label

        fun getDescription(): String = description

        fun getDefaultValue(): Double = defaultValue

        fun getMin(): Double = min

        fun getMax(): Double = max

        fun isDecimal(): Boolean = decimal

        /**
         * @return the value made valid for this rate (within min..max, whole numbers for whole-number rates), or
         * NaN if it isn't a number
         */
        fun clean(value: Double): Double {
            var v = value
            if (v.isNaN() || v.isInfinite()) {
                return Double.NaN
            }
            if (!decimal) {
                v = Math.round(v).toDouble()
            }
            return maxOf(min, minOf(max, v))
        }

        companion object {
            @JvmStatic
            fun getByKey(key: String?): Rate? = entries.firstOrNull { it.key.equals(key, ignoreCase = true) }
        }
    }

    /** The rates in effect (read when the server started). */
    private val active: MutableMap<Rate, Double> = EnumMap(Rate::class.java)

    init {
        for (r in Rate.entries) {
            active[r] = r.getDefaultValue()
        }
    }

    /** Reads the rates from the database. Called once while the server starts (after the migrations ran). */
    @JvmStatic
    @Synchronized
    fun load() {
        val saved: Map<Rate, Double>
        try {
            HikariCPDataSource.getConnection().use { con ->
                saved = readSaved(con)
                con.rollback()
            }
        } catch (e: SQLException) {
            log.error("Could not read the server rates from the $TABLE table, using the defaults.", e)
            return
        }
        for (r in Rate.entries) {
            val v = saved[r]
            active[r] = v ?: r.getDefaultValue()
        }
    }

    /**
     * @return the rates saved in the database (the ones the next start uses); rates that aren't saved are missing
     */
    @JvmStatic
    @Throws(SQLException::class)
    fun readSaved(con: Connection): Map<Rate, Double> {
        val saved: MutableMap<Rate, Double> = EnumMap(Rate::class.java)
        con.prepareStatement("SELECT name, value FROM $TABLE").use { ps ->
            ps.executeQuery().use { rs ->
                while (rs.next()) {
                    val r = Rate.getByKey(rs.getString(1))
                    if (r != null) {
                        val v = r.clean(rs.getDouble(2))
                        if (!v.isNaN()) {
                            saved[r] = v
                        }
                    }
                }
            }
        }
        return saved
    }

    /**
     * Saves rates for the next start (doesn't change the rates in effect). The caller commits.
     */
    @JvmStatic
    @Throws(SQLException::class)
    fun save(con: Connection, values: Map<Rate, Double>) {
        con.prepareStatement(
            "INSERT INTO $TABLE (name, value) VALUES (?, ?) " +
                    "ON DUPLICATE KEY UPDATE value = VALUES(value)"
        ).use { ps ->
            for ((rate, value) in values) {
                ps.setString(1, rate.getKey())
                ps.setDouble(2, value)
                ps.addBatch()
            }
            ps.executeBatch()
        }
    }

    /** A rate that changes at runtime (buffed channel settings) also updates its in-effect value. */
    @JvmStatic
    @Synchronized
    fun putActive(rate: Rate, value: Double) {
        active[rate] = value
    }

    @JvmStatic
    @Synchronized
    fun get(rate: Rate): Double = active.getValue(rate)

    /** Monster EXP multiplier from level 10 on. */
    @JvmStatic
    fun getExpRate(): Int = get(Rate.EXP).toInt()

    /** Monster EXP multiplier below level 10. */
    @JvmStatic
    fun getLowLevelExpRate(): Int = get(Rate.EXP_LOW).toInt()

    @JvmStatic
    fun getDropRate(): Int = get(Rate.DROP).toInt()

    @JvmStatic
    fun getMesoRate(): Int = get(Rate.MESO).toInt()

    @JvmStatic
    fun getNxRate(): Double = get(Rate.NX)

    @JvmStatic
    fun getMaxNxPerKill(): Int = get(Rate.MAX_NX_PER_KILL).toInt()

    @JvmStatic
    fun getComboOrbExpRate(): Double = get(Rate.COMBO_ORB_EXP)

    @JvmStatic
    fun getSpellTraceRate(): Double = get(Rate.SPELL_TRACE)

    @JvmStatic
    fun getSolErdaRate(): Double = get(Rate.SOL_ERDA)
}
