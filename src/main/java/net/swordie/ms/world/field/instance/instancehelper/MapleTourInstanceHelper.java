package net.swordie.ms.world.field.instance.instancehelper;

import net.swordie.ms.client.character.*;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.instance.Instance;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/** The six shipped Krakian maps. Only trusted mob deaths open each next-stage portal. */
public final class MapleTourInstanceHelper extends InstanceHelper {
    private static final int[] FIELDS={867150000,867150015,867150030,867150045,867150060,867150075};
    private final int owner;private final UUID run;
    private final Map<Integer,Set<Integer>> alive=new ConcurrentHashMap<>();
    private final Set<Integer> cleared=ConcurrentHashMap.newKeySet();
    private volatile int stage=1;
    public MapleTourInstanceHelper(int owner,UUID run){this.owner=owner;this.run=Objects.requireNonNull(run);}
    public static boolean isField(int field){return Arrays.stream(FIELDS).anyMatch(id->id==field);}
    @Override public boolean usesField(int field){return isField(field);}
    @Override public boolean canRespawnMobs(Field field){return false;}
    @Override public void setup(Instance instance){super.setup(instance);}
    @Override public void onMobSpawn(Field field,Mob mob){
        if(isField(field.getId()))alive.computeIfAbsent(field.getId(),id->ConcurrentHashMap.newKeySet()).add(mob.getObjectId());
    }
    @Override public void onMobDeath(Field field,Mob mob){
        var remaining=alive.get(field.getId());
        if(remaining!=null && remaining.remove(mob.getObjectId()) && remaining.isEmpty() && cleared.add(field.getId())) {
            // The final portal remains the authority for the coin and wages; this only announces the cleared stage.
            field.broadcastPacket(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("monsterPark/clear",0)));
        }
    }
    public boolean provesStage(Char chr,UUID requestedRun,int requestedStage){
        return chr!=null && chr.getId()==owner && run.equals(requestedRun) && requestedStage==stage && stage<=6
                && chr.getField()!=null && chr.getField().getId()==FIELDS[stage-1] && alive.containsKey(FIELDS[stage-1]) && alive.get(FIELDS[stage-1]).isEmpty();
    }
    public synchronized void next(Char chr){
        if(!provesStage(chr,run,stage)){chr.chatMessage("Defeat every monster in this stage first.");chr.dispose();return;}
        if(!MapleTour.recordStage(chr,run,stage)){chr.chatMessage("This Maple Tour clear could not be recorded. Please try again.");chr.dispose();return;}
        if(stage<6){chr.warp(FIELDS[stage++],0);return;}
        boolean awarded=MapleTour.complete(chr,run);
        if(CharacterMutation.isQuarantined(chr))return;
        chr.chatMessage(awarded?"Maple Tour cleared. You received one coin; Lulu Spinel is holding your wages."
                :"Maple Tour cleared. Your coin and wages are saved; make Etc inventory space and speak to Lulu Spinel.");
        stage=7;getInstance().removeCharNoReentrance(chr);
    }
    @Override public void onChrRemoved(Char chr){if(chr.getId()==owner)MapleTour.abandon(chr,run);}
    @Override public void onChrDeath(Char chr){if(chr.getId()==owner)getInstance().removeCharNoReentrance(chr);}
}
