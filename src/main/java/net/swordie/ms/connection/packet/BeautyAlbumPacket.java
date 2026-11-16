package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.client.character.items.DressUpInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumMode;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumResult;
import net.swordie.ms.handlers.header.OutHeader;

import java.util.Arrays;

/** Beauty Album packets (USER_BEAUTY_DATA_RESULT, BeautyAlbumResult) and the dress-up look. */
public final class BeautyAlbumPacket {

    /** DRESS_UP_INFO_MODIFIED's record type (meaning not mapped). */
    private static final int DRESS_UP_RECORD_TYPE = 1;

    private BeautyAlbumPacket() {
    }

    /**
     * The v271 album as CharacterData F88 sends it and BEAUTY_ALBUM_RESULT's Album mode repeats it: face, hair, skin,
     * each its slot count and the saved looks (client 0x1407a6ff0). The client lets a slot coupon be used only once
     * it has all three counts.
     */
    public static void encodeV271Album(OutPacket out, BeautyAlbum album) {
        for (int type : new int[]{BeautyAlbum.FACE, BeautyAlbum.HAIR, BeautyAlbum.SKIN}) {
            int[] slots = album.slots(type);
            out.encodeByte(slots.length);
            out.encodeByte((int) Arrays.stream(slots).filter(id -> id >= 0).count());
            for (int i = 0; i < slots.length; i++) {
                if (slots[i] >= 0) {
                    encodeEntry(out, BeautyAlbum.codeOf(type, i), slots[i]);
                }
            }
        }
    }

    /** One saved look (client 0x1407a6710): 4 slot code (counted only when above 0), 4 look, 1 1 1 hair mix, 4. */
    private static void encodeEntry(OutPacket out, int code, int look) {
        out.encodeInt(code);
        out.encodeInt(look);
        out.encodeByte(0); // mix base colour
        out.encodeByte(0); // mix add colour
        out.encodeByte(0); // mix percent
        out.encodeInt(0);
    }

    /** BEAUTY_ALBUM_RESULT (client 0x145b05db0): 1 album type, 1 mode, 1 (unread), then per mode. */
    private static OutPacket albumResult(int albumType, BeautyAlbumMode mode) {
        OutPacket out = new OutPacket(OutHeader.BEAUTY_ALBUM_RESULT);
        out.encodeByte(albumType);
        out.encodeByte(mode.getVal());
        out.encodeByte(0);
        return out;
    }

    /** BEAUTY_ALBUM_RESULT Save: the look now in that slot. */
    public static OutPacket saved(int albumType, int slot, int look) {
        OutPacket out = albumResult(albumType, BeautyAlbumMode.Save);
        out.encodeByte(true);
        encodeEntry(out, BeautyAlbum.codeOf(albumType, slot), look);
        return out;
    }

    /** BEAUTY_ALBUM_RESULT Delete: that slot is empty now. */
    public static OutPacket deleted(int albumType, int slot) {
        OutPacket out = albumResult(albumType, BeautyAlbumMode.Delete);
        out.encodeByte(slot);
        return out;
    }

    /** BEAUTY_ALBUM_RESULT Change: the saved look the character changed to. */
    public static OutPacket changed(int albumType, int slot, int look) {
        OutPacket out = albumResult(albumType, BeautyAlbumMode.Change);
        out.encodeByte(true);
        encodeEntry(out, BeautyAlbum.codeOf(albumType, slot), look);
        return out;
    }

    /** BEAUTY_ALBUM_RESULT SlotCount: that room has this many slots now. */
    public static OutPacket slotCount(int albumType, int slots) {
        OutPacket out = albumResult(albumType, BeautyAlbumMode.SlotCount);
        out.encodeByte(slots);
        out.encodeInt(0); // album window page
        return out;
    }

    public static OutPacket result(BeautyAlbumResult result) {
        OutPacket out = new OutPacket(OutHeader.USER_BEAUTY_DATA_RESULT);
        result.encode(out);
        return out;
    }

    /** DRESS_UP_INFO_MODIFIED (347): the local user's dress-up look, no character id */
    public static OutPacket dressUpInfoModified(DressUpInfo info) {
        OutPacket out = new OutPacket(OutHeader.DRESS_UP_INFO_MODIFIED);
        // v271 reads type 1 + its own record (meaning not mapped): sent as "no record" until it is
        out.encodeInt(DRESS_UP_RECORD_TYPE);
        out.encodeByte(false); // has record
        return out;
    }
}
