package net.swordie.ms.connection.packet.beauty;

import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.connection.OutPacket;

/**
 * A USER_BEAUTY_DATA_RESULT message: the message key, then a field mask and the fields it names. Results are 1 ok,
 * 0 failed.
 */
public class BeautyAlbumResult {

    private static final int OK = 1, FAILED = 0;
    private static final int FIELD_RESULT = 0x1;
    // RefreshResponse (client 0x141b2ce30)
    private static final int REFRESH_ALBUM = 0x2;
    // the album block (client 0x140527fc0): every field present
    private static final int ALBUM_ALL_FIELDS = 0x7F;
    /** The album block's first field (meaning not mapped). */
    private static final int ALBUM_FIRST_FIELD = 100;
    // SaveResponse (client 0x141b2d070)
    private static final int SAVE_CODE = 0x2, SAVE_HAIR = 0x4, SAVE_FACE = 0x8, SAVE_SKIN = 0x10;
    // ExtendResponse (client 0x141b2ccd0)
    private static final int EXTEND_TYPE = 0x2, EXTEND_SLOTS = 0x4;

    private final BeautyAlbumMessage type;
    private final boolean ok;
    private BeautyAlbum album;
    private int code, id, albumType, slots;

    private BeautyAlbumResult(BeautyAlbumMessage type, boolean ok) {
        this.type = type;
        this.ok = ok;
    }

    /** The whole album. */
    public static BeautyAlbumResult refresh(BeautyAlbum album) {
        BeautyAlbumResult r = new BeautyAlbumResult(BeautyAlbumMessage.RefreshResponse, true);
        r.album = album;
        return r;
    }

    /** A saved look put on. */
    public static BeautyAlbumResult change(boolean ok) {
        return new BeautyAlbumResult(BeautyAlbumMessage.ChangeResponse, ok);
    }

    /** The current look saved in the slot with this code (20000 + i face, 30000 + i hair, 40000 + i skin). */
    public static BeautyAlbumResult save(boolean ok, int code, int id) {
        BeautyAlbumResult r = new BeautyAlbumResult(BeautyAlbumMessage.SaveResponse, ok);
        r.code = code;
        r.id = id;
        return r;
    }

    /** The album type (BeautyAlbum.HAIR, FACE, SKIN) has this many slots now. */
    public static BeautyAlbumResult extend(int albumType, int slots) {
        BeautyAlbumResult r = new BeautyAlbumResult(BeautyAlbumMessage.ExtendResponse, true);
        r.albumType = albumType;
        r.slots = slots;
        return r;
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(type.getKey());
        switch (type) {
            case RefreshResponse -> {
                outPacket.encodeByte(FIELD_RESULT | REFRESH_ALBUM);
                outPacket.encodeInt(OK);
                encodeAlbum(outPacket, album);
            }
            case ChangeResponse -> {
                outPacket.encodeByte(FIELD_RESULT);
                outPacket.encodeInt(ok ? OK : FAILED);
            }
            case SaveResponse -> {
                int saveType = BeautyAlbum.typeOf(code);
                int entry = saveType == BeautyAlbum.HAIR ? SAVE_HAIR : saveType == BeautyAlbum.FACE ? SAVE_FACE
                        : saveType == BeautyAlbum.SKIN ? SAVE_SKIN : 0;
                outPacket.encodeByte(FIELD_RESULT | SAVE_CODE | entry);
                outPacket.encodeInt(ok ? OK : FAILED);
                outPacket.encodeInt(code);
                switch (entry) {
                    case SAVE_HAIR -> encodeHair(outPacket, id);
                    case SAVE_FACE -> outPacket.encodeInt(id);
                    case SAVE_SKIN -> encodeSkin(outPacket, id);
                    default -> {
                    }
                }
            }
            case ExtendResponse -> {
                outPacket.encodeByte(FIELD_RESULT | EXTEND_TYPE | EXTEND_SLOTS);
                outPacket.encodeInt(OK);
                outPacket.encodeInt(albumType);
                outPacket.encodeInt(slots);
            }
            default -> throw new IllegalStateException("not a response: " + type);
        }
    }

    /** The slot counts, then each list as a compact count and its entries. */
    private static void encodeAlbum(OutPacket outPacket, BeautyAlbum album) {
        int[] hairs = album.slots(BeautyAlbum.HAIR);
        int[] faces = album.slots(BeautyAlbum.FACE);
        int[] skins = album.slots(BeautyAlbum.SKIN);
        outPacket.encodeByte(ALBUM_ALL_FIELDS);
        outPacket.encodeInt(ALBUM_FIRST_FIELD);
        outPacket.encodeInt(hairs.length);
        outPacket.encodeInt(faces.length);
        outPacket.encodeInt(skins.length);
        outPacket.encodeCompactInt(hairs.length);
        for (int hair : hairs) {
            encodeHair(outPacket, hair);
        }
        outPacket.encodeCompactInt(faces.length);
        for (int face : faces) {
            outPacket.encodeInt(face);
        }
        outPacket.encodeCompactInt(skins.length);
        for (int skin : skins) {
            encodeSkin(outPacket, skin);
        }
    }

    private static void encodeHair(OutPacket outPacket, int hair) {
        outPacket.encodeInt(hair);
        outPacket.encodeByte(0); // mix base colour
        outPacket.encodeByte(0); // mix add colour
        outPacket.encodeByte(0); // mix percent
    }

    private static void encodeSkin(OutPacket outPacket, int skin) {
        outPacket.encodeInt(skin);
        outPacket.encodeInt(0); // the skin entry's second int (meaning not mapped)
    }
}
