package net.swordie.ms.world.field.instance.instancehelper.arcane;

import net.swordie.ms.client.character.ArcaneRewards;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** One server-generated completion identity for the lifetime of each Arcane run. */
public class ArcaneInstanceHelper extends InstanceHelper {
    private static final Logger log=LogManager.getLogger();
    private static final int SAVE_RETRIES=12;
    private static final long SAVE_RETRY_DELAY_MS=5000;
    private final UUID completionId=UUID.randomUUID();
    private final Map<Integer,Long> completedAt=new ConcurrentHashMap<>();
    /** @return whether the clear is still unsaved and a retry is scheduled */
    protected boolean recordArcaneClear(Char chr,int content){
        long clearedAt=completedAt.computeIfAbsent(chr.getId(),ignored->ResetClock.millis());
        return recordArcaneClear(chr,content,clearedAt,0);
    }
    private boolean recordArcaneClear(Char chr,int content,long clearedAt,int retry){
        if(!ArcaneRewards.heroic(chr))return false;
        var result=ArcaneRewards.recordCompletion(chr,content,completionId,clearedAt);
        if(result==ArcaneRewards.Result.INELIGIBLE)log.info("Arcane clear not counted, the character can't clear this content now: run={}, character={}, content={}",completionId,chr.getId(),content);
        if(result!=ArcaneRewards.Result.RETRY)return false;
        // A brief database outage must not turn a successful fight into a client-supplied clear flag.
        if(retry<SAVE_RETRIES){EventManager.addEvent(()->recordArcaneClear(chr,content,clearedAt,retry+1),SAVE_RETRY_DELAY_MS);return true;}
        log.error("Arcane completion could not be saved: run={}, character={}, content={}",completionId,chr.getId(),content);
        return false;
    }
}
