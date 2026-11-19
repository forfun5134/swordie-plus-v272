package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.SpecStat;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * A mount coupon (scripts/item/_mount_coupon.py) whose Item script info a stop removed while the script ran: a
 * dispose from another script, or the script probe stopping what it took for a finished task. sm.consumeItem() read
 * the item from that info and threw (consume_2437699, 2437719, 2437721, 2438136-2438138, 2438886 on the v272 probe),
 * and sm.getSkillByItem() asked for item 0 (consume_2435089, 2435114, after their item was already used up).
 */
public class ItemScriptStoppedMidRunTest {

    // Item.wz Consume/0243.img/02437719/info/ridingSkillID
    private static final int LOVE_FLOATS_COUPON = 2437719;
    private static final int LOVE_FLOATS_MOUNT = 80002358;
    private static final int STEAM_CYLINDER_WING_COUPON = 2435089;
    // Item.wz Consume/0243.img/02435089/info/ridingSkillID
    private static final int STEAM_CYLINDER_WING_MOUNT = 80001956;
    // Item.wz Consume/0243.img/02431856: spec/runOnPickup 1, info/ridingSkillID 80001304
    private static final int HOG_COUPON = 2431856;
    private static final int HOG_MOUNT = 80001304;
    private static final long SCRIPT_WAIT_SECONDS = 60;
    private static final long ANSWER_POLL_MS = 20;

    /** Watches the scripts of one character: when they end, and the first error. */
    private static final class Watch implements ServerHooks.Hooks {
        private final Char chr;
        private final CountDownLatch ended = new CountDownLatch(1);
        private volatile String error;

        private Watch(Char chr) {
            this.chr = chr;
        }

        @Override
        public Object onScriptStart(Char c) {
            return c == chr ? this : null;
        }

        @Override
        public void onScriptError(Char c, String name, ScriptType type, String message) {
            if (c == chr && error == null) {
                error = name + ": " + message;
            }
        }

        @Override
        public void onScriptEnd(Object token) {
            if (token == this) {
                ended.countDown();
            }
        }
    }


    @Before
    @SuppressWarnings("unchecked")
    public void registerCoupons() {
        Item.setIdAssigner(mock(IdAssigner.class));
        register(LOVE_FLOATS_COUPON, LOVE_FLOATS_MOUNT);
        register(STEAM_CYLINDER_WING_COUPON, STEAM_CYLINDER_WING_MOUNT);
        register(HOG_COUPON, HOG_MOUNT);
    }

    @After
    public void forgetCoupons() {
        Item.setIdAssigner(null);
        ItemData.getItems().remove(LOVE_FLOATS_COUPON);
        ItemData.getItems().remove(STEAM_CYLINDER_WING_COUPON);
        ItemData.getItems().remove(HOG_COUPON);
    }

    private static void register(int coupon, int skillId) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(coupon);
        ii.setInvType(InvType.CONSUME);
        ii.setRidingSkillId(skillId);
        ItemData.getItems().put(coupon, ii);
    }

    /** A character holding {@code held} of the coupon, whose consume really takes from its Use inventory. */
    private static Char character(int coupon, int held) {
        Char chr = spy(MockUtil.createChar());
        doReturn(null).when(chr).getWorld();
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).chatMessage(any(ChatType.class), anyString());
        doNothing().when(chr).debugMessage(anyString());
        doNothing().when(chr).giveUseCharmExp(anyInt(), anyInt());
        doNothing().when(chr).addSkill(anyInt(), anyInt(), anyInt());
        if (held > 0) {
            Item item = new Item();
            item.setItemId(coupon);
            item.setInvType(InvType.CONSUME);
            item.setQuantity(held);
            chr.getConsumeInventory().addItem(item);
        }
        return chr;
    }

    /** A script manager for chr that takes every mount as in the client data (the unit tests have no skill data). */
    static ScriptManagerImpl mountScripts(Char chr) {
        ScriptManagerImpl sm = spy(new ScriptManagerImpl(chr));
        doReturn(null).when(sm).whyMountUnavailable(anyInt());
        return sm;
    }

    /** Waits for the Item script to end, clicking through every dialog line it waits on. */
    static boolean endAnswering(ScriptManagerImpl sm, CountDownLatch ended) throws InterruptedException {
        long end = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(SCRIPT_WAIT_SECONDS);
        while (System.currentTimeMillis() < end) {
            if (ended.await(ANSWER_POLL_MS, TimeUnit.MILLISECONDS)) {
                return true;
            }
            ScriptInfo si = sm.getScriptInfoByType(ScriptType.Item);
            if (si != null && si.isWaiting()) {
                si.addResponse(1);
            }
        }
        return false;
    }

    /** Starts the coupon's script; its Item script info is stopped when it asks whether the mount is known. */
    private static Watch useStoppedMidRun(Char chr, int coupon, int mount) throws InterruptedException {
        ScriptManagerImpl sm = mountScripts(chr);
        doAnswer(inv -> {
            sm.stop(ScriptType.Item);
            return false;
        }).when(chr).hasSkill(mount);
        Watch watch = new Watch(chr);
        ServerHooks.register(watch);
        try {
            assertTrue(sm.startScript(coupon, 0, "consume_" + coupon, ScriptType.Item, null));
            assertTrue("the script did not end", watch.ended.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS));
        } finally {
            ServerHooks.unregister(watch);
        }
        return watch;
    }

    @Test
    public void aCouponWhoseScriptInfoWasStoppedStillUsesItselfUpAndGivesTheMount() throws InterruptedException {
        Char chr = character(LOVE_FLOATS_COUPON, 2);
        Watch watch = useStoppedMidRun(chr, LOVE_FLOATS_COUPON, LOVE_FLOATS_MOUNT);

        assertNull(watch.error, watch.error);
        assertEquals(1, chr.getConsumeInventory().getQuantity(LOVE_FLOATS_COUPON));
        verify(chr).addSkill(LOVE_FLOATS_MOUNT, 1, 0);
    }

    @Test
    public void aCouponWhoseStackIsGoneGivesNoMount() throws InterruptedException {
        Char chr = character(LOVE_FLOATS_COUPON, 0);
        Watch watch = useStoppedMidRun(chr, LOVE_FLOATS_COUPON, LOVE_FLOATS_MOUNT);

        assertNull(watch.error, watch.error);
        verify(chr, never()).addSkill(anyInt(), anyInt(), anyInt());
    }

    /** _mount_coupon_body.py asks sm.getSkillByItem() after its consumeItem(); it read the item from getParentID(). */
    @Test
    public void aSkillByItemCouponStoppedMidRunStillGivesItsMount() throws InterruptedException {
        Char chr = character(STEAM_CYLINDER_WING_COUPON, 2);
        Watch watch = useStoppedMidRun(chr, STEAM_CYLINDER_WING_COUPON, STEAM_CYLINDER_WING_MOUNT);

        assertNull(watch.error, watch.error);
        assertEquals(1, chr.getConsumeInventory().getQuantity(STEAM_CYLINDER_WING_COUPON));
        verify(chr).addSkill(STEAM_CYLINDER_WING_MOUNT, 1, 0);
    }

    /** A runOnPickup coupon is used as it is picked up: no stack to take, and no Say for its script to wait on. */
    @Test
    public void aRunOnPickupCouponsScriptGivesItsMountWithoutAStack() throws InterruptedException {
        Char chr = character(HOG_COUPON, 0);
        ScriptManagerImpl sm = mountScripts(chr);
        doReturn(false).when(chr).hasSkill(HOG_MOUNT);
        Watch watch = new Watch(chr);
        ServerHooks.register(watch);
        try {
            assertTrue(sm.startPickupScript(HOG_COUPON, "consume_" + HOG_COUPON));
            assertTrue("the script did not end without an answer",
                    watch.ended.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS));
        } finally {
            ServerHooks.unregister(watch);
        }

        assertNull(watch.error, watch.error);
        verify(chr).addSkill(HOG_MOUNT, 1, 1);
    }

    /**
     * Two runOnPickup coupons picked up back to back: while the first one's script still runs, the second one's is
     * refused, so that coupon stays on the ground instead of being taken and lost, and is used when picked up again.
     */
    @Test
    public void aPickupCouponRefusedWhileAnotherRunsStaysOnTheGround() throws InterruptedException {
        ItemData.getItems().get(HOG_COUPON).putSpecStat(SpecStat.runOnPickup, 1);
        ItemData.getItems().get(HOG_COUPON).setScript("consume_" + HOG_COUPON);
        Char chr = character(HOG_COUPON, 0);
        ScriptManagerImpl sm = mountScripts(chr);
        doReturn(sm).when(chr).getScriptManager();
        CountDownLatch firstAsks = new CountDownLatch(1);
        CountDownLatch firstGoesOn = new CountDownLatch(1);
        doAnswer(inv -> {
            firstAsks.countDown();
            firstGoesOn.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS);
            return false;
        }).doReturn(false).when(chr).hasSkill(HOG_MOUNT);
        Drop first = coupon(HOG_COUPON);
        Drop second = coupon(HOG_COUPON);

        Watch firstWatch = new Watch(chr);
        ServerHooks.register(firstWatch);
        try {
            assertTrue(chr.addDrop(first, false));
            assertTrue("the first script did not start", firstAsks.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS));
            assertFalse("the second coupon was taken while the first script ran", chr.addDrop(second, false));
            firstGoesOn.countDown();
            assertTrue("the first script did not end", firstWatch.ended.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS));
        } finally {
            firstGoesOn.countDown();
            ServerHooks.unregister(firstWatch);
        }
        assertNull(firstWatch.error, firstWatch.error);
        assertTrue("the first script was not stopped", untilItemScriptStops(sm));
        assertEquals(0, chr.getConsumeInventory().getQuantity(HOG_COUPON));
        verify(chr, times(1)).addSkill(HOG_MOUNT, 1, 1);

        Watch secondWatch = new Watch(chr);
        ServerHooks.register(secondWatch);
        try {
            assertTrue(chr.addDrop(second, false));
            assertTrue("the second script did not end", secondWatch.ended.await(SCRIPT_WAIT_SECONDS, TimeUnit.SECONDS));
        } finally {
            ServerHooks.unregister(secondWatch);
        }
        assertNull(secondWatch.error, secondWatch.error);
        verify(chr, times(2)).addSkill(HOG_MOUNT, 1, 1);
    }

    private static Drop coupon(int itemId) {
        Item item = new Item();
        item.setItemId(itemId);
        item.setInvType(InvType.CONSUME);
        item.setQuantity(1);
        return new Drop(itemId, item);
    }

    /** The end hook runs before the script's info is stopped: waits for that stop. */
    private static boolean untilItemScriptStops(ScriptManagerImpl sm) throws InterruptedException {
        long end = System.currentTimeMillis() + TimeUnit.SECONDS.toMillis(SCRIPT_WAIT_SECONDS);
        while (sm.isActive(ScriptType.Item)) {
            if (System.currentTimeMillis() > end) {
                return false;
            }
            Thread.sleep(ANSWER_POLL_MS);
        }
        return true;
    }

    @Test
    public void consumeItemWithNoItemScriptTakesNothingAndStops() {
        Char chr = character(LOVE_FLOATS_COUPON, 1);
        ScriptManagerImpl sm = new ScriptManagerImpl(chr);
        assertThrows(NullPointerException.class, sm::consumeItem);
        assertEquals(1, chr.getConsumeInventory().getQuantity(LOVE_FLOATS_COUPON));
    }
}
