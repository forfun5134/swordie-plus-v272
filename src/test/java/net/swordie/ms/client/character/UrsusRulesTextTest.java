package net.swordie.ms.client.character;

import org.junit.Test;
import java.nio.file.*;
import static org.junit.Assert.*;

public class UrsusRulesTextTest {
    @Test public void rejectedPaymentNeverSaysItWasPaid(){
        String pending=UrsusRewards.message(UrsusRewards.Result.PENDING_CAPACITY);
        assertTrue(pending.contains("not been paid"));assertTrue(pending.contains("Jawad"));
        assertFalse(UrsusRewards.message(UrsusRewards.Result.RETRY).contains("has been paid"));
        assertTrue(UrsusRewards.message(UrsusRewards.Result.PAID).contains("has been paid"));
    }
    @Test public void entryAndGoldenTimeExplanationsComeFromTheSharedRules()throws Exception{
        var entry=Files.readString(Path.of("scripts/npc/urusEnter.py"));assertFalse(entry.contains("#e-Clears#n"));assertTrue(entry.contains("entries per character per day"));
        for(String script:new String[]{"urusEnter.py","9076135.py"}){
            var text=Files.readString(Path.of("scripts/npc",script));assertTrue(text.contains("goldenTimeDescription"));assertFalse(text.contains("PM UTC"));
        }
        assertTrue(Files.readString(Path.of("scripts/npc/urusReward.py")).contains("claimPending"));
    }
}
