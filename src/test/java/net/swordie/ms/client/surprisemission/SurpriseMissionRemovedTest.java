package net.swordie.ms.client.surprisemission;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;
import org.mockito.Mockito;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

/** Surprise Missions are gone from GMS in this version: none starts, and one a character still holds is dropped at login. */
public class SurpriseMissionRemovedTest {

    @Test
    public void noMissionStarts() {
        assertFalse(GameConstants.SURPRISE_MISSIONS_AVAILABLE);
        Char chr = Mockito.mock(Char.class);
        Mockito.when(chr.getLevel()).thenReturn((short) 200);

        SurpriseMissionModule.startSurpriseMission(chr);
        for (int i = 0; i < 200; i++) {
            SurpriseMissionModule.tryStartSurpriseMission(chr);
        }

        Mockito.verify(chr, Mockito.never()).setSurpriseMission(Mockito.any());
        Mockito.verify(chr, Mockito.never()).getQuestManager();
        Mockito.verify(chr, Mockito.never()).write(Mockito.any(OutPacket.class));
    }

    @Test
    public void aHeldMissionIsForfeitedQuietly() {
        Char chr = Mockito.mock(Char.class);
        QuestManager qm = Mockito.mock(QuestManager.class);
        Mockito.when(chr.getQuestManager()).thenReturn(qm);
        Quest info = new Quest(QuestConstants.SURPRISE_MISSION_QUEST_ID, QuestStatus.Started);
        info.setPropertyEx("Quest", 49005);
        info.setPropertyEx("state", 2);
        Mockito.when(qm.getQuestById(QuestConstants.SURPRISE_MISSION_QUEST_ID)).thenReturn(info);

        SurpriseMissionModule.forfeitLeftoverMissions(chr);

        for (int id : QuestConstants.getSurpriseMissionQuestIds()) {
            Mockito.verify(qm).removeQuestQuietly(id);
        }
        Mockito.verify(qm, Mockito.never()).removeQuest(Mockito.anyInt());
        Mockito.verify(chr, Mockito.never()).write(Mockito.any(OutPacket.class));
        Mockito.verify(chr).setSurpriseMission(null);
        assertEquals("0", info.getPropertyEx("Quest"));
        assertEquals("1", info.getPropertyEx("state"));
    }
}
