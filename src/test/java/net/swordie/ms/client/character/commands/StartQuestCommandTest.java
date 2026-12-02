package net.swordie.ms.client.character.commands;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** !startquest says when the quest is already in progress or done instead of claiming it started it. */
public class StartQuestCommandTest {
    private static final int QUEST = 20994;

    private QuestInfo saved;

    @Before
    public void seed() {
        QuestInfo info = new QuestInfo();
        info.setQuestID(QUEST);
        saved = QuestData.getBaseQuests().put(QUEST, info);
    }

    @After
    public void restore() {
        if (saved == null) {
            QuestData.getBaseQuests().remove(QUEST);
        } else {
            QuestData.getBaseQuests().put(QUEST, saved);
        }
    }

    private static Char player(QuestStatus status) {
        Char chr = spy(MockUtil.createChar());
        chr.setId(1);
        chr.setAccount(new Account(7, 1));
        chr.setQuestManager(new QuestManager(chr));
        if (status != null) {
            chr.getQuestManager().getQuests().put(QUEST, new Quest(QUEST, status));
        }
        return chr;
    }

    private static void run(Char chr) {
        AdminCommands.StartQuest.execute(chr, new String[]{"!startquest", String.valueOf(QUEST)});
    }

    @Test
    public void aNewQuestIsStarted() {
        GameDataAssume.wz();
        Char chr = player(null);
        run(chr);
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(QUEST).getStatus());
        verify(chr).chatMessage("Started quest " + QUEST);
    }

    @Test
    public void aQuestInProgressIsNamedAsSuch() {
        Char chr = player(QuestStatus.Started);
        run(chr);
        verify(chr).chatMessage(contains("already in progress"));
        verify(chr, never()).chatMessage(contains("Started quest"));
    }

    @Test
    public void aCompletedQuestIsNamedAsSuch() {
        Char chr = player(QuestStatus.Completed);
        run(chr);
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(QUEST).getStatus());
        verify(chr).chatMessage(contains("already completed"));
        verify(chr, never()).chatMessage(contains("Started quest"));
    }

    @Test
    public void aLeftoverRecordIsReplaced() {
        GameDataAssume.wz();
        Char chr = player(QuestStatus.NotStarted);
        run(chr);
        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(QUEST).getStatus());
        verify(chr, never()).chatMessage(contains("already"));
    }
}
