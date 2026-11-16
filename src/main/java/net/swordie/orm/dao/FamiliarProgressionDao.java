package net.swordie.orm.dao;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.familiar.FamiliarPolicy;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.util.ResetClock;
import java.sql.*;
import java.util.Arrays;
import java.util.stream.Collectors;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Uses the caller's economic transaction. Ordinary saves compare the same familiar revision. */
public final class FamiliarProgressionDao {
    public record State(int rare,int epic,int slots,int gauge,String day,long started,int rate,long seen,long used) {}
    public State lock(Connection c,Char chr)throws SQLException {
        try(var s=c.prepareStatement("SELECT ch.id FROM characters ch JOIN accounts a ON a.id=ch.accid WHERE ch.id=? AND ch.userid=? AND a.userid=ch.userid AND a.id=? AND a.worldid=? AND ch.questmanager=? FOR UPDATE")) {
            s.setInt(1,chr.getId());s.setInt(2,chr.getUserId());s.setInt(3,chr.getAccount().getId());s.setInt(4,chr.getAccount().getWorldId());s.setLong(5,chr.getQuestManager().getId());
            try(var r=s.executeQuery()){if(!r.next())throw new SQLException("Familiar owner mismatch");}
        }
        update(c,"INSERT INTO heroic_familiar_progression(character_id,unlocked_slots,gauge_day) VALUES(?,?,?) ON DUPLICATE KEY UPDATE unlocked_slots=GREATEST(unlocked_slots,VALUES(unlocked_slots))",
                chr.getId(),FamiliarPolicy.summonSlots(chr),ResetClock.today().toString());
        try(var s=c.prepareStatement("SELECT * FROM heroic_familiar_progression WHERE character_id=? FOR UPDATE")) {
            s.setInt(1,chr.getId());try(var r=s.executeQuery()) {
                if(!r.next())throw new SQLException("Missing familiar progression");
                return new State(r.getInt("rare_failures"),r.getInt("epic_failures"),r.getInt("unlocked_slots"),r.getInt("summon_gauge"),r.getString("gauge_day"),r.getLong("gauge_started_at"),r.getInt("gauge_rate"),r.getLong("gauge_seen_at"),r.getLong("gauge_used_units"));
            }
        }
    }
    public void write(Connection c,Char chr,Familiar before,Familiar after)throws SQLException {
        String options=Arrays.stream(after.getOptions()).mapToObj(String::valueOf).collect(Collectors.joining(","));
        long revision=Math.addExact(before.getHeroicRevision(),1);
        if(before.isInit()) {
            if(update(c,"INSERT INTO familiars(id,charid,familiarid,name,locked,level,levelcap,lvexp,grade,gradeexp,attack,defense,options,heroic_revision) VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                    after.getId(),chr.getId(),after.getFamiliarID(),after.getName(),after.isLocked(),after.getLevel(),after.getCapLevel(),after.getLvExp(),after.getGrade(),after.getGradeExp(),after.getAttack(),after.getDefense(),options,revision)!=1)throw new SQLException("Familiar insertion failed");
        } else if(update(c,"UPDATE familiars SET familiarid=?,name=?,locked=?,level=?,levelcap=?,lvexp=?,grade=?,gradeexp=?,attack=?,defense=?,options=?,heroic_revision=? WHERE id=? AND charid=? AND heroic_revision=?",
                after.getFamiliarID(),after.getName(),after.isLocked(),after.getLevel(),after.getCapLevel(),after.getLvExp(),after.getGrade(),after.getGradeExp(),after.getAttack(),after.getDefense(),options,revision,before.getId(),chr.getId(),before.getHeroicRevision())!=1)
            throw new SQLException("Familiar changed since this session loaded it");
        after.setHeroicRevision(revision);
    }
    public void delete(Connection c,Char chr,Familiar donor)throws SQLException {
        if(!donor.isInit() && update(c,"DELETE FROM familiars WHERE id=? AND charid=? AND heroic_revision=?",donor.getId(),chr.getId(),donor.getHeroicRevision())!=1)
            throw new SQLException("Fusion donor changed or is missing");
    }
}
