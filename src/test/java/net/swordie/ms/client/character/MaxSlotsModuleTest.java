package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.constants.ServerFeatures.Feature.EXTRA_INVENTORY_SLOTS;
import static net.swordie.ms.constants.ServerFeatures.Feature.EXTRA_STORAGE_SLOTS;
import static org.junit.Assert.assertEquals;

/** Extra inventory and storage slots: 0 is the official count, and no setting ever closes a slot. */
public class MaxSlotsModuleTest {
    private static final int EXTRA_TAB = 16;
    private static final int EXTRA_STORAGE = 20;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    @After
    public void restore() {
        FeatureOverrides.clear();
    }

    @Test
    public void officialSlotsLeaveANewCharacterAndStorageAlone() {
        settings(0, 0);
        Char chr = player(Inventory.START_SLOTS, GameConstants.DEFAULT_TRUNK_SIZE);

        enter(chr);

        int tab = Inventory.START_SLOTS;
        assertEquals(List.of(tab, tab, tab, tab), tabs(chr));
        assertEquals(GameConstants.DEFAULT_TRUNK_SIZE, chr.getAccount().getTrunk().getSlotCount());
    }

    @Test
    public void extraSlotsOpenOnTopOfTheOfficialStart() {
        settings(EXTRA_TAB, EXTRA_STORAGE);
        Char chr = player(Inventory.START_SLOTS, GameConstants.DEFAULT_TRUNK_SIZE);

        enter(chr);

        int tab = Inventory.START_SLOTS + EXTRA_TAB;
        assertEquals(List.of(tab, tab, tab, tab), tabs(chr));
        assertEquals(GameConstants.DEFAULT_TRUNK_SIZE + EXTRA_STORAGE, chr.getAccount().getTrunk().getSlotCount());
    }

    @Test
    public void slotsOpenedBeforeStayOpenWithOfficialSlots() {
        settings(0, 0);
        Char chr = player(Inventory.MAX_SLOTS, GameConstants.MAX_TRUNK_SIZE);

        enter(chr);

        assertEquals(List.of(Inventory.MAX_SLOTS, Inventory.MAX_SLOTS, Inventory.MAX_SLOTS, Inventory.MAX_SLOTS),
                tabs(chr));
        assertEquals(GameConstants.MAX_TRUNK_SIZE, chr.getAccount().getTrunk().getSlotCount());
    }

    @Test
    public void theMostASettingOpensIsTheClientsMaximum() {
        settings(EXTRA_INVENTORY_SLOTS.getMax(), EXTRA_STORAGE_SLOTS.getMax());
        Char chr = player(Inventory.START_SLOTS, GameConstants.DEFAULT_TRUNK_SIZE);

        enter(chr);

        assertEquals(List.of(Inventory.MAX_SLOTS, Inventory.MAX_SLOTS, Inventory.MAX_SLOTS, Inventory.MAX_SLOTS),
                tabs(chr));
        assertEquals(GameConstants.MAX_TRUNK_SIZE, chr.getAccount().getTrunk().getSlotCount());
    }

    private static void settings(int extraTab, int extraStorage) {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),
                Map.of(EXTRA_INVENTORY_SLOTS, extraTab, EXTRA_STORAGE_SLOTS, extraStorage));
    }

    private static Char player(int tabSlots, int storageSlots) {
        Char chr = WorldTestUtil.player(WorldType.Normal, WorldId.Bera);
        for (Inventory inventory : List.of(chr.getEquipInventory(), chr.getConsumeInventory(), chr.getEtcInventory(),
                chr.getInstallInventory())) {
            inventory.setSlots(tabSlots);
        }
        chr.getAccount().setTrunk(new Trunk(storageSlots));
        return chr;
    }

    private static void enter(Char chr) {
        MaxSlotsModule.raiseInventories(chr);
        MaxSlotsModule.onLogin(chr);
    }

    private static List<Integer> tabs(Char chr) {
        return List.of(chr.getEquipInventory().getSlots(), chr.getConsumeInventory().getSlots(),
                chr.getEtcInventory().getSlots(), chr.getInstallInventory().getSlots());
    }
}
