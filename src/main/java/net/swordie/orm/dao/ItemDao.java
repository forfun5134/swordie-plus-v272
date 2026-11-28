package net.swordie.orm.dao;

import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.util.Util;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.db.BatchQueryHolder;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

public class ItemDao implements SworDao<Item> {

    public static final int REMOVE_ITEMS_BATCH_SIZE = 100;
    public static final String TABLE = "items";

    private static final Logger log = LogManager.getLogger();
    private static final Lock itemWriteLock = new ReentrantLock();
    private static final EquipDao equipDao = (EquipDao) SworDaoFactory.getByClass(Equip.class);
    private static final PetItemDao petItemDao = (PetItemDao) SworDaoFactory.getByClass(PetItem.class);

    public QueryHolder<Item> createQueryHolder(Item item) {
        return createQueryHolder(item, true);
    }

    /** Captures SQL values without changing the live item's insert/dirty state before a transaction commits. */
    public QueryHolder<Item> snapshotForTransaction(Item item) {
        return createQueryHolder(item, false);
    }

    private QueryHolder<Item> createQueryHolder(Item item, boolean markInsertPending) {
        if (item == null || item.isClean()) {
            return QueryHolder.clean();
        }
        boolean needsId = item.isInit();
        if (markInsertPending) item.setInit(false);
        var queryHolder = new QueryHolder<>(item, needsId, false);
        if (needsId) {
            queryHolder.setOnFailure(() -> item.setInit(true)); // not inserted after all: insert it on the next save
        }

        StringBuilder query;
        if (needsId) {
            query = new StringBuilder("INSERT INTO items(" +
                    "itemId, " +
                    "bagIndex, " +
                    "bagItemIndex, " +
                    "cashItemSerialNumber, " +
                    "dateExpire, " +
                    "invType, " +
                    "type, " +
                    "isCash, " +
                    "quantity, " +
                    "owner, " +
                    "trunkid, " +
                    "inventoryid, " +
                    "bossid, " +
                    "playercount, " +
                    "price, " +
                    "obtaineddate, " +
                    "positionlocked, " +
                    "expcouponboxstate, ");

        } else {
            query = new StringBuilder("UPDATE items SET " +
                    "itemId = ?," +
                    "bagIndex = ?," +
                    "bagItemIndex = ?," +
                    "cashItemSerialNumber = ?," +
                    "dateExpire = ?," +
                    "invType = ?," +
                    "type = ?," +
                    "isCash = ?," +
                    "quantity = ?," +
                    "owner = ?, " +
                    "trunkid = ?, " +
                    "inventoryid = ?," +
                    "bossid = ?," +
                    "playercount = ?," +
                    "price = ?," +
                    "obtaineddate = ?," +
                    "positionlocked = ?," +
                    "expcouponboxstate = ?");

        }

        Object[] args;
        if (item instanceof Equip) {
            var equip = (Equip) item;
            query.append(equipDao.createQuery(needsId));
            args = equipDao.getArgs(equip);
        } else if (item instanceof PetItem) {
            var petItem = ((PetItem) item);
            query.append(petItemDao.createQuery(needsId));
            args = petItemDao.getArgs(petItem);
        } else {
            //Args added here need to be added in the getArgs func of equipDao and petItemDao too
            args = new Object[]{
                    item.getItemId(),
                    item.getBagIndex(),
                    item.getBagItemIndex(),
                    item.getCashItemSerialNumber(),
                    FileTimeConverter.toDbColumn(item.getDateExpire()),
                    item.getInvType().ordinal(),
                    item.getType().ordinal(),
                    item.isCash(),
                    item.getQuantity(),
                    item.getOwner(),
                    item.getTrunk() == null ? null : item.getTrunk().getId(),
                    item.getInventory() == null ? null : item.getInventory().getId(),
                    item.getPowerCrystalInfo() == null ? null : item.getPowerCrystalInfo().getBossId(),
                    item.getPowerCrystalInfo() == null ? null : item.getPowerCrystalInfo().getPlayerCount(),
                    item.getPowerCrystalInfo() == null ? null : item.getPowerCrystalInfo().getPrice(),
                    item.getPowerCrystalInfo() == null ? null : FileTimeConverter.toDbColumn(item.getPowerCrystalInfo().getObtainedDate()),
                    item.isPositionLocked(),
                    item.getExpCouponBoxState(),
                    item.getId()
            };
        }
        if (needsId) {
            query.append(" id) ");
            // adds the VALUES (?, ?, ?....) string
            query.append(createValueStringFromArgCount(args.length));
        } else {
            query.append(" WHERE id = ?");
        }

        queryHolder.setQuery(query.toString());
        queryHolder.setArgs(args);

        return queryHolder;
    }

    /**
     * @return whether the items are gone from the database (also true if there was nothing to delete); on false the
     * caller should keep them and try again later
     */
    public boolean delete(Collection<Item> items) {
        boolean mutationLocked = CharacterMutation.lock(items.stream().anyMatch(CharacterMutation::guards));
        try {

            var nonInitItems = new HashSet<Item>();
            for (var item : new ArrayList<>(items)) {
                if (item != null && !item.isInit() && item.getId() != 0) {
                    nonInitItems.add(item);
                }
            }
            if (nonInitItems.size() == 0) {
                return true;
            }
            var query = new StringBuilder("DELETE FROM items WHERE id IN (");
            int i = 0;
            for (var item : nonInitItems) {
                if (i == nonInitItems.size() - 1) {
                    query.append(item.getId()).append(")");
                } else {
                    query.append(item.getId()).append(", ");
                }
                i++;
            }

            itemWriteLock.lock();
            try {
                DatabaseManager.executeUpdate(query.toString());
                return true;
            } catch (Exception e) {
                if (UnitOfWork.active()) {
                    throw e;
                }
                log.error("Could not delete removed items, will try again on the next save", e);
                return false;
            } finally {
                itemWriteLock.unlock();
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    @Override
    public Item fromResultSet(ResultSet resultSet, String alias) {
        Item item = null;

        try {
            Item.Type type = Item.Type.values()[resultSet.getInt(alias + ".type")];

            switch (type) {
                case EQUIP:
                    item = new Equip();
                    equipDao.fromResultSet(resultSet, alias, item);
                    break;
                case PET:
                    item = new PetItem();
                    petItemDao.fromResultSet(resultSet, alias, item);
                    break;
                default:
                    item = new Item();
                    break;
            }

            item.setId(resultSet.getLong(alias + ".id"));
            item.setType(type);
            item.setItemId(resultSet.getInt(alias + ".itemid"));
            item.setBagIndex(resultSet.getInt(alias + ".bagindex"));
            item.setBagItemIndex(resultSet.getInt(alias + ".bagitemindex"));
            item.setCashItemSerialNumber(resultSet.getLong(alias + ".cashitemserialnumber"));
            item.setDateExpire(FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".dateexpire")));
            item.setInvType(InvType.values()[resultSet.getInt(alias + ".invtype")]);
            item.setCash(resultSet.getBoolean(alias + ".iscash"));
            item.setQuantity(resultSet.getInt(alias + ".quantity"));
            item.setOwner(resultSet.getString(alias + ".owner"));
            item.setPositionLocked(resultSet.getBoolean(alias + ".positionlocked"));
            item.setExpCouponBoxState(resultSet.getLong(alias + ".expcouponboxstate"));
            item.setLastSavedHash();

            //Load in Power Crystal data
            if (ItemConstants.isIntensePowerCrystal(item.getItemId())) {
                int bossId = resultSet.getInt(alias + ".bossid");
                int playerCount = resultSet.getInt(alias + ".playercount");
                long price = resultSet.getLong(alias + ".price");
                FileTime obtainedDate = FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".obtaineddate"));
                item.setPowerCrystalInfo(new PowerCrystal(bossId, playerCount, price, obtainedDate));
            }

            if (type.equals(Item.Type.EQUIP)) {
                ((Equip) item).recalcEnchantmentStats();
            }
        } catch (SQLException e) {
            log.error("ItemDao.fromResultSet", e);
        }

        return item;
    }

    public List<Item> byInventory(Inventory inventory) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM items i WHERE inventoryid = ?",
                "i", inventory.getId());
        List<Item> saveDatas = new ArrayList<>();
        for (var obj : objs) {
            if (obj != null) {
                var item = ((Item) obj);
                item.setInventory(inventory);
                saveDatas.add(item);
            }
        }
        return saveDatas;
    }

    public List<Item> byTrunk(Trunk trunk) {
        var objs = DatabaseManager.executeSelect(this,
                "SELECT * FROM items i WHERE trunkid = ?",
                "i", trunk.getId());
        List<Item> saveDatas = new ArrayList<>();
        for (var obj : objs) {
            if (obj != null) {
                var item = ((Item) obj);
                item.setTrunk(trunk);
                saveDatas.add(item);
            }
        }
        return saveDatas;
    }

    public void saveOrUpdate(Collection<Item> items) {
        boolean mutationLocked = CharacterMutation.lock(items.stream().anyMatch(CharacterMutation::guards));
        try {

            var bqhItem = new BatchQueryHolder<Item>();
            var bqhEquip = new BatchQueryHolder<Item>();
            var bqhPetItem = new BatchQueryHolder<Item>();
            for (var item : Util.snapshotSet(items)) {
                if (item instanceof Equip) {
                    bqhEquip.addQueryInfo(createQueryHolder(item));
                } else if (item instanceof PetItem) {
                    bqhPetItem.addQueryInfo(createQueryHolder(item));
                } else {
                    bqhItem.addQueryInfo(createQueryHolder(item));
                }
            }

            // each kind is written even when another failed; the first failure is passed on
            RuntimeException failed = null;
            for (var bqh : List.of(bqhItem, bqhEquip, bqhPetItem)) {
                try {
                    executeQuery(bqh);
                } catch (RuntimeException e) {
                    failed = failed == null ? e : failed;
                }
            }
            if (failed != null) {
                throw failed;
            }

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    public void saveOrUpdate(Item item) {
        boolean mutationLocked = CharacterMutation.lock(CharacterMutation.guards(item));
        try {

            var bqh = new BatchQueryHolder<Item>();
            bqh.addQueryInfo(createQueryHolder(item));
            executeQuery(bqh);

        } finally { CharacterMutation.unlock(mutationLocked); }
    }

    private void executeQuery(BatchQueryHolder batchQueryHolder) {
        itemWriteLock.lock();
        try {
            DatabaseManager.executeBatchQuery(batchQueryHolder);
        } finally {
            itemWriteLock.unlock();
        }
    }
}
