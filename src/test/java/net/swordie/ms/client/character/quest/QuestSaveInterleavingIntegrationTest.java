package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.HeroicTestDatabase;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.orm.dao.QuestManagerDao;
import net.swordie.orm.dao.SworDaoFactory;
import org.junit.After;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/**
 * A quest taken out or started again on another thread (a script, the probe's tidy) while the save is between the
 * quest rows and their requirement rows: the save writes what it took and the quest's rows go in the next save.
 * Runs on the disposable test database (HEROIC_TEST_JDBC_URL) loaded with the server's tables.
 */
public class QuestSaveInterleavingIntegrationTest {

    private static final int RECORD = QuestManager.HIDDEN_RECORD_FIRST + 11;
    private static final int MOB = 100100;
    private static final long OTHER_THREAD_MS = 10_000;

    @Rule
    public HeroicTestDatabase db = new HeroicTestDatabase();

    private final QuestManagerDao dao = (QuestManagerDao) SworDaoFactory.getByClass(QuestManager.class);
    private QuestManager qm;

    @After
    public void dropRows() throws Exception {
        if (qm != null && qm.getId() != 0) {
            db.sql("DELETE FROM quests WHERE questmanager_id = " + qm.getId(),
                    "DELETE FROM questmanagers WHERE id = " + qm.getId());
        }
    }

    @Test
    public void questRemovedMidSaveIsDeletedByTheNextSave() throws Exception {
        qm = new QuestManager(silentChar());
        Quest quest = startedWithKillCount();
        qm.addRecord(quest);
        midSave(quest, () -> qm.removeQuest(quest));

        save();

        assertEquals(1, rows("quests"));
        assertEquals(1, rows("questprogressrequirements"));
        save();
        assertEquals(0, rows("quests"));
        assertEquals(0, rows("questprogressrequirements"));
        assertNull(qm.getQuestById(RECORD));
    }

    @Test
    public void questStartedAgainMidSaveKeepsOnlyTheNewRow() throws Exception {
        qm = new QuestManager(silentChar());
        Quest first = startedWithKillCount();
        qm.addRecord(first);
        Quest again = startedWithKillCount();
        midSave(first, () -> {
            qm.removeQuest(first);
            qm.addRecord(again);
        });

        save();
        save();

        assertEquals(1, rows("quests"));
        assertEquals(1, rows("questprogressrequirements"));
        assertEquals(again.getId(), db.scalar("SELECT id FROM quests WHERE questmanager_id = " + qm.getId()));
        assertEquals(again.getId(), db.scalar("SELECT q.id FROM questprogressrequirements qpr "
                + "JOIN quests q ON q.id = qpr.questid WHERE q.questmanager_id = " + qm.getId()));
    }

    @Test
    public void questRemovedMidAtomicSaveIsDeletedByTheNextSave() throws Exception {
        qm = new QuestManager(silentChar());
        Quest quest = startedWithKillCount();
        qm.addRecord(quest);
        midSave(quest, () -> qm.removeQuest(quest));

        UnitOfWork.run(this::save);

        assertEquals(1, rows("quests"));
        UnitOfWork.run(this::save);
        assertEquals(0, rows("quests"));
        assertEquals(0, rows("questprogressrequirements"));
    }

    @Test
    public void questRemovedAndAddedBackBeforeTheSaveKeepsItsRow() throws Exception {
        qm = new QuestManager(silentChar());
        Quest quest = startedWithKillCount();
        qm.addRecord(quest);
        save();
        long id = quest.getId();

        qm.removeQuest(quest);
        quest.setStatus(QuestStatus.Started);
        qm.addRecord(quest);
        save();

        assertEquals(1, rows("quests"));
        assertEquals(id, db.scalar("SELECT id FROM quests WHERE questmanager_id = " + qm.getId()));
        assertEquals(1, rows("questprogressrequirements"));
    }

    private void save() {
        dao.saveOrUpdate(qm);
    }

    private long rows(String table) throws Exception {
        if (table.equals("questprogressrequirements")) {
            return db.scalar("SELECT COUNT(*) FROM questprogressrequirements qpr JOIN quests q ON q.id = qpr.questid "
                    + "WHERE q.questmanager_id = " + qm.getId());
        }
        return db.scalar("SELECT COUNT(*) FROM quests WHERE questmanager_id = " + qm.getId());
    }

    private static Char silentChar() {
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        return chr;
    }

    private static Quest startedWithKillCount() {
        Quest quest = new Quest(RECORD, QuestStatus.Started);
        var kills = new PausingMobRequirement();
        kills.setMobID(MOB);
        kills.setRequiredCount(10);
        quest.addQuestProgressRequirement(kills);
        return quest;
    }

    /** Runs {@code change} on another thread once the save has written the quest rows and starts on the requirements. */
    private static void midSave(Quest quest, Runnable change) {
        var kills = (PausingMobRequirement) quest.getProgressRequirements().get(0);
        kills.beforeWrite = () -> {
            AtomicReference<Throwable> failure = new AtomicReference<>();
            var done = new CountDownLatch(1);
            var other = new Thread(() -> {
                try {
                    change.run();
                } catch (Throwable t) {
                    failure.set(t);
                } finally {
                    done.countDown();
                }
            }, "quest-change");
            other.start();
            try {
                assertTrue("the other thread's change waited on the save", done.await(OTHER_THREAD_MS, TimeUnit.MILLISECONDS));
            } catch (InterruptedException e) {
                throw new AssertionError(e);
            }
            if (failure.get() != null) {
                throw new AssertionError(failure.get());
            }
        };
    }

    /** A kill count that lets the test step in when the save reads it for its row. */
    private static final class PausingMobRequirement extends QuestProgressMobRequirement {
        private Runnable beforeWrite;

        @Override
        public String getProgressType() {
            Runnable step = beforeWrite;
            beforeWrite = null;
            if (step != null) {
                step.run();
            }
            return super.getProgressType();
        }
    }
}
