package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EconomicTransaction;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.util.ResetClock;
import java.sql.*;
import java.util.*;

/** Every write uses the caller's transaction. No character/account save owns these balances. */
public final class RewardPointWalletDao {
    public boolean owner(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND ch.questmanager=?")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getAccount().getId());s.setInt(4,chr.getAccount().getWorldId());s.setLong(5,chr.getQuestManager().getId());
            try(var r=s.executeQuery()){return r.next();}
        }
    }
    public void lock(Connection c,int user)throws SQLException {
        if(c.getAutoCommit())throw new SQLException("Reward Points require a caller-owned transaction");
        EconomicTransaction.update(c,"INSERT INTO heroic_rp_wallets(user_id) VALUES(?) ON DUPLICATE KEY UPDATE user_id=user_id",user);
    }
    public RewardPointWallet.Balance lockWallet(Connection c,Char chr)throws SQLException {
        if(!RewardPointWallet.heroic(chr))throw new SQLException("Heroic wallet required");
        lock(c,chr.getUserId());if(!owner(c,chr))throw new SQLException("Reward Point owner mismatch");return balance(c,chr.getUserId());
    }
    public RewardPointWallet.Balance balance(Connection c,int user)throws SQLException {
        long now=ResetClock.millis();
        try(var s=c.prepareStatement("SELECT (SELECT COALESCE(SUM(pending),0) FROM heroic_rp_sources WHERE user_id=? AND expires_at>?), (SELECT COALESCE(SUM(remaining),0) FROM heroic_rp_lots WHERE user_id=? AND expires_at>?)")){
            s.setInt(1,user);s.setLong(2,now);s.setInt(3,user);s.setLong(4,now);
            try(var r=s.executeQuery()){r.next();return new RewardPointWallet.Balance(r.getInt(1),r.getInt(2));}
        }
    }
    public int pendingCount(Connection c,int user)throws SQLException {
        return (int)scalar(c,"SELECT COUNT(*) FROM heroic_rp_sources WHERE user_id=? AND pending>0 AND expires_at>?",user,ResetClock.millis());
    }
    public long scalar(Connection c,String sql,Object...args)throws SQLException {
        try(var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){return r.next()?r.getLong(1):0;}}
    }
    public String evidence(Connection c,int character,String source)throws SQLException {
        try(var s=c.prepareStatement("SELECT event_id FROM heroic_rp_evidence WHERE character_id=? AND source_key=? AND consumed=FALSE")){
            s.setInt(1,character);s.setString(2,source);try(var r=s.executeQuery()){return r.next()?r.getString(1):null;}
        }
    }
    public boolean claimedToday(Connection c,int user,int world,String source)throws SQLException {
        return scalar(c,"SELECT COUNT(*) FROM heroic_rp_sources WHERE user_id=? AND world_id=? AND source_key=? AND period_key=?",user,world,source,ResetClock.today().toString())>0;
    }
    public Set<String> sourceKeys(Connection c,String sql,Object...args)throws SQLException {
        Set<String> keys=new HashSet<>();
        try(var s=c.prepareStatement(sql)){for(int i=0;i<args.length;i++)s.setObject(i+1,args[i]);try(var r=s.executeQuery()){while(r.next())keys.add(r.getString(1));}}
        return keys;
    }
    /** Expiry-first spending. The caller commits inventory and purchase receipt with these changes. */
    public boolean debit(Connection c,Char chr,int amount)throws SQLException {
        if(!RewardPointWallet.heroic(chr) || amount<=0 || lockWallet(c,chr).spendable()<amount)return false;
        try(var s=c.prepareStatement("SELECT request_id,remaining FROM heroic_rp_lots WHERE user_id=? AND remaining>0 AND expires_at>? ORDER BY expires_at,request_id FOR UPDATE")){
            s.setInt(1,chr.getUserId());s.setLong(2,ResetClock.millis());
            try(var r=s.executeQuery()){while(amount>0 && r.next()){
                int take=Math.min(amount,r.getInt(2));EconomicTransaction.update(c,"UPDATE heroic_rp_lots SET remaining=remaining-? WHERE request_id=?",take,r.getString(1));amount-=take;
            }}
        }
        if(amount!=0)throw new SQLException("Reward Point debit changed under lock");return true;
    }
}
