package net.swordie.ms.tools

import net.swordie.ms.util.ResetClock
import java.time.Clock
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.temporal.TemporalAdjusters
import java.util.function.Supplier

/**
 * Offline reset simulator (no game client, no database): puts ResetClock on a fake clock in a reset zone, steps it
 * across midnight and the Thursday / Monday weekly resets, and prints what every day / week key and next-reset time
 * says at each step. A key that should turn at the reset zone's midnight but doesn't (or turns at another zone's
 * midnight) is code that reads the real clock or its own time zone: those lines are marked.
 *
 * Run from the server folder after a compile: `java -cp "bin/classes;<mvn dependency:build-classpath>"
 * net.swordie.ms.tools.ResetSim [Wed date]` (Maven writes its output to bin/classes, see pom.xml).
 */
object ResetSim {

    private const val ATHENA_PIERCE_NPC = 9201234

    private var flagged = 0

    /** a key, and when it should turn: "day" (every midnight), "thu" / "mon" (that weekly reset), "" = no rule */
    private class Key(val name: String, val turns: String, val value: Supplier<String>)

    @JvmStatic
    fun main(args: Array<String>) {
        var wednesday = if (args.isNotEmpty()) LocalDate.parse(args[0]) else LocalDate.of(2026, 11, 4)
        if (wednesday.dayOfWeek != DayOfWeek.WEDNESDAY) {
            wednesday = wednesday.with(TemporalAdjusters.previousOrSame(DayOfWeek.WEDNESDAY))
        }
        val keys = keys()
        for (zid in listOf("UTC", "America/Los_Angeles")) {
            val zone = ZoneId.of(zid)
            val other = ZoneId.of(if (zid == "UTC") "America/Los_Angeles" else "UTC")
            println("== Reset zone $zid (the PC's own zone: " + ZoneId.systemDefault() + ")") // hardcode-ok
            // Wed -> Thu at the reset zone's midnight, the other zone's midnight, and Sun -> Mon
            val thursday = wednesday.plusDays(1)
            val thu = thursday.atStartOfDay(zone).toInstant()
            val thuOther = thursday.atStartOfDay(other).toInstant()
            val mon = wednesday.plusDays(5).atStartOfDay(zone).toInstant()
            step(keys, zone, "Wed->Thu at midnight $zid", thu, true, "thu")
            step(keys, zone, "Thursday midnight " + other.id + " (nothing should turn)", thuOther, false, "")
            step(keys, zone, "Sun->Mon at midnight $zid", mon, true, "mon")
            ResetClock.useForTest(zone, Clock.fixed(thu.minusSeconds(30), zone))
            println(
                "  next resets seen 30 s before Thursday: daily " + // hardcode-ok
                    wall(ResetClock.nextDailyReset(), zone) +
                    ", weekly Thu " + wall(ResetClock.nextWeeklyReset(DayOfWeek.THURSDAY), zone) +
                    ", weekly Mon " + wall(ResetClock.nextWeeklyReset(DayOfWeek.MONDAY), zone) +
                    ", monthly " + wall(ResetClock.nextMonthlyReset(), zone)
            )
            println() // hardcode-ok
        }
        // hardcode-ok: the summary line
        println(if (flagged == 0) "Everything turns with the reset clock." else "$flagged flagged line(s).")
    }

    private fun wall(millis: Long, zone: ZoneId): String =
        LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), zone).toString()

    /**
     * Prints each key 30 s before and after a boundary; at a reset boundary daily keys (and the matching weekly ones)
     * must change, elsewhere nothing may change.
     */
    private fun step(keys: List<Key>, zone: ZoneId, title: String, at: Instant, reset: Boolean, weekly: String) {
        println("  -- $title (" + LocalDateTime.ofInstant(at, ZoneOffset.UTC) + " UTC)") // hardcode-ok
        for (k in keys) {
            ResetClock.useForTest(zone, Clock.fixed(at.minusSeconds(30), zone))
            val before = safe(k.value)
            ResetClock.useForTest(zone, Clock.fixed(at.plusSeconds(30), zone))
            val after = safe(k.value)
            val changed = before != after
            val should = reset && (k.turns == "day" || k.turns == weekly)
            var mark = ""
            if (k.turns.isNotEmpty() && changed != should) {
                flagged++
                mark = if (should) {
                    "  <-- should turn here, didn't (real clock or own zone?)"
                } else {
                    "  <-- turned here, shouldn't"
                }
            }
            println(String.format("     %-38s %-26s -> %-26s%s", k.name, before, after, mark)) // hardcode-ok
        }
    }

    private fun safe(s: Supplier<String>): String =
        try {
            s.get().toString()
        } catch (t: Throwable) {
            "error: " + t.javaClass.simpleName
        }

    /**
     * A static method called by name: the keys live in classes the simulator must not link against, so a missing one
     * is a printed line, not a crash. `@JvmStatic` members are real statics on the class, so plain reflection finds
     * both a Java static and a Kotlin object's function.
     */
    private fun call(cls: String, method: String, vararg args: Any?): Supplier<String> = Supplier {
        try {
            val c = Class.forName(cls)
            for (m in c.declaredMethods) {
                if (m.name == method && m.parameterCount == args.size) {
                    m.isAccessible = true
                    return@Supplier m.invoke(null, *args).toString()
                }
            }
            "no method"
        } catch (e: Exception) {
            val t = e.cause ?: e
            "error: " + t.javaClass.simpleName
        }
    }

    private fun keys(): List<Key> {
        val p = "net.swordie.ms."
        val k = ArrayList<Key>()
        k.add(Key("ResetClock.today", "day", Supplier { ResetClock.today().toString() }))
        k.add(Key("ResetClock.weekStart(THU)", "thu", Supplier { ResetClock.weekStart(DayOfWeek.THURSDAY).toString() }))
        k.add(Key("ResetClock.weekStart(MON)", "mon", Supplier { ResetClock.weekStart(DayOfWeek.MONDAY).toString() }))
        k.add(
            Key(
                "Arcane River weekly (ArcaneWeekly)", "thu",
                call(p + "world.field.instance.instancehelper.arcane.ArcaneWeekly", "weekKey")
            )
        )
        k.add(
            Key(
                "Epic Dungeon week", "thu",
                call(p + "world.field.instance.instancehelper.epic.EpicDungeon", "weekStart")
            )
        )
        k.add(Key("Boss crystal week (ShopModule)", "thu", call(p + "handlers.life.ShopModule", "crystalWeek")))
        k.add(Key("Swordie Coin week", "thu", call(p + "client.character.SwordieCoinRewards", "week")))
        k.add(
            Key(
                "Account weekly (Thursday)", "thu",
                call(p + "client.character.AccountWeekly", "week", DayOfWeek.THURSDAY)
            )
        )
        k.add(Key("Util.getLastMonday", "mon", call(p + "util.Util", "getLastMonday")))
        k.add(Key("Util.getNextMonday", "mon", call(p + "util.Util", "getNextMonday")))
        k.add(
            Key(
                "Nihal daily trade prices", "day",
                call(p + "client.character.NihalTradeModule", "vary", ATHENA_PIERCE_NPC, 4310000, 0.5, 1.5)
            )
        ) // hardcode-ok
        return k
    }
}
