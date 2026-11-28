package net.swordie.ms.client.character.items;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.PetInfo;
import net.swordie.ms.loaders.containerclasses.SetItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** A pet set keeps the skills of every level it has reached, as GMS does, and loses those above it. */
public class PetSetTierSkillsTest {
    private static final int SET = 990001;
    private static final List<Integer> PETS = List.of(5009901, 5009902, 5009903);
    private static final List<Integer> TIER_SKILLS = List.of(80009901, 80009902, 80009903);

    @Rule public StandInDatabase db = new StandInDatabase();
    private Map<Integer, SetItemInfo> sets;
    private Map<Integer, PetInfo> pets;
    private Field offsets;
    private Object savedOffsets;

    @Before
    @SuppressWarnings("unchecked")
    public void fixture() throws Exception {
        Field setField = EtcData.class.getDeclaredField("setItemInfos");
        setField.setAccessible(true);
        sets = (Map<Integer, SetItemInfo>) setField.get(null);
        Method petMethod = ItemData.class.getDeclaredMethod("getPets");
        petMethod.setAccessible(true);
        pets = (Map<Integer, PetInfo>) petMethod.invoke(null);
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }

        SetItemInfo set = new SetItemInfo(SET);
        for (int i = 0; i < PETS.size(); i++) {
            set.addItemId(PETS.get(i));
            set.addEffectActiveSkill(i + 1, TIER_SKILLS.get(i), 1);
            PetInfo pi = new PetInfo();
            pi.setItemID(PETS.get(i));
            pi.setSetItemID(SET);
            pets.put(PETS.get(i), pi);
            SkillInfo si = new SkillInfo();
            si.setSkillId(TIER_SKILLS.get(i));
            si.setRootId(TIER_SKILLS.get(i) / 10000);
            si.setMaxLevel(1);
            si.setPsd(true);
            SkillData.getSkillInfos().put(TIER_SKILLS.get(i), si);
            testOffsets.put(TIER_SKILLS.get(i), 0);
        }
        sets.put(SET, set);
        offsets.set(null, testOffsets);
    }

    @After
    public void restore() throws Exception {
        sets.remove(SET);
        PETS.forEach(pets::remove);
        TIER_SKILLS.forEach(SkillData.getSkillInfos()::remove);
        offsets.set(null, savedOffsets);
    }

    private static Pet summon(Char chr, int itemId, int idx) {
        PetItem item = new PetItem();
        item.setItemId(itemId);
        item.setId(itemId);
        item.setQuantity(1);
        item.setInvType(InvType.CASH);
        item.setBagIndex(idx + 1);
        chr.getCashInventory().getItems().add(item);
        Pet pet = new Pet(itemId, chr.getId());
        pet.setIdx(idx);
        pet.setItem(item);
        chr.addPet(pet);
        item.activatePet(chr, pet);
        return pet;
    }

    @Test
    public void threePetsOutHoldEveryLevelsSkillAndOneLeavingDropsTheTop() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(Set.of());
        chr.getCashInventory().setSlots((short) 96);
        Pet first = summon(chr, PETS.get(0), 0);
        summon(chr, PETS.get(1), 1);
        Pet third = summon(chr, PETS.get(2), 2);

        TIER_SKILLS.forEach(id -> assertTrue("skill " + id, chr.hasSkill(id)));

        third.getItem().deactivatePet(chr, third);
        chr.removePet(third);

        assertTrue(chr.hasSkill(TIER_SKILLS.get(0)));
        assertTrue(chr.hasSkill(TIER_SKILLS.get(1)));
        assertFalse(chr.hasSkill(TIER_SKILLS.get(2)));
        assertEquals(1, chr.getSkill(TIER_SKILLS.get(0)).getCurrentLevel());

        first.getItem().deactivatePet(chr, first);
        chr.removePet(first);

        assertTrue(chr.hasSkill(TIER_SKILLS.get(0)));
        assertFalse(chr.hasSkill(TIER_SKILLS.get(1)));
    }
}
