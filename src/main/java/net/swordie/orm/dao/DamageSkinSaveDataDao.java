package net.swordie.orm.dao;

import net.swordie.ms.util.Util;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class DamageSkinSaveDataDao implements SworDao<DamageSkinSaveData> {

    private static final Logger log = LogManager.getLogger();

    public void saveOrUpdate(Char chr, DamageSkinSaveData damageSkinSavedata) {
        if (damageSkinSavedata == null || damageSkinSavedata.isClean()) {
            return;
        }
        boolean needsId = damageSkinSavedata.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO damageskinsavedatas(" +
                    "damageSkinID, " +
                    "itemID, " +
                    "notSave, " +
                    "description, " +
                    "dateExpire, " +
                    "accid, " +
                    "charid, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE damageskinsavedatas SET " +
                    "damageSkinID = ?," +
                    "itemID = ?," +
                    "notSave = ?," +
                    "description = ?," +
                    "dateExpire = ?," +
                    "accid = ?," +
                    "charid = ?" +
                    " WHERE ID = ?";
        }
        long id = DatabaseManager.executeQuery(query,
                damageSkinSavedata.getDamageSkinID(),
                damageSkinSavedata.getItemID(),
                damageSkinSavedata.isNotSave(),
                damageSkinSavedata.getDescription(),
                FileTimeConverter.toDbColumn(damageSkinSavedata.getDateExpire()),
                chr.getAccount().getId(),
                chr.getId(),
                damageSkinSavedata.getId()
        );
        if (needsId) {
            damageSkinSavedata.setId(id);
        }
        damageSkinSavedata.setLastSavedHash();
    }

    public void delete(DamageSkinSaveData damageSkinSavedata) {
        if (damageSkinSavedata == null || damageSkinSavedata.getId() == 0) {
            log.debug("Trying to delete object " + damageSkinSavedata + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM damageskinsavedatas WHERE ID = ?", damageSkinSavedata.getId());
    }


    @Override
    public DamageSkinSaveData fromResultSet(ResultSet resultSet, String alias) {
        DamageSkinSaveData dssd = null;

        try {
            dssd = new DamageSkinSaveData(false);
            dssd.setId(resultSet.getLong(alias + ".id"));
            dssd.setDamageSkinID(resultSet.getInt(alias + ".damageskinid"));
            dssd.setItemID(resultSet.getInt(alias + ".itemid"));
            dssd.setNotSave(resultSet.getBoolean(alias + ".notsave"));
            dssd.setDescription(resultSet.getString(alias + ".description"));
            dssd.setDateExpire(FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".dateexpire")));
            dssd.setLastSavedHash();
        } catch (SQLException e) {
            log.error("DamageSkinSaveDataDao.fromResultSet", e);
        }

        return dssd;
    }

    public Set<DamageSkinSaveData> byChar(Char chr) {
        var objs = DatabaseManager.executeSelect(this, "SELECT * FROM damageskinsavedatas dssd WHERE charid = ?", "dssd", chr.getId());
        Set<DamageSkinSaveData> saveDatas = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                saveDatas.add((DamageSkinSaveData) obj);
            }
        }
        return saveDatas;
    }

    public void saveOrUpdate(Char chr, Set<DamageSkinSaveData> damageSkinSaveData) {
        if (chr == null || chr.getAccount() == null) {
            return;
        }
        for (var acc : Util.snapshotSet(damageSkinSaveData)) {
            saveOrUpdate(chr, acc);
        }
    }
}
