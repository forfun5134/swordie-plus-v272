package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.util.*;
import net.swordie.orm.connection.HikariCPDataSource;
import java.util.*;
import java.util.function.Supplier;

/** Finite-life pets keep their doll when life ends; custom permanent pets have no death time. */
public final class HeroicPetLife {
    public enum Result { REVIVED,INELIGIBLE,NO_WATER,RETRY }
    private static final EconomicTransaction TX=new EconomicTransaction(HikariCPDataSource::getConnection);
    public static final int WATER_OF_LIFE=5689000;
    private static final long MAX_LIFE_DAYS=365;
    private static final long DAY_MILLIS=86400000L;
    /** Waters of life by item id: {days of life added, the pet lifeWaterType it serves}. */
    private static final Supplier<Map<Integer,int[]>> WATERS=DataTable.cached("heroic-pet-waters",t->{
        Map<Integer,int[]> waters=new HashMap<>();
        for(var row:t.rows())waters.put(row.i("item_id"),new int[]{row.i("life_days"),row.i("life_water_type")});
        return Map.copyOf(waters);
    });
    private HeroicPetLife(){}
    public static boolean canSummon(Char chr,PetItem pet){
        if(!RewardPointWallet.heroic(chr))return true;
        var death=pet.getDateDead();var expiry=pet.getDateExpire();
        return (death==null || death.isMaxTime() || death.toLong()==0 || death.toMillis()>ResetClock.millis())
                && (expiry==null || expiry.isMaxTime() || expiry.toMillis()>ResetClock.millis());
    }
    public static void expire(Char chr){
        if(!RewardPointWallet.heroic(chr))return;
        CharacterMutation.LOCK.lock();
        try{for(var item:chr.getCashInventory().getItems())if(item instanceof PetItem pet && !canSummon(chr,pet)){
            var active=chr.getPets().stream().filter(p->p.getItem()==pet).findFirst().orElse(null);
            if(active!=null){pet.deactivatePet(chr,active);chr.removePet(active);if(chr.getField()!=null)chr.getField().broadcastPacket(UserLocal.petActivateChange(active,false,(byte)0));}
            pet.setActiveState((byte)0);
        }}finally{CharacterMutation.LOCK.unlock();}
    }
    public static boolean isWater(int itemId){return WATERS.get().containsKey(itemId);}
    /** A water used in a Heroic world runs the water of life script (its item script has no file of its own). */
    public static boolean usesWaterScript(Char chr,int itemId){return RewardPointWallet.heroic(chr) && isWater(itemId);}
    /** Days of life the water adds, 0 for an item that isn't one. */
    public static int waterDays(int itemId){var water=WATERS.get().get(itemId);return water==null?0:water[0];}
    public static List<PetItem> candidates(Char chr){return candidates(chr,WATER_OF_LIFE);}
    public static List<PetItem> candidates(Char chr,int waterItemId){
        var water=WATERS.get().get(waterItemId);
        if(!RewardPointWallet.heroic(chr) || water==null)return List.of();
        return chr.getCashInventory().getItems().stream().filter(i->i instanceof PetItem).map(i->(PetItem)i).filter(p->eligible(chr,p,water)).toList();
    }
    private static boolean eligible(Char chr,PetItem pet,int[] water){
        var info=ItemData.getPetInfoByID(pet.getItemId());
        if(info==null)return false;
        // the ordinary water skips wonder pets (wonderGrade 6) even when their data names no special water
        boolean takesWater=water[1]==0?info.getLifeWaterType()==0 && info.getWonderGrade()!=6:info.getLifeWaterType()==water[1];
        return pet.getInventory()==chr.getCashInventory() && pet.isNotInBag() && pet.getQuantity()==1 && takesWater && !info.isNoRevive()
                && !info.isPermanent() && info.getLife()>0 && info.getLimitedLife()==0
                && pet.getDateDead()!=null && !pet.getDateDead().isMaxTime() && pet.getDateDead().toLong()!=0
                && Math.max(ResetClock.millis(),pet.getDateDead().toMillis())-ResetClock.millis()<=(MAX_LIFE_DAYS-water[0])*DAY_MILLIS
                && (pet.getDateExpire()==null || pet.getDateExpire().isMaxTime() || pet.getDateExpire().toMillis()>ResetClock.millis());
    }
    private static final class Rejected extends RuntimeException {final Result result;Rejected(Result r){result=r;}}
    public static Result revive(Char chr,long petId){return revive(chr,petId,WATER_OF_LIFE,TX);}
    public static Result revive(Char chr,long petId,int waterItemId){return revive(chr,petId,waterItemId,TX);}
    static Result revive(Char chr,long petId,EconomicTransaction transactions){return revive(chr,petId,WATER_OF_LIFE,transactions);}
    static Result revive(Char chr,long petId,int waterItemId,EconomicTransaction transactions){
        if(!RewardPointWallet.heroic(chr) || !isWater(waterItemId))return Result.INELIGIBLE;
        long days=waterDays(waterItemId);
        CharacterMutation.LOCK.lock();
        try{
            CharacterMutation.requireMutable(chr);HeroicCashInventory prepared=new HeroicCashInventory(chr);
            var outcome=transactions.execute("rp:"+chr.getUserId(),UUID.randomUUID().toString(),c->{
                RewardPointWallet.lockWallet(c,chr);
                var pet=candidates(chr,waterItemId).stream().filter(p->p.getId()==petId).findFirst().orElse(null);if(pet==null)throw new Rejected(Result.INELIGIBLE);
                var water=chr.getCashInventory().getItems().stream().filter(i->i.getItemId()==waterItemId && i.getInventory()==chr.getCashInventory() && i.isNotInBag() && i.getQuantity()>0
                        && i.getDateExpire()!=null && (i.getDateExpire().isMaxTime() || i.getDateExpire().toMillis()>ResetClock.millis())).findFirst().orElse(null);
                if(water==null)throw new Rejected(Result.NO_WATER);
                var revived=(PetItem)HeroicCashInventory.copy(pet);revived.setDateDead(FileTime.fromEpochMillis(Math.max(ResetClock.millis(),pet.getDateDead().toMillis())+days*DAY_MILLIS));prepared.changed.put(pet,revived);
                if(water.getQuantity()==1)prepared.removed.add(water);else{var remaining=HeroicCashInventory.copy(water);remaining.setQuantity(water.getQuantity()-1);prepared.changed.put(water,remaining);}
                prepared.write(c);
            });
            if(outcome==EconomicTransaction.Outcome.UNKNOWN){quarantine(chr);return Result.RETRY;}
            if(outcome!=EconomicTransaction.Outcome.COMMITTED)return Result.RETRY;
            try{prepared.publish();return Result.REVIVED;}catch(RuntimeException e){quarantine(chr);return Result.RETRY;}
        }catch(Rejected e){return e.result;}finally{CharacterMutation.LOCK.unlock();}
    }
    private static void quarantine(Char chr){CharacterMutation.quarantine(chr);if(chr.getClient()!=null)chr.getClient().close();}
}
