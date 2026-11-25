package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.converters.InlinedIntArrayConverter;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class CharacterSelectLookTest {

    private static final int KANNA = 4212;
    private static final int HAIR = 34867;
    private static final int FACE = 21459;
    private static final int SKIN = 2;
    private static final int HAT = 1004810;
    private static final int CASH_HAT = 1006259;
    private static final int OVERALL = 1053065;
    private static final int FAN = 1552110;
    private static final int CASH_WEAPON = 1702000;
    private static final int SYMBOL = 1712001;
    private static final int STORED_HAT = 1002800;

    private static Account newAccount() {
        return new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
    }

    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static void wear(Char chr, int itemId, int pos, boolean cash) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setCash(cash);
        equip.setBagIndex(pos);
        chr.getEquippedInventory().getItems().add(equip);
    }

    private static Char staleKanna() {
        Char chr = new Char(newAccount(), "Look", 0, 0, KANNA, (short) 0, (byte) 1, (byte) 0, 20000, 30000,
                new int[0]);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setHair(HAIR);
        cs.setFace(FACE);
        cs.setSkin(SKIN);
        cs.setJob(KANNA);
        AvatarLook al = chr.getAvatarData().getAvatarLook();
        al.setHairMix(0, 3, 50);
        al.setHairEquips(new ArrayList<>(List.of(1002249, 1052986, 1062055, 1072005, 1552000)));
        al.setUnseenEquips(new ArrayList<>(List.of(1002249)));
        al.setWeaponId(1552000);
        wear(chr, HAT, 1, false);
        wear(chr, OVERALL, 5, false);
        wear(chr, FAN, 11, false);
        wear(chr, CASH_HAT, 101, true);
        wear(chr, CASH_WEAPON, 111, true);
        wear(chr, SYMBOL, 1600, false);
        wear(chr, STORED_HAT, 3101, true);
        return chr;
    }

    private static byte[] encode(AvatarLook al) {
        OutPacket out = new OutPacket();
        al.encode(out);
        return out.getData();
    }

    @Test
    public void theLookIsWhatIsWornWithTheCharactersOwnHairAndFace() {
        Char chr = staleKanna();
        chr.rebuildAvatarLook();
        AvatarLook al = chr.getAvatarData().getAvatarLook();

        Assert.assertEquals(List.of(OVERALL, FAN, CASH_HAT), al.getHairEquips());
        Assert.assertEquals(List.of(HAT, CASH_WEAPON), al.getUnseenEquips());
        Assert.assertEquals(FAN, al.getWeaponId());
        Assert.assertEquals(CASH_WEAPON, al.getWeaponStickerId());
        Assert.assertEquals(HAIR, al.getEncodedHair());
        Assert.assertEquals(FACE, al.getEncodedFace());
        Assert.assertEquals(SKIN, al.getSkin());
        Assert.assertEquals(KANNA, al.getJob());
    }

    @Test
    public void angelicBusterShowsInTheFormSheLoggedOutIn() {
        for (boolean dressedUp : new boolean[]{true, false}) {
            Char chr = new Char(newAccount(), "Look", 0, 0, 6512, (short) 0, (byte) 1, (byte) 0, 21173, 37141,
                    new int[0]);
            chr.getAvatarData().getCharacterStat().setJob(6512);
            BeautyAlbum album = new BeautyAlbum(0);
            album.setDressOn(dressedUp);
            chr.setBeautyAlbum(album);
            chr.getAvatarData().getAvatarLook().setDressUp(!dressedUp);
            chr.rebuildAvatarLook();
            Assert.assertEquals(dressedUp, chr.getAvatarData().getAvatarLook().isDressUp());
        }
    }

    @Test
    public void theSavedLookEncodesAsTheLookInGame() {
        Char chr = staleKanna();
        chr.rebuildAvatarLook();
        AvatarLook al = chr.getAvatarData().getAvatarLook();
        al.setName("Look");

        AvatarLook loaded = al.deepCopy();
        loaded.setHairEquips(InlinedIntArrayConverter.fromDbColumn(
                InlinedIntArrayConverter.toDbColumn(al.getHairEquips())));
        loaded.setUnseenEquips(InlinedIntArrayConverter.fromDbColumn(
                InlinedIntArrayConverter.toDbColumn(al.getUnseenEquips())));
        loaded.setPetIDs(al.getPetIDs());
        loaded.setName("Look");
        Char reloaded = new Char(newAccount(), "Look", 0, 0, KANNA, (short) 0, (byte) 1, (byte) 0, FACE, HAIR,
                new int[0]);
        reloaded.getAvatarData().setAvatarLook(loaded);
        reloaded.getAvatarData().getCharacterStat().setSkin(SKIN);
        reloaded.getAvatarData().getCharacterStat().setJob(KANNA);
        reloaded.setEquippedInventory(chr.getEquippedInventory());

        byte[] inGame = encode(al);
        Assert.assertArrayEquals(inGame, encode(loaded));
        reloaded.rebuildAvatarLook();
        Assert.assertArrayEquals(inGame, encode(loaded));

        ByteBuffer bb = ByteBuffer.wrap(inGame).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(FACE, bb.getInt(6));
        Assert.assertEquals(HAIR, bb.getInt(15));
        byte[] firstEntry = Arrays.copyOfRange(inGame, 19, 24);
        Assert.assertEquals(ItemConstants.getBodyPartFromItem(OVERALL, 1), firstEntry[0]);
        Assert.assertEquals(OVERALL, ByteBuffer.wrap(firstEntry, 1, 4).order(ByteOrder.LITTLE_ENDIAN).getInt());
    }

    @Test
    public void zerosTwoLooksKeepTheirEquips() {
        Char chr = staleKanna();
        chr.getAvatarData().getCharacterStat().setJob(10112);
        chr.rebuildAvatarLook();
        AvatarLook al = chr.getAvatarData().getAvatarLook();
        Assert.assertEquals(List.of(1002249, 1052986, 1062055, 1072005, 1552000), al.getHairEquips());
        Assert.assertEquals(10112, al.getJob());
    }
}
