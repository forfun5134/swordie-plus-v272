package net.swordie.ms.client.character;

import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.BaseStat;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

/** @optimize raises the Hyper Stat levels that add the most damage per point, as the gear score weighs them. */
public class HyperStatPlannerTest {

    private static final short HERO = 112;
    private static final int STR = SkillConstants.HYPER_STAT_STR;
    private static final int DEX = SkillConstants.HYPER_STAT_DEX;
    private static final int CRIT_RATE = SkillConstants.HYPER_STAT_CRITICAL_RATE;
    private static final int CRIT_DAMAGE = 80000410;
    private static final int IED = 80000412;
    private static final int DAMAGE = 80000413;
    private static final int BOSS = 80000414;
    private static final int ATT = 80000419;
    private static final int NORMAL = 80000422;
    private static final int[] ALL = {STR, DEX, CRIT_RATE, CRIT_DAMAGE, IED, DAMAGE, BOSS, ATT, NORMAL,
            Job.HYPER_STAT_ARCANE_FORCE};
    private static final int MAX_LEVEL = 15;

    private Char chr;
    private final Map<Integer, Skill> skills = new HashMap<>();
    private final Map<BaseStat, Integer> totals = new HashMap<>();

    private final HyperStatPlanner.Effects effects = (id, level) -> {
        Map<BaseStat, Integer> m = new HashMap<>();
        if (level > 0) {
            switch (id) {
                case STR -> m.put(BaseStat.str, 30 * level);
                case DEX -> m.put(BaseStat.dex, 30 * level);
                case CRIT_RATE -> m.put(BaseStat.cr, level);
                case CRIT_DAMAGE -> m.put(BaseStat.crDmg, level);
                case IED -> m.put(BaseStat.ied, 3 * level);
                case DAMAGE -> m.put(BaseStat.damR, 3 * level);
                case BOSS -> m.put(BaseStat.bd, 3 * level);
                case ATT -> m.put(BaseStat.pad, 3 * level);
                case NORMAL -> m.put(BaseStat.nbd, 3 * level);
                default -> {
                }
            }
        }
        return m;
    };

    @Before
    public void setUp() {
        chr = mock(Char.class, CALLS_REAL_METHODS);
        doReturn(HERO).when(chr).getJob();
        doAnswer(i -> totals.getOrDefault((BaseStat) i.getArgument(0), 0)).when(chr).getTotalStat(any(BaseStat.class));
        doAnswer(i -> skills.computeIfAbsent(i.getArgument(0), id -> {
            Skill s = new Skill();
            s.setSkillId(id);
            s.setMaxLevel(MAX_LEVEL);
            return s;
        })).when(chr).getSkill(anyInt(), eq(true));
        totals.put(BaseStat.str, 20000);
        totals.put(BaseStat.pad, 12000);
        totals.put(BaseStat.damR, 100);
        totals.put(BaseStat.bd, 200);
    }

    private int next(int requiredArc, int ownArc) {
        return HyperStatPlanner.next(chr, ids(), 1000, effects, ownArc, requiredArc);
    }

    private List<Integer> ids() {
        List<Integer> l = new ArrayList<>();
        for (int id : ALL) {
            l.add(id);
        }
        return l;
    }

    private int raise() {
        int id = next(0, 0);
        if (id != 0) {
            skills.get(id).setCurrentLevel(skills.get(id).getCurrentLevel() + 1);
        }
        return id;
    }

    @Test
    public void damageLinesComeBeforeFlatMainStat() {
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            order.add(raise());
        }
        for (int id : order) {
            Assert.assertTrue("flat stat or dead line picked early: " + id,
                    id == BOSS || id == IED || id == CRIT_DAMAGE || id == DAMAGE || id == ATT);
        }
        Assert.assertTrue(order.contains(BOSS));
        Assert.assertTrue(order.contains(IED));
    }

    @Test
    public void normalMonsterDamageAndSecondaryStatNeverLead() {
        for (int i = 0; i < 20; i++) {
            int id = raise();
            Assert.assertNotEquals(NORMAL, id);
            Assert.assertNotEquals(DEX, id);
        }
    }

    @Test
    public void criticalRateStopsAtTheCap() {
        totals.put(BaseStat.cr, 100);
        for (int i = 0; i < 150; i++) {
            Assert.assertNotEquals(CRIT_RATE, raise());
        }
    }

    @Test
    public void criticalRateCountsBelowTheCap() {
        totals.put(BaseStat.cr, 0);
        boolean picked = false;
        for (int i = 0; i < 150; i++) {
            picked |= raise() == CRIT_RATE;
        }
        Assert.assertTrue(picked);
    }

    @Test
    public void arcanePowerIsWorthNothingWhenArcIsEnough() {
        for (int i = 0; i < 150; i++) {
            Assert.assertNotEquals(Job.HYPER_STAT_ARCANE_FORCE, next(1320, 1320));
            raise();
        }
    }

    @Test
    public void arcanePowerCountsWhileShortOfTheArea() {
        Assert.assertEquals(Job.HYPER_STAT_ARCANE_FORCE, next(1000, 695));
    }

    @Test
    public void nothingIsPickedWithoutPoints() {
        Assert.assertEquals(0, HyperStatPlanner.next(chr, ids(), 0, effects, 0, 0));
    }
}
