package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

/**
 * A 2nd job Erel Light with a full Equip tab gets no exception, loses no Keir, and is owed what didn't fit until a
 * later login or level up finds the slot.
 */
public class ErelLightFullInventoryTest {
    private static final int KEIR1 = 1352881;
    private static final int KEIR2 = 1352882;
    private static final int MEDAL2 = 1143541;
    private static final int OTHER_SHIELD = 1352999;
    private static final int FILLER = 1302000;
    private static final int SLOTS = 6;

    @Rule public StandInDatabase db = new StandInDatabase();
    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();
    private static final int[] IDS = {KEIR1, KEIR2, MEDAL2, 1143542, OTHER_SHIELD, FILLER};

    @Before public void seed() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : IDS) {
            saved.put(id, ItemData.getEquips().get(id));
            var info = new EquipItemInfo();
            info.setItemId(id);
            info.setrJob((short) 0);
            info.setOptions(List.of(0, 0, 0, 0, 0, 0, 0));
            ItemData.getEquips().put(id, info);
        }
    }

    @After public void restore() {
        FeatureOverrides.clear();
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Char erel() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setPosition(new Position(0, 0));
        var look = new AvatarLook(true);
        look.setEarStyle(EarStyle.Normal);
        chr.getAvatarData().setAvatarLook(look);
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        var union = new Union();
        union.setPresets(3);
        union.setUnionBoards(new java.util.ArrayList<>());
        union.setAccount(chr.getAccount());
        chr.getAccount().setUnion(union);
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.EREL_LIGHT_2.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(60);
        chr.getEquipInventory().setSlots(SLOTS);
        return chr;
    }

    private static void fill(Char chr) {
        while (!chr.getEquipInventory().isFull()) {
            chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(FILLER, false));
        }
    }

    private static Equip wear(Char chr, int id) {
        Equip worn = ItemData.getEquipDeepCopy(id, false);
        worn.setBagIndex(BodyPart.Shield.getVal());
        chr.getEquippedInventory().addItem(worn);
        return worn;
    }

    @Test public void fullTabWithAnotherShieldWornGivesNothingAndLosesNothing() {
        Char chr = erel();
        Equip other = wear(chr, OTHER_SHIELD);
        fill(chr);

        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());

        assertSame(other, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertEquals(0, chr.getEquipInventory().getItems().stream().filter(i -> i.getItemId() == KEIR2
                || i.getItemId() == 1143542).count());

        chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) SLOTS), false);
        chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) (SLOTS - 1)), false);
        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());

        assertEquals(KEIR2, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(other));
        assertNotNull(chr.getEquipInventory().getItemByItemID(1143542));
    }

    private static void freeSlots(Char chr, int n) {
        for (int i = 0; i < n; i++) {
            chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) (SLOTS - i)), false);
        }
    }

    @Test public void whatAFullTabHeldBackIsOwedAndGivenAtTheNextCheck() {
        Char chr = erel();
        Equip other = wear(chr, OTHER_SHIELD);
        fill(chr);

        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());
        assertEquals(KEIR2 + "," + 1143542, chr.getQuestManager().getHiddenRecord(ErelLight.OWED_QR));

        chr.getAvatarData().getCharacterStat().setJob(JobEnum.EREL_LIGHT_3.getJobId());
        ErelLight.giveOwedExtras(chr);
        assertEquals(KEIR2 + "," + 1143542, chr.getQuestManager().getHiddenRecord(ErelLight.OWED_QR));

        freeSlots(chr, 2);
        ErelLight.giveOwedExtras(chr);

        assertEquals(KEIR2, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertTrue(chr.getEquipInventory().getItems().contains(other));
        assertNotNull(chr.getEquipInventory().getItemByItemID(1143542));
        assertEquals("", chr.getQuestManager().getHiddenRecord(ErelLight.OWED_QR));
    }

    @Test public void anOwedKeirOfAPastJobIsDroppedButItsMedalStillComes() {
        Char chr = erel();
        Equip other = wear(chr, OTHER_SHIELD);
        fill(chr);
        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());

        chr.getAvatarData().getCharacterStat().setJob(JobEnum.EREL_LIGHT_4.getJobId());
        freeSlots(chr, 2);
        ErelLight.giveOwedExtras(chr);

        assertSame(other, chr.getEquippedItemByBodyPart(BodyPart.Shield));
        assertNull(chr.getEquipInventory().getItemByItemID(KEIR2));
        assertNotNull(chr.getEquipInventory().getItemByItemID(1143542));
        assertEquals("", chr.getQuestManager().getHiddenRecord(ErelLight.OWED_QR));
    }

    @Test public void nothingHeldBackWritesNoRecord() {
        Char chr = erel();
        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());
        assertNull(chr.getQuestManager().getHiddenRecord(ErelLight.OWED_QR));
    }

    @Test public void fullTabStillSwapsTheOldKeirAndKeepsIt() {
        Char chr = erel();
        wear(chr, KEIR1);
        fill(chr);

        ErelLight.giveAdvancementExtras(chr, JobEnum.EREL_LIGHT_3.getJobId());

        assertEquals(KEIR2, chr.getEquippedItemByBodyPart(BodyPart.Shield).getItemId());
        assertEquals(0, chr.getEquipInventory().getItems().stream().filter(i -> i.getItemId() == KEIR1).count());
        assertEquals(0, chr.getEquipInventory().getItems().stream().filter(i -> i.getItemId() == 1143542).count());
    }
}
