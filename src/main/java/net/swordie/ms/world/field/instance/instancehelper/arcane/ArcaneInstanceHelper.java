package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.ArcaneRewards;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** One server-generated completion identity for the lifetime of each Arcane run. */
public class ArcaneInstanceHelper extends InstanceHelper {
    private final UUID completionId=UUID.randomUUID();
    private final Map<Integer,Long> completedAt=new ConcurrentHashMap<>();
    protected void recordArcaneClear(Char chr,int content){
        long clearedAt=completedAt.computeIfAbsent(chr.getId(),ignored->ResetClock.millis());
        recordArcaneClear(chr,content,clearedAt,0);
    }
    private void recordArcaneClear(Char chr,int content,long clearedAt,int retry){
        if(!ArcaneRewards.heroic(chr) || ArcaneRewards.recordCompletion(chr,content,completionId,clearedAt))return;
        // A brief database outage must not turn a successful fight into a client-supplied clear flag.
        if(retry<12)EventManager.addEvent(()->recordArcaneClear(chr,content,clearedAt,retry+1),5000);
        else org.apache.logging.log4j.LogManager.getLogger().error("Arcane completion could not be saved: run={}, character={}, content={}",completionId,chr.getId(),content);
    }
}
