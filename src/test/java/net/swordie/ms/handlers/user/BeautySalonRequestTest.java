package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.BeautyAlbum;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.Packet;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/** The v271 Beauty Salon's In 2024 Save, Delete and Change, answered with Out 738 (client 0x145b05db0). */
public class BeautySalonRequestTest {
    @Rule public StandInDatabase db = new StandInDatabase();

    private static final int HAIR = 30000, SAVED_HAIR = 30010;
    private static final int HENESYS_HAIR_SALON = 100000104;
    private final List<String> sent = new ArrayList<>();

    @Before public void installWorldSettings() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After public void restore() {
        FeatureOverrides.clear();
    }

    /** The account, the client and the map are all in Bera, so the character's world is one. */
    private Char player() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.getAvatarData().setAvatarLook(new AvatarLook(true));
        chr.getAvatarData().getAvatarLook().setHair(HAIR);
        chr.getAvatarData().getAvatarLook().setEarStyle(EarStyle.Normal);
        Field salon = new Field(HENESYS_HAIR_SALON);
        salon.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(salon);
        chr.getAccount().setUnion(new Union()); // the avatar broadcast reads the total stats
        Client client = new Client(null, new byte[4], new byte[4]) {
            @Override public void write(Packet packet) {
                if (packet.getHeader() == OutHeader.BEAUTY_ALBUM_RESULT.getValue()) {
                    sent.add(HexFormat.of().withUpperCase().formatHex(packet.getData()));
                }
            }
        };
        client.setWorldId((byte) chr.getAccount().getWorldId());
        client.setChr(chr);
        chr.setClient(client);
        return chr;
    }

    private static void request(Char chr, String hex) {
        BeautyAlbumHandler.handleBeautyAlbumRequest(chr, new InPacket(HexFormat.of().parseHex(hex.replace(" ", ""))));
    }

    @Test public void saveStoresTheCurrentLookInThatSlot() {
        Char chr = player();
        request(chr, "02 03 00 00 00"); // save the normal hair in hair slot 0
        assertEquals(HAIR, chr.getBeautyAlbum().get(BeautyAlbum.HAIR * 10000));
        assertEquals(List.of("F102" + "030200" + "01" + "30750000" + "30750000" + "000000" + "00000000"), sent);
        assertFalse(db.saved.isEmpty());
    }

    @Test public void changeAppliesTheSavedLookFor100000Mesos() {
        Char chr = player();
        chr.addMoney(150_000);
        chr.getBeautyAlbum().set(BeautyAlbum.HAIR * 10000 + 1, SAVED_HAIR);
        request(chr, "04 03 00 01 00");
        assertEquals(SAVED_HAIR, chr.getAvatarData().getAvatarLook().getHair());
        assertEquals(50_000, chr.getMoney());
        assertEquals(List.of("F102" + "030400" + "01" + "31750000" + "3A750000" + "000000" + "00000000"), sent);
    }

    @Test public void changeWithoutTheMesosChangesNothing() {
        Char chr = player();
        chr.addMoney(99_999);
        chr.getBeautyAlbum().set(BeautyAlbum.HAIR * 10000 + 1, SAVED_HAIR);
        request(chr, "04 03 00 01 00");
        assertEquals(HAIR, chr.getAvatarData().getAvatarLook().getHair());
        assertEquals(99_999, chr.getMoney());
        assertTrue(sent.isEmpty());
    }

    @Test public void deleteClearsTheSlot() {
        Char chr = player();
        chr.getBeautyAlbum().set(BeautyAlbum.HAIR * 10000 + 1, SAVED_HAIR);
        request(chr, "03 03 00 31750000 3A750000 000000 00000000");
        assertEquals(-1, chr.getBeautyAlbum().get(BeautyAlbum.HAIR * 10000 + 1));
        assertEquals(List.of("F102" + "030300" + "01"), sent);
    }

    @Test public void slotsOutsideTheRoomOrEmptyOnesAreRefused() {
        Char chr = player();
        request(chr, "02 03 00 09 00"); // hair has 9 slots: 0-8
        request(chr, "04 03 00 02 00"); // empty slot
        request(chr, "03 03 00 35750000 3A750000 000000 00000000"); // empty hair slot 5
        request(chr, "03 03 00 21750000 3A750000 000000 00000000"); // not a hair code
        assertTrue(sent.isEmpty());
        assertEquals(HAIR, chr.getAvatarData().getAvatarLook().getHair());
    }
}
