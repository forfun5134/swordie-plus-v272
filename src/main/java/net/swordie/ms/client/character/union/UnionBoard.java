package net.swordie.ms.client.character.union;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.Encodable;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.util.Util;
import net.swordie.orm.dao.SworDaoFactory;
import net.swordie.orm.dao.UnionMemberDao;

import java.util.*;

public class UnionBoard implements Encodable {

    private static final UnionMemberDao unionMemberDao = (UnionMemberDao) SworDaoFactory.getByClass(UnionMember.class);

    private long id;
    private int unionPower;
    private long unionDamage;

    private Set<UnionMember> activeMembers;
    private Set<List<Object>> savedMemberRows;
    private List<Integer> synergyGrid;
    /** The Legion a stored board belongs to: its members are that Legion's account's characters. */
    private Union union;

    public UnionBoard(boolean init) {
        if (init) {
            activeMembers = new HashSet<>();
            synergyGrid = new ArrayList<>();
            for (int allocation = 0; allocation < Union.MAX_STATS; allocation++) {
                synergyGrid.add(allocation);
            }
        }
    }

    public boolean isActiveMembersLoaded() {
        return activeMembers != null;
    }

    public Set<UnionMember> getActiveMembers() {
        if (!isActiveMembersLoaded()) {
            activeMembers = unionMemberDao.byUnionBoard(this);
            savedMemberRows = UnionMemberDao.rows(activeMembers);
            Account owner = union == null ? null : union.getAccount();
            if (owner != null) {
                for (UnionMember member : activeMembers) {
                    if (member.getChr() != null) {
                        member.getChr().setLoadedAccount(owner);
                    }
                }
            }
        }
        return activeMembers;
    }

    public void setUnion(Union union) {
        this.union = union;
    }

    public void setActiveMembers(Set<UnionMember> activeMembers) {
        this.activeMembers = activeMembers;
        savedMemberRows = null;
    }

    /** The member rows the database holds for this board, or null when that isn't known. */
    public Set<List<Object>> getSavedMemberRows() {
        return savedMemberRows;
    }

    public void setSavedMemberRows(Set<List<Object>> savedMemberRows) {
        this.savedMemberRows = savedMemberRows;
    }

    public int getUnionPower() {
        return unionPower;
    }

    public void setUnionPower(int unionPower) {
        this.unionPower = unionPower;
    }

    public long getUnionDamage() {
        return unionDamage;
    }

    public void setUnionDamage(long unionDamage) {
        this.unionDamage = unionDamage;
    }

    public List<Integer> getSynergyGrid() {
        return synergyGrid;
    }

    public void setSynergyGrid(List<Integer> synergyGrid) {
        this.synergyGrid = synergyGrid;
    }

    @Override
    public void encode(OutPacket outPacket) {
        for (int allocation : getSynergyGrid()) { // size = 8
            outPacket.encodeInt(allocation);
        }
        outPacket.encodeInt(getActiveMembers().size());
        for (UnionMember um : getActiveMembers()) {
            um.encode(outPacket, false);
        }
    }

    /**
     * Sets a position to the given Char in this board. Will create a new member if no matching one exists for the Char.
     * Deletes the member if grid is -1.
     * @param chr the Char to assign
     * @param rotation the rotation of the assignment
     * @param grid the position of the assignment
     */
    public void setCharGridPos(Char chr, int rotation, int grid) {
        setCharGridPos(chr, rotation, grid, UnionMember.attackerCount[UnionMember.attackerCount.length - 1]);
    }

    /**
     * Places a character on this board. A grid position of -1 means "not placed" (the character is only listed), so it
     * is not added (it used to be added, giving its member bonus without being on the board). A character already on
     * the board is moved instead of added twice, and no more than maxMembers characters are placed.
     */
    public void setCharGridPos(Char chr, int rotation, int grid, int maxMembers) {
        if (grid < 0 || grid >= Union.MAX_GRID_SLOTS) {
            return;
        }
        UnionMember existing = getMemberById(chr.getId());
        if (existing != null) {
            existing.setGridRotation(rotation);
            existing.setGridPos(grid);
            return;
        }
        if (getActiveMembers().size() < maxMembers) { // the rank's attacker count (45 at Supreme V); MAX_CHARS is only the level count
            UnionMember um = chr.createUnionMember();
            um.setGridRotation(rotation);
            um.setGridPos(grid);
            getActiveMembers().add(um);
        }
    }

    public UnionMember getMemberById(int charId) {
        return Util.findWithPred(getActiveMembers(), am -> am.getCharId() == charId);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public void removeMemberByCharId(int id) {
        UnionMember um = getMemberById(id);
        removeMember(um);
    }

    public void removeMember(UnionMember unionMember) {
        if (unionMember != null) {
            getActiveMembers().remove(unionMember);
            unionMemberDao.delete(unionMember);
        }
    }

    public void clearActiveMembers() {
        getActiveMembers().clear();
    }

    public void save() {
        unionMemberDao.saveOrUpdate(this, getActiveMembers());
    }
}
