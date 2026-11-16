package net.swordie.orm.dao;

import java.sql.*;

/** Authoritative per-character rental/cooldown, including a recoverable free-travel reservation. */
public final class WorldMapTravelDao {
    public record State(long rentalUntil,long nextFreeAt,int fromField,int toField,long pendingFreeAt) {}
    public State read(Connection c,int characterId) throws SQLException {
        try(var s=c.prepareStatement("SELECT rental_until,next_free_at,from_field,to_field,pending_free_at FROM heroic_world_map_travel WHERE character_id=?")) {
            s.setInt(1,characterId);
            try(var r=s.executeQuery()) {
                return r.next()?new State(r.getLong(1),r.getLong(2),r.getInt(3),r.getInt(4),r.getLong(5)):new State(0,0,0,0,0);
            }
        }
    }
    public void save(Connection c,int characterId,State state) throws SQLException {
        try(var s=c.prepareStatement("INSERT INTO heroic_world_map_travel(character_id,rental_until,next_free_at,from_field,to_field,pending_free_at) VALUES(?,?,?,?,?,?) ON DUPLICATE KEY UPDATE rental_until=?,next_free_at=?,from_field=?,to_field=?,pending_free_at=?")) {
            s.setInt(1,characterId);
            for(int offset:new int[]{2,7}) {
                s.setLong(offset,state.rentalUntil());s.setLong(offset+1,state.nextFreeAt());
                s.setInt(offset+2,state.fromField());s.setInt(offset+3,state.toField());s.setLong(offset+4,state.pendingFreeAt());
            }
            s.executeUpdate();
        }
    }
}
