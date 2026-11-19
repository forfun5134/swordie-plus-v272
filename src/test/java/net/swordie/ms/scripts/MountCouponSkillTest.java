package net.swordie.ms.scripts;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.ChatType;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.handlers.item.ItemHandlerModule;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** A mount coupon gives the mount its Item.wz info/ridingSkillID names; mountsFromItem.txt only for coupons without one. */
public class MountCouponSkillTest {

    // Item.wz Consume/0243.img/02435114/info/ridingSkillID: Camel Wagon Mount (Skill.wz 800019.img, String Skill.img)
    private static final int CAMEL_WAGON_COUPON = 2435114;
    private static final int CAMEL_WAGON_MOUNT = 80001955;
    // the Camel Wagon skill mountsFromItem.txt gave before
    private static final int OLD_CAMEL_WAGON = 80001952;
    // Item.wz Consume/0243.img/02430202 names no ridingSkillID; mountsFromItem.txt gives Bunny Buddy Buggy
    private static final int GIANT_BUNNY_COUPON = 2430202;
    private static final int BUNNY_BUDDY_BUGGY = 80001114;
    // Item.wz Consume/0243.img/02431352 names no ridingSkillID and mountsFromItem.txt has no row for it
    private static final int NO_MOUNT_COUPON = 2431352;
    // Item.wz Consume/0243.img/02431456/info/ridingSkillID 80001252: in neither Skill.wz nor String Skill.img
    private static final int RETIRED_COUPON = 2431456;
    private static final int RETIRED_MOUNT = 80001252;
    private static final String NO_MOUNT = "An Error occurred whilst trying to find the mount.";
    private static final String RETIRED = "This mount is no longer available.";

    @Before
    public void setUp() {
        Item.setIdAssigner(mock(IdAssigner.class));
        ItemData.loadMountItemsFromFile();
        ItemInfo camel = coupon(CAMEL_WAGON_COUPON);
        camel.setRidingSkillId(CAMEL_WAGON_MOUNT);
        camel.setSkillId(OLD_CAMEL_WAGON);
        coupon(GIANT_BUNNY_COUPON).setSkillId(ItemData.getSkillIdByItemId(GIANT_BUNNY_COUPON));
        coupon(NO_MOUNT_COUPON).setSkillId(ItemData.getSkillIdByItemId(NO_MOUNT_COUPON));
    }

    @After
    public void tearDown() {
        Item.setIdAssigner(null);
        ItemData.getItems().remove(CAMEL_WAGON_COUPON);
        ItemData.getItems().remove(GIANT_BUNNY_COUPON);
        ItemData.getItems().remove(NO_MOUNT_COUPON);
    }

    private static ItemInfo coupon(int itemId) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(itemId);
        ii.setInvType(InvType.CONSUME);
        ItemData.getItems().put(itemId, ii);
        return ii;
    }

    private static Char holding(int coupon) {
        Char chr = spy(MockUtil.createChar());
        doReturn(null).when(chr).getWorld();
        doNothing().when(chr).dispose();
        doNothing().when(chr).write(any(OutPacket.class));
        doNothing().when(chr).chatMessage(any(ChatType.class), anyString());
        doNothing().when(chr).debugMessage(anyString());
        doNothing().when(chr).addSkill(anyInt(), anyInt(), anyInt());
        doReturn(false).when(chr).hasSkill(anyInt());
        Item item = new Item();
        item.setItemId(coupon);
        item.setInvType(InvType.CONSUME);
        item.setQuantity(2);
        chr.getConsumeInventory().addItem(item);
        return chr;
    }

    private static void use(ScriptManagerImpl sm, Char chr, int coupon) throws InterruptedException {
        CountDownLatch ended = new CountDownLatch(1);
        Object token = new Object();
        ServerHooks.Hooks hooks = new ServerHooks.Hooks() {
            @Override
            public Object onScriptStart(Char c) {
                return c == chr ? token : null;
            }

            @Override
            public void onScriptEnd(Object t) {
                if (t == token) {
                    ended.countDown();
                }
            }
        };
        ServerHooks.register(hooks);
        try {
            assertTrue(sm.startScript(coupon, 0, "consume_" + coupon, ScriptType.Item, null));
            assertTrue("the script did not end", ItemScriptStoppedMidRunTest.endAnswering(sm, ended));
        } finally {
            ServerHooks.unregister(hooks);
        }
    }

    private static void use(Char chr, int coupon) throws InterruptedException {
        use(ItemScriptStoppedMidRunTest.mountScripts(chr), chr, coupon);
    }

    private static void assertNotUsed(Char chr, int coupon) {
        assertEquals(2, chr.getConsumeInventory().getQuantity(coupon));
        verify(chr, never()).addSkill(anyInt(), anyInt(), anyInt());
    }

    @Test
    public void aCouponGivesTheMountItsItemDataNames() throws InterruptedException {
        Char chr = holding(CAMEL_WAGON_COUPON);
        use(chr, CAMEL_WAGON_COUPON);

        verify(chr).addSkill(CAMEL_WAGON_MOUNT, 1, 0);
        verify(chr, never()).addSkill(eq(OLD_CAMEL_WAGON), anyInt(), anyInt());
        assertEquals(1, chr.getConsumeInventory().getQuantity(CAMEL_WAGON_COUPON));
    }

    @Test
    public void aCouponWhoseItemDataNamesNoMountTakesItFromTheFile() throws InterruptedException {
        assertEquals(BUNNY_BUDDY_BUGGY, new ScriptManagerImpl(MockUtil.createChar()).getSkillByItem(GIANT_BUNNY_COUPON));
        Char chr = holding(GIANT_BUNNY_COUPON);
        use(chr, GIANT_BUNNY_COUPON);

        verify(chr).addSkill(BUNNY_BUDDY_BUGGY, 1, 0);
    }

    @Test
    public void theFileKeepsOnlyCouponsWhoseItemDataNamesNoMount() {
        assertEquals(0, ItemData.getSkillIdByItemId(CAMEL_WAGON_COUPON));
    }

    @Test
    public void aMountAlreadyLearnedKeepsTheCoupon() throws InterruptedException {
        Char chr = holding(CAMEL_WAGON_COUPON);
        doReturn(true).when(chr).hasSkill(CAMEL_WAGON_MOUNT);
        use(chr, CAMEL_WAGON_COUPON);

        assertNotUsed(chr, CAMEL_WAGON_COUPON);
        verify(chr).chatMessage(ChatType.SystemNotice, "You already have the 'Camel Wagon' mount.");
    }

    @Test
    public void aCouponWithNoMountIsNotUsed() throws InterruptedException {
        Char chr = holding(NO_MOUNT_COUPON);
        use(chr, NO_MOUNT_COUPON);

        assertNotUsed(chr, NO_MOUNT_COUPON);
        verify(chr).chatMessage(ChatType.SystemNotice, NO_MOUNT);
    }

    @Test
    public void aCouponWhoseMountTheClientDataLacksIsNotUsed() throws InterruptedException {
        Char chr = holding(CAMEL_WAGON_COUPON);
        ScriptManagerImpl sm = spy(new ScriptManagerImpl(chr));
        doReturn(RETIRED).when(sm).whyMountUnavailable(CAMEL_WAGON_MOUNT);
        use(sm, chr, CAMEL_WAGON_COUPON);

        assertNotUsed(chr, CAMEL_WAGON_COUPON);
        verify(chr).chatMessage(ChatType.SystemNotice, RETIRED);
    }

    @Test
    public void aRetiredMountIsUnavailableInTheSkillData() {
        GameDataAssume.skills();
        assertEquals(RETIRED, ItemHandlerModule.whyMountUnavailable(RETIRED_COUPON, RETIRED_MOUNT));
        assertNull(ItemHandlerModule.whyMountUnavailable(CAMEL_WAGON_COUPON, CAMEL_WAGON_MOUNT));
    }
}
