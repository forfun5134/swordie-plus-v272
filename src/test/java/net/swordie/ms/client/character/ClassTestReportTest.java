package net.swordie.ms.client.character;

import org.junit.Test;

import java.util.List;
import java.util.function.IntFunction;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** ClassTestReport: skill verdicts, the flags a class gets, and the tables loading back unchanged after a restart. */
public class ClassTestReportTest {
    private static final int HERO = 112;
    private static final int BISHOP = 232;
    private static final int RAGING_BLOW = 1121008;
    private static final int RISING_RAGE = 1121015;
    private static final int COMBO = 1101013;
    private static final int UNUSED = 1121054;
    private static final IntFunction<String> NAMES = id -> "skill" + id;

    private static ClassTestReport sample() {
        ClassTestReport r = new ClassTestReport();
        r.started(HERO, "Hero", "Maxa");
        r.seen(HERO, 300, 125 * 60_000L, "2026-11-28 10:00:00");
        r.bound(HERO, List.of(RAGING_BLOW, RISING_RAGE, UNUSED));
        r.cast(HERO, RAGING_BLOW, true, 5_000_000L);
        r.cast(HERO, RAGING_BLOW, true, 0);
        for (int i = 0; i < ClassTestReport.NO_DAMAGE_FLAG; i++) {
            r.cast(HERO, RISING_RAGE, true, 0);
        }
        r.cast(HERO, COMBO, false, 0);
        r.skillError(HERO, COMBO, "java.lang.NullPointerException\tat Hero");
        r.error(HERO, "net.swordie.ms.handlers.AttackHandler", "NPE in attack", "2026-11-28 09:00:00");
        r.error(HERO, "net.swordie.ms.handlers.AttackHandler", "NPE in attack", "2026-11-28 09:30:00");
        r.boss(HERO, "Normal Lotus", "won", "2026-11-28 09:10:00");
        r.boss(HERO, "Hard Will", "lost", "2026-11-28 09:40:00");
        r.boss(HERO, "Extreme Kalos", "skipped", "2026-11-28 09:41:00");
        r.death(HERO);
        r.started(BISHOP, "Bishop", "Maxb");
        r.cast(BISHOP, 2321007, true, 1L);
        return r;
    }

    @Test
    public void verdictsPerSkill() {
        List<String> skills = sample().skillsTsv(NAMES);
        assertTrue(skills.contains("Hero\t112\t1121008\tskill1121008\t1\t2\t1\t1\t0\tok\t"));
        assertTrue(skills.contains("Hero\t112\t1121015\tskill1121015\t1\t3\t0\t3\t0\tno damage\t"));
        assertTrue(skills.contains("Hero\t112\t1121054\tskill1121054\t1\t0\t0\t0\t0\tnever cast\t"));
        assertTrue(skills.contains("Hero\t112\t1101013\tskill1101013\t0\t1\t0\t0\t1\terror\t"
                + "java.lang.NullPointerException at Hero"));
    }

    @Test
    public void flagsWorstFirstAndCleanClassIsOk() {
        ClassTestReport r = sample();
        assertEquals(List.of("2 server errors", "skill errors: 1101013 skill1101013",
                "no damage: 1121015 skill1121015", "1 bound skills never cast", "1 deaths", "1 boss losses"),
                r.flags(HERO, NAMES));
        assertTrue(r.flags(BISHOP, NAMES).isEmpty());
        List<String> classes = r.classesTsv(NAMES);
        assertTrue(classes.get(2).startsWith("Bishop\t232\tMaxb\t1\t0\t0\tok\t"));
        String[] hero = classes.get(1).split("\t", -1);
        assertEquals("125", hero[4]);
        assertEquals("2", hero[14]);
        assertEquals("1", hero[15]);
    }

    @Test
    public void markdownListsFlaggedClassFirst() {
        String md = sample().markdown(NAMES, "now");
        assertTrue(md.indexOf("| Hero |") < md.indexOf("| Bishop |"));
        assertTrue(md.contains("## Hero (112)"));
        assertTrue(md.contains("- error x2 (2026-11-28 09:00:00 .. 2026-11-28 09:30:00)"));
    }

    @Test
    public void tablesLoadBackUnchanged() {
        ClassTestReport r = sample();
        ClassTestReport back = ClassTestReport.load(r.classesTsv(NAMES), r.skillsTsv(NAMES), r.bossesTsv(),
                r.errorsTsv());
        assertEquals(r.classesTsv(NAMES), back.classesTsv(NAMES));
        assertEquals(r.skillsTsv(NAMES), back.skillsTsv(NAMES));
        assertEquals(r.bossesTsv(), back.bossesTsv());
        assertEquals(r.errorsTsv(), back.errorsTsv());
        assertEquals(Integer.valueOf(1), back.turns().get(HERO));
    }
}
