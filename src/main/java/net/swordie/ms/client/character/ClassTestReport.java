package net.swordie.ms.client.character;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.IntFunction;

/**
 * What the test characters of each class did on their turns: every skill cast and how it went, the server errors
 * logged while they acted, boss runs and deaths. Kept as flat tables that load back after a restart, with a short
 * summary that lists the classes with something to look at first.
 */
public final class ClassTestReport {
    public static final String CLASSES_HEADER = "# class\tjob\tbot\tturns\tminutes\tlevel\tflags\tskillsCast\tcasts"
            + "\tbound\tneverCast\tnoDamage\tskillErrors\terrors\tbossRuns\tbossWins\tbossLosses\tdeaths\tlastSeen";
    public static final String SKILLS_HEADER = "# class\tjob\tskill\tname\tbound\tcasts\tdamaged\tnoDamage\terrors"
            + "\tverdict\tlastError";
    public static final String BOSSES_HEADER = "# class\tjob\tboss\tresult\tcount\tlast";
    public static final String ERRORS_HEADER = "# class\tjob\tcount\tfirst\tlast\twhere\terror";
    /** An attack that never did damage is flagged once it has missed this many times. */
    static final int NO_DAMAGE_FLAG = 3;
    /** Distinct errors kept per class (the rest only add to the count of the last one). */
    static final int MAX_ERRORS = 50;
    static final int MAX_TEXT = 300;
    private static final long MINUTE_MS = 60_000L;
    private static final String WON = "won";
    private static final String LOST = "lost";
    private static final String SKIPPED = "skipped";

    static final class SkillRow {
        boolean bound;
        int casts, damaged, noDamage, errors;
        String lastError = "";

        String verdict() {
            if (errors > 0) {
                return "error";
            }
            if (bound && casts == 0) {
                return "never cast";
            }
            if (damaged == 0 && noDamage >= NO_DAMAGE_FLAG) {
                return "no damage";
            }
            return casts == 0 ? "-" : damaged + noDamage == 0 ? "cast" : "ok";
        }
    }

    static final class ErrorRow {
        int count;
        String first = "", last = "";
    }

    static final class BossRow {
        int count;
        String last = "";
    }

    static final class ClassRow {
        final int job;
        String className = "", bot = "", lastSeen = "";
        int turns, level, deaths;
        long playedMs;
        final Map<Integer, SkillRow> skills = new TreeMap<>();
        /** "where\terror" -> its count */
        final Map<String, ErrorRow> errors = new LinkedHashMap<>();
        /** "boss\tresult" -> its count */
        final Map<String, BossRow> bosses = new TreeMap<>();

        ClassRow(int job) {
            this.job = job;
        }

        SkillRow skill(int id) {
            return skills.computeIfAbsent(id, k -> new SkillRow());
        }

        int bossCount(String result) {
            int n = 0;
            for (var e : bosses.entrySet()) {
                String r = e.getKey().substring(e.getKey().indexOf('\t') + 1);
                if (result == null ? !SKIPPED.equals(r) : result.equals(r)) {
                    n += e.getValue().count;
                }
            }
            return n;
        }

        int errorCount() {
            return errors.values().stream().mapToInt(e -> e.count).sum();
        }

        List<Integer> skillsWith(String verdict) {
            List<Integer> out = new ArrayList<>();
            for (var e : skills.entrySet()) {
                if (verdict.equals(e.getValue().verdict())) {
                    out.add(e.getKey());
                }
            }
            return out;
        }
    }

    private final Map<Integer, ClassRow> rows = new TreeMap<>();

    private ClassRow row(int job) {
        return rows.computeIfAbsent(job, ClassRow::new);
    }

    static String clean(String s) {
        if (s == null) {
            return "";
        }
        String t = s.replace('\t', ' ').replace('\r', ' ').replace('\n', ' ').trim();
        return t.length() > MAX_TEXT ? t.substring(0, MAX_TEXT) : t;
    }

    /** A test character of this class begins a turn. */
    public synchronized void started(int job, String className, String bot) {
        ClassRow r = row(job);
        r.turns++;
        r.className = clean(className);
        r.bot = clean(bot);
    }

    /** The character is still playing: its level now and the time since it was last seen. */
    public synchronized void seen(int job, int level, long playedMs, String now) {
        ClassRow r = row(job);
        r.level = level;
        r.playedMs += Math.max(0, playedMs);
        r.lastSeen = clean(now);
    }

    /** The skills on its keys. */
    public synchronized void bound(int job, Collection<Integer> skills) {
        ClassRow r = row(job);
        for (int id : skills) {
            r.skill(id).bound = true;
        }
    }

    /** One cast; for an attack, the damage it did. */
    public synchronized void cast(int job, int skill, boolean attack, long dealt) {
        SkillRow s = row(job).skill(skill);
        s.casts++;
        if (attack) {
            if (dealt > 0) {
                s.damaged++;
            } else {
                s.noDamage++;
            }
        }
    }

    /** A cast that failed with an error. */
    public synchronized void skillError(int job, int skill, String error) {
        SkillRow s = row(job).skill(skill);
        s.errors++;
        s.lastError = clean(error);
    }

    /** A server error logged while the character acted. */
    public synchronized void error(int job, String where, String error, String now) {
        ClassRow r = row(job);
        String key = clean(where) + "\t" + clean(error);
        ErrorRow e = r.errors.get(key);
        if (e == null) {
            if (r.errors.size() >= MAX_ERRORS) {
                e = r.errors.values().stream().reduce((a, b) -> b).orElse(null);
            } else {
                e = new ErrorRow();
                e.first = clean(now);
                r.errors.put(key, e);
            }
        }
        if (e != null) {
            e.count++;
            e.last = clean(now);
        }
    }

    /** A boss run's result (won, lost, probed, no way in, skipped, ...). */
    public synchronized void boss(int job, String boss, String result, String now) {
        BossRow b = row(job).bosses.computeIfAbsent(clean(boss) + "\t" + clean(result), k -> new BossRow());
        b.count++;
        b.last = clean(now);
    }

    public synchronized void death(int job) {
        row(job).deaths++;
    }

    /** @return turns played per class */
    public synchronized Map<Integer, Integer> turns() {
        Map<Integer, Integer> out = new TreeMap<>();
        rows.forEach((job, r) -> out.put(job, r.turns));
        return out;
    }

    private static String ids(List<Integer> ids, IntFunction<String> names) {
        List<String> out = new ArrayList<>();
        for (int id : ids) {
            out.add(id + " " + names.apply(id));
        }
        return String.join(", ", out);
    }

    /** @return what to look at for this class, worst first; empty when nothing */
    public synchronized List<String> flags(int job, IntFunction<String> names) {
        ClassRow r = rows.get(job);
        List<String> out = new ArrayList<>();
        if (r == null) {
            return out;
        }
        if (r.errorCount() > 0) {
            out.add(r.errorCount() + " server errors");
        }
        List<Integer> errs = r.skillsWith("error");
        if (!errs.isEmpty()) {
            out.add("skill errors: " + ids(errs, names));
        }
        List<Integer> none = r.skillsWith("no damage");
        if (!none.isEmpty()) {
            out.add("no damage: " + ids(none, names));
        }
        List<Integer> never = r.skillsWith("never cast");
        if (!never.isEmpty()) {
            out.add(never.size() + " bound skills never cast");
        }
        if (r.deaths > 0) {
            out.add(r.deaths + " deaths");
        }
        if (r.bossCount(LOST) > 0) {
            out.add(r.bossCount(LOST) + " boss losses");
        }
        return out;
    }

    public synchronized List<String> classesTsv(IntFunction<String> names) {
        List<String> out = new ArrayList<>(List.of(CLASSES_HEADER));
        for (ClassRow r : rows.values()) {
            List<String> flags = flags(r.job, names);
            int casts = r.skills.values().stream().mapToInt(s -> s.casts).sum();
            long cast = r.skills.values().stream().filter(s -> s.casts > 0).count();
            long bound = r.skills.values().stream().filter(s -> s.bound).count();
            out.add(String.join("\t", r.className, String.valueOf(r.job), r.bot, String.valueOf(r.turns),
                    String.valueOf(r.playedMs / MINUTE_MS), String.valueOf(r.level),
                    flags.isEmpty() ? "ok" : clean(String.join("; ", flags)), String.valueOf(cast),
                    String.valueOf(casts), String.valueOf(bound), String.valueOf(r.skillsWith("never cast").size()),
                    String.valueOf(r.skillsWith("no damage").size()), String.valueOf(r.skillsWith("error").size()),
                    String.valueOf(r.errorCount()), String.valueOf(r.bossCount(null)), String.valueOf(r.bossCount(WON)),
                    String.valueOf(r.bossCount(LOST)), String.valueOf(r.deaths), r.lastSeen));
        }
        return out;
    }

    public synchronized List<String> skillsTsv(IntFunction<String> names) {
        List<String> out = new ArrayList<>(List.of(SKILLS_HEADER));
        for (ClassRow r : rows.values()) {
            for (var e : r.skills.entrySet()) {
                SkillRow s = e.getValue();
                out.add(String.join("\t", r.className, String.valueOf(r.job), String.valueOf(e.getKey()),
                        clean(names.apply(e.getKey())), s.bound ? "1" : "0", String.valueOf(s.casts),
                        String.valueOf(s.damaged), String.valueOf(s.noDamage), String.valueOf(s.errors), s.verdict(),
                        s.lastError));
            }
        }
        return out;
    }

    public synchronized List<String> bossesTsv() {
        List<String> out = new ArrayList<>(List.of(BOSSES_HEADER));
        for (ClassRow r : rows.values()) {
            r.bosses.forEach((k, b) -> out.add(String.join("\t", r.className, String.valueOf(r.job), k,
                    String.valueOf(b.count), b.last)));
        }
        return out;
    }

    public synchronized List<String> errorsTsv() {
        List<String> out = new ArrayList<>(List.of(ERRORS_HEADER));
        for (ClassRow r : rows.values()) {
            r.errors.forEach((k, e) -> out.add(String.join("\t", r.className, String.valueOf(r.job),
                    String.valueOf(e.count), e.first, e.last, k)));
        }
        return out;
    }

    /** The summary: every class on one line, flagged ones first, then each flagged class's details. */
    public synchronized String markdown(IntFunction<String> names, String now) {
        StringBuilder sb = new StringBuilder("# Max-level test bots\n\n");
        sb.append("Updated ").append(now).append(". ").append(rows.size()).append(" classes played. Tables: ")
                .append("maxbots.tsv (a line per class), maxbots-skills.tsv (a line per class and skill, verdict ")
                .append("error / no damage / never cast / ok / cast), maxbots-bosses.tsv, maxbots-errors.tsv.\n\n");
        sb.append("| class | job | bot | turns | minutes | level | flags |\n|---|---|---|---|---|---|---|\n");
        List<ClassRow> flagged = new ArrayList<>();
        List<ClassRow> fine = new ArrayList<>();
        for (ClassRow r : rows.values()) {
            (flags(r.job, names).isEmpty() ? fine : flagged).add(r);
        }
        List<ClassRow> all = new ArrayList<>(flagged);
        all.addAll(fine);
        for (ClassRow r : all) {
            List<String> f = flags(r.job, names);
            sb.append(String.format(Locale.ROOT, "| %s | %d | %s | %d | %d | %d | %s |%n", r.className, r.job, r.bot,
                    r.turns, r.playedMs / MINUTE_MS, r.level, f.isEmpty() ? "ok" : String.join("; ", f)));
        }
        for (ClassRow r : flagged) {
            sb.append("\n## ").append(r.className).append(" (").append(r.job).append(")\n\n");
            for (var e : r.skills.entrySet()) {
                SkillRow s = e.getValue();
                String v = s.verdict();
                if ("error".equals(v) || "no damage".equals(v) || "never cast".equals(v)) {
                    sb.append(String.format(Locale.ROOT, "- %s %d %s: %d casts, %d with damage, %d without%s%n", v,
                            e.getKey(), names.apply(e.getKey()), s.casts, s.damaged, s.noDamage,
                            s.lastError.isEmpty() ? "" : "; " + s.lastError));
                }
            }
            r.errors.forEach((k, e) -> sb.append(String.format(Locale.ROOT, "- error x%d (%s .. %s): %s%n", e.count,
                    e.first, e.last, k.replace('\t', ' '))));
            r.bosses.forEach((k, b) -> sb.append(String.format(Locale.ROOT, "- boss %s x%d%n", k.replace("\t", ": "),
                    b.count)));
            if (r.deaths > 0) {
                sb.append("- deaths: ").append(r.deaths).append('\n');
            }
        }
        return sb.toString();
    }

    private static List<String[]> body(List<String> lines, int columns) {
        List<String[]> out = new ArrayList<>();
        for (String line : lines) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t", -1);
            if (f.length >= columns) {
                out.add(f);
            }
        }
        return out;
    }

    private static int num(String s) {
        try {
            return Integer.parseInt(s.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /** The report its four tables describe (lines as written; bad lines are skipped). */
    public static ClassTestReport load(List<String> classes, List<String> skills, List<String> bosses,
                                       List<String> errors) {
        ClassTestReport rep = new ClassTestReport();
        for (String[] f : body(classes, 19)) {
            ClassRow r = rep.row(num(f[1]));
            r.className = f[0];
            r.bot = f[2];
            r.turns = num(f[3]);
            r.playedMs = num(f[4]) * MINUTE_MS;
            r.level = num(f[5]);
            r.deaths = num(f[17]);
            r.lastSeen = f[18];
        }
        for (String[] f : body(skills, 11)) {
            ClassRow r = rep.row(num(f[1]));
            r.className = r.className.isEmpty() ? f[0] : r.className;
            SkillRow s = r.skill(num(f[2]));
            s.bound = "1".equals(f[4]);
            s.casts = num(f[5]);
            s.damaged = num(f[6]);
            s.noDamage = num(f[7]);
            s.errors = num(f[8]);
            s.lastError = f[10];
        }
        for (String[] f : body(bosses, 6)) {
            BossRow b = rep.row(num(f[1])).bosses.computeIfAbsent(f[2] + "\t" + f[3], k -> new BossRow());
            b.count = num(f[4]);
            b.last = f[5];
        }
        for (String[] f : body(errors, 7)) {
            ErrorRow e = new ErrorRow();
            e.count = num(f[2]);
            e.first = f[3];
            e.last = f[4];
            rep.row(num(f[1])).errors.put(f[5] + "\t" + f[6], e);
        }
        return rep;
    }
}
