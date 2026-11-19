package net.swordie.orm.dao;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import net.swordie.ms.util.Util;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.FirstEnterReward;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.connection.db.BatchQueryHolder;
import net.swordie.ms.connection.db.DatabaseException;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.QueryHolder;
import net.swordie.ms.connection.db.UnitOfWork;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import net.swordie.ms.enums.FirstEnterRewardType;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Set;

public class FirstEnterRewardDao implements SworDao<FirstEnterReward> {

    private static final Logger log = LogManager.getLogger(FirstEnterRewardDao.class);
    private static final ItemDao itemDao = (ItemDao) SworDaoFactory.getByClass(Item.class);

    @Override
    public FirstEnterReward fromResultSet(ResultSet resultSet, String alias) {
        FirstEnterReward reward = null;

        try {
                reward = new FirstEnterReward();
                reward.setId(resultSet.getLong(alias + ".id"));
                reward.setAccountId(resultSet.getInt(alias + ".accountId"));
                reward.setCharId(resultSet.getInt(alias + ".charId"));
                reward.setRewardType(FirstEnterRewardType.valueOf(resultSet.getString(alias + ".rewardType")));
                reward.setItemId(resultSet.getInt(alias+".itemId"));
                reward.setQuantity(resultSet.getInt(alias+".quantity"));
                reward.setDescription(resultSet.getString(alias+".descr"));
                reward.setExpireTime(FileTimeConverter.fromDbColumn(resultSet.getTimestamp(alias + ".expireTime")));
                reward.setStoredItemId(resultSet.getLong(alias + ".storedItemId"));

        } catch (SQLException e) {
            log.error("FirstEnterRewardDao.fromResultSet", e);
        }

        return reward;
    }

    public void saveOrUpdate(Account account, FirstEnterReward firstEnterReward) {
        if (firstEnterReward == null) {
            return;
        }
        var queryHolder = createQueryHolder(account, firstEnterReward);
        if (!queryHolder.isClean()) {
            queryHolder.assignId(DatabaseManager.executeQuery(queryHolder));
        }
    }

    public QueryHolder createQueryHolder(Account account, FirstEnterReward firstEnterReward) {
        if (firstEnterReward.getId() != 0) {
            return QueryHolder.clean();
        }
        boolean needsId = firstEnterReward.getId() == 0;
        QueryHolder<FirstEnterReward> queryHolder = new QueryHolder<>(firstEnterReward, needsId);

        String query;
        if (needsId) {
            query = "INSERT INTO first_enter_rewards(" +
                    "rewardType, " +
                    "itemId, " +
                    "quantity, " +
                    "descr, " +
                    "expireTime, " +
                    "accountId, " +
                    "charId, " +
                    "storedItemId, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE first_enter_rewards SET " +
                    "rewardType = ?," +
                    "itemId = ?," +
                    "quantity = ?," +
                    "descr = ?," +
                    "expireTime = ?," +
                    "accountId = ?," +
                    "charId = ?," +
                    "storedItemId = ?" +
                    " WHERE ID = ?";
        }
        queryHolder.setQuery(query);
        queryHolder.setArgs(
                firstEnterReward.getRewardType().toString(),
                firstEnterReward.getItemId(),
                firstEnterReward.getQuantity(),
                firstEnterReward.getDescription(),
                FileTimeConverter.toDbColumn(firstEnterReward.getExpireTime()),
                account.getId(),
                firstEnterReward.getCharId(),
                firstEnterReward.getItem() == null ? 0L : firstEnterReward.getItem().getId(),
                firstEnterReward.getId()
        );

        return queryHolder;
    }

    /**
     * Removes a refused, expired or withdrawn gift. A gift that holds an item loses its item row in the same unit of
     * work, and only when this call removed the gift's row: a claim that took the gift first owns that item.
     */
    public void delete(FirstEnterReward firstEnterReward) {
        if (firstEnterReward == null || firstEnterReward.getId() == 0) {
            return;
        }
        Item item = firstEnterReward.getItem();
        try {
            UnitOfWork.run(() -> {
                if (take(firstEnterReward) && item != null) {
                    DatabaseManager.executeUpdate("DELETE FROM items WHERE id = ? AND inventoryid IS NULL AND trunkid IS NULL",
                            item.getId());
                }
            });
        } catch (DatabaseException e) {
            log.error("Gift {} (item row {}) not removed; it is back at the next login", firstEnterReward.getId(),
                    item == null ? 0 : item.getId());
        }
    }

    /**
     * Writes a gift that holds a whole item: the item's row (no inventory, no storage) and the gift's row commit
     * together or not at all, so a failed write leaves the item where it was and no gift.
     * @throws DatabaseException when nothing was written
     */
    public void saveWithItem(Account account, FirstEnterReward firstEnterReward) {
        Item item = firstEnterReward.getItem();
        item.setInventory(null);
        item.setTrunk(null);
        item.assignId();
        UnitOfWork.run(() -> {
            itemDao.saveOrUpdate(item);
            var queryHolder = createQueryHolder(account, firstEnterReward);
            UnitOfWork.onRollback(() -> firstEnterReward.setId(0));
            queryHolder.assignId(DatabaseManager.executeQuery(queryHolder));
        });
    }

    /** @return whether this call removed the gift's row, and so owns what it holds */
    public boolean take(FirstEnterReward firstEnterReward) {
        return DatabaseManager.executeUpdate("DELETE FROM first_enter_rewards WHERE id = ?",
                firstEnterReward.getId()) == 1;
    }

    /**
     * Claims a gift that holds an item: removes the gift's row and puts its item row in the inventory, at that slot, in
     * one unit of work, so the item is always in one of the two.
     * @return false when another claim or a removal took the gift first (nothing changed)
     * @throws DatabaseException when nothing was written: the gift is still in the gift box
     */
    public boolean claimInto(FirstEnterReward gift, Inventory inventory, int bagIndex) {
        long itemId = gift.getItem().getId();
        boolean[] taken = {false};
        UnitOfWork.run(() -> {
            if (!take(gift)) {
                return;
            }
            int moved = DatabaseManager.executeUpdate("UPDATE items SET inventoryid = ?, bagIndex = ? "
                    + "WHERE id = ? AND inventoryid IS NULL AND trunkid IS NULL", inventory.getId(), bagIndex, itemId);
            if (moved != 1) {
                throw new DatabaseException("gift " + gift.getId() + ": item row " + itemId + " is not in the gift box");
            }
            taken[0] = true;
        });
        return taken[0];
    }

    /** The gift's item row, while it is in no inventory or storage. */
    private Item loadItem(long itemId) {
        var rows = DatabaseManager.executeSelect(itemDao,
                "SELECT * FROM items i WHERE i.id = ? AND i.inventoryid IS NULL AND i.trunkid IS NULL", "i", itemId);
        return rows.isEmpty() ? null : (Item) rows.get(0);
    }

    public synchronized void saveOrUpdate(Account account, Set<FirstEnterReward> firstEnterRewards) {
        var batchQueryHolder = new BatchQueryHolder<>();
        for (var fer : Util.snapshotSet(firstEnterRewards)) {
            batchQueryHolder.addQueryInfo(createQueryHolder(account, fer));
        }
        DatabaseManager.executeBatchQuery(batchQueryHolder);
    }

    public Set<FirstEnterReward> getFirstEnterRewardsByAccount(Char chr, Account account) {
        var objs = DatabaseManager.executeSelect(this, "SELECT * FROM first_enter_rewards fer WHERE accountId = ?", "fer", account.getId());
        Set<FirstEnterReward> saveDatas = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                FirstEnterReward firstEnterReward = (FirstEnterReward) obj;
                if (FirstEnterReward.isRemovedSource(firstEnterReward.getDescription())) {
                    continue;
                }
                if (firstEnterReward.getCharId() != 0 && firstEnterReward.getCharId() != chr.getId()) {
                    continue;
                }
                long storedItemId = firstEnterReward.getStoredItemId();
                if (storedItemId != 0) {
                    Item item = loadItem(storedItemId);
                    if (item == null) {
                        log.error("Gift {} of account {} holds item row {}, which is missing; the gift is not shown",
                                firstEnterReward.getId(), account.getId(), storedItemId);
                        continue;
                    }
                    firstEnterReward.setItem(item);
                }
                saveDatas.add(firstEnterReward);
            }
        }
        return saveDatas;
    }
}
