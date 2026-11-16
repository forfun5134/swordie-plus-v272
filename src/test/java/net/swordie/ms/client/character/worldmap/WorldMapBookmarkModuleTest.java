package net.swordie.ms.client.character.worldmap;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Favorites are kept in two records (keys 0-14 and 15-29) that the client reads back at login. */
public class WorldMapBookmarkModuleTest {

    @Test
    public void favoritesSplitAcrossBothRecordsAndPadWithZero() {
        Char chr = mock(Char.class);
        QuestManager qm = new QuestManager(chr);
        Quest first = new Quest(QuestConstants.WORLD_MAP_BOOKMARK_1_14, QuestStatus.Started);
        Quest second = new Quest(QuestConstants.WORLD_MAP_BOOKMARK_15_29, QuestStatus.Started);
        qm.getQuests().put(first.getQRKey(), first);
        qm.getQuests().put(second.getQRKey(), second);
        when(chr.getQuestManager()).thenReturn(qm);
        List<Integer> maps = new ArrayList<>();
        for (int i = 0; i < 16; i++) {
            maps.add(100000000 + i);
        }
        WorldMapBookmarkModule.update(chr, maps);
        Assert.assertEquals("100000000", first.getProperty("0"));
        Assert.assertEquals("100000014", first.getProperty("14"));
        Assert.assertEquals("100000015", second.getProperty("15"));
        Assert.assertEquals("0", second.getProperty("16"));
        Assert.assertEquals("0", second.getProperty("29"));
    }
}
