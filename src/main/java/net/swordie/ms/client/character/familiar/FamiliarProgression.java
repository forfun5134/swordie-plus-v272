package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.orm.connection.HikariCPDataSource;
import net.swordie.orm.dao.FamiliarProgressionDao;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.IntSupplier;
import static net.swordie.ms.client.character.EconomicTransaction.update;

/** Transactional progression for the explicitly selected Heroic familiar profile. */
public final class FamiliarProgression {
    public enum Result { SUCCESS, FAILED, INELIGIBLE, RETRY }
    private static final FamiliarProgressionDao DAO=new FamiliarProgressionDao();
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    private FamiliarProgression() {}
    private static boolean eligible(Char chr){return FamiliarPolicy.officialLike(chr) && chr.getAccount()!=null && chr.getUserId()>0;}
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
    private static final class Rejected extends RuntimeException {}
    public static boolean handles(Char chr,int quest){return FamiliarPolicy.officialLike(chr) && (quest==64997 || quest==65456 || quest==64996);}
    public static Result claimSlot(Char chr,int quest){return claimSlot(chr,quest,TX);}
    static Result claimSlot(Char chr,int quest,EconomicTransaction tx) {
        if(!eligible(chr) || !handles(chr,quest) || chr.getLevel()<13)return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);
            var completed=new Quest(quest,QuestStatus.Completed);
            completed.setCompletedTime(FileTime.fromEpochMillis(ResetClock.millis()));
            if(quest==65456)completed.setProperty("famimax",1);
            int[] slots={0};
            var result=tx.execute("familiar:"+chr.getId(),UUID.randomUUID().toString(),c->{
                var state=DAO.lock(c,chr);slots[0]=state.slots();
                int badges=FamiliarPolicy.completedBadges(chr);
                if(quest==64997 && (chr.getJob()==12006 || chr.getJob()==12200))throw new Rejected();
                if(quest!=64997 && state.slots()<2 && !chr.getQuestManager().hasQuestCompleted(64997))throw new Rejected();
                if(quest==65456 && state.slots()<2 && badges<1 || quest==64996 && state.slots()<3 && (badges<10 || state.slots()<2))throw new Rejected();
                slots[0]=Math.max(slots[0],quest==64996?3:quest==65456?2:1);
                new net.swordie.orm.dao.BeginnerRewardClaimDao().completeQuest(c,chr.getQuestManager().getId(),completed);
                update(c,"UPDATE heroic_familiar_progression SET unlocked_slots=? WHERE character_id=?",slots[0],chr.getId());
            });
            if(result==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(result!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            completed.setLastSavedHash();chr.getQuestManager().getQuests().put(quest,completed);
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(completed)));projectSlots(chr,slots[0]);FamiliarPolicy.projectBadgeEligibility(chr);return Result.SUCCESS;
        }catch(Rejected e){return Result.INELIGIBLE;}finally{CharacterMutation.LOCK.unlock();}
    }
    public static void onLogin(Char chr) {
        if(!eligible(chr))return;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);FamiliarProgressionDao.State[] state={null};
            var outcome=TX.execute("familiar:"+chr.getId(),UUID.randomUUID().toString(),c->state[0]=DAO.lock(c,chr));
            if(outcome!=EconomicTransaction.Outcome.COMMITTED){quarantine(chr);throw new IllegalStateException("Familiar progression could not be loaded");}
            projectFailures(chr,state[0].rare(),state[0].epic());projectSlots(chr,state[0].slots());FamiliarPolicy.projectBadgeEligibility(chr);
        }finally{CharacterMutation.LOCK.unlock();}
    }
    private static void projectSlots(Char chr,int slots) {
        if(slots<2)return;
        for(int quest:slots>=3?new int[]{64997,65456,64996}:new int[]{64997,65456}) {
            var q=chr.getQuestManager().getOrCreateQuestById(quest);q.setStatus(QuestStatus.Completed);
            chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
            if(quest==QuestConstants.FAMILIAR_SLOT1) {
                // the second slot opens on this record, which a completed quest's message doesn't carry
                q.setProperty("famimax",1);
                chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
            }
        }
    }
    public static Result register(Char chr,int slot,int itemId,int quantity,int tick){return register(chr,slot,itemId,quantity,tick,TX);}
    static Result register(Char chr,int slot,int itemId,int quantity,int tick,EconomicTransaction tx) {
        if(!eligible(chr) || slot<=0 || quantity<=0 || !ItemConstants.isFamiliar(itemId))return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);var inv=chr.getConsumeInventory();var item=inv.getItemBySlot(slot);
            var fcm=chr.getFamiliarCodexManager();var info=ItemData.getItemInfoByID(itemId);
            if(item==null || item.getItemId()!=itemId || item.getQuantity()<quantity || item.getId()<=0 || !item.isNotInBag()
                    || !item.getDateExpire().isMaxTime() && item.getDateExpire().toMillis()<=ResetClock.millis()
                    || quantity>fcm.getFamiliarSlots()-fcm.getFamiliars().size() || info==null)return Result.INELIGIBLE;
            int template=info.getFamiliarId();
            if(ItemConstants.isFauxmiliarCard(itemId))template=itemId==ItemConstants.SUSPICIOUS_FAUXMILIAR_FAMILIAR?9963000:9963001;
            if(template<=0 || info.getGrade()<0 || info.getGrade()>4 && info.getGrade()!=100 && info.getGrade()!=101)return Result.INELIGIBLE;
            var added=new ArrayList<Familiar>();
            for(int i=0;i<quantity;i++){var f=new Familiar(template,"",chr,info.getGrade());if(f.getId()<=0)return Result.RETRY;added.add(f);}
            var outcome=tx.execute("familiar:"+chr.getId(),"register:"+item.getId()+":"+Integer.toUnsignedString(tick),c->{
                DAO.lock(c,chr);
                try(var s=c.prepareStatement("SELECT id FROM characters WHERE id=? AND consumeinventory=? FOR UPDATE")) {
                    s.setInt(1,chr.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new java.sql.SQLException("Familiar card inventory owner mismatch");}
                }
                if(!item.isInit())try(var s=c.prepareStatement("SELECT id FROM items WHERE id=? AND inventoryid=? FOR UPDATE")) {
                    s.setLong(1,item.getId());s.setLong(2,inv.getId());try(var r=s.executeQuery()){if(!r.next())throw new java.sql.SQLException("Missing familiar card");}
                }
                var q=new net.swordie.orm.dao.ItemDao().snapshotForTransaction(item);
                if(!q.isClean() && update(c,q.getQuery(),q.getArgs())!=1)throw new java.sql.SQLException("Card snapshot failed");
                int changed=item.getQuantity()==quantity?update(c,"DELETE FROM items WHERE id=? AND inventoryid=? AND quantity=?",item.getId(),inv.getId(),item.getQuantity())
                        :update(c,"UPDATE items SET quantity=quantity-? WHERE id=? AND inventoryid=? AND quantity=?",quantity,item.getId(),inv.getId(),item.getQuantity());
                if(changed!=1)throw new java.sql.SQLException("Familiar card count changed");
                for(var f:added){DAO.write(c,chr,f,f);update(c,"INSERT IGNORE INTO collectedfamiliars(charid,familiarId) VALUES(?,?)",chr.getId(),f.getFamiliarID());}
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome==EconomicTransaction.Outcome.ALREADY_COMMITTED)return Result.INELIGIBLE;
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try {
                item.setQuantity(item.getQuantity()-quantity);item.setInit(false);item.setForceSaveNextFlush(false);item.setLastSavedHash();
                if(item.getQuantity()==0) {
                    inv.getItems().remove(item);chr.write(WvsContext.inventoryOperation(true,false,InventoryOperation.Remove,(short)slot,(byte)-1,0,item));item.setInventory(null);
                } else item.updateToChar(chr);
                for(var f:added){f.setInit(false);f.setLastSavedHash();chr.addFamiliar(f);}
                chr.write(UserLocal.familiarAddResult(added));chr.write(UserLocal.familiarBadgeAddResult(chr));FamiliarPolicy.projectBadgeEligibility(chr);return Result.SUCCESS;
            }catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }finally{CharacterMutation.LOCK.unlock();}
    }
    public static Result rank(Char chr,long id){return rank(chr,id,()->ThreadLocalRandom.current().nextInt(100),TX);}
    static Result rank(Char chr,long id,IntSupplier random,EconomicTransaction tx) {
        if(!eligible(chr))return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);var original=owned(chr,id);
            if(original==null || !original.canGradeUp())return Result.INELIGIBLE;
            var settings=ServerFeatures.forCharacter(chr);
            var changed=copy(original);boolean[] success={false};int[] failures=new int[2];
            var outcome=tx.execute("familiar:"+chr.getId(),UUID.randomUUID().toString(),c->{
                var state=DAO.lock(c,chr);failures[0]=state.rare();failures[1]=state.epic();
                int grade=original.getGrade(),pity=grade==1?state.rare():grade==2?state.epic():0;
                int threshold=grade==1?5:grade==2?14:0,chance=grade==0?100:grade==1?80:40;
                success[0]=grade==0 || pity>=threshold || random.getAsInt()<chance;
                if(success[0]) {
                    changed.incGrade();changed.resetLevel();changed.resetLvExp();changed.resetGradeExp();
                    changed.setAttack(0);changed.setDefense(0);
                    // Potential weighting keeps the existing independent policy. Do not touch live buffs while preparing.
                    changed.setChr(null);changed.rollPotentialLines(settings);changed.setChr(chr);
                } else changed.setGradeExp(original.getReqGradeExp()/2);
                if(grade>0)failures[grade-1]=success[0]?0:Math.min(threshold,pity+1);
                DAO.write(c,chr,original,changed);
                update(c,"UPDATE heroic_familiar_progression SET rare_failures=?,epic_failures=? WHERE character_id=?",failures[0],failures[1],chr.getId());
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try {
                if(success[0])original.removeCurFamiliarBuffs();publish(original,changed);
                projectFailures(chr,failures[0],failures[1]);chr.write(UserLocal.familiarAddResult(original,FamiliarModifiedMask.All.getVal()));
                if(success[0] && chr.getFamiliarCodexManager().hasGaugeSession() && !FamiliarGauge.pulse(chr))return Result.RETRY;
                return success[0]?Result.SUCCESS:Result.FAILED;
            } catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        } finally {CharacterMutation.LOCK.unlock();}
    }
    public static Result fuse(Char chr,long id,long[] donorIds){return fuse(chr,id,donorIds,TX);}
    static Result fuse(Char chr,long id,long[] donorIds,EconomicTransaction tx) {
        if(!eligible(chr) || donorIds==null || donorIds.length==0 || donorIds.length>100)return Result.INELIGIBLE;
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.requireMutable(chr);var target=owned(chr,id);
            if(target==null || target.getGrade()>=3 || target.getGradeExp()>=target.getReqGradeExp())return Result.INELIGIBLE;
            var selected=new HashSet<Long>();var donors=new ArrayList<Familiar>();int points=0;
            for(long donorId:donorIds) {
                var donor=owned(chr,donorId);
                if(donor==null || donor==target || donor.isLocked() || !selected.add(donorId)
                        || donor.getFamiliarID()!=target.getFamiliarID() && donor.getFamiliarID()!=9963000 && donor.getFamiliarID()!=9963001
                        || Arrays.stream(chr.getFamiliarCodexManager().getActiveFamiliars()).anyMatch(active->active==donorId))return Result.INELIGIBLE;
                donors.add(donor);points=Math.addExact(points,donor.getGrade()==100?15:donor.getGrade()==101?30:donor.getFusionValue());
            }
            var changed=copy(target);changed.setGradeExp(Math.min(target.getReqGradeExp(),target.getGradeExp()+points));
            var outcome=tx.execute("familiar:"+chr.getId(),UUID.randomUUID().toString(),c->{
                DAO.lock(c,chr);for(var donor:donors)DAO.delete(c,chr,donor);DAO.write(c,chr,target,changed);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try {
                chr.getFamiliarCodexManager().getFamiliars().removeAll(donors);publish(target,changed);
                chr.write(UserLocal.familiarRemoveResult(donors));chr.write(UserLocal.familiarAddResult(target,FamiliarModifiedMask.GradeExp.getVal()));return Result.SUCCESS;
            } catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        } finally {CharacterMutation.LOCK.unlock();}
    }
    private static Familiar owned(Char chr,long id) {
        if(id<=0 || id>Integer.MAX_VALUE)return null;
        var f=chr.getFamiliarByID((int)id);return f!=null && f.getChr()==chr?f:null;
    }
    static Familiar copy(Familiar f) {
        var result=new Familiar();result.setId(f.getId());result.setChr(f.getChr());result.setFamiliarID(f.getFamiliarID());
        result.setName(f.getName());result.setLocked(f.isLocked());result.setGrade(f.getGrade());result.setCapLevel(f.getCapLevel());result.setLevel(f.getLevel());
        result.setLvExp(f.getLvExp());result.setGradeExp(f.getGradeExp());result.setAttack(f.getAttack());result.setDefense(f.getDefense());result.setOptions(f.getOptions().clone());
        result.setInit(f.isInit());result.setHeroicRevision(f.getHeroicRevision());return result;
    }
    private static void publish(Familiar original,Familiar changed) {
        original.setGrade(changed.getGrade());original.setCapLevel(changed.getCapLevel());original.setLevel(changed.getLevel());
        original.setLvExp(changed.getLvExp());original.setGradeExp(changed.getGradeExp());original.setAttack(changed.getAttack());original.setDefense(changed.getDefense());
        original.setOptions(changed.getOptions().clone());original.setHeroicRevision(changed.getHeroicRevision());original.setInit(false);original.setLastSavedHash();
    }
    private static void projectFailures(Char chr,int rare,int epic) {
        var q=chr.getQuestManager().getOrCreateQuestById(61658);q.setProperty("Rare",rare);q.setProperty("Epic",epic);
        chr.write(WvsContext.message(MessagePacket.questRecordExMessage(q)));
    }
}
