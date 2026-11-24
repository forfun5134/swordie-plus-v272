package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** @upgrades leaves worn gear the game marks unchangeable alone (Angelic Buster's Pink Soul Ring, KB2022). */
public class UpgradeFinderFixedGearTest {

    /** Character.wz Weapon/01352601.img info/unchangeable 1 */
    private static final int PINK_SOUL_RING = 1352601;
    /** Character.wz Weapon/01352604.img, no unchangeable */
    private static final int LATER_SOUL_RING = 1352604;

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    private static EquipItemInfo info(int itemId, boolean unchangeable) {
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(itemId);
        info.setUnchangeable(unchangeable);
        return info;
    }

    private static Equip equip(int itemId) {
        Equip equip = new Equip();
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(itemId);
        return equip;
    }

    @Before
    public void seed() {
        for (int id : new int[]{PINK_SOUL_RING, LATER_SOUL_RING}) {
            saved.put(id, ItemData.getEquips().get(id));
        }
        ItemData.getEquips().put(PINK_SOUL_RING, info(PINK_SOUL_RING, true));
        ItemData.getEquips().put(LATER_SOUL_RING, info(LATER_SOUL_RING, false));
    }

    @After
    public void restore() {
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    @Test
    public void theStarterSoulRingStaysOn() {
        Assert.assertTrue(UpgradeFinder.isFixedInPlace(equip(PINK_SOUL_RING)));
    }

    @Test
    public void otherGearCanBeSwapped() {
        Assert.assertFalse(UpgradeFinder.isFixedInPlace(equip(LATER_SOUL_RING)));
        Assert.assertFalse(UpgradeFinder.isFixedInPlace(null));
    }
}
