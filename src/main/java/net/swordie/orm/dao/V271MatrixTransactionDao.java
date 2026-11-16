package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.db.converters.FileTimeConverter;
import java.sql.*;
import java.util.*;
import net.swordie.ms.client.character.skills.vmatrix.V271SpecialNodes;

/** Caller supplies a single connection covering points, skills, items and the request receipt. */
public final class V271MatrixTransactionDao {
    public Map<Integer,V271SpecialNodes.Owned> specials(Connection c,int character)throws SQLException {
        Map<Integer,V271SpecialNodes.Owned> nodes=new LinkedHashMap<>();
        try(var s=c.prepareStatement("SELECT core_id,expires_at,active FROM heroic_matrix_special_nodes WHERE character_id=?")){
            s.setInt(1,character);try(var r=s.executeQuery()){while(r.next())nodes.put(r.getInt(1),new V271SpecialNodes.Owned(r.getInt(1),r.getLong(2),r.getBoolean(3)));}
        }
        return nodes;
    }
    public void writeSpecials(Connection c,int character,Map<Integer,V271SpecialNodes.Owned> nodes)throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO heroic_matrix_special_nodes(character_id,core_id,expires_at,active) VALUES(?,?,?,?) ON DUPLICATE KEY UPDATE expires_at=VALUES(expires_at),active=VALUES(active)")){
            for(var node:nodes.values()){
                s.setInt(1,character);s.setInt(2,node.coreId());s.setLong(3,node.expiresAt());s.setBoolean(4,node.active());s.executeUpdate();
            }
        }
    }
    public boolean owns(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid JOIN avatardata ad ON ad.id=ch.avatardata WHERE ch.id=? AND ch.userid=? AND a.userid=? AND a.id=? AND a.worldid=? AND ch.consumeinventory=? AND ch.questmanager=? AND ad.characterstat=? FOR UPDATE")){
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getUserId());s.setInt(4,chr.getAccount().getId());s.setInt(5,chr.getAccount().getWorldId());
            s.setLong(6,chr.getConsumeInventory().getId());s.setLong(7,chr.getQuestManager().getId());s.setInt(8,chr.getAvatarData().getCharacterStat().getId());
            try(var r=s.executeQuery()){return r.next();}
        }
    }
    public void writePoints(Connection c,long manager,Quest q)throws SQLException {
        try(var s=c.prepareStatement("SELECT id FROM quests WHERE questmanager_id=? AND QRKey=? FOR UPDATE")){
            s.setLong(1,manager);s.setInt(2,q.getQRKey());try(var r=s.executeQuery()){if(r.next())q.setId(r.getLong(1));}
        }
        boolean insert=q.getId()==0;
        String sql=insert?"INSERT INTO quests(qrValue,status,completedTime,questmanager_id,QRKey) VALUES(?,?,?,?,?)"
                :"UPDATE quests SET qrValue=?,status=?,completedTime=? WHERE questmanager_id=? AND QRKey=?";
        try(var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            s.setString(1,q.getQRValue());s.setInt(2,q.getStatus().ordinal());s.setObject(3,q.getCompletedTime()==null?null:FileTimeConverter.toDbColumn(q.getCompletedTime()));
            s.setLong(4,manager);s.setInt(5,q.getQRKey());if(s.executeUpdate()!=1)throw new SQLException("Matrix point record missing");
            if(insert)try(var r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing matrix point key");q.setId(r.getLong(1));}
        }
    }
    public void writeSkill(Connection c,int character,Skill skill)throws SQLException {
        try(var s=c.prepareStatement("SELECT id FROM skills WHERE charid=? AND skillid=? FOR UPDATE")){
            s.setInt(1,character);s.setInt(2,skill.getSkillId());try(var r=s.executeQuery()){if(r.next())skill.setId(r.getLong(1));}
        }
        boolean insert=skill.getId()==0;
        String sql=insert?"INSERT INTO skills(rootid,maxlevel,currentlevel,masterlevel,charid,skillid) VALUES(?,?,?,?,?,?)"
                :"UPDATE skills SET rootid=?,maxlevel=?,currentlevel=?,masterlevel=? WHERE charid=? AND skillid=?";
        try(var s=c.prepareStatement(sql,Statement.RETURN_GENERATED_KEYS)){
            s.setInt(1,skill.getRootId());s.setInt(2,skill.getMaxLevel());s.setInt(3,skill.getCurrentLevel());s.setInt(4,skill.getMasterLevel());s.setInt(5,character);s.setInt(6,skill.getSkillId());
            if(s.executeUpdate()!=1)throw new SQLException("Matrix core skill missing");
            if(insert)try(var r=s.getGeneratedKeys()){if(!r.next())throw new SQLException("Missing matrix skill key");skill.setId(r.getLong(1));}
        }
    }
    public void record(Connection c,String request,int character,String action,int before,int after)throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO heroic_matrix_requests(request_id,character_id,action,points_before,points_after) VALUES(?,?,?,?,?)")){
            s.setString(1,request);s.setInt(2,character);s.setString(3,action);s.setInt(4,before);s.setInt(5,after);s.executeUpdate();
        }
    }
}
