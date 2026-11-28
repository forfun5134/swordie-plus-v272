package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.loaders.SkillData;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Genesis and Destiny weapons give their skills while worn (a GMS skill list with a Genesis Sword: both at level 1). */
public class GenesisWeaponSkillsTest {
    private static final int GENESIS_SWORD = 1215024;
    private static final int DESTINY_SWORD = 1215025;
    private static final int GENESIS_LAPIS = 1562010;
    private static final int GENESIS_LAZULI = 1572010;
    private static final int PLAIN_SWORD = 1302000;

    private final List<Skill> skills = new ArrayList<>();
    private final List<Equip> worn = new ArrayList<>();
    private Char chr;

    private void setUp(MockedStatic<SkillData> data) {
        data.when(() -> SkillData.getSkillDeepCopyById(anyInt())).thenAnswer(i -> {
            Skill s = new Skill();
            s.setSkillId(i.getArgument(0));
            return s;
        });
        chr = mock(Char.class);
        Inventory inv = mock(Inventory.class);
        when(inv.getItems()).thenAnswer(i -> new ArrayList<>(worn));
        when(chr.getEquippedInventory()).thenReturn(inv);
        when(chr.getTemporaryStatManager()).thenReturn(mock(TemporaryStatManager.class));
        when(chr.getSkill(anyInt())).thenAnswer(i -> skills.stream()
                .filter(s -> s.getSkillId() == (int) i.getArgument(0)).findFirst().orElse(null));
        doAnswer(i -> skills.add(i.getArgument(0))).when(chr).addSkill(any(Skill.class));
        doAnswer(i -> skills.removeIf(s -> s.getSkillId() == (int) i.getArgument(0))).when(chr).removeSkill(anyInt());
    }

    private static Equip equip(int id) {
        Equip e = new Equip();
        e.setItemId(id);
        return e;
    }

    private boolean has(int skillId) {
        return skills.stream().anyMatch(s -> s.getSkillId() == skillId && s.getCurrentLevel() == 1);
    }

    @Test
    public void tablesCoverBothWeaponsAndNothingElse() {
        Assert.assertArrayEquals(new int[]{80002632, 80002633}, GenesisWeaponSkills.skillsOf(GENESIS_SWORD));
        Assert.assertArrayEquals(new int[]{80003873, 80003874}, GenesisWeaponSkills.skillsOf(DESTINY_SWORD));
        Assert.assertEquals(0, GenesisWeaponSkills.skillsOf(PLAIN_SWORD).length);
        Assert.assertEquals(0, GenesisWeaponSkills.skillsOf(1232115).length); // Special Lionheart Painful Destiny
    }

    @Test
    public void everyWeaponTypeIsCovered() {
        int[] genesis = {1312213, 1322264, 1332289, 1362149, 1372237, 1382274, 1402268, 1403022, 1404022, 1412189,
                1422197, 1432227, 1433024, 1442285, 1452266, 1462252, 1472275, 1482232, 1492245, 1522152, 1532157,
                1542128, 1552130, 1582044, 1592022};
        for (int id : genesis) {
            Assert.assertArrayEquals("Genesis " + id, new int[]{80002632, 80002633}, GenesisWeaponSkills.skillsOf(id));
        }
        int[] destiny = {1302373, 1402290, 1452285, 1462268, 1492259, 1532170, 1552152, 1592049};
        for (int id : destiny) {
            Assert.assertArrayEquals("Destiny " + id, new int[]{80003873, 80003874}, GenesisWeaponSkills.skillsOf(id));
        }
    }

    @Test
    public void equipGivesAndUnequipTakesAway() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            worn.add(equip(GENESIS_SWORD));
            GenesisWeaponSkills.sync(chr);
            Assert.assertTrue(has(80002632) && has(80002633));
            Assert.assertFalse(has(80003873));
            worn.clear();
            GenesisWeaponSkills.sync(chr);
            Assert.assertTrue(skills.isEmpty());
        }
    }

    @Test
    public void swapGenesisForDestinyChangesTheSkills() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            worn.add(equip(GENESIS_SWORD));
            GenesisWeaponSkills.sync(chr);
            worn.clear();
            worn.add(equip(DESTINY_SWORD));
            GenesisWeaponSkills.sync(chr);
            Assert.assertTrue(has(80003873) && has(80003874));
            Assert.assertFalse(has(80002632) || has(80002633));
        }
    }

    @Test
    public void zeroKeepsTheSkillsUntilBothWeaponsAreOff() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            worn.add(equip(GENESIS_LAPIS));
            worn.add(equip(GENESIS_LAZULI));
            GenesisWeaponSkills.sync(chr);
            Assert.assertEquals(2, skills.size());
            worn.remove(1);
            GenesisWeaponSkills.sync(chr);
            Assert.assertTrue(has(80002632) && has(80002633));
            worn.clear();
            GenesisWeaponSkills.sync(chr);
            Assert.assertTrue(skills.isEmpty());
        }
    }

    @Test
    public void syncOnLoginChangesNothingOnceTheSkillsAreRight() {
        try (MockedStatic<SkillData> data = mockStatic(SkillData.class)) {
            setUp(data);
            worn.add(equip(GENESIS_SWORD));
            GenesisWeaponSkills.sync(chr); // first time: weapon worn before this existed
            GenesisWeaponSkills.sync(chr); // relog: skills came back from the DB
            Assert.assertEquals(2, skills.size());
            verify(chr, never()).removeSkill(anyInt());
        }
    }
}
