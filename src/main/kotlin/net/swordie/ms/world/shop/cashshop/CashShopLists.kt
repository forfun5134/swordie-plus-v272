package net.swordie.ms.world.shop.cashshop

import net.swordie.ms.ServerConstants
import net.swordie.ms.connection.OutPacket
import org.apache.logging.log4j.LogManager
import java.io.IOException
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.Collections
import java.util.regex.Pattern

/**
 * The lists a Cash Shop opens with (resources/data/cashshop-lists-272.tsv, GMS v272
 * SET_CASH_SHOP): the packages, the best and new items the BEST &amp; NEW
 * page shows, the limited sale schedules and the limited goods (daily deals with a stock).
 */
object CashShopLists {
    private const val FILE = "cashshop-lists-272.tsv"

    /** Java's `split("\t", -1)`: the limit keeps trailing empty columns, which the fixed field indexes below need. */
    private val TAB = Pattern.compile("\t")
    private val SEMICOLON = Pattern.compile(";")

    @JvmRecord
    private data class Package(val key: Int, val serialNumbers: IntArray)

    @JvmRecord
    private data class Best(val itemClass: Int, val serialNumber: Int)

    @JvmRecord
    private data class Schedule(val flag: Int, val start: Long, val end: Long, val name: String)

    @JvmRecord
    private data class Limit(val serialNumber: Int, val schedules: List<Schedule>)

    @JvmRecord
    private data class Goods(
        val itemId: Int,
        val serialNumbers: IntArray,
        val state: Int,
        val originCount: Int,
        val remainCount: Int,
        val flag: Boolean,
        val conditionFlag: Int,
        val dateStart: Int,
        val dateEnd: Int,
        val hourStart: Int,
        val hourEnd: Int,
        val week: IntArray,
        val backgroundType: Int,
        val notice: String,
        val repeatMinutes: Int,
    )

    /** A Cash Shop event: its name, the record's 9 ints in read order (type first), flag and description. */
    @JvmRecord
    data class Event(val name: String, val ints: IntArray, val flag: Boolean, val description: String) {
        fun type(): Int = ints[0]
    }

    private val PACKAGES: MutableList<Package> = ArrayList()
    private val BEST: MutableList<Best> = ArrayList()
    private val LIMITS: MutableList<Limit> = ArrayList()
    private val GOODS: MutableList<Goods> = ArrayList()
    private val EVENTS: MutableList<Event> = ArrayList()

    init {
        try {
            for (line in Files.readAllLines(
                Path.of(ServerConstants.RESOURCES_DIR, "data", FILE),
                StandardCharsets.UTF_8
            )) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue
                }
                val c = TAB.split(line, -1)
                when (c[0]) {
                    "package" -> PACKAGES.add(
                        Package(c[1].toInt(), c[2].split(",").map { it.toInt() }.toIntArray())
                    )
                    "best" -> BEST.add(Best(c[1].toInt(), c[2].toInt()))
                    "limit" -> {
                        val schedules = ArrayList<Schedule>()
                        for (s in c[2].split("|")) {
                            val f = SEMICOLON.split(s, 4)
                            schedules.add(
                                Schedule(f[0].toInt(), f[1].toLong(), f[2].toLong(), f[3])
                            )
                        }
                        LIMITS.add(Limit(c[1].toInt(), schedules))
                    }
                    "goods" -> GOODS.add(
                        Goods(
                            c[1].toInt(), ints(c[2]), c[3].toInt(),
                            c[4].toInt(), c[5].toInt(), c[6] != "0", c[7].toInt(),
                            c[8].toInt(), c[9].toInt(), c[10].toInt(),
                            c[11].toInt(), ints(c[12]), c[13].toInt(), c[14],
                            c[15].toInt()
                        )
                    )
                    "event" -> EVENTS.add(Event(c[1], ints(c[2]), c[3] != "0", c[4]))
                    else -> {
                    }
                }
            }
        } catch (e: IOException) {
            LogManager.getLogger(CashShopLists::class.java).error("Could not read $FILE", e)
        }
    }

    private fun ints(csv: String): IntArray = csv.split(",").map { it.toInt() }.toIntArray()

    /** Packages: int n, n x (int key, int n, n x int serial number). */
    @JvmStatic
    fun encodePackages(out: OutPacket) {
        out.encodeInt(PACKAGES.size)
        for (p in PACKAGES) {
            out.encodeInt(p.key)
            out.encodeInt(p.serialNumbers.size)
            for (sn in p.serialNumbers) {
                out.encodeInt(sn)
            }
        }
    }

    /** The best and new items: int n, n x (byte class, int serial number). */
    @JvmStatic
    fun encodeBest(out: OutPacket) {
        out.encodeInt(BEST.size)
        for (b in BEST) {
            out.encodeByte(b.itemClass)
            out.encodeInt(b.serialNumber)
        }
    }

    /**
     * Limited sales: int n, n x (int serial number, int n, n x (int flag, FILETIME start, FILETIME end, string name)).
     */
    @JvmStatic
    fun encodeLimits(out: OutPacket) {
        out.encodeInt(LIMITS.size)
        for (l in LIMITS) {
            out.encodeInt(l.serialNumber)
            out.encodeInt(l.schedules.size)
            for (s in l.schedules) {
                out.encodeInt(s.flag)
                out.encodeLong(s.start)
                out.encodeLong(s.end)
                out.encodeString(s.name)
            }
        }
    }

    /** Limited goods: short n (0 = none), int n, n x the goods record (client 0x141396960). */
    @JvmStatic
    fun encodeGoods(out: OutPacket) {
        out.encodeShort(GOODS.size)
        if (GOODS.isEmpty()) {
            return
        }
        out.encodeInt(GOODS.size)
        for (g in GOODS) {
            out.encodeInt(g.itemId)
            out.encodeInt(g.serialNumbers.size)
            for (sn in g.serialNumbers) {
                out.encodeInt(sn)
            }
            out.encodeInt(g.state)
            out.encodeInt(g.originCount)
            out.encodeInt(g.remainCount)
            out.encodeByte(g.flag)
            out.encodeInt(g.conditionFlag)
            out.encodeInt(g.dateStart)
            out.encodeInt(g.dateEnd)
            out.encodeInt(g.hourStart)
            out.encodeInt(g.hourEnd)
            for (day in g.week) {
                out.encodeInt(day)
            }
            out.encodeByte(g.backgroundType)
            out.encodeString(g.notice)
            out.encodeInt(g.repeatMinutes)
        }
    }

    @JvmStatic
    fun events(): List<Event> = Collections.unmodifiableList(ArrayList(EVENTS))
}
