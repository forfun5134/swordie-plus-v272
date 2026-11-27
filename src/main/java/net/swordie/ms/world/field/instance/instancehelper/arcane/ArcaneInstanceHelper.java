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
    /** The map the game's exit button leads to, 0 when it has none. */
    protected int exitField(){return 0;}
    /**
     * The field UI's exit button (SPECIAL_GAME_EXIT; the client sends its field type, not the map): out to the
     * game's exit map, no clear.
     * @return whether the character was sent out
     */
    public boolean leave(Char chr){
        var instance=getInstance();
        if(instance==null||exitField()<=0)return false;
        instance.removeChar(chr,exitField(),0,true,false);
        return true;
    }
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
