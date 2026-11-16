package net.swordie.orm.dao;

import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.MonsterCollectionReward;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class MonsterCollectionRewardDao implements SworDao<MonsterCollectionReward> {

    private static final Logger log = LogManager.getLogger();

    private static final String INSERT = "INSERT IGNORE INTO monster_collection_rewards(" +
            "collectionid, " +
            "region, " +
            "session, " +
            "groupid" +
            ") VALUES (?, ?, ?, ?)";

    /** Records a claim: false when the collection had already claimed it. */
    public boolean claim(MonsterCollection monsterCollection, MonsterCollectionReward reward) {
        return DatabaseManager.executeUpdate(INSERT,
                monsterCollection.getId(),
                reward.getRegion(),
                reward.getSession(),
                reward.getGroup()
        ) == 1;
    }

    public void saveOrUpdate(MonsterCollection monsterCollection) {
        if (monsterCollection == null || monsterCollection.getId() == 0) {
            return;
        }
        for (MonsterCollectionReward reward : Util.snapshotSet(monsterCollection.getMonsterCollectionRewards())) {
            claim(monsterCollection, reward);
        }
    }

    public void delete(MonsterCollection monsterCollection, MonsterCollectionReward reward) {
        if (monsterCollection == null || monsterCollection.getId() == 0 || reward == null) {
            log.debug("Trying to delete reward " + reward + " of a collection that is null or has id 0");
            return;
        }
        DatabaseManager.executeUpdate("DELETE FROM monster_collection_rewards " +
                        "WHERE collectionid = ? AND region = ? AND session = ? AND groupid = ?",
                monsterCollection.getId(), reward.getRegion(), reward.getSession(), reward.getGroup());
    }

    @Override
    public MonsterCollectionReward fromResultSet(ResultSet resultSet, String alias) {
        MonsterCollectionReward mcr = null;

        try {
            mcr = new MonsterCollectionReward(
                    resultSet.getInt(alias + ".region"),
                    resultSet.getInt(alias + ".session"),
                    resultSet.getInt(alias + ".groupid"));
        } catch (SQLException e) {
            log.error("MonsterCollectionRewardDao.fromResultSet", e);
        }

        return mcr;
    }

    public Set<MonsterCollectionReward> byMonsterCollection(MonsterCollection monsterCollection) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM monster_collection_rewards mcr WHERE collectionid = ?",
                "mcr", monsterCollection.getId());
        Set<MonsterCollectionReward> rewards = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                rewards.add((MonsterCollectionReward) obj);
            }
        }
        return rewards;
    }
}
