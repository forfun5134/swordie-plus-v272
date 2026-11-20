package net.swordie.ms.handlers.user;

import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/** Disassembly refuses what Item.wz marks undecomposable (GMS 272.3: Quanah's Hologram equipment). */
public class EquipExtractionTest {

    /** Character.wz Cap/01007353.img info/undecomposable 1 */
    private static final int SUPERCHARGED_HAT = 1007353;
    private static final int PLAIN_HAT = 1002357;

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    private static EquipItemInfo info(int itemId, boolean undecomposable) {
        EquipItemInfo info = new EquipItemInfo();
        info.setItemId(itemId);
        info.setUndecomposable(undecomposable);
        return info;
    }

    @Before
    public void seed() {
        for (int id : new int[]{SUPERCHARGED_HAT, PLAIN_HAT}) {
            saved.put(id, ItemData.getEquips().get(id));
        }
        ItemData.getEquips().put(SUPERCHARGED_HAT, info(SUPERCHARGED_HAT, true));
        ItemData.getEquips().put(PLAIN_HAT, info(PLAIN_HAT, false));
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
    public void hologramEquipmentIsNotDisassembled() {
        Assert.assertTrue(EquipExtraction.isUndecomposable(SUPERCHARGED_HAT));
    }

    @Test
    public void otherEquipmentStillIs() {
        Assert.assertFalse(EquipExtraction.isUndecomposable(PLAIN_HAT));
    }
}
