package net.swordie.orm.dao;

import net.swordie.ms.util.Util;

import net.swordie.ms.client.character.MonsterCollection;
import net.swordie.ms.client.character.MonsterCollectionExploration;
import net.swordie.ms.client.character.MonsterCollectionReward;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.UnitOfWork;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class MonsterCollectionDao implements SworDao<MonsterCollection> {

    private static final Logger log = LogManager.getLogger();

    private static final IntegerDao mobDao = new IntegerDao("mobid");
    private static final int ROWS_PER_STATEMENT = 500;
    private static final MonsterCollectionRewardDao monsterCollectionRewardDao = (MonsterCollectionRewardDao) SworDaoFactory.getByClass(MonsterCollectionReward.class);
    private static final MonsterCollectionExplorationDao monsterCollectionExplorationDao = (MonsterCollectionExplorationDao) SworDaoFactory.getByClass(MonsterCollectionExploration.class);


    public void saveOrUpdate(MonsterCollection monsterCollection) {
        if (monsterCollection == null || monsterCollection.isHeroicAuthority()) {
            return;
        }
        boolean needsId = monsterCollection.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO monster_collections(" +
                    "id " +
                    ") VALUES (?)";
        } else {
            query = null;
        }
        long id = DatabaseManager.executeQuery(query,
                monsterCollection.getId()
        );
        if (needsId) {
            monsterCollection.setId((int) id);
        }

        if (monsterCollection.isMobsLoaded()) {
            saveMobs(monsterCollection);
        }
        if (needsId) {
            // claims and explorations made before the collection had an id; later ones are written when they happen
            monsterCollectionRewardDao.saveOrUpdate(monsterCollection);
            monsterCollectionExplorationDao.saveUnsaved(monsterCollection);
        }
    }

    /** Writes only the mobs added or removed since the last save; a collection whose saved mobs aren't known is written whole. */
    private static void saveMobs(MonsterCollection monsterCollection) {
        synchronized (monsterCollection) {
            Set<Integer> mobs = Util.snapshotSet(monsterCollection.getMobs());
            Set<Integer> saved = monsterCollection.getSavedMobs();
            if (mobs.equals(saved)) {
                return;
            }
            try {
                if (saved == null) {
                    DatabaseManager.executeQuery("DELETE FROM monster_collection_mobs WHERE collectionid = ?",
                            monsterCollection.getId());
                    insertMobs(monsterCollection.getId(), mobs);
                } else {
                    deleteMobs(monsterCollection.getId(), difference(saved, mobs));
                    insertMobs(monsterCollection.getId(), difference(mobs, saved));
                }
            } catch (RuntimeException e) {
                monsterCollection.setSavedMobs(null);
                throw e;
            }
            UnitOfWork.afterCommit(() -> monsterCollection.setSavedMobs(mobs));
        }
    }

    private static List<Integer> difference(Set<Integer> from, Set<Integer> without) {
        List<Integer> rest = new ArrayList<>();
        for (int mob : from) {
            if (!without.contains(mob)) {
                rest.add(mob);
            }
        }
        return rest;
    }

    private static void insertMobs(int collectionId, Collection<Integer> mobs) {
        List<Integer> all = new ArrayList<>(mobs);
        for (int from = 0; from < all.size(); from += ROWS_PER_STATEMENT) {
            List<Integer> part = all.subList(from, Math.min(all.size(), from + ROWS_PER_STATEMENT));
            Object[] args = new Object[part.size() * 2];
            for (int i = 0; i < part.size(); i++) {
                args[2 * i] = collectionId;
                args[2 * i + 1] = part.get(i);
            }
            DatabaseManager.executeQuery("INSERT INTO monster_collection_mobs(collectionid, mobid) VALUES "
                    + String.join(",", Collections.nCopies(part.size(), "(?, ?)")), args);
        }
    }

    private static void deleteMobs(int collectionId, List<Integer> mobs) {
        for (int from = 0; from < mobs.size(); from += ROWS_PER_STATEMENT) {
            List<Integer> part = mobs.subList(from, Math.min(mobs.size(), from + ROWS_PER_STATEMENT));
            Object[] args = new Object[part.size() + 1];
            args[0] = collectionId;
            for (int i = 0; i < part.size(); i++) {
                args[i + 1] = part.get(i);
            }
            DatabaseManager.executeQuery("DELETE FROM monster_collection_mobs WHERE collectionid = ? AND mobid IN ("
                    + String.join(",", Collections.nCopies(part.size(), "?")) + ")", args);
        }
    }

    public void delete(MonsterCollection monsterCollection) {
        if (monsterCollection == null || monsterCollection.getId() == 0) {
            log.debug("Trying to delete object " + monsterCollection + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM monster_collections WHERE ID = ?", monsterCollection.getId());
    }


    @Override
    public MonsterCollection fromResultSet(ResultSet resultSet, String alias) {
        MonsterCollection mc = null;

        try {
            mc = new MonsterCollection();
            mc.setId(resultSet.getInt(alias + ".id"));
        } catch (SQLException e) {
            log.error("MonsterCollectionDao.fromResultSet", e);
        }

        return mc;
    }

    public Set<Integer> getMobsByMonsterCollection(MonsterCollection monsterCollection) {
        var objs = DatabaseManager.executeSelect(mobDao, "SELECT * FROM monster_collection_mobs mcm WHERE collectionid = ?", "mcm", monsterCollection.getId());
        Set<Integer> saveDatas = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                saveDatas.add((Integer) obj);
            }
        }
        return saveDatas;
    }
}
