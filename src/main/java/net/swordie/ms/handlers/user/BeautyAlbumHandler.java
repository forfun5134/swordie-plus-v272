package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.BeautyAlbumPacket;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumMode;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumResult;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Beauty Album (hair, face and skin rooms): requests as BeautyAlbumRequest decodes them; Refresh is sent on field
 * entry. Everything is free; full rooms grow by themselves unless they grow with slot coupons (beauty_album_coupons).
 */
public class BeautyAlbumHandler {
    private static final Logger log = LogManager.getLogger(BeautyAlbumHandler.class);
    private static final int ALBUM_REQUEST_HEADER = 3;
    private static final int SLOT_AND_LOOK = 2;
    private static final int NORMAL_LOOK = 0;

    /**
     * v271 Beauty Salon request (In 2024, senders 0x144462f10 and 0x144463140): 1 mode, 1 album type, 1, then for
     * Save and Change 1 slot, 1 look (0 the normal one, else Zero's Beta or AB's dress-up); for Delete the entry
     * (4 slot code, 4 look, 1 1 1, 4); for SlotCount (a confirmed slot coupon) 4 cash inventory slot, 4 coupon, 8.
     */
    @Handler(op = InHeader.BEAUTY_ALBUM_REQUEST)
    public static void handleBeautyAlbumRequest(Char chr, InPacket inPacket) {
        if (chr == null || inPacket.getUnreadAmount() < ALBUM_REQUEST_HEADER) {
            return;
        }
        BeautyAlbumMode mode = BeautyAlbumMode.getByVal(inPacket.decodeByte());
        int albumType = inPacket.decodeByte();
        inPacket.decodeByte();
        int left = inPacket.getUnreadAmount();
        if (mode == BeautyAlbumMode.Save && left >= SLOT_AND_LOOK) {
            int slot = inPacket.decodeUByte();
            BeautyModule.saveLook(chr, albumType, slot, inPacket.decodeByte() == NORMAL_LOOK);
        } else if (mode == BeautyAlbumMode.Change && left >= SLOT_AND_LOOK) {
            int slot = inPacket.decodeUByte();
            BeautyModule.changeLook(chr, albumType, slot, inPacket.decodeByte() == NORMAL_LOOK);
        } else if (mode == BeautyAlbumMode.Delete && left >= Integer.BYTES) {
            BeautyModule.deleteLook(chr, albumType, inPacket.decodeInt());
        } else if (mode == BeautyAlbumMode.SlotCount && left >= 2 * Integer.BYTES) {
            int slot = inPacket.decodeInt();
            useSlotCoupon(chr, albumType, slot, inPacket.decodeInt());
        } else {
            log.debug("Beauty Salon request mode {} ({} bytes left) isn't handled", mode, left);
        }
    }

    private static void useSlotCoupon(Char chr, int albumType, int slot, int itemId) {
        Item coupon = chr.getCashInventory().getItemBySlot(slot);
        if (coupon == null || coupon.getItemId() != itemId || BeautyModule.couponAlbumType(itemId) != albumType) {
            log.warn("Character {} asked to use item {} in cash slot {} for Beauty Album room {}: not that coupon",
                    chr.getId(), itemId, slot, albumType);
            return;
        }
        BeautyModule.useSlotCoupon(chr, coupon);
    }

    @Handler(op = InHeader.USER_BEAUTY_DATA_REQUEST)
    public static void handleBeautyDataRequest(Char chr, InPacket inPacket) {
        if (chr == null || inPacket.getUnreadAmount() < Integer.BYTES) {
            return;
        }
        BeautyAlbumRequest req = BeautyAlbumRequest.decode(inPacket);
        if (req.message() == null) {
            log.debug("Unknown beauty album request key {} ({} bytes left)", req.key(), inPacket.getUnreadAmount());
            return;
        }
        BeautyAlbum album = chr.getBeautyAlbum();
        switch (req.message()) {
            case RefreshRequest -> chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.refresh(album)));
            case ChangeRequest -> {
                int id = album.get(req.code());
                boolean ok = id >= 0 && BeautyModule.applyLook(chr, id, req.main());
                chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.change(ok)));
            }
            case DeleteRequest -> {
                if (album.set(req.code(), -1)) {
                    BeautyModule.ALBUM_DAO.save(album);
                }
                chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.refresh(album)));
            }
            case SaveRequest -> save(chr, album, req.code(), req.main());
            default -> log.debug("Beauty album request {} isn't a request", req.message());
        }
    }

    private static void save(Char chr, BeautyAlbum album, int code, boolean main) {
        boolean couponGrowth = BeautyModule.couponGrowth(chr); // read before the album changes
        int type = BeautyAlbum.typeOf(code);
        int id = BeautyModule.currentLook(chr, type, main);
        if (id < 0 || !album.set(code, id)) {
            chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.save(false, code, -1)));
            return;
        }
        boolean grew = BeautyModule.growWhenFull(couponGrowth, album, type);
        BeautyModule.ALBUM_DAO.save(album);
        chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.save(true, code, id)));
        if (grew) {
            chr.write(BeautyAlbumPacket.result(BeautyAlbumResult.extend(type, album.slots(type).length)));
        }
    }
}
