package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.EconomicTransaction;
import java.sql.*;

/** Uses the purchase transaction's connection, including character wallet and inventory ownership. */
public final class HeroicUtilityPurchaseDao {
    public boolean owns(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.id=? AND a.worldid=? AND ch.cashinventory=? AND ad.characterstat=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getId());s.setInt(5,chr.getAccount().getWorldId());
            s.setLong(6,chr.getCashInventory().getId());s.setInt(7,chr.getAvatarData().getCharacterStat().getId());
            try(var r=s.executeQuery()){return r.next();}
        }
    }
    public void record(Connection c,String request,Char chr,int offer,int packs,long cost,long expiry,long now)throws SQLException {
        EconomicTransaction.update(c,"INSERT INTO heroic_utility_purchases(request_id,user_id,world_id,character_id,offer_id,packs,paid_mesos,expires_at,purchased_at) VALUES(?,?,?,?,?,?,?,?,?)",
                request,chr.getUserId(),chr.getAccount().getWorldId(),chr.getId(),offer,packs,cost,expiry,now);
    }
}
