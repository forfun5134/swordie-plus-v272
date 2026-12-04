package net.swordie.ms.loaders

import net.swordie.ms.ServerConstants
import org.apache.logging.log4j.LogManager
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Function
import java.util.function.Supplier

/**
 * Content tables kept out of the Java code: resources/data/&lt;name&gt;.tsv, tab-separated, one header row naming the
 * columns, # starts a comment line; cells are taken as written (a note column is just another column). Read on first use and again after
 * [clear] (Server.clearCache, the admin "clear cache" action).
 */
class DataTable private constructor(
    private val name: String,
    private val columns: Map<String, Int>,
    private val rows: MutableList<Row>,
) {

    /** one row; cells are read by column name */
    inner class Row internal constructor(
        private val cells: Array<String>,
        private val line: Int,
    ) {
        fun str(column: String): String {
            val i = columns[column] ?: throw IllegalArgumentException("$name.tsv has no column $column")
            return if (i < cells.size) cells[i] else ""
        }

        fun has(column: String): Boolean = !str(column).isBlank()

        fun i(column: String): Int = str(column).trim().toInt()

        /** the int, or def when the cell is empty */
        fun i(column: String, def: Int): Int = if (has(column)) i(column) else def

        fun l(column: String): Long = str(column).trim().toLong()

        fun d(column: String): Double = str(column).trim().toDouble()

        fun b(column: String): Boolean {
            val s = str(column).trim()
            return s == "1" || s.equals("true", ignoreCase = true) || s.equals("y", ignoreCase = true)
        }

        /** a comma-separated list of ints (empty cell: none) */
        fun ints(column: String): IntArray {
            val s = str(column).trim()
            if (s.isEmpty()) {
                return IntArray(0)
            }
            return s.split(",").map { it.trim().toInt() }.toIntArray()
        }

        fun line(): Int = line
    }

    fun name(): String = name

    fun rows(): MutableList<Row> = rows

    companion object {
        private val log = LogManager.getLogger(DataTable::class.java)

        @JvmField
        val DIR: Path = Path.of(ServerConstants.RESOURCES_DIR, "data")

        private val CACHES = CopyOnWriteArrayList<Cached<*>>()

        /** Java's split("\t", -1): trailing empty cells are kept (Kotlin's split drops them). */
        private fun splitKeepingTrailing(line: String): Array<String> {
            val parts = line.split("\t").toMutableList()
            var trailing = 0
            var i = line.length - 1
            while (i >= 0 && line[i] == '\t') {
                trailing++
                i--
            }
            repeat(trailing) { parts.add("") }
            return parts.toTypedArray()
        }

        /** Reads resources/data/&lt;name&gt;.tsv now (no cache); a missing or broken file throws. */
        @JvmStatic
        fun read(name: String): DataTable = read(DIR.resolve("$name.tsv"), name)

        /** Reads one table file in this format from anywhere (no cache); a missing or broken file throws. */
        @JvmStatic
        fun read(file: Path, name: String): DataTable {
            try {
                val lines = Files.readAllLines(file, StandardCharsets.UTF_8)
                var cols: MutableMap<String, Int>? = null
                val rows = ArrayList<Row>()
                var t: DataTable? = null
                for (n in lines.indices) {
                    val line = lines[n]
                    if (line.isBlank() || line.trimStart().startsWith("#")) {
                        continue
                    }
                    val cells = splitKeepingTrailing(line)
                    if (cols == null) {
                        cols = LinkedHashMap()
                        for (i in cells.indices) {
                            cols.put(cells[i].trim(), i)
                        }
                        t = DataTable(name, java.util.Collections.unmodifiableMap(cols), rows)
                        continue
                    }
                    rows.add(t!!.Row(cells, n + 1))
                }
                if (t == null) {
                    throw IllegalStateException("$file has no header row")
                }
                return t
            } catch (e: java.io.IOException) {
                throw IllegalStateException("Could not read $file", e)
            }
        }

        /**
         * A value built from one table, rebuilt on first use after [clear]. When the file can't be read the last
         * good value stays (or the build of an empty table on the first read).
         */
        @JvmStatic
        fun <T> cached(name: String, build: Function<DataTable, T>): Supplier<T> {
            val c = Cached(name, build)
            CACHES.add(c)
            return c
        }

        /** Every cached table is read again on its next use. */
        @JvmStatic
        fun clear() {
            for (c in CACHES) {
                c.stale = true
            }
        }

        private class Cached<T>(private val name: String, private val build: Function<DataTable, T>) : Supplier<T> {
            @Volatile
            private var value: T? = null

            @Volatile
            var stale: Boolean = true

            override fun get(): T {
                if (stale) {
                    synchronized(this) {
                        if (stale) {
                            try {
                                value = build.apply(read(name))
                            } catch (e: RuntimeException) {
                                log.error("Could not load data table $name" + (if (value != null) "; the old one stays" else ""), e)
                                if (value == null) {
                                    value = build.apply(DataTable(name, emptyMap(), ArrayList()))
                                }
                            }
                            stale = false
                        }
                    }
                }
                @Suppress("UNCHECKED_CAST")
                return value as T
            }
        }
    }
}
