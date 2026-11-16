package net.swordie.ms.client.character.items;

import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;

public class SetBoxesTest {
    private static final int FROZEN_SET = 510;
    private static final int BLACK_VOLUMEN_NOCTIS = 1216009;
    private static final int INTEMPESTUS_QUILL = 1726004;
    private static final int FROZEN_DAGGER = 1332275;
    private static final int FROZEN_HEART = 1702504;
    private static final int FROZEN_HAT = 1004404;
    private static final int FAFNIR_EDICT = 1216019;
    private static final int FAFNIR_EDICT_TIME_LIMITED = 1216031;
    private static final int FAFNIR_EDICT_EVENT = 1216032;
    private static final int FAFNIR_MANA_CRADLE = 1212063;

    private final Map<Integer, String> savedStrings = new HashMap<>();
    private final Map<Integer, EquipItemInfo> savedEquips = new HashMap<>();

    @Before
    public void seed() {
        SetBoxes.clearCache();
        savedStrings.putAll(StringData.getItemStrings());
        StringData.getItemStrings().clear();
        put(BLACK_VOLUMEN_NOCTIS, "Black Volumen Noctis", FROZEN_SET);
        put(INTEMPESTUS_QUILL, "Intempestus Quill", FROZEN_SET);
        put(FROZEN_DAGGER, "Frozen Dagger", FROZEN_SET);
        put(FROZEN_HEART, "Frozen Heart", 0);
        put(FROZEN_HAT, "Frozen Hat", FROZEN_SET);
    }

    private EquipItemInfo put(int id, String name, int setId) {
        StringData.getItemStrings().put(id, name);
        savedEquips.putIfAbsent(id, ItemData.getEquips().get(id));
        var info = new EquipItemInfo();
        info.setItemId(id);
        info.setSetItemID(setId);
        ItemData.getEquips().put(id, info);
        return info;
    }

    @After
    public void restore() {
        StringData.getItemStrings().clear();
        StringData.getItemStrings().putAll(savedStrings);
        savedEquips.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    @Test
    public void frozenBoxesTakeTheSetsEquipsByTheirWzSetNotTheirName() {
        var weaponBox = new SetBoxes.SetBox(2433509, "job", String.valueOf(FROZEN_SET), "weapon", 0, "", 0, "");
        var secondaryBox = new SetBoxes.SetBox(2433510, "job", String.valueOf(FROZEN_SET), "secondary", 0, "", 0, "");
        assertEquals(FROZEN_SET, weaponBox.wzSetId());
        assertEquals(List.of(BLACK_VOLUMEN_NOCTIS, FROZEN_DAGGER), SetBoxes.items(weaponBox));
        assertEquals(List.of(INTEMPESTUS_QUILL), SetBoxes.items(secondaryBox));
    }

    /** 1111-night log 00:08:41.4: the 15-star Fafnir box offers a Lethe the time-limited Fafnir Edict alone. */
    @Test
    public void aTimeRestrictedBoxOffersOneTimeLimitedCopyPerName() {
        put(FAFNIR_EDICT, "Fafnir Edict", 0);
        put(FAFNIR_EDICT_TIME_LIMITED, "Fafnir Edict", 0).setTimeLimited(true);
        put(FAFNIR_EDICT_EVENT, "Fafnir Edict", 0);
        put(FAFNIR_MANA_CRADLE, "Fafnir Mana Cradle", 0);
        List<Integer> ids = List.of(FAFNIR_EDICT, FAFNIR_EDICT_TIME_LIMITED, FAFNIR_EDICT_EVENT, FAFNIR_MANA_CRADLE);
        assertEquals(List.of(FAFNIR_EDICT_TIME_LIMITED, FAFNIR_MANA_CRADLE), SetBoxes.oneOfEachName(ids, true));
        assertEquals(List.of(FAFNIR_EDICT, FAFNIR_MANA_CRADLE), SetBoxes.oneOfEachName(ids, false));
        var box = new SetBoxes.SetBox(2634981, "choose", "Fafnir", "weapon", 15, "Epic", 90,
                "15-star Fafnir Weapon Set Box (Time-Restricted)");
        assertEquals(true, box.isTimeRestricted());
    }

    @Test
    public void aNamedSetStillMatchesByName() {
        var named = new SetBoxes.SetBox(1, "random", "Frozen", "weapon", 0, "", 0, "");
        assertEquals(0, named.wzSetId());
        assertEquals(List.of(FROZEN_DAGGER, FROZEN_HEART), SetBoxes.items(named));
    }
}
