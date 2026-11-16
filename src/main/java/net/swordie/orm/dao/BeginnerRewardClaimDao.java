package net.swordie.orm.dao;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import java.sql.*;

/** Uses the caller's transaction for both the quest and its claim receipt. */
public final class BeginnerRewardClaimDao {
    public boolean claimed(Connection c,int character,int quest)throws SQLException {
        try(var s=c.prepareStatement("SELECT quest_id FROM heroic_beginner_claims WHERE character_id=? AND quest_id=?")){
            s.setInt(1,character);s.setInt(2,quest);try(var r=s.executeQuery()){return r.next();}
        }
    }
    public void completeQuest(Connection c,long manager,Quest quest)throws SQLException {
        try(var s=c.prepareStatement("SELECT id FROM quests WHERE questmanager_id=? AND QRKey=? FOR UPDATE")){
            s.setLong(1,manager);s.setInt(2,quest.getQRKey());try(var r=s.executeQuery()){if(r.next())quest.setId(r.getLong(1));}
        }
        boolean insert=quest.getId()==0;
        String sql=insert?"INSERT INTO quests(status,qrValue,completedTime,questmanager_id,QRKey) VALUES(?,?,?,?,?)"
                :"UPDATE quests SET status=?,qrValue=?,completedTime=? WHERE questmanager_id=? AND QRKey=?";
        try(var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            s.setInt(1,quest.getStatus().ordinal());s.setString(2,quest.getCustomQrValue());s.setObject(3,FileTimeConverter.toDbColumn(quest.getCompletedTime()));
            s.setLong(4,manager);s.setInt(5,quest.getQRKey());if(s.executeUpdate()!=1)throw new SQLException("Tutorial quest write affected wrong row count");
            if(insert)try(var r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing tutorial quest key");quest.setId(r.getLong(1));}
        }
    }
    public void record(Connection c,int character,int quest,int user,int world,String scope,String operation)throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO heroic_beginner_claims(character_id,quest_id,user_id,world_id,scope_key,operation_key) VALUES(?,?,?,?,?,?)")){
            s.setInt(1,character);s.setInt(2,quest);s.setInt(3,user);s.setInt(4,world);s.setString(5,scope);s.setString(6,operation);s.executeUpdate();
        }
    }
}
