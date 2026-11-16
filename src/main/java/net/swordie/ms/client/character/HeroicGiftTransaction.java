package net.swordie.ms.client.character;

import java.sql.*;
import java.util.UUID;

/** One durable account/world claim and its reward writes. No separate DAO commits are allowed in Work. */
final class HeroicGiftTransaction {
    interface Connections { Connection open() throws SQLException; }
    interface Work { void apply(Connection connection) throws SQLException, Rejected; }
    interface Faults { void at(String point) throws SQLException; }
    enum Outcome { COMMITTED, ALREADY_CLAIMED, OUT_OF_ORDER, ROLLED_BACK, UNKNOWN }
    record Key(int userId, int worldId, int stage, boolean acquisition, int characterId, int boxId) {
        int action() { return (stage-1)*2+(acquisition?0:1); }
    }
    static final class Rejected extends Exception {
        final HeroicGiftClaims.ClaimResult reason;
        Rejected(HeroicGiftClaims.ClaimResult reason) { this.reason=reason; }
    }
    private final Connections connections;
    private final Faults faults;
    HeroicGiftTransaction(Connections connections) { this(connections, point -> {}); }
    HeroicGiftTransaction(Connections connections, Faults faults) { this.connections=connections; this.faults=faults; }

    Outcome execute(Key key, String attempt, Work work) throws Rejected {
        boolean commitStarted=false;
        try (Connection c=connections.open()) {
            c.setAutoCommit(false);
            if(c.getAutoCommit()) throw new SQLException("Gift transaction requires autoCommit=false");
            try {
                update(c,"INSERT INTO heroic_gift_progress(user_id,world_id,next_action) VALUES(?,?,0) ON DUPLICATE KEY UPDATE user_id=user_id",key.userId(),key.worldId());
                faults.at("progress-created");
                int next;
                try(var s=c.prepareStatement("SELECT next_action FROM heroic_gift_progress WHERE user_id=? AND world_id=? FOR UPDATE")) {
                    s.setInt(1,key.userId());s.setInt(2,key.worldId());
                    try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Missing progress");next=r.getInt(1);}
                }
                if(next!=key.action()){c.rollback();return next>key.action()?Outcome.ALREADY_CLAIMED:Outcome.OUT_OF_ORDER;}
                work.apply(c);
                faults.at("rewards-written");
                update(c,"INSERT INTO heroic_gift_claims(user_id,world_id,stage,acquisition,recipient_character_id,box_id,attempt_id) VALUES(?,?,?,?,?,?,?)",
                        key.userId(),key.worldId(),key.stage(),key.acquisition(),key.characterId(),key.boxId(),attempt);
                faults.at("claim-written");
                if(update(c,"UPDATE heroic_gift_progress SET next_action=? WHERE user_id=? AND world_id=? AND next_action=?",
                        key.action()+1,key.userId(),key.worldId(),key.action())!=1)throw new SQLException("Progress changed");
                faults.at("progress-written");
                faults.at("before-commit");
                commitStarted=true;
                c.commit();
                faults.at("after-commit");
                return Outcome.COMMITTED;
            } catch (Rejected e) { c.rollback();throw e; }
            catch (SQLException | RuntimeException e) {
                // rollback after a failed commit is not proof that the commit failed.
                try { c.rollback(); } catch(SQLException ignored) {}
                if(!commitStarted)return Outcome.ROLLED_BACK;
            }
        } catch(SQLException e) {
            if(!commitStarted)return Outcome.ROLLED_BACK;
        }
        return reconcile(key,attempt);
    }

    Outcome reconcile(Key key,String attempt) {
        try(Connection c=connections.open()) {
            c.setAutoCommit(false);
            // Wait for any still-running original transaction before interpreting absence.
            update(c,"INSERT INTO heroic_gift_progress(user_id,world_id,next_action) VALUES(?,?,0) ON DUPLICATE KEY UPDATE user_id=user_id",key.userId(),key.worldId());
            try(var s=c.prepareStatement("SELECT attempt_id FROM heroic_gift_claims WHERE user_id=? AND world_id=? AND stage=? AND acquisition=?")) {
                s.setInt(1,key.userId());s.setInt(2,key.worldId());s.setInt(3,key.stage());s.setBoolean(4,key.acquisition());
                Outcome result;
                try(var r=s.executeQuery()){result=!r.next()?Outcome.ROLLED_BACK:attempt.equals(r.getString(1))?Outcome.COMMITTED:Outcome.ALREADY_CLAIMED;}
                c.rollback();return result;
            }
        } catch(SQLException e) { return Outcome.UNKNOWN; }
    }

    static int update(Connection c,String sql,Object... args) throws SQLException {
        try(var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);return s.executeUpdate();}
    }
}
