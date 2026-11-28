package net.swordie.ms.world.field.instance.instancehelper.epic;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.instance.instancehelper.epic.EpicDungeon.Dungeon;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Epic Dungeon rewards by world type in GMS: Heroic untradable fragments, Interactive tradable. */
public class EpicDungeonRewardsTest {

    private static final int SOL = 2637338, DENSE = 2638231, UNTRADABLE = 4009548, TRADABLE = 4009550;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static Char player(WorldType type) {
        GameDataAssume.wz();
        return WorldTestUtil.player(type);
    }

    @Test
    public void heroicClearRewards() {
        Char chr = player(WorldType.Reboot);
        assertArrayEquals(new int[][]{{SOL, 1}, {UNTRADABLE, 50}}, EpicDungeon.clearItems(chr, Dungeon.HIGH_MOUNTAIN));
        assertArrayEquals(new int[][]{{DENSE, 1}, {SOL, 1}, {UNTRADABLE, 65}}, EpicDungeon.clearItems(chr, Dungeon.ANGLER));
        assertArrayEquals(new int[][]{{SOL, 2}, {UNTRADABLE, 80}}, EpicDungeon.clearItems(chr, Dungeon.NIGHTMARE));
    }

    @Test
    public void interactiveClearRewards() {
        Char chr = player(WorldType.Normal);
        assertArrayEquals(new int[][]{{SOL, 1}, {TRADABLE, 15}}, EpicDungeon.clearItems(chr, Dungeon.HIGH_MOUNTAIN));
        assertArrayEquals(new int[][]{{DENSE, 1}, {SOL, 1}, {TRADABLE, 15}}, EpicDungeon.clearItems(chr, Dungeon.ANGLER));
        assertArrayEquals(new int[][]{{SOL, 2}, {TRADABLE, 15}}, EpicDungeon.clearItems(chr, Dungeon.NIGHTMARE));
    }

    @Test
    public void interactiveSolErdaBonus() {
        Char chr = player(WorldType.Normal);
        assertArrayEquals(new int[][]{{SOL, 4}, {TRADABLE, 30}}, EpicDungeon.erdaBonusItems(chr, Dungeon.HIGH_MOUNTAIN, 1));
        assertArrayEquals(new int[][]{{SOL, 8}, {TRADABLE, 60}}, EpicDungeon.erdaBonusItems(chr, Dungeon.HIGH_MOUNTAIN, 2));
        assertArrayEquals(new int[][]{{DENSE, 4}, {SOL, 4}, {TRADABLE, 30}}, EpicDungeon.erdaBonusItems(chr, Dungeon.ANGLER, 1));
        assertArrayEquals(new int[][]{{DENSE, 8}, {SOL, 8}, {TRADABLE, 60}}, EpicDungeon.erdaBonusItems(chr, Dungeon.ANGLER, 2));
        assertArrayEquals(new int[][]{{SOL, 8}, {TRADABLE, 30}}, EpicDungeon.erdaBonusItems(chr, Dungeon.NIGHTMARE, 1));
        assertArrayEquals(new int[][]{{SOL, 16}, {TRADABLE, 60}}, EpicDungeon.erdaBonusItems(chr, Dungeon.NIGHTMARE, 2));
    }

    @Test
    public void interactiveExpBonusGivesFragments() {
        Char chr = player(WorldType.Normal);
        assertArrayEquals(new int[][]{{TRADABLE, 30}}, EpicDungeon.expBonusItems(chr, 1));
        assertArrayEquals(new int[][]{{TRADABLE, 60}}, EpicDungeon.expBonusItems(chr, 2));
    }

    @Test
    public void heroicHasNoBonusRewards() {
        Char chr = player(WorldType.Reboot);
        for (Dungeon d : Dungeon.values()) {
            assertEquals(0, EpicDungeon.erdaBonusItems(chr, d, 2).length);
        }
        assertEquals(0, EpicDungeon.expBonusItems(chr, 2).length);
    }

    @Test
    public void raisingATierGivesOnlyTheDifference() {
        Char chr = player(WorldType.Normal);
        // Angler: Sol Erda bonus tier 1 -> 2 adds 4 Dense, 4 Sol Erda and 30 fragments
        assertArrayEquals(new int[][]{{DENSE, 4}, {SOL, 4}, {TRADABLE, 30}},
                EpicDungeon.bonusDelta(chr, Dungeon.ANGLER, 0, 1, 0, 2, false));
        // clear with both bonus tiers 1: fragments of the clear (15) + Sol Erda bonus (30) + EXP bonus (30)
        assertArrayEquals(new int[][]{{SOL, 5}, {TRADABLE, 75}},
                EpicDungeon.bonusDelta(chr, Dungeon.HIGH_MOUNTAIN, 0, 0, 1, 1, true));
    }

    @Test
    public void solErdaAndDenseEnergyExpireFragmentsDont() {
        assertTrue(EpicDungeon.timeLimited(SOL));
        assertTrue(EpicDungeon.timeLimited(DENSE));
        assertFalse(EpicDungeon.timeLimited(UNTRADABLE));
        assertFalse(EpicDungeon.timeLimited(TRADABLE));
    }
}
