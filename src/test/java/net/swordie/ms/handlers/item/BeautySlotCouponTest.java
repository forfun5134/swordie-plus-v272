package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.handlers.user.BeautyAlbumHandler;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** The Beauty Album grows by itself, or (beauty_album_coupons) only with Beauty Salon slot coupons, one slot each. */
public class BeautySlotCouponTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private final List<Integer> sent = new ArrayList<>();

    @After public void restore() {
        FeatureOverrides.clear();
    }

    private Char player() {
        return player(WorldId.Bera);
    }

    private Char player(WorldId world) {
        Char chr = WorldTestUtil.player(WorldType.Reboot, world);
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                sent.add(packet.getHeader());
            }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr);
        chr.setClient(client);
        return chr;
    }

    /** Bera's album setting; its other settings stay at their defaults. */
    private static void coupons(boolean on) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.BEAUTY_ALBUM_COUPONS, on));
    }

    private static Item coupon(int itemId, int quantity) {
        Item item = new Item();
        item.setItemId(itemId);
        item.setQuantity(quantity);
        item.setInvType(InvType.CASH);
        return item;
    }

    private static boolean use(Char chr, Item item) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(item.getItemId());
        return ItemHandlerModule.handleDataCashItem(chr, new InPacket(new byte[0]), ii, item);
    }

    /** v271 In 2024 as the client sends it on confirming a Face Slot Coupon in cash slot 4. */
    private static InPacket albumRequest(int slot, int itemId) {
        ByteBuffer b = ByteBuffer.allocate(19).order(ByteOrder.LITTLE_ENDIAN);
        b.put((byte) 5).put((byte) BeautyAlbum.FACE).put((byte) 0).putInt(slot).putInt(itemId).putLong(0x2A0);
        return new InPacket(b.array());
    }

    private static Item inCashSlot(Char chr, Item item, int slot) {
        chr.getCashInventory().setSlots(24);
        item.setId(slot);
        item.setBagIndex(slot);
        chr.getCashInventory().addItem(item);
        return item;
    }

    @Test public void albumRequestOpensOneSlotAndUsesTheCoupon() {
        coupons(true);
        Char chr = player();
        Item face = inCashSlot(chr, coupon(ItemConstants.BEAUTY_FACE_SLOT_COUPON, 2), 4);
        BeautyAlbumHandler.handleBeautyAlbumRequest(chr, albumRequest(4, ItemConstants.BEAUTY_FACE_SLOT_COUPON));
        assertEquals(BeautyAlbum.START_SLOTS + 1, chr.getBeautyAlbum().slots(BeautyAlbum.FACE).length);
        assertEquals(1, face.getQuantity());
        assertTrue(sent.contains((int) OutHeader.BEAUTY_ALBUM_RESULT.getValue()));
    }

    @Test public void albumRequestNeedsThatCouponInThatSlot() {
        coupons(true);
        Char chr = player();
        Item hair = inCashSlot(chr, coupon(ItemConstants.BEAUTY_HAIR_SLOT_COUPON, 2), 4);
        BeautyAlbumHandler.handleBeautyAlbumRequest(chr, albumRequest(4, ItemConstants.BEAUTY_FACE_SLOT_COUPON));
        BeautyAlbumHandler.handleBeautyAlbumRequest(chr, albumRequest(5, ItemConstants.BEAUTY_FACE_SLOT_COUPON));
        assertEquals(2, hair.getQuantity());
        assertEquals(BeautyAlbum.START_SLOTS, chr.getBeautyAlbum().slots(BeautyAlbum.FACE).length);
        coupons(false);
        Item face = inCashSlot(chr, coupon(ItemConstants.BEAUTY_FACE_SLOT_COUPON, 2), 6);
        BeautyAlbumHandler.handleBeautyAlbumRequest(chr, albumRequest(6, ItemConstants.BEAUTY_FACE_SLOT_COUPON));
        assertEquals("Coupons off: the album grows by itself and the coupon is kept", 2, face.getQuantity());
    }

    /** Each preset is the settings of one world, and a character reads the world its account is in. */
    @Test public void onlyTheHeroicPresetGrowsWithCoupons() {
        ServerFeatures.Preset[] presets = ServerFeatures.Preset.values();
        WorldId[] worlds = Arrays.copyOf(WorldId.values(), presets.length); // Scania (world 0) first
        for (int i = 0; i < presets.length; i++) {
            FeatureOverrides.setWorld(worlds[i].getVal(), FeatureOverrides.worldScope(presets[i].getValues()));
        }
        for (int i = 0; i < presets.length; i++) {
            assertEquals(presets[i].name(), presets[i] == ServerFeatures.Preset.HEROIC,
                    presets[i].getValues().get(Feature.BEAUTY_ALBUM_COUPONS));
            assertEquals(presets[i].name(), presets[i] == ServerFeatures.Preset.HEROIC,
                    BeautyModule.couponGrowth(player(worlds[i])));
        }
    }

    @Test public void aCharacterReadsItsOwnWorldsAlbumSetting() {
        FeatureOverrides.setWorld(WorldId.Scania.getVal(), Map.of(Feature.BEAUTY_ALBUM_COUPONS, true));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(Feature.BEAUTY_ALBUM_COUPONS, false));
        assertTrue(BeautyModule.couponGrowth(player(WorldId.Scania)));
        assertFalse(BeautyModule.couponGrowth(player(WorldId.Bera)));
    }

    @Test public void fullRoomGrowsByItselfUnlessCouponsAreOn() {
        BeautyAlbum album = new BeautyAlbum(1);
        for (int i = 0; i < BeautyAlbum.START_SLOTS; i++) {
            album.set(BeautyAlbum.HAIR * 10000 + i, 30000);
        }
        Char chr = player();
        coupons(true);
        assertFalse(BeautyModule.growWhenFull(BeautyModule.couponGrowth(chr), album, BeautyAlbum.HAIR));
        assertEquals(BeautyAlbum.START_SLOTS, album.slots(BeautyAlbum.HAIR).length);
        coupons(false);
        assertTrue(BeautyModule.growWhenFull(BeautyModule.couponGrowth(chr), album, BeautyAlbum.HAIR));
        assertEquals(BeautyAlbum.START_SLOTS + BeautyAlbum.EXTEND_STEP, album.slots(BeautyAlbum.HAIR).length);
    }

    @Test public void couponOpensOneSlotOfItsType() {
        coupons(true);
        Char chr = player();
        Item hair = coupon(ItemConstants.BEAUTY_HAIR_SLOT_COUPON, 2);
        assertTrue(use(chr, hair));
        BeautyAlbum album = chr.getBeautyAlbum();
        assertEquals(BeautyAlbum.START_SLOTS + 1, album.slots(BeautyAlbum.HAIR).length);
        assertEquals(BeautyAlbum.START_SLOTS, album.slots(BeautyAlbum.FACE).length);
        assertEquals(1, hair.getQuantity());
        assertTrue("The client is told the new slot count", sent.contains((int) OutHeader.BEAUTY_ALBUM_RESULT.getValue()));
        assertFalse("The album is saved", db.saved.isEmpty());
        Item skin = coupon(ItemConstants.BEAUTY_SKIN_SLOT_COUPON, 2);
        assertTrue(use(chr, skin));
        assertEquals(BeautyAlbum.START_SKIN_SLOTS + 1, album.slots(BeautyAlbum.SKIN).length);
    }

    @Test public void couponIsKeptWhenTheRoomIsAtItsCapOrCouponsAreOff() {
        Char chr = player();
        Item face = coupon(ItemConstants.BEAUTY_FACE_SLOT_COUPON, 2);
        coupons(false);
        assertTrue(use(chr, face));
        assertEquals(2, face.getQuantity());
        assertEquals(BeautyAlbum.START_SLOTS, chr.getBeautyAlbum().slots(BeautyAlbum.FACE).length);
        coupons(true);
        chr.getBeautyAlbum().openAll();
        assertTrue(use(chr, face));
        assertEquals(2, face.getQuantity());
        assertEquals(BeautyAlbum.MAX_SLOTS, chr.getBeautyAlbum().slots(BeautyAlbum.FACE).length);
    }
}
