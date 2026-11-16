package net.swordie.ms.life.mob.boss.will;

import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Test;

/** Will's tests start as GMS starts them: as soon as the HP sits on the block, not at the next timer. */
public class WillPhaseTest {

    private static final long HP = 1_000_000L;

    private static Mob will(Field field, int templateId, long hp, int... blocks) {
        var info = new MobInfo(templateId);
        var mob = new Mob(templateId) {
            @Override
            public MobInfo getMobInfo() {
                return info;
            }
        };
        mob.setMaxHp(HP);
        mob.setHp(hp);
        for (int block : blocks) {
            mob.addHpTriggerBlockPerc(block);
        }
        field.addLife(mob);
        return mob;
    }

    @Test
    public void hpBlockIsReachedOnlyAtTheBlock() {
        var field = new Field(BossConstants.WILL_EASY_FIELD_P1);
        Assert.assertTrue(will(field, BossConstants.EASY_BLUE_WILL_P1, HP / 2, 50, 1).isAtHpTriggerBlock());
        Assert.assertFalse(will(field, BossConstants.EASY_PURPLE_WILL_P1, HP / 2 + 1, 50, 1).isAtHpTriggerBlock());
        Assert.assertFalse(will(field, BossConstants.EASY_REAL_WILL_P1, 0).isAtHpTriggerBlock());
    }

    @Test
    public void phase1TestStartsWhenBothWillsSitOnTheBlock() {
        var field = new Field(BossConstants.WILL_EASY_FIELD_P1);
        WillModule.setNextCycle(field, WillModule.CYCLE_MS);
        var main = will(field, BossConstants.EASY_REAL_WILL_P1, HP, 50, 1);
        will(field, BossConstants.EASY_BLUE_WILL_P1, HP / 2, 50, 1);
        will(field, BossConstants.EASY_PURPLE_WILL_P1, HP / 2, 50, 1);

        WillModule.p1Tick(field);

        Assert.assertEquals(HP / 2, main.getHp());
    }

    @Test
    public void phase1WaitsWhileOneWillIsAboveTheBlock() {
        var field = new Field(BossConstants.WILL_EASY_FIELD_P1);
        WillModule.setNextCycle(field, WillModule.CYCLE_MS);
        var main = will(field, BossConstants.EASY_REAL_WILL_P1, HP, 50, 1);
        will(field, BossConstants.EASY_BLUE_WILL_P1, HP * 3 / 4, 50, 1);
        will(field, BossConstants.EASY_PURPLE_WILL_P1, HP / 2, 50, 1);

        WillModule.p1Tick(field);

        Assert.assertEquals(HP, main.getHp());
    }

    @Test
    public void phase2MirrorStartsAtTheFiftyPercentBlock() {
        var field = new Field(BossConstants.WILL_EASY_FIELD_P2);
        var will = will(field, BossConstants.EASY_WILL_P2, HP / 2, 50, 1);

        WillModule.p2Tick(field);

        Assert.assertTrue(will.isBlockEverything());
    }

    @Test
    public void phase2MirrorWaitsAboveTheBlock() {
        var field = new Field(BossConstants.WILL_EASY_FIELD_P2);
        var will = will(field, BossConstants.EASY_WILL_P2, HP / 2 + HP / 100, 50, 1);

        WillModule.p2Tick(field);

        Assert.assertFalse(will.isBlockEverything());
    }
}
