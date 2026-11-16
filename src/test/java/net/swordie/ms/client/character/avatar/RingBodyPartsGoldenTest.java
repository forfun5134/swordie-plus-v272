package net.swordie.ms.client.character.avatar;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Rings go out in the look with the slot they are worn in, against GMS 271 "Easy Lucid" 17:04:01.354
 * USER_ENTER_FIELD: four cash rings on 12, 13, 15, 16, covering two rings worn on 13 and 15, which the hidden list
 * sends as 13 and 15.
 */
public class RingBodyPartsGoldenTest {

    private static final String GMS_SHOWN_RINGS = "0CD2001100" + "0D76061100" + "0F0F061100" + "10D4001100";
    private static final String GMS_HIDDEN_LIST = "0DF3FB1000" + "0F43FC1000" + "FF";
    private static final String LIST_END = "FF";
    private static final byte LIST_END_BYTE = -1;
    private static final int ENTRY_SIZE = 5;
    private static final int EMPTY_LOOK_PREFIX = 19;

    private static final int RING_ON_13 = 1113075;
    private static final int RING_ON_15 = 1113155;
    private static final int CASH_RING_ON_12 = 1114322;
    private static final int CASH_RING_ON_13 = 1115766;
    private static final int CASH_RING_ON_15 = 1115663;
    private static final int CASH_RING_ON_16 = 1114324;
    private static final int CONTINUOUS_RING = 1113345;
    private static final int SPECIAL_RING_SLOT = 63;

    @Before
    public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    private static Char newChar() {
        Account account = new Account(0, WorldId.Bera.getVal()) {
            private final Set<Char> characters = new HashSet<>();

            @Override
            public Set<Char> getCharacters() {
                return characters;
            }
        };
        return new Char(account, "Rings", 0, 0, 0, (short) 0, (byte) 1, (byte) 0, 20000, 30000, new int[0]);
    }

    private static Equip wear(Char chr, int itemId, int pos, boolean cash) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        equip.setCash(cash);
        equip.setBagIndex(pos);
        chr.getEquippedInventory().getItems().add(equip);
        return equip;
    }

    private static String equipLists(AvatarLook al) {
        OutPacket out = new OutPacket();
        al.encode(out);
        byte[] data = out.getData();
        int end = EMPTY_LOOK_PREFIX;
        for (int list = 0; list < 2; list++) {
            while (data[end] != LIST_END_BYTE) {
                end += ENTRY_SIZE;
            }
            end++;
        }
        StringBuilder sb = new StringBuilder();
        for (int i = EMPTY_LOOK_PREFIX; i < end; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    @Test
    public void ringsKeepTheirWornSlotsInBothLists() {
        Char chr = newChar();
        wear(chr, RING_ON_13, 13, false);
        wear(chr, RING_ON_15, 15, false);
        wear(chr, CASH_RING_ON_12, 112, true);
        wear(chr, CASH_RING_ON_13, 113, true);
        wear(chr, CASH_RING_ON_15, 115, true);
        wear(chr, CASH_RING_ON_16, 116, true);
        chr.rebuildAvatarLook();

        Assert.assertEquals(GMS_SHOWN_RINGS + LIST_END + GMS_HIDDEN_LIST,
                equipLists(chr.getAvatarData().getAvatarLook()));
    }

    @Test
    public void ringsPutOnLaterKeepTheirSlots() {
        Char chr = newChar();
        chr.equipAvatarLookLogic(wear(chr, RING_ON_15, 15, false), -15);
        chr.equipAvatarLookLogic(wear(chr, RING_ON_13, 13, false), -13);
        chr.equipAvatarLookLogic(wear(chr, CONTINUOUS_RING, SPECIAL_RING_SLOT, false), -SPECIAL_RING_SLOT);
        AvatarLook al = chr.getAvatarData().getAvatarLook();

        Assert.assertEquals("0F43FC1000" + "0DF3FB1000" + "3F01FD1000" + LIST_END + LIST_END, equipLists(al));
        Assert.assertEquals(equipLists(al), equipLists(al.deepCopy()));
    }

    @Test
    public void ringsWithoutAKnownSlotTakeOneRingSlotEach() {
        AvatarLook al = new AvatarLook(true);
        al.setEarStyle(EarStyle.Normal);
        al.setHairEquips(new ArrayList<>(List.of(RING_ON_13, RING_ON_15)));

        Assert.assertEquals("0CF3FB1000" + "0D43FC1000" + LIST_END + LIST_END, equipLists(al));
    }
}
