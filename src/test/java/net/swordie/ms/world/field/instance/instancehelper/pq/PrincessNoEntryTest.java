package net.swordie.ms.world.field.instance.instancehelper.pq;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.time.LocalDate;
import java.time.temporal.IsoFields;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** KB1961: Ayame's weekly clear check follows the world's boss cooldown setting, as every other boss entry does. */
public class PrincessNoEntryTest {

    private static final int WORLD = WorldId.Bera.getVal();

    private MockedStatic<FieldData> fieldData;

    @Before
    public void bossRoomExists() {
        fieldData = mockStatic(FieldData.class);
        fieldData.when(() -> FieldData.getFieldInfoById(PrincessNoInstanceHelper.BOSS_ROOM))
                .thenReturn(mock(FieldInfo.class));
    }

    @After
    public void clear() {
        fieldData.close();
        FeatureOverrides.clear();
    }

    private static Char clearedThisWeek() {
        LocalDate today = ResetClock.today();
        String week = "princess_no_" + today.get(IsoFields.WEEK_BASED_YEAR) + "w"
                + today.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR);
        QuestManager qm = mock(QuestManager.class);
        when(qm.hasQuestCompleted(PrincessNoInstanceHelper.PREQUEST)).thenReturn(true);
        when(qm.getHiddenRecord(GameConstants.PARTY_QUEST_QR)).thenReturn(week + "=" + today + ",0,1,0");
        Account account = mock(Account.class);
        when(account.getWorldId()).thenReturn(WORLD);
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(1);
        when(chr.getName()).thenReturn("Kanna");
        when(chr.getLevel()).thenReturn((short) 200);
        when(chr.getAccount()).thenReturn(account);
        when(chr.getQuestManager()).thenReturn(qm);
        return chr;
    }

    @Test
    public void withBossCooldownsOnThisWeeksClearIsRefused() {
        FeatureOverrides.setWorld(WORLD, Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS, true));
        assertEquals("Kanna has already defeated Princess No this week.",
                PrincessNoInstanceHelper.getEntryBlocker(clearedThisWeek()));
    }

    @Test
    public void withBossCooldownsOffThisWeeksClearCanGoAgain() {
        FeatureOverrides.setWorld(WORLD, Map.of(ServerFeatures.Feature.BOSS_COOLDOWNS, false));
        assertNull(PrincessNoInstanceHelper.getEntryBlocker(clearedThisWeek()));
    }
}
