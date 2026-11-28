package net.swordie.ms.client.character;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.client.character.damage.DamageSkinResult;
import net.swordie.ms.constants.DamageSkinConstants;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** The Damage Skin Slot Expansion Coupon: one more Damage Skin Storage slot for the account, up to 96. */
public class DamageSkinSlotsTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int COUPON = 2435513;
    private ItemInfo old;
    private final List<Packet> sent = new ArrayList<>();

    @Before public void data() {
        db.answer("SELECT GREATEST(", List.of(0L));
        db.answer("SELECT ch.id FROM characters ch JOIN accounts", List.of(101));
        db.answer("SELECT (SELECT COALESCE(SUM(pending),0)", List.of(0, 0));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        old = ItemData.getItems().get(COUPON);
        ItemInfo info = new ItemInfo();
        info.setItemId(COUPON);
        info.setInvType(InvType.CONSUME);
        info.setSlotMax(1);
        ItemData.addItemInfo(info);
    }

    @After public void restore() {
        FeatureOverrides.clear();
        if (old == null) ItemData.getItems().remove(COUPON); else ItemData.addItemInfo(old);
    }

    private Char withCoupon() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setUserId(301);
        chr.setUser(new User());
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(packet);
            }
        };
        client.setChr(chr);
        chr.setClient(client);
        Item coupon = new Item(COUPON, 1, -1, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CONSUME, false, Item.Type.ITEM);
        coupon.setQuantity(1);
        chr.getConsumeInventory().getItems().add(coupon);
        return chr;
    }

    private static int collectionSlots(Packet p) {
        return ByteBuffer.wrap(p.getData(), 3, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    @Test public void anAccountStartsWithThirtyFiveSlotsAndTheCollectionSaysSo() {
        Char chr = withCoupon();
        assertEquals(DamageSkinConstants.START_SLOTS, chr.getAccount().getDamageSkinSlots());
        chr.getAccount().setDamageSkinSlots(40);
        assertEquals(40, collectionSlots(UserLocal.damageSkinResult(DamageSkinResult.collection(chr))));
    }

    @Test public void theCouponAddsASlotAndIsUsedUp() {
        Char chr = withCoupon();

        assertTrue(chr.expandDamageSkinSlots(COUPON));

        assertEquals(DamageSkinConstants.START_SLOTS + 1, chr.getAccount().getDamageSkinSlots());
        assertFalse(chr.hasItem(COUPON));
        Packet collection = sent.stream().filter(p -> p.getHeader() == OutHeader.DAMAGE_SKIN_SAVE_RESULT.getValue())
                .findFirst().orElseThrow();
        assertEquals(DamageSkinConstants.START_SLOTS + 1, collectionSlots(collection));
    }

    @Test public void atTheMaxTheCouponIsRefusedAndKept() {
        Char chr = withCoupon();
        chr.getAccount().setDamageSkinSlots(DamageSkinConstants.MAX_SLOTS);

        assertFalse(chr.expandDamageSkinSlots(COUPON));

        assertEquals(DamageSkinConstants.MAX_SLOTS, chr.getAccount().getDamageSkinSlots());
        assertTrue(chr.hasItem(COUPON));
        assertTrue(sent.stream().noneMatch(p -> p.getHeader() == OutHeader.DAMAGE_SKIN_SAVE_RESULT.getValue()));
        assertFalse("the refusal is shown", sent.isEmpty());
    }

    @Test public void withoutTheCouponNothingChanges() {
        Char chr = withCoupon();
        chr.getConsumeInventory().getItems().clear();

        assertFalse(chr.expandDamageSkinSlots(COUPON));
        assertEquals(DamageSkinConstants.START_SLOTS, chr.getAccount().getDamageSkinSlots());
    }
}
