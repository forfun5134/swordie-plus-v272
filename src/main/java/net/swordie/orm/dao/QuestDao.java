package net.swordie.orm.dao;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.quest.progress.QuestProgressRequirement;
import net.swordie.ms.connection.db.BatchQueryHolder;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.enums.QuestStatus;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class QuestDao implements SworDao<Quest> {

    private static final Logger log = LogManager.getLogger();

    private static final QuestProgressRequirementDao questProgressRequirementDao = (QuestProgressRequirementDao) SworDaoFactory.getByClass(QuestProgressRequirement.class);

    public QueryHolder createQueryHolder(QuestManager qm, Quest quest) {
        if (quest.isClean()) {
            return QueryHolder.clean();
        }
        boolean needsId = quest.getId() == 0;
        var queryHolder = new QueryHolder<>(quest, needsId);

        String query;
        if (needsId) {
            query = "INSERT INTO quests(" +
                    "QRKey, " +
                    "qrValue, " +
                    "qrValueEx, " +
                    "status, " +
                    "completedTime, " +
                    "questmanager_id, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE quests SET " +
                    "QRKey = ?," +
                    "qrValue = ?," +
                    "qrValueEx = ?," +
                    "status = ?," +
                    "completedTime = ?," +
                    "questmanager_id = ?" +
                    " WHERE id = ?";
        }

        queryHolder.setQuery(query);
        queryHolder.setArgs(
                quest.getQRKey(),
                quest.getCustomQrValue(),
                quest.getCustomQrValueEx(),
                quest.getStatus().ordinal(),
                FileTimeConverter.toDbColumn(quest.getCompletedTime()),
                qm.getId(),
                quest.getId()
        );

        return queryHolder;
    }

    @Override
    public Quest fromResultSet(ResultSet resultSet, String alias) {
        Quest q = null;

        try {
            q = new Quest();
            q.setId(resultSet.getLong(alias + ".id"));
            q.setQRKey(resultSet.getInt(alias + ".qrkey"));
            q.setQrValue(resultSet.getString(alias + ".qrvalue"));
            q.setQrValueEx(resultSet.getString(alias + ".qrvalueex"));
            q.setStatus(QuestStatus.values()[resultSet.getInt(alias + ".status")]);
            q.setCompletedTime(FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".completedtime")));
            q.setLastSavedHash();
        } catch (SQLException e) {
            log.error("QuestDao.fromResultSet", e);
        }

        return q;
    }

    public Map<Integer, Quest> byQuestManager(QuestManager questManager) {
        var objs = DatabaseManager.executeSelect(this, "SELECT * FROM quests q WHERE q.questmanager_id = ?", "q", questManager.getId());
        var requirements = questProgressRequirementDao.byQuestManager(questManager.getId());
        Map<Integer, Quest> saveDatas = new HashMap<>();
        for (var obj : objs) {
            if (obj != null) {
                var quest = (Quest) obj;
                quest.setProgressRequirements(requirements.getOrDefault(quest.getId(), new ArrayList<>()));
                saveDatas.put(quest.getQRKey(), quest);
            }
        }
        return saveDatas;
    }

    /** Writes only these quests of the manager: records changed on a character that isn't saved now. */
    public void saveOrUpdate(QuestManager questManager, Collection<Quest> quests) {
        saveOrUpdate(questManager, questManager.snapshotOf(quests));
    }

    /**
     * Writes one snapshot of the quests: the rows of quests taken out first (their requirements go with them), then
     * the quest rows, then the requirement rows of quests whose row is written.
     */
    public void saveOrUpdate(QuestManager questManager, QuestManager.SaveSnapshot snapshot) {
        deleteTakenOut(questManager, snapshot.deleted());
        var batch = new BatchQueryHolder<>();
        for (var row : snapshot.quests()) {
            batch.addQueryInfo(createQueryHolder(questManager, row.quest()));
        }
        DatabaseManager.executeBatchQuery(batch);
        for (var row : snapshot.quests()) {
            if (row.quest().getId() == 0) {
                throw new DatabaseException("quest " + row.quest().getQRKey() + " of quest manager "
                        + questManager.getId() + " has no row for its requirements");
            }
            questProgressRequirementDao.saveOrUpdate(row.quest(), row.requirements());
        }
    }

    private void deleteTakenOut(QuestManager questManager, List<QuestManager.SaveSnapshot.Row> deleted) {
        if (deleted.isEmpty()) {
            return;
        }
        List<Quest> quests = deleted.stream().map(QuestManager.SaveSnapshot.Row::quest).toList();
        UnitOfWork.onRollback(() -> questManager.deleteOnNextSave(quests));
        int done = 0;
        try {
            for (var row : deleted) {
                DatabaseManager.executeUpdate("DELETE FROM quests WHERE id = ?", row.quest().getId());
                UnitOfWork.afterCommit(() -> unsaved(row));
                done++;
            }
        } catch (RuntimeException e) {
            questManager.deleteOnNextSave(quests.subList(done, quests.size()));
            throw e;
        }
    }

    /** A deleted quest's rows are gone: added back later, it is inserted again. */
    private static void unsaved(QuestManager.SaveSnapshot.Row row) {
        row.quest().setId(0);
        for (var requirement : row.requirements()) {
            requirement.setId(0);
        }
    }
}
