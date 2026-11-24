package net.swordie.ms.constants;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** Character.wz info/tuc, tucIgnoreForPotential and fixedPotential against who may give an equip potential. */
public class EquipPotentialEligibilityTest {
    private static final int GLORY_GUARD_RING_JUSTICAR = 1114316;
    private static final int FAFNIR_EDICT_TIME_LIMITED = 1216031;
    private static final int PLAIN_RING = 1112400;
    private static final int HEROIC_TENEBRIS_RING_COMPLETE = 1114311;
    private static final int TENEBRIS_RING = 1114307;

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    private Equip equip(int id, int tuc) {
        saved.putIfAbsent(id, ItemData.getEquips().get(id));
        var info = new EquipItemInfo();
        info.setItemId(id);
        info.setTuc((short) tuc);
        ItemData.getEquips().put(id, info);
        Equip equip = new Equip();
        equip.setItemId(id);
        return equip;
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

    /** The ring has no upgrade slots but tucIgnoreForPotential, so a Potential Scroll goes on it. */
    @Test
    public void anEventRingTakesPotentialWithoutUpgradeSlots() {
        Equip ring = equip(GLORY_GUARD_RING_JUSTICAR, 0);
        assertFalse(ItemConstants.canEquipHavePotential(ring));
        ring.getInfo().setTucIgnoreForPotential(true);
        assertTrue(ItemConstants.canEquipHavePotential(ring));
        assertFalse(ItemConstants.canEquipHavePotential(equip(PLAIN_RING, 0)));
    }

    /** The 272 client's is_tuc_ignore_item: the Heroic Tenebris ring takes potential with no slots, the plain one doesn't. */
    @Test
    public void theClientsNoSlotRingsTakePotential() {
        assertTrue(ItemConstants.canEquipHavePotential(equip(HEROIC_TENEBRIS_RING_COMPLETE, 0)));
        assertFalse(ItemConstants.canEquipHavePotential(equip(TENEBRIS_RING, 0)));
    }

    @Test
    public void chaosRingVariantsTakePotentialWithNoUpgradeSlots() {
        assertTrue(ItemConstants.canEquipHavePotential(equip(1114305, 0)));
        assertTrue(ItemConstants.canEquipHavePotential(equip(1114306, 0)));
        assertFalse(ItemConstants.canEquipHavePotential(equip(1114312, 0)));
        assertFalse(ItemConstants.canEquipHavePotential(equip(1114327, 0)));
    }

    /** A fixedPotential weapon comes from its box with potential, which scrolls and cubes then can't change. */
    @Test
    public void aFixedPotentialItemKeepsWhatItCameWith() {
        Equip weapon = equip(FAFNIR_EDICT_TIME_LIMITED, 8);
        weapon.getInfo().setFixedPotential(true);
        assertTrue(ItemConstants.canEquipTakePotential(weapon));
        assertFalse(ItemConstants.canEquipHavePotential(weapon));
    }
}
