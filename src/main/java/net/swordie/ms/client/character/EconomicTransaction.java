package net.swordie.ms.client.character;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.sql.*;
import java.util.UUID;

/** A scoped JDBC commit and receipt; callers own validation, snapshots and post-commit publication. */
public final class EconomicTransaction {
    private static final Logger log=LogManager.getLogger();
    public interface Connections { Connection open() throws SQLException; }
    public interface Work { void apply(Connection connection) throws SQLException; }
    public enum Outcome { COMMITTED, ALREADY_COMMITTED, ROLLED_BACK, UNKNOWN }
    private final Connections connections;

    public EconomicTransaction(Connections connections) { this.connections=connections; }

    public Outcome execute(String scope, String operation, Work work) {
        if(scope==null || scope.isBlank() || scope.length()>128 || operation==null || operation.isBlank() || operation.length()>160)
            throw new IllegalArgumentException("Invalid transaction identity");
        String attempt=UUID.randomUUID().toString();
        boolean committing=false;
        try(Connection c=connections.open()) {
            c.setAutoCommit(false);
            if(c.getAutoCommit())throw new SQLException("Transaction requires autoCommit=false");
            try {
                lock(c,scope);
                if(receipt(c,scope,operation)!=null){c.rollback();return Outcome.ALREADY_COMMITTED;}
                work.apply(c);
                update(c,"INSERT INTO heroic_economic_receipts(scope_key,operation_key,attempt_id) VALUES(?,?,?)",scope,operation,attempt);
                committing=true;
                c.commit();
                return Outcome.COMMITTED;
            }catch(SQLException e) {
                try{c.rollback();}catch(SQLException ignored){}
                log.warn("Transaction {} {} failed (committing={})",scope,operation,committing,e);
                if(!committing)return Outcome.ROLLED_BACK;
            }catch(RuntimeException e) {
                try{c.rollback();}catch(SQLException rollback){e.addSuppressed(rollback);}
                throw e;
            }
        }catch(SQLException e) {
            log.warn("Transaction {} {} could not use its connection (committing={})",scope,operation,committing,e);
            if(!committing)return Outcome.ROLLED_BACK;
        }
        // The scope row serializes reconciliation behind a possibly still-running original commit.
        try(Connection c=connections.open()) {
            c.setAutoCommit(false);
            lock(c,scope);
            String recorded=receipt(c,scope,operation);
            c.rollback();
            return recorded==null?Outcome.ROLLED_BACK:recorded.equals(attempt)?Outcome.COMMITTED:Outcome.ALREADY_COMMITTED;
        }catch(SQLException e){log.warn("Transaction {} {} outcome unknown",scope,operation,e);return Outcome.UNKNOWN;}
    }

    private static void lock(Connection c,String scope) throws SQLException {
        update(c,"INSERT INTO heroic_economic_locks(scope_key) VALUES(?) ON DUPLICATE KEY UPDATE scope_key=scope_key",scope);
    }
    private static String receipt(Connection c,String scope,String operation) throws SQLException {
        try(var s=c.prepareStatement("SELECT attempt_id FROM heroic_economic_receipts WHERE scope_key=? AND operation_key=?")) {
            s.setString(1,scope);s.setString(2,operation);
            try(var r=s.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    public static int update(Connection c,String sql,Object... args) throws SQLException {
        try(var s=c.prepareStatement(sql)) {
            for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);
            return s.executeUpdate();
        }
    }
}
