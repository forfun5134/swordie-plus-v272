package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * KB1959: selection armor boxes whose Item.wz script has no file. Kai's Eternal Armor Box 2831039 and the other newer
 * Eternal boxes go to EternalSources (shoes, gloves or cape); the AbsoLab and Arcane Umbra armor boxes without a script
 * are SetBoxes choices that list their pieces by id.
 */
public class ArmorSelectionBoxesTest {
    private static final int KAI_BOX = 2831039;
    private static final int QUANAH_BOX = 2833849;
    private static final int ABSOLAB_BOX = 2633922;
    private static final int[] ETERNAL_KNIGHT_LOWER = {1073629, 1082760, 1103433};
    private static final int[] ETERNAL_PIRATE_LOWER = {1073633, 1082764, 1103437};
    private static final int[][] ABSOLAB = {
            {1004422, 1052882, 1073030, 1082636, 1102775, 1152174}, // Knight
            {1004426, 1052890, 1073035, 1082640, 1102797, 1152179}, // Pirate
    };

    private final Map<Integer, EquipItemInfo> saved = new HashMap<>();

    @Before
    public void seed() {
        SetBoxes.clearCache();
        for (int id : ETERNAL_KNIGHT_LOWER) {
            put(id, 1);
        }
        for (int id : ETERNAL_PIRATE_LOWER) {
            put(id, 16);
        }
        int[][] others = {{1073630, 1082761, 1103434}, {1073631, 1082762, 1103435}, {1073632, 1082763, 1103436}};
        for (int c = 0; c < others.length; c++) {
            for (int id : others[c]) {
                put(id, 2 << c); // mage, archer, thief
            }
        }
        for (int id : ABSOLAB[0]) {
            put(id, 1);
        }
        for (int id : ABSOLAB[1]) {
            put(id, 16);
        }
    }

    private void put(int id, int reqJob) {
        saved.putIfAbsent(id, ItemData.getEquips().get(id));
        var info = new EquipItemInfo();
        info.setItemId(id);
        info.setrJob((short) reqJob);
        ItemData.getEquips().put(id, info);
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
        SetBoxes.clearCache();
    }

    private static Char chr(JobEnum job) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getJob()).thenReturn((short) job.getJobId());
        when(chr.getAvatarData().getCharacterStat().getGender()).thenReturn(0);
        when(chr.getQuestManager()).thenReturn(new QuestManager(chr));
        return chr;
    }

    @Test
    public void kaisBoxGivesOneEternalShoesGlovesOrCape() {
        assertTrue(EternalSources.handles(KAI_BOX));
        assertEquals(1, EternalSources.cost(KAI_BOX));
        assertEquals(15, EternalSources.pieces(KAI_BOX).size());
        assertEquals(List.of(1073629, 1082760, 1103433), EternalSources.piecesFor(chr(JobEnum.HERO), KAI_BOX));
        assertEquals(List.of(1073633, 1082764, 1103437), EternalSources.piecesFor(chr(JobEnum.CORSAIR), KAI_BOX));
    }

    @Test
    public void quanahsBoxGivesOneEternalHatTopBottomOrShoulder() {
        assertTrue(EternalSources.handles(QUANAH_BOX));
        assertEquals(20, EternalSources.pieces(QUANAH_BOX).size());
    }

    @Test
    public void anAbsoLabArmorBoxWithoutAScriptOffersTheClasssSixPieces() {
        var box = SetBoxes.get(ABSOLAB_BOX);
        assertTrue(box.isChoice());
        assertTrue(box.isIdList());
        assertEquals(List.of(1004422, 1052882, 1073030, 1082636, 1102775, 1152174),
                SetBoxes.candidates(chr(JobEnum.HERO), box));
        assertEquals(List.of(1004426, 1052890, 1073035, 1082640, 1102797, 1152179),
                SetBoxes.candidates(chr(JobEnum.CORSAIR), box));
    }
}
