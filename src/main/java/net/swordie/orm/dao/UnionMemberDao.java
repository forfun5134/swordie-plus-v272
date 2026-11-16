package net.swordie.orm.dao;

import net.swordie.ms.util.Util;

import net.swordie.ms.client.character.union.UnionBoard;
import net.swordie.ms.client.character.union.UnionMember;
import net.swordie.ms.connection.db.DatabaseManager;
import net.swordie.ms.connection.db.UnitOfWork;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class UnionMemberDao implements SworDao<UnionMember> {

    private static final Logger log = LogManager.getLogger();

    public void saveOrUpdate(UnionBoard unionBoard, UnionMember unionMember) {
        if (unionMember == null) {
            return;
        }
        boolean needsId = unionMember.getId() == 0;

        String query;
        if (needsId) {
            query = "INSERT INTO unionmembers(" +
                    "type, " +
                    "charid, " +
                    "mobileName, " +
                    "gridPos, " +
                    "gridRotation, " +
                    "unionboardid, " +
                    "id " +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?)";
        } else {
            query = "UPDATE unionmembers SET " +
                    "type = ?," +
                    "charid = ?," +
                    "mobileName = ?," +
                    "gridPos = ?," +
                    "gridRotation = ?," +
                    "unionboardid = ?" +
                    " WHERE ID = ?";
        }
        long id = DatabaseManager.executeQuery(query,
                unionMember.getType(),
                unionMember.getCharId(),
                unionMember.getMobileName(),
                unionMember.getGridPos(),
                unionMember.getGridRotation(),
                unionBoard.getId(),
                unionMember.getId()
        );
        if (needsId) {
            unionMember.setId(id);
        }
    }

    public void delete(UnionMember unionMember) {
        if (unionMember == null || unionMember.getId() == 0) {
            log.debug("Trying to delete object " + unionMember + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM unionmembers WHERE ID = ?", unionMember.getId());
    }

    public void deleteByUnionBoard(UnionBoard unionBoard) {
        if (unionBoard == null || unionBoard.getId() == 0) {
            log.debug("Trying to delete object " + unionBoard + " that is null or has id 0");
            return;
        }
        DatabaseManager.executeQuery("DELETE FROM unionmembers WHERE unionboardid = ?;", unionBoard.getId());
    }

    @Override
    public UnionMember fromResultSet(ResultSet resultSet, String alias) {
        UnionMember unionMember = null;

        try {
            unionMember = new UnionMember();
            unionMember.setId(resultSet.getLong(alias + ".id"));
            unionMember.setType(resultSet.getInt(alias + ".type"));
            unionMember.setGridPos(resultSet.getInt(alias + ".gridpos"));
            unionMember.setGridRotation(resultSet.getInt(alias + ".gridrotation"));
            unionMember.setCharId(resultSet.getInt(alias + ".charid"));
        } catch (SQLException e) {
            log.error("UnionMemberDao.fromResultSet", e);
        }

        return unionMember;
    }

    public Set<UnionMember> byUnionBoard(UnionBoard unionBoard) {
        var objs = DatabaseManager.executeSelect(this, "SELECT * FROM unionmembers um WHERE unionboardid = ?", "um", unionBoard.getId());
        Set<UnionMember> saveDatas = new HashSet<>();
        for (var obj : objs) {
            if (obj != null) {
                saveDatas.add((UnionMember) obj);
            }
        }
        return saveDatas;
    }

    /** Rewrites the board's members (all deleted, then inserted) when they changed since the last save. */
    public void saveOrUpdate(UnionBoard unionBoard, Set<UnionMember> activeMembers) {
        var members = Util.snapshotSet(activeMembers);
        var rows = rows(members);
        if (rows.equals(unionBoard.getSavedMemberRows()) && members.stream().allMatch(mem -> mem.getId() != 0)) {
            return;
        }
        unionBoard.setSavedMemberRows(null);
        deleteByUnionBoard(unionBoard);
        for (var mem : members) {
            mem.setId(0);
            saveOrUpdate(unionBoard, mem);
        }
        UnitOfWork.afterCommit(() -> unionBoard.setSavedMemberRows(rows));
    }

    /** What a save writes for each member, to tell whether the members changed. */
    public static Set<List<Object>> rows(Collection<UnionMember> members) {
        Set<List<Object>> rows = new HashSet<>();
        for (var mem : members) {
            rows.add(Arrays.asList(mem.getType(), mem.getCharId(), mem.getMobileName(), mem.getGridPos(),
                    mem.getGridRotation()));
        }
        return rows;
    }
}
