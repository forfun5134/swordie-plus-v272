package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.beauty.BeautyAlbumResult;
import org.junit.Test;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** USER_BEAUTY_DATA_RESULT messages. */
public class BeautyAlbumGoldenTest {

    @Test
    public void beautyAlbum() {
        BeautyAlbum album = new BeautyAlbum(1);
        album.set(30001, 30000);
        assertBytes("7106 A7CE19AE 03010000 007F6400 00000900 00000900 00000600 000012FF FFFFFF00 00003075 00000000 00FFFFFF FF000000 FFFFFFFF 000000FF FFFFFF00 0000FFFF FFFF0000 00FFFFFF FF000000 FFFFFFFF 000000FF FFFFFF00 000012FF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFFFF FFFFFF0C FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000 FFFFFFFF 00000000", BeautyAlbumPacket.result(BeautyAlbumResult.refresh(album)));
        assertBytes("7106 F6076F01 01010000 00", BeautyAlbumPacket.result(BeautyAlbumResult.change(true)));
        assertBytes("7106 87A44F49 07010000 00317500 00307500 00000000", BeautyAlbumPacket.result(BeautyAlbumResult.save(true, 30001, 30000)));
        assertBytes("7106 87A44F49 0B010000 00224E00 00204E00 00", BeautyAlbumPacket.result(BeautyAlbumResult.save(true, 20002, 20000)));
        assertBytes("7106 87A44F49 13010000 00409C00 00020000 00000000 00", BeautyAlbumPacket.result(BeautyAlbumResult.save(true, 40000, 2)));
        assertBytes("7106 87A44F49 03000000 0050C300 00", BeautyAlbumPacket.result(BeautyAlbumResult.save(false, 50000, -1)));
        assertBytes("7106 D4818D61 07010000 00030000 000C0000 00", BeautyAlbumPacket.result(BeautyAlbumResult.extend(BeautyAlbum.HAIR, 12)));
    }

    /**
     * v271 CharacterData F88 (decoder 0x1407a6ff0): face, hair, skin, each 1 slot count, 1 entry count, entries of
     * 4 slot code (the client counts an entry only when it is above 0), 4 look, 1 1 1 (hair mix), 4.
     */
    @Test
    public void v271AlbumInCharacterData() {
        BeautyAlbum album = new BeautyAlbum(1);
        album.set(30001, 30000);
        album.set(20000, 20005);
        OutPacket out = new OutPacket();
        BeautyAlbumPacket.encodeV271Album(out, album);
        assertBytes("09 01 204E0000 254E0000 000000 00000000"
                + " 09 01 31750000 30750000 000000 00000000"
                + " 06 00", out);
    }

    /** v271 Out 738 (0x145b05db0): 1 album type, 1 mode, 1 (unread); mode 5 = 1 slot count, 4 (UI page). */
    @Test
    public void v271SlotCount() {
        assertBytes("F102 02 05 00 0A 00000000", BeautyAlbumPacket.slotCount(BeautyAlbum.FACE, 10));
    }
}
