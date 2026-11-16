package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import static org.junit.Assert.*;

/**
 * Record 101563 holds the social and quick settings the client loads at login; without it, the client refuses invites
 * and friend requests. A client that couldn't open its registry key sends never-loaded memory on the Settings window's
 * Confirm (alAl=15, flHP=70572032); login puts such values back.
 */
public class OverallSettingsDefaultTest {

    @Rule
    public StandInDatabase db = new StandInDatabase();

    /** The record's quest info, so the test doesn't read Quest.wz. */
    @Before
    public void knowTheRecord() {
        QuestInfo qi = new QuestInfo();
        qi.setQuestID(QuestConstants.OVERAL_SETTING);
        QuestData.getBaseQuests().put(QuestConstants.OVERAL_SETTING, qi);
    }

    @After
    public void forgetTheRecord() {
        QuestData.getBaseQuests().remove(QuestConstants.OVERAL_SETTING);
    }

    private static Quest record(Char chr) {
        return chr.getQuestManager().getQuestById(QuestConstants.OVERAL_SETTING);
    }

    @Test
    public void aCharacterWithoutTheRecordGetsTheDefaults() {
        Char chr = WorldTestUtil.player(WorldType.Normal);

        GameSettingHandler.ensureOverallSettings(chr);

        assertNotNull(record(chr));
        assertEquals(QuestConstants.OVERAL_SETTING_DEFAULT, record(chr).getQRValue());
        assertTrue(chr.getQuestManager().getEx().contains(record(chr)));
    }

    @Test
    public void aSavedChoiceIsKept() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.OVERAL_SETTING, "alPa=0;alWh=1");

        GameSettingHandler.ensureOverallSettings(chr);

        assertEquals("0", record(chr).getProperty("alPa"));
        assertEquals("1", record(chr).getProperty("alWh"));
        assertEquals(2, record(chr).getProperties().size());
    }

    @Test
    public void savedChoicesAreKept() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.OVERAL_SETTING, "alPa=0;alWh=1;flHP=20;flMP=0;");

        GameSettingHandler.ensureOverallSettings(chr);

        assertEquals("0", record(chr).getProperty("alPa"));
        assertEquals("1", record(chr).getProperty("alWh"));
        assertEquals("20", record(chr).getProperty("flHP"));
        assertEquals("0", record(chr).getProperty("flMP"));
        assertEquals(4, record(chr).getProperties().size());
    }

    @Test
    public void valuesTheClientCantSaveGoBackToTheirDefaults() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.OVERAL_SETTING,
                "flHP=70572032;alExch=15;alAl=15;alPa=0;flMP=-1;chGu=x;");

        GameSettingHandler.ensureOverallSettings(chr);

        assertEquals("19", record(chr).getProperty("flHP"));
        assertEquals("1", record(chr).getProperty("alExch"));
        assertEquals("1", record(chr).getProperty("alAl"));
        assertEquals("0", record(chr).getProperty("alPa"));
        assertEquals("19", record(chr).getProperty("flMP"));
        assertEquals("1", record(chr).getProperty("chGu"));
    }

    @Test
    public void anImpossibleValueWithNoServerDefaultIsDroppedForTheClientsOwn() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.getQuestManager().setHiddenRecord(QuestConstants.OVERAL_SETTING, "swMinUI=15;alPa=1;");

        GameSettingHandler.ensureOverallSettings(chr);

        assertNull(record(chr).getProperty("swMinUI"));
        assertEquals("1", record(chr).getProperty("alPa"));
    }
}
