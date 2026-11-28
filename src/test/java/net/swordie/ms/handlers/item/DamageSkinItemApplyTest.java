package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.DamageSkinConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/**
 * Damage skin items with no script (#bug-reports: Erel Light / Sovereign of Oaths (Unit) couldn't be stored). The v272
 * client sends them as USER_DAMAGE_SKIN_ITEM_REPLACE_REQUEST once the player types "Change" (sender 0x145F25160): the
 * skin replaces the regular one and the item is used up; Save stores it. The separate slot is the MVP skins' own
 * (Install 3130000..3139999, request type 3, sender 0x1460A3510), toggled on and off and never stored.
 */
public class DamageSkinItemApplyTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    // v272 Item.wz Consume/0274.img: no spec, no script, notConsume 1
    private static final int[] REPLACE_ITEMS = {
            2740184, // Erel Light Damage Skin (Unit)
            2740195, // Sovereign of Oaths Damage Skin (Unit), timeLimited
            2740196, // Sovereign of Oaths Damage Skin (Unit)
            2740007, // Meow Punch Damage Skin (Symbol)
            2740029, // Afternoon Tea Damage Skin (Symbol)
            2740081, // Ice Gem Damage Skin, timeLimited
            2740050, // Octo Damage Skin
            2740138, // Bargain Sale Damage Skin
    };
    private static final int EREL_LIGHT = 2740184, EREL_LIGHT_SKIN = 1624;
    private static final int MVP_BASIC_UNIT = 3130004, MVP_SPECIAL = 3130000;
    private static final byte REG = 0, ACTIVE_UNIT = 3;

    private Char chr;

    @Before
    public void aCharacter() {
        GameDataAssume.dats();
        GameDataAssume.wz(); // the skin record's quest data
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8405, 0));
        chr.getQuestManager().addQuest(new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started));
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    private Item give(int itemId) {
        Item item = ItemData.getItemDeepCopy(itemId);
        assertNotNull(itemId + " is in the item data", item);
        if (itemId / 1000000 == 3) {
            chr.getInstallInventory().addItem(item);
        } else {
            chr.getConsumeInventory().addItem(item);
        }
        return item;
    }

    private void replaceRequest(Item item, int skinId) {
        OutPacket out = new OutPacket();
        out.encodeInt(0); // tick
        out.encodeInt(item.getBagIndex());
        out.encodeInt(item.getItemId());
        out.encodeInt(skinId);
        ItemHandler.handleUserDamageSkinItemReplaceRequest(chr, new InPacket(out.getData()));
    }

    private void saveRequest() {
        SkillHandler.handleUserDamageSkinSaveRequest(chr, new InPacket(new byte[]{REG}));
    }

    private void toggleRequest(int itemId) {
        OutPacket out = new OutPacket();
        out.encodeByte(ACTIVE_UNIT);
        out.encodeInt(itemId);
        SkillHandler.handleUserDamageSkinSaveRequest(chr, new InPacket(out.getData()));
    }

    private List<Integer> stored() {
        return CharEncoder.savedDamageSkins(chr).stream().map(DamageSkinSaveData::getDamageSkinID)
                .collect(Collectors.toList());
    }

    @Test
    public void everyListedItemReplacesTheRegularSkinAndIsUsedUp() {
        for (int itemId : REPLACE_ITEMS) {
            int skin = DamageSkinConstants.getDamageSkinIdByItemId(itemId);
            assertTrue(itemId + " gives a skin", skin >= 0);
            assertFalse(itemId + " is no separate-slot item", DamageSkinConstants.isSeparateSlotSkinItem(itemId));

            replaceRequest(give(itemId), skin);

            assertFalse(itemId + " is used up", chr.hasItem(itemId));
            assertEquals(itemId + " is the regular skin", skin, chr.getDamageSkin().getDamageSkinID());
            assertEquals(itemId, chr.getDamageSkin().getItemID());
            assertNull(chr.getUnitDamageSkin());
            assertEquals(skin, chr.getActiveDamageSkin().getDamageSkinID());
            assertEquals("applying stores nothing", List.of(), stored());
        }
    }

    @Test
    public void anAppliedItemSkinIsStoredWithSaveAndOnlyOnce() {
        replaceRequest(give(EREL_LIGHT), EREL_LIGHT_SKIN);
        saveRequest();
        assertEquals(List.of(EREL_LIGHT_SKIN), stored());
        saveRequest(); // already stored
        assertEquals(List.of(EREL_LIGHT_SKIN), stored());
    }

    @Test
    public void storageFullStillLetsTheItemApplyButSaveStoresNothing() {
        int slots = CharEncoder.damageSkinSlots(chr);
        for (int i = 0; i < slots; i++) {
            chr.saveDamageSkin(new DamageSkinSaveData(10_000 + i, 2_900_000 + i, false, "filler"));
        }
        replaceRequest(give(EREL_LIGHT), EREL_LIGHT_SKIN);
        assertEquals(EREL_LIGHT_SKIN, chr.getDamageSkin().getDamageSkinID());
        saveRequest();
        assertFalse(stored().contains(EREL_LIGHT_SKIN));
        assertEquals(slots, stored().size());
    }

    @Test
    public void aRequestThatDoesNotMatchUsesNothingUp() {
        Item erel = give(EREL_LIGHT);
        DamageSkinSaveData before = chr.getDamageSkin();
        replaceRequest(erel, EREL_LIGHT_SKIN + 1); // not this item's skin
        assertTrue(chr.hasItem(EREL_LIGHT));
        assertEquals(before, chr.getDamageSkin());
    }

    @Test
    public void theMvpSkinsAreTheSeparateSlotsAndToggleOnAndOff() {
        assertTrue(DamageSkinConstants.isSeparateSlotSkinItem(MVP_BASIC_UNIT));
        assertTrue(DamageSkinConstants.isSeparateSlotSkinItem(MVP_SPECIAL));
        give(MVP_BASIC_UNIT);
        int mvpSkin = ItemData.getItemInfoByID(MVP_BASIC_UNIT).getDamageSkinId();

        toggleRequest(MVP_BASIC_UNIT);
        assertEquals(mvpSkin, chr.getUnitDamageSkin().getDamageSkinID());
        assertTrue("the MVP skin item stays", chr.hasItem(MVP_BASIC_UNIT));
        assertEquals(mvpSkin, chr.getActiveDamageSkin().getDamageSkinID());

        saveRequest(); // the client refuses Save while the separate slot is in use; so does the server
        assertEquals(List.of(), stored());

        toggleRequest(0); // the client sends 0 to take it off
        assertNull(chr.getUnitDamageSkin());
    }

    @Test
    public void theSeparateSlotTakesNoConsumeSkinItem() {
        give(EREL_LIGHT);
        toggleRequest(EREL_LIGHT);
        assertNull(chr.getUnitDamageSkin());
        assertTrue(chr.hasItem(EREL_LIGHT));
    }

    @Test
    public void aConsumeSkinItemAnOlderBuildPutInTheSeparateSlotIsIgnored() {
        // older builds put these items in the separate slot (and kept the item): the client then refused Save
        chr.setUnitDamageSkin(EREL_LIGHT, net.swordie.ms.util.FileTime.currentTime());
        chr.setDamageSkin(new DamageSkinSaveData(EREL_LIGHT_SKIN, EREL_LIGHT, false, "Erel Light"));
        assertNull(chr.getUnitDamageSkin());

        saveRequest();

        assertEquals(List.of(EREL_LIGHT_SKIN), stored());
    }
}
