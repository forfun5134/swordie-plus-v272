package net.swordie.orm.dao;

import java.sql.*;

/** Uses the caller's transaction. No account cooldowns are read or migrated. */
public final class CharacterBossClearDao {
    public long blockedUntil(Connection c,int character,String group)throws SQLException{
        try(var s=c.prepareStatement("SELECT MAX(until_time) FROM (SELECT reset_at until_time FROM heroic_boss_clears WHERE character_id=? AND reset_group=? UNION ALL SELECT entry_until FROM heroic_boss_entries WHERE character_id=? AND reset_group=?) limits")){
            s.setInt(1,character);s.setString(2,group);s.setInt(3,character);s.setString(4,group);
            try(var r=s.executeQuery()){return r.next()?r.getLong(1):0;}
        }
    }
    public boolean record(Connection c,int character,String group,String period,long reset)throws SQLException{
        try(var s=c.prepareStatement("INSERT IGNORE INTO heroic_boss_clears(character_id,reset_group,period_key,reset_at) VALUES(?,?,?,?)")){
            s.setInt(1,character);s.setString(2,group);s.setString(3,period);s.setLong(4,reset);return s.executeUpdate()==1;
        }
    }
    public void entry(Connection c,int character,String group,long until)throws SQLException{
        try(var s=c.prepareStatement("INSERT INTO heroic_boss_entries(character_id,reset_group,entry_until) VALUES(?,?,?) ON DUPLICATE KEY UPDATE entry_until=GREATEST(entry_until,VALUES(entry_until))")){
            s.setInt(1,character);s.setString(2,group);s.setLong(3,until);s.executeUpdate();
        }
    }
    public void reset(Connection c,int character)throws SQLException{
        for(String table:new String[]{"heroic_boss_clears","heroic_boss_entries"})try(var s=c.prepareStatement("DELETE FROM "+table+" WHERE character_id=?")){s.setInt(1,character);s.executeUpdate();}
    }
}
