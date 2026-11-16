package net.swordie.orm.dao;

import java.sql.*;
import java.util.*;

/** Caller holds the account/world transaction scope while changing counters. */
public final class PowerCrystalSaleDao {
    public record Weekly(int slot,long value){}
    public record State(int worldSold,List<Weekly> weeklies){public State{weeklies=List.copyOf(weeklies);}}
    public State read(Connection c,int user,int world,int character,String week)throws SQLException{
        int sold=0;var values=new ArrayList<Weekly>();
        try(var s=c.prepareStatement("SELECT sold FROM heroic_crystal_world WHERE user_id=? AND world_id=? AND week_key=?")){
            s.setInt(1,user);s.setInt(2,world);s.setString(3,week);try(var r=s.executeQuery()){if(r.next())sold=r.getInt(1);}
        }
        try(var s=c.prepareStatement("SELECT slot_no,full_value FROM heroic_crystal_weeklies WHERE character_id=? AND week_key=? ORDER BY full_value,slot_no")){
            s.setInt(1,character);s.setString(2,week);try(var r=s.executeQuery()){while(r.next())values.add(new Weekly(r.getInt(1),r.getLong(2)));}
        }
        return new State(sold,values);
    }
    public boolean sold(Connection c,long item)throws SQLException{
        try(var s=c.prepareStatement("SELECT item_id FROM heroic_crystal_sales WHERE item_id=?")){s.setLong(1,item);try(var r=s.executeQuery()){return r.next();}}
    }
    public void record(Connection c,int user,int world,int character,String week,String kind,long item,long value,long paid,boolean replacement,State state)throws SQLException{
        if(!replacement)try(var s=c.prepareStatement("INSERT INTO heroic_crystal_world(user_id,world_id,week_key,sold) VALUES(?,?,?,1) ON DUPLICATE KEY UPDATE sold=sold+1")){
            s.setInt(1,user);s.setInt(2,world);s.setString(3,week);s.executeUpdate();
        }
        if(kind.equals("WEEKLY")){
            int slot=replacement?state.weeklies().getFirst().slot():state.weeklies().size()+1;
            try(var s=c.prepareStatement("INSERT INTO heroic_crystal_weeklies(character_id,week_key,slot_no,full_value,item_id) VALUES(?,?,?,?,?) ON DUPLICATE KEY UPDATE full_value=VALUES(full_value),item_id=VALUES(item_id)")){
                s.setInt(1,character);s.setString(2,week);s.setInt(3,slot);s.setLong(4,value);s.setLong(5,item);s.executeUpdate();
            }
        }
        try(var s=c.prepareStatement("INSERT INTO heroic_crystal_sales(item_id,user_id,world_id,character_id,week_key,kind,full_value,paid,replacement) VALUES(?,?,?,?,?,?,?,?,?)")){
            s.setLong(1,item);s.setInt(2,user);s.setInt(3,world);s.setInt(4,character);s.setString(5,week);s.setString(6,kind);s.setLong(7,value);s.setLong(8,paid);s.setBoolean(9,replacement);s.executeUpdate();
        }
    }
}
