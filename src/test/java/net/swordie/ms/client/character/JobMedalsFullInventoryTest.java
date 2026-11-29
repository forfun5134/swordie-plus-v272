package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.FeatureOverrides;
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

/**
 * A job advancement with a full Equip tab gives no exception: the medal is owed and given at a later login or level up
 * that finds a free slot.
 */
public class JobMedalsFullInventoryTest {
    private static final int HERO = 112;
    private static final int FIGHTER = 110;
    private static final int JUNIOR_ADVENTURER = 1142108;
    private static final int FILLER = 1302000;
    private static final int SLOTS = 4;

    @Rule public StandInDatabase db = new StandInDatabase();
    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    @Before public void seed() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        for (int id : new int[]{JUNIOR_ADVENTURER, FILLER}) {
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

    private static Char fighter() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setPosition(new Position(0, 0));
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        chr.getAvatarData().getCharacterStat().setJob(FIGHTER);
        chr.getAvatarData().getCharacterStat().setLevel(30);
        chr.getEquipInventory().setSlots(SLOTS);
        while (!chr.getEquipInventory().isFull()) {
            chr.getEquipInventory().addItem(ItemData.getEquipDeepCopy(FILLER, false));
        }
        return chr;
    }

    private static void give(Char chr) {
        List<Integer> path = JobPathModule.getJobPath(HERO);
        JobMedals.give(chr, path, path.indexOf(FIGHTER));
    }

    @Test public void aFullTabOwesTheMedalUntilASlotIsFree() {
        Char chr = fighter();

        give(chr);

        assertNull(chr.getEquipInventory().getItemByItemID(JUNIOR_ADVENTURER));
        assertEquals(String.valueOf(JUNIOR_ADVENTURER), chr.getQuestManager().getHiddenRecord(JobMedals.OWED_QR));

        JobMedals.giveOwed(chr);
        assertEquals(String.valueOf(JUNIOR_ADVENTURER), chr.getQuestManager().getHiddenRecord(JobMedals.OWED_QR));

        chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) SLOTS), false);
        JobMedals.giveOwed(chr);

        assertNotNull(chr.getEquipInventory().getItemByItemID(JUNIOR_ADVENTURER));
        assertEquals("", chr.getQuestManager().getHiddenRecord(JobMedals.OWED_QR));
    }

    @Test public void aMedalThatFitsIsGivenAndNothingIsOwed() {
        Char chr = fighter();
        chr.getEquipInventory().removeItem(chr.getEquipInventory().getItemBySlot((short) SLOTS), false);

        give(chr);

        assertNotNull(chr.getEquipInventory().getItemByItemID(JUNIOR_ADVENTURER));
        assertNull(chr.getQuestManager().getHiddenRecord(JobMedals.OWED_QR));
    }
}
