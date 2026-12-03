package net.swordie.ms.tools

import net.swordie.ms.ServerConstants
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.connection.packet.GmsLoginTables
import net.swordie.ms.constants.FeatureValues
import net.swordie.ms.constants.GameConstants
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.constants.ServerFeatures
import net.swordie.ms.enums.ItemGrade
import net.swordie.ms.handlers.item.ItemHandlerModule
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.world.settings.WorldFeatureStore
import net.swordie.orm.connection.HikariCPDataSource
import java.io.File
import java.sql.Connection
import java.sql.SQLException
import java.util.EnumMap

/**
 * Offline roll harness (no game client, no database writes): rolls cubes, flames and Star Force N times through the
 * real server code and prints the measured rates next to the GMS numbers we use. A rate more than 4 standard errors
 * off is marked "<-- MISMATCH".
 *
 * Run from the server folder after a compile: `java -cp "bin/classes;<mvn dependency:build-classpath>"
 * net.swordie.ms.tools.RollTest --world <id> [--server] [N] [item]` (Maven writes its output to bin/classes, see
 * pom.xml).
 *
 * Uses the dat files (dat/equips.dat, dat/itemOptions.dat) and reads the database (the game settings of the world
 * named by --world), so with --server the rates are what that world rolls (luck_boost, prime_line_chance...). Each
 * world has its own settings, so there is no server-wide choice to fall back on.
 */
object RollTest {

    private const val ABSOLAB_KNIGHT_HELM = 1004422
    private const val WORLD_OPTION = "--world"
    private const val SERVER_OPTION = "--server"
    private const val USAGE_ERROR = 2

    /** The settings that change roll odds, set to the official servers' values without --server. */
    private val ROLL_ODDS = arrayOf(ServerFeatures.Feature.LUCK_BOOST, ServerFeatures.Feature.PRIME_LINE_CHANCE)

    private var n = 200_000
    private var mismatches = 0
    private lateinit var settings: FeatureValues

    // GMS v271 Star Force window, standard mode (slider 1), as GMS 271.3-271.5 sends it (EQUIPMENT_ENCHANT 52):
    // {success, destroyed share of a failure}, out of 1000, for stars 0-18
    private val GMS_SF = arrayOf(
        intArrayOf(950, 0), intArrayOf(900, 0), intArrayOf(850, 0), intArrayOf(850, 0), intArrayOf(800, 0),
        intArrayOf(750, 0), intArrayOf(700, 0), intArrayOf(650, 0), intArrayOf(600, 0), intArrayOf(550, 0),
        intArrayOf(500, 0), intArrayOf(450, 0), intArrayOf(400, 0), intArrayOf(350, 0), intArrayOf(300, 0),
        intArrayOf(300, 30), intArrayOf(300, 30), intArrayOf(150, 80), intArrayOf(150, 80),
    )

    @JvmStatic
    fun main(argv: Array<String>) {
        val server = argv.contains(SERVER_OPTION)
        val worldOption = argv.indexOf(WORLD_OPTION)
        val worldId: Int
        try {
            worldId = worldId(argv)
        } catch (e: IllegalArgumentException) {
            println(e.message)
            System.exit(USAGE_ERROR)
            return
        }
        // everything but the --world option and its value, and the --server flag: N and the item id
        val args = ArrayList<String>(argv.size)
        for (i in argv.indices) {
            if (i != worldOption && i != worldOption + 1 && argv[i] != SERVER_OPTION) {
                args.add(argv[i])
            }
        }
        if (args.isNotEmpty()) {
            n = args[0].toInt()
        }
        val itemId = if (args.size > 1) args[1].toInt() else ABSOLAB_KNIGHT_HELM // AbsoLab Knight Helm, Lv 160
        // read-only: the world's game settings
        DatabaseManager.init()
        val world = worldSettings(worldId)
        settings = if (server) world else officialOdds(world)
        println(
            if (server) {
                "Settings: world $worldId's (luck_boost etc.)"
            } else {
                "Settings: official odds (luck_boost 100, no prime/third-line overrides) over world $worldId's; " +
                    "--server for its own"
            }
        ) // hardcode-ok
        ItemData.loadItemOptions(File(ServerConstants.DAT_DIR + "/itemOptions.dat"), true)
        val base = ItemData.getEquipDeepCopy(itemId, false) ?: run {
            println("No equip $itemId in " + ServerConstants.DAT_DIR) // hardcode-ok
            return
        }
        println(
            String.format(
                "RollTest: %,d rolls each, item %d (Lv %d, %d slots)%n%n", n, itemId, base.getReqLevel(), base.getTuc()
            )
        ) // hardcode-ok
        cubes(base)
        flames()
        starForce(base)
        println(if (mismatches == 0) "\nNo mismatches." else "\n$mismatches mismatch(es).") // hardcode-ok
        System.exit(0) // the database pool's threads
    }

    /**
     * @return the world named by --world: each world has its own settings, so there is no default one
     * @throws IllegalArgumentException --world is missing or isn't followed by a world number; the message says how
     */
    @JvmStatic
    fun worldId(argv: Array<String>): Int {
        val option = argv.indexOf(WORLD_OPTION)
        val usage = "RollTest needs $WORLD_OPTION <id>: the number of the world whose game settings it rolls with " +
            "(e.g. 1 for Bera, 45 for Kronos)."
        if (option < 0 || option + 1 >= argv.size) {
            throw IllegalArgumentException(usage)
        }
        return try {
            argv[option + 1].toInt()
        } catch (e: NumberFormatException) {
            throw IllegalArgumentException(usage + " Got \"" + argv[option + 1] + "\".", e)
        }
    }

    /** @return the world's saved game settings: what it plays with now, or from its next start for a restart one */
    @Throws(SQLException::class)
    private fun worldSettings(worldId: Int): FeatureValues {
        // read in the connection's transaction, then rolled back: nothing is written
        val profile: WorldFeatureStore.Profile? = HikariCPDataSource.getConnection().use { con: Connection ->
            val read = WorldFeatureStore.read(con, worldId)
            con.rollback()
            read
        }
        if (profile == null) {
            println("World $worldId has no game settings yet: start the server once to set them up.") // hardcode-ok
            System.exit(USAGE_ERROR)
            throw IllegalStateException("world $worldId has no game settings")
        }
        return profile.saved()
    }

    /** In memory only (never saved): the world's settings with the ones that change roll odds at official values. */
    private fun officialOdds(world: FeatureValues): FeatureValues {
        val m = EnumMap<ServerFeatures.Feature, Any>(world.values())
        for (f in ROLL_ODDS) {
            m[f] = f.vanillaValue
        }
        return FeatureValues(m)
    }

    /** prints one rate line; expected and measured are fractions */
    private fun line(what: String, expected: Double, hits: Long, trials: Long) {
        val got = hits.toDouble() / trials
        val se = Math.sqrt(Math.max(expected * (1 - expected), 1e-9) / trials)
        val off = Math.abs(got - expected) > 4 * se + 1e-6
        if (off) {
            mismatches++
        }
        println(
            String.format(
                "  %-44s expected %8.4f%%  measured %8.4f%%%s", what, expected * 100, got * 100,
                if (off) "  <-- MISMATCH" else ""
            )
        ) // hardcode-ok
    }

    // ------------------------------------------------------------------------------------------------ cubes

    private val CUBES = arrayOf(
        intArrayOf(ItemConstants.RED_CUBE, 0), intArrayOf(ItemConstants.BLACK_CUBE, 0),
        intArrayOf(ItemConstants.BONUS_POT_CUBE, 1),
        intArrayOf(-1, 0), intArrayOf(-2, 1), // the Enhance window's meso reset (potential / bonus potential)
    )
    private val GRADES = arrayOf("Rare", "Epic", "Unique", "Legendary")

    private fun cubes(base: Equip) {
        println(
            "== Cubes (expected = ItemConstants tables, GMS published rates): rank-up per use (ceiling reset every " +
                "roll), and with the ceiling kept"
        ) // hardcode-ok
        for (c in CUBES) {
            val cube = c[0]
            val bonus = c[1] == 1
            val rates = ItemConstants.getCubeTierUpRates(cube)
            val name = when (cube) {
                -1 -> "Meso reset (potential)"
                -2 -> "Meso reset (bonus)"
                else -> cube.toString() // the item id, as the Java printed it
            }
            var g = 1
            while (g <= rates.size && g <= 3) {
                val e = base.deepCopy()
                var ups = 0L
                var upsCeiling = 0L
                val prime = LongArray(3)
                var kept = 0L
                for (i in 0 until n) {
                    setGrade(e, g, bonus)
                    e.setCubeCeiling(bonus, 0)
                    if (ItemHandlerModule.rollPotentialInPlace(e, cube, bonus, settings)) {
                        ups++
                    } else {
                        kept++
                        for (l in 0 until 3) {
                            if (optionTier(e.getOption(l, bonus)) == g) {
                                prime[l]++
                            }
                        }
                    }
                }
                val f = base.deepCopy()
                setGrade(f, g, bonus)
                f.setCubeCeiling(bonus, 0)
                for (i in 0 until n) {
                    if (ItemHandlerModule.rollPotentialInPlace(f, cube, bonus, settings)) {
                        upsCeiling++
                        setGrade(f, g, bonus)
                    }
                }
                line(name + " " + GRADES[g - 1] + " -> " + GRADES[g], rates[g - 1] / 1e6, ups, n.toLong())
                println(
                    String.format(
                        "  %-44s %33s  measured %8.4f%%", "  with the ceiling (effective)", "",
                        100.0 * upsCeiling / n
                    )
                ) // hardcode-ok
                if (kept > 0) {
                    for (l in 1 until 3) {
                        val p = ItemConstants.getPrimeLineChance(cube, bonus, l, gradeVal(g).toInt(), settings)
                        line(
                            "  line " + (l + 1) + " at " + GRADES[g - 1] + " (prime, by option id)", p / 1e6,
                            prime[l], kept
                        )
                    }
                }
                g++
            }
        }
        println() // hardcode-ok
    }

    private fun gradeVal(hidden: Int): Short = (ItemGrade.Rare.getVal().toInt() + hidden - 1).toShort()

    private fun setGrade(e: Equip, hidden: Int, bonus: Boolean) {
        if (bonus) {
            e.setHiddenOptionBonus(hidden.toShort(), 100)
        } else {
            e.setHiddenOptionBase(hidden.toShort(), 100)
        }
        e.releaseOptions(bonus, settings)
    }

    /** an option's tier from its id (1xxxx rare .. 4xxxx legendary), 0 if unknown */
    private fun optionTier(option: Int): Int {
        val t = (option % 100000) / 10000
        return if (t in 1..4) t else 0
    }

    // ------------------------------------------------------------------------------------------------ flames

    @Throws(Exception::class)
    private fun flames() {
        println(
            "== Flames: tier odds (boss items; ordinary items are 2 tiers lower). Expected = GMS's optionVarProb row " +
                "of the flame's createType"
        ) // hardcode-ok
        val roll = Equip::class.java.getDeclaredMethod(
            "rollFlameTier", Int::class.javaPrimitiveType, FeatureValues::class.java
        )
        roll.isAccessible = true
        val names = arrayOf("Powerful", "Eternal", "RED", "Abyssal", "Lava Stone")
        val types = intArrayOf(6, 7, 8, 12, 21)
        for (k in types.indices) {
            val gms = GmsLoginTables.flameTierOdds(types[k])
            val count = LongArray(10)
            for (i in 0 until n) {
                count[(roll.invoke(null, types[k], settings) as Int)]++
            }
            for (t in gms.indices) {
                line(names[k] + " tier " + (3 + t), gms[t] / 100.0, count[3 + t], n.toLong())
            }
        }
        println("  (drops call randomizeFlameStats(true), so they roll with the Eternal odds)") // hardcode-ok
        println() // hardcode-ok
    }

    // ------------------------------------------------------------------------------------------------ Star Force

    private fun starForce(base: Equip) {
        println(
            "== Star Force: standard mode, no Safeguard. Window rate vs GMS, then rolls (success x1.05 since Star " +
                "Catching was folded in)"
        ) // hardcode-ok
        val max = Math.min(GameConstants.getMaxStars(base), 29)
        for (star in 0 until max) {
            val e = base.deepCopy()
            e.setChuc(star.toShort())
            val ch = GameConstants.starForceChances(e, 0, false, false, settings)
            if (star < GMS_SF.size && (ch[0] != GMS_SF[star][0] || ch[1] != GMS_SF[star][1])) {
                mismatches++
                println(
                    String.format(
                        "  %2d stars: sent %d/%d but GMS sends %d/%d  <-- MISMATCH", star, ch[0], ch[1],
                        GMS_SF[star][0], GMS_SF[star][1]
                    )
                ) // hardcode-ok
            }
            var ok = 0L
            var boom = 0L
            for (i in 0 until n) {
                when (GameConstants.rollStarForce(ch, true)) {
                    1 -> ok++
                    2 -> boom++
                }
            }
            val shown = Math.min(1.0, ch[0] * 1.05 / 1000)
            line(String.format("%2d -> %2d success (sent %d)", star, star + 1, ch[0]), shown, ok, n.toLong())
            if (ch[1] > 0) {
                line(
                    String.format("%2d -> destroyed (share %d)", star, ch[1]),
                    (1 - shown) * ch[1] / 1000.0, boom, n.toLong()
                )
            }
        }
    }
}
