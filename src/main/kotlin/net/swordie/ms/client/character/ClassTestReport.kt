package net.swordie.ms.client.character

import java.util.Locale
import java.util.TreeMap
import java.util.function.IntFunction

/**
 * What the test characters of each class did on their turns: every skill cast and how it went, the server errors
 * logged while they acted, boss runs and deaths. Kept as flat tables that load back after a restart, with a short
 * summary that lists the classes with something to look at first.
 */
class ClassTestReport {

    internal class SkillRow {
        var bound: Boolean = false
        var casts: Int = 0
        var damaged: Int = 0
        var noDamage: Int = 0
        var errors: Int = 0
        var lastError: String = ""

        fun verdict(): String {
            if (errors > 0) {
                return "error"
            }
            if (bound && casts == 0) {
                return "never cast"
            }
            if (damaged == 0 && noDamage >= NO_DAMAGE_FLAG) {
                return "no damage"
            }
            return if (casts == 0) "-" else if (damaged + noDamage == 0) "cast" else "ok"
        }
    }

    internal class ErrorRow {
        var count: Int = 0
        var first: String = ""
        var last: String = ""
    }

    internal class BossRow {
        var count: Int = 0
        var last: String = ""
    }

    internal class ClassRow(val job: Int) {
        var className: String = ""
        var bot: String = ""
        var lastSeen: String = ""
        var turns: Int = 0
        var level: Int = 0
        var deaths: Int = 0
        var playedMs: Long = 0L

        val skills: MutableMap<Int, SkillRow> = TreeMap()

        /** "where\terror" -> its count */
        val errors: MutableMap<String, ErrorRow> = LinkedHashMap()

        /** "boss\tresult" -> its count */
        val bosses: MutableMap<String, BossRow> = TreeMap()

        fun skill(id: Int): SkillRow = skills.getOrPut(id) { SkillRow() }

        fun bossCount(result: String?): Int {
            var n = 0
            for ((key, row) in bosses) {
                val r = key.substring(key.indexOf('\t') + 1)
                if (if (result == null) SKIPPED != r else result == r) {
                    n += row.count
                }
            }
            return n
        }

        fun errorCount(): Int = errors.values.sumOf { it.count }

        fun skillsWith(verdict: String): MutableList<Int> {
            val out = ArrayList<Int>()
            for ((id, row) in skills) {
                if (verdict == row.verdict()) {
                    out.add(id)
                }
            }
            return out
        }
    }

    private val rows: MutableMap<Int, ClassRow> = TreeMap()

    private fun row(job: Int): ClassRow = rows.getOrPut(job) { ClassRow(job) }

    /** A test character of this class begins a turn. */
    @Synchronized
    fun started(job: Int, className: String?, bot: String?) {
        val r = row(job)
        r.turns++
        r.className = clean(className)
        r.bot = clean(bot)
    }

    /** The character is still playing: its level now and the time since it was last seen. */
    @Synchronized
    fun seen(job: Int, level: Int, playedMs: Long, now: String?) {
        val r = row(job)
        r.level = level
        r.playedMs += maxOf(0L, playedMs)
        r.lastSeen = clean(now)
    }

    /** The skills on its keys. */
    @Synchronized
    fun bound(job: Int, skills: Collection<Int>) {
        val r = row(job)
        for (id in skills) {
            r.skill(id).bound = true
        }
    }

    /** One cast; for an attack, the damage it did. */
    @Synchronized
    fun cast(job: Int, skill: Int, attack: Boolean, dealt: Long) {
        val s = row(job).skill(skill)
        s.casts++
        if (attack) {
            if (dealt > 0) {
                s.damaged++
            } else {
                s.noDamage++
            }
        }
    }

    /** A cast that failed with an error. */
    @Synchronized
    fun skillError(job: Int, skill: Int, error: String?) {
        val s = row(job).skill(skill)
        s.errors++
        s.lastError = clean(error)
    }

    /** A server error logged while the character acted. */
    @Synchronized
    fun error(job: Int, where: String?, error: String?, now: String?) {
        val r = row(job)
        val key = clean(where) + "\t" + clean(error)
        var e = r.errors[key]
        if (e == null) {
            if (r.errors.size >= MAX_ERRORS) {
                e = r.errors.values.lastOrNull()
            } else {
                e = ErrorRow().also {
                    it.first = clean(now)
                    r.errors[key] = it
                }
            }
        }
        if (e != null) {
            e.count++
            e.last = clean(now)
        }
    }

    /** A boss run's result (won, lost, probed, no way in, skipped, ...). */
    @Synchronized
    fun boss(job: Int, boss: String?, result: String?, now: String?) {
        val b = row(job).bosses.getOrPut(clean(boss) + "\t" + clean(result)) { BossRow() }
        b.count++
        b.last = clean(now)
    }

    @Synchronized
    fun death(job: Int) {
        row(job).deaths++
    }

    /** @return turns played per class */
    @Synchronized
    fun turns(): MutableMap<Int, Int> {
        val out = TreeMap<Int, Int>()
        rows.forEach { (job, r) -> out[job] = r.turns }
        return out
    }

    /** @return what to look at for this class, worst first; empty when nothing */
    @Synchronized
    fun flags(job: Int, names: IntFunction<String>): MutableList<String> {
        val r = rows[job] ?: return ArrayList()
        val out = ArrayList<String>()
        if (r.errorCount() > 0) {
            out.add(r.errorCount().toString() + " server errors")
        }
        val errs = r.skillsWith("error")
        if (errs.isNotEmpty()) {
            out.add("skill errors: " + ids(errs, names))
        }
        val none = r.skillsWith("no damage")
        if (none.isNotEmpty()) {
            out.add("no damage: " + ids(none, names))
        }
        val never = r.skillsWith("never cast")
        if (never.isNotEmpty()) {
            out.add(never.size.toString() + " bound skills never cast")
        }
        if (r.deaths > 0) {
            out.add(r.deaths.toString() + " deaths")
        }
        if (r.bossCount(LOST) > 0) {
            out.add(r.bossCount(LOST).toString() + " boss losses")
        }
        return out
    }

    @Synchronized
    fun classesTsv(names: IntFunction<String>): MutableList<String> {
        val out = ArrayList<String>(listOf(CLASSES_HEADER))
        for (r in rows.values) {
            val flags = flags(r.job, names)
            val casts = r.skills.values.sumOf { it.casts }
            val cast = r.skills.values.count { it.casts > 0 }.toLong()
            val bound = r.skills.values.count { it.bound }.toLong()
            out.add(
                listOf(
                    r.className, r.job.toString(), r.bot, r.turns.toString(),
                    (r.playedMs / MINUTE_MS).toString(), r.level.toString(),
                    if (flags.isEmpty()) "ok" else clean(flags.joinToString("; ")), cast.toString(),
                    casts.toString(), bound.toString(), r.skillsWith("never cast").size.toString(),
                    r.skillsWith("no damage").size.toString(), r.skillsWith("error").size.toString(),
                    r.errorCount().toString(), r.bossCount(null).toString(), r.bossCount(WON).toString(),
                    r.bossCount(LOST).toString(), r.deaths.toString(), r.lastSeen,
                ).joinToString("\t"),
            )
        }
        return out
    }

    @Synchronized
    fun skillsTsv(names: IntFunction<String>): MutableList<String> {
        val out = ArrayList<String>(listOf(SKILLS_HEADER))
        for (r in rows.values) {
            for ((id, s) in r.skills) {
                out.add(
                    listOf(
                        r.className, r.job.toString(), id.toString(),
                        clean(names.apply(id)), if (s.bound) "1" else "0", s.casts.toString(),
                        s.damaged.toString(), s.noDamage.toString(), s.errors.toString(), s.verdict(),
                        s.lastError,
                    ).joinToString("\t"),
                )
            }
        }
        return out
    }

    @Synchronized
    fun bossesTsv(): MutableList<String> {
        val out = ArrayList<String>(listOf(BOSSES_HEADER))
        for (r in rows.values) {
            r.bosses.forEach { (k, b) ->
                out.add(
                    listOf(r.className, r.job.toString(), k, b.count.toString(), b.last).joinToString("\t"),
                )
            }
        }
        return out
    }

    @Synchronized
    fun errorsTsv(): MutableList<String> {
        val out = ArrayList<String>(listOf(ERRORS_HEADER))
        for (r in rows.values) {
            r.errors.forEach { (k, e) ->
                out.add(
                    listOf(
                        r.className, r.job.toString(), e.count.toString(), e.first, e.last, k,
                    ).joinToString("\t"),
                )
            }
        }
        return out
    }

    /** The summary: every class on one line, flagged ones first, then each flagged class's details. */
    @Synchronized
    fun markdown(names: IntFunction<String>, now: String?): String {
        val sb = StringBuilder("# Max-level test bots\n\n")
        sb.append("Updated ").append(now).append(". ").append(rows.size).append(" classes played. Tables: ")
            .append("maxbots.tsv (a line per class), maxbots-skills.tsv (a line per class and skill, verdict ")
            .append("error / no damage / never cast / ok / cast), maxbots-bosses.tsv, maxbots-errors.tsv.\n\n")
        sb.append("| class | job | bot | turns | minutes | level | flags |\n|---|---|---|---|---|---|---|\n")
        val flagged = ArrayList<ClassRow>()
        val fine = ArrayList<ClassRow>()
        for (r in rows.values) {
            (if (flags(r.job, names).isEmpty()) fine else flagged).add(r)
        }
        val all = ArrayList<ClassRow>(flagged)
        all.addAll(fine)
        for (r in all) {
            val f = flags(r.job, names)
            sb.append(
                String.format(
                    Locale.ROOT, "| %s | %d | %s | %d | %d | %d | %s |%n", r.className, r.job, r.bot,
                    r.turns, r.playedMs / MINUTE_MS, r.level, if (f.isEmpty()) "ok" else f.joinToString("; "),
                ),
            )
        }
        for (r in flagged) {
            sb.append("\n## ").append(r.className).append(" (").append(r.job).append(")\n\n")
            for ((id, s) in r.skills) {
                val v = s.verdict()
                if ("error" == v || "no damage" == v || "never cast" == v) {
                    sb.append(
                        String.format(
                            Locale.ROOT, "- %s %d %s: %d casts, %d with damage, %d without%s%n", v,
                            id, names.apply(id), s.casts, s.damaged, s.noDamage,
                            if (s.lastError.isEmpty()) "" else "; " + s.lastError,
                        ),
                    )
                }
            }
            r.errors.forEach { (k, e) ->
                sb.append(
                    String.format(
                        Locale.ROOT, "- error x%d (%s .. %s): %s%n", e.count,
                        e.first, e.last, k.replace('\t', ' '),
                    ),
                )
            }
            r.bosses.forEach { (k, b) ->
                sb.append(String.format(Locale.ROOT, "- boss %s x%d%n", k.replace("\t", ": "), b.count))
            }
            if (r.deaths > 0) {
                sb.append("- deaths: ").append(r.deaths).append('\n')
            }
        }
        return sb.toString()
    }

    companion object {
        const val CLASSES_HEADER: String = "# class\tjob\tbot\tturns\tminutes\tlevel\tflags\tskillsCast\tcasts" +
            "\tbound\tneverCast\tnoDamage\tskillErrors\terrors\tbossRuns\tbossWins\tbossLosses\tdeaths\tlastSeen"
        const val SKILLS_HEADER: String = "# class\tjob\tskill\tname\tbound\tcasts\tdamaged\tnoDamage\terrors" +
            "\tverdict\tlastError"
        const val BOSSES_HEADER: String = "# class\tjob\tboss\tresult\tcount\tlast"
        const val ERRORS_HEADER: String = "# class\tjob\tcount\tfirst\tlast\twhere\terror"

        /** An attack that never did damage is flagged once it has missed this many times. */
        internal const val NO_DAMAGE_FLAG: Int = 3

        /** Distinct errors kept per class (the rest only add to the count of the last one). */
        internal const val MAX_ERRORS: Int = 50

        internal const val MAX_TEXT: Int = 300
        private const val MINUTE_MS: Long = 60_000L
        private const val WON = "won"
        private const val LOST = "lost"
        private const val SKIPPED = "skipped"

        @JvmStatic
        fun clean(s: String?): String {
            if (s == null) {
                return ""
            }
            val t = s.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ').trim()
            return if (t.length > MAX_TEXT) t.substring(0, MAX_TEXT) else t
        }

        private fun ids(ids: List<Int>, names: IntFunction<String>): String {
            val out = ArrayList<String>()
            for (id in ids) {
                out.add("$id ${names.apply(id)}")
            }
            return out.joinToString(", ")
        }

        private fun body(lines: List<String>, columns: Int): MutableList<Array<String>> {
            val out = ArrayList<Array<String>>()
            for (line in lines) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue
                }
                val f = line.split("\t".toRegex()).toTypedArray()
                if (f.size >= columns) {
                    out.add(f)
                }
            }
            return out
        }

        private fun num(s: String): Int =
            try {
                s.trim().toInt()
            } catch (e: NumberFormatException) {
                0
            }

        /** The report its four tables describe (lines as written; bad lines are skipped). */
        @JvmStatic
        fun load(
            classes: List<String>,
            skills: List<String>,
            bosses: List<String>,
            errors: List<String>,
        ): ClassTestReport {
            val rep = ClassTestReport()
            for (f in body(classes, 19)) {
                val r = rep.row(num(f[1]))
                r.className = f[0]
                r.bot = f[2]
                r.turns = num(f[3])
                r.playedMs = num(f[4]) * MINUTE_MS
                r.level = num(f[5])
                r.deaths = num(f[17])
                r.lastSeen = f[18]
            }
            for (f in body(skills, 11)) {
                val r = rep.row(num(f[1]))
                r.className = if (r.className.isEmpty()) f[0] else r.className
                val s = r.skill(num(f[2]))
                s.bound = "1" == f[4]
                s.casts = num(f[5])
                s.damaged = num(f[6])
                s.noDamage = num(f[7])
                s.errors = num(f[8])
                s.lastError = f[10]
            }
            for (f in body(bosses, 6)) {
                val b = rep.row(num(f[1])).bosses.getOrPut(f[2] + "\t" + f[3]) { BossRow() }
                b.count = num(f[4])
                b.last = f[5]
            }
            for (f in body(errors, 7)) {
                val e = ErrorRow()
                e.count = num(f[2])
                e.first = f[3]
                e.last = f[4]
                rep.row(num(f[1])).errors[f[5] + "\t" + f[6]] = e
            }
            return rep
        }
    }
}
