package net.swordie.orm.dao;

import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.MonsterCollectionExploration;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class MonsterCollectionExplorationDao implements SworDao<MonsterCollectionExploration> {

    private static final Logger log = LogManager.getLogger();

    public void saveOrUpdate(MonsterCollection monsterCollection, MonsterCollectionExploration monsterCollectionExploration) {
        if (monsterCollection == null || monsterCollection.getId() == 0 || monsterCollectionExploration == null) {
            return;
        }
        boolean needsId = monsterCollectionExploration.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO monster_collection_explorations(" +
                    "collectionid, " +
                    "collectionKey, " +
                    "monsterKey, " +
                    "position, " +
                    "endDate, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE monster_collection_explorations SET " +
                    "collectionid = ?," +
                    "collectionKey = ?," +
                    "monsterKey = ?," +
                    "position = ?," +
                    "endDate = ?" +
                    " WHERE ID = ?";
        }
        long id = DatabaseManager.executeQuery(query,
                monsterCollection.getId(),
                monsterCollectionExploration.getCollectionKey(),
                monsterCollectionExploration.getMonsterKey(),
                monsterCollectionExploration.getPosition(),
                FileTimeConverter.toDbColumn(monsterCollectionExploration.getEndDate()),
                monsterCollectionExploration.getId()
        );
        if (needsId) {
            monsterCollectionExploration.setId(id);
        }
    }

    /** Every exploration not in the database yet: those started before the collection had an id. */
    public void saveUnsaved(MonsterCollection monsterCollection) {
        for (MonsterCollectionExploration mce : Util.snapshotSet(monsterCollection.getMonsterCollectionExplorations())) {
            if (mce.getId() == 0) {
                saveOrUpdate(monsterCollection, mce);
            }
        }
    }

    public void delete(MonsterCollectionExploration monsterCollectionExploration) {
        if (monsterCollectionExploration == null || monsterCollectionExploration.getId() == 0) {
            log.debug("Trying to delete object " + monsterCollectionExploration + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM monster_collection_explorations WHERE ID = ?", monsterCollectionExploration.getId());
    }


    @Override
    public MonsterCollectionExploration fromResultSet(ResultSet resultSet, String alias) {
        MonsterCollectionExploration mce = null;

        try {
            mce = new MonsterCollectionExploration();
            mce.setId(resultSet.getLong(alias + ".id"));

            mce.setCollectionKey(resultSet.getInt(alias + ".collectionkey"));
            mce.setMonsterKey(resultSet.getString(alias + ".monsterkey"));
            mce.setEndDate(FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".endDate")));
            mce.setPosition(resultSet.getInt(alias + ".position"));
        } catch (SQLException e) {
            log.error("MonsterCollectionExplorationDao.fromResultSet", e);
        }

        return mce;
    }

    public Set<MonsterCollectionExploration> byMonsterCollection(MonsterCollection monsterCollection) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM monster_collection_explorations mce WHERE collectionid = ?",
                "mce", monsterCollection.getId());
        Set<MonsterCollectionExploration> explorations = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                explorations.add((MonsterCollectionExploration) obj);
            }
        }
        return explorations;
    }
}
