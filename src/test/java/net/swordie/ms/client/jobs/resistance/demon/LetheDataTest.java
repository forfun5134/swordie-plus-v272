package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import org.junit.Assume;
import org.junit.Before;
import org.junit.Test;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

public class LetheDataTest {

    private static final int BEDROOM = 301080000;
    private static final int SCHEDA = 1216000;
    private static final int[] MALE_START = {66810, 57790, 1000175, 1050909, 1070232, SCHEDA};
    private static final int[] FEMALE_START = {71400, 81706, 1001203, 1051990, 1071248, SCHEDA};
    private static final int[] ADVANCEMENT_EQUIPS = {1216036, 1726010, 1726011, 1726002, 1726003, 1190578, 1190579,
            1143585, 1143586, 1143587, 1143588, 1143589};

    @Before
    public void v272Data() {
        Assume.assumeTrue("no game data in " + ServerConstants.DAT_DIR,
                Files.exists(Path.of(ServerConstants.DAT_DIR, "skills.dat")));
        Assume.assumeTrue("the game data is older than v272", SkillData.getSkillInfoById(Lethe.BECKON_FEL_2) != null);
    }

    @Test
    public void theCreationLookIsAllowed() {
        File startingItems = new File(ServerConstants.DAT_DIR, "startingItems.dat");
        Assume.assumeTrue("no starting items in the game data", startingItems.exists());
        ItemData.loadStartingItems(startingItems, true);
        assertTrue(ItemData.isStartingItems(MALE_START));
        assertTrue(ItemData.isStartingItems(FEMALE_START));
    }

    @Test
    public void theEquipsOfItsAdvancementsLoad() {
        Equip scheda = ItemData.getEquipDeepCopy(SCHEDA, false);
        assertNotNull(scheda);
        for (int equip : ADVANCEMENT_EQUIPS) {
            assertNotNull("equip " + equip, ItemData.getEquipDeepCopy(equip, false));
        }
    }

    @Test
    public void itsSkillsLoadWithTheirNumbers() {
        SkillInfo summons = SkillData.getSkillInfoById(Lethe.SENESCHALS_SUMMONS);
        assertEquals(BEDROOM, summons.getValue(SkillStat.x, 1));
        SkillInfo fel = SkillData.getSkillInfoById(Lethe.BECKON_FEL_2);
        assertEquals(20, fel.getMaxLevel());
        assertEquals(10 + 6 * 20, fel.getValue(SkillStat.damage, 20));
        SkillInfo dreadAdvance = SkillData.getSkillInfoById(Lethe.EDICT_DREAD_ADVANCE);
        assertEquals(135 + 9 * 30, dreadAdvance.getValue(SkillStat.damage, 30));
        assertEquals(5, dreadAdvance.getValue(SkillStat.attackCount, 30));
        for (int v : new int[]{Lethe.DOMINUS_DREAD_ONSLAUGHT, Lethe.DOMINUS_PACK_UNITED, Lethe.DOMINUS_AZRATH,
                Lethe.CHAINS_OF_COMMAND}) {
            assertNotNull("5th job skill " + v, SkillData.getSkillInfoById(v));
        }
    }

    @Test
    public void theValuesItsCommandsReadAreInTheData() {
        SkillInfo chains = SkillData.getSkillInfoById(Lethe.CHAINS_OF_COMMAND);
        assertEquals(5, chains.getValue(SkillStat.s3, 1));
        assertEquals(17, SkillData.getSkillInfoById(Lethe.DOMINUS_DREAD_ONSLAUGHT).getValue(SkillStat.dummyStr, 1));
        assertEquals(10, SkillData.getSkillInfoById(Lethe.DOMINUS_PACK_UNITED).getValue(SkillStat.dummyStr, 1));
        SkillInfo azrath = SkillData.getSkillInfoById(Lethe.DOMINUS_AZRATH);
        assertEquals(12, azrath.getValue(SkillStat.dummyStr, 1));
        assertEquals(6, azrath.getValue(SkillStat.dummyStr4, 1));
        SkillInfo assize = SkillData.getSkillInfoById(Lethe.ASSIZE);
        assertEquals(50, assize.getValue(SkillStat.s, 20));
        assertEquals(10, assize.getValue(SkillStat.prop, 20));
        assertEquals(10, assize.getValue(SkillStat.dummyStr6, 20));
        assertEquals(1, assize.getSecondAtomInfos().size());
        assertEquals(5000, assize.getSecondAtomInfos().get(0).getExpire());
        assertEquals(210, assize.getSecondAtomInfos().get(0).getEnableDelay());
        assertEquals(List.of(132, 133, 134, 135, 139, 140), assize.getSecondAtomInfos().get(0).getCustomList());
        SkillInfo felStorm = SkillData.getSkillInfoById(Lethe.EDICT_FEL_STORM);
        assertEquals(30, felStorm.getValue(SkillStat.x, 20));
        assertEquals(4, felStorm.getValue(SkillStat.dummyStr, 20));
        SkillInfo ember = SkillData.getSkillInfoById(Lethe.EVER_BURNING_EMBER);
        assertEquals(4, ember.getValue(SkillStat.x, 1));
        assertEquals(2400, ember.getValue(SkillStat.time, 1));
    }
}
