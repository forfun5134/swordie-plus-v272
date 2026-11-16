package net.swordie.ms.handlers;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.connection.InPacket;
import java.util.LinkedHashSet;

/**
 * Heroic boss Reward Point claims from the Boss Reward Points window (v271 14180BE5B). The window sends them as
 * MAPLE_PLANNER_MODIFIED request {@link #CLAIM}, which {@link net.swordie.ms.handlers.user.MaplePlannerHandler} hands
 * over here: int count, count character quest IDs.
 */
public final class RewardPointHandler {
    private RewardPointHandler(){}
    /** The MAPLE_PLANNER_MODIFIED request type of a Boss Reward Points claim. */
    public static final int CLAIM=7;

    /** A whole request: int action (only {@link #CLAIM} is handled), then the claim. */
    public static void handlePlanner(Char chr,InPacket packet){
        if(packet.getUnreadAmount()<4 || packet.decodeInt()!=CLAIM)return;
        claim(chr,packet);
    }

    /** The claim after its request type: int count, count character quest IDs. Heroic worlds only. */
    public static void claim(Char chr,InPacket packet){
        if(!RewardPointWallet.heroic(chr) || packet.getUnreadAmount()<4)return;
        int count=packet.decodeInt();
        if(count<1 || count>RewardPointWallet.sources().size() || packet.getUnreadAmount()!=count*4)return;
        var quests=new LinkedHashSet<Integer>();
        for(int i=0;i<count;i++){
            int quest=packet.decodeInt();
            if(!RewardPointWallet.handles(chr,quest) || !quests.add(quest))return;
        }
        // Each selection has its own durable receipt; stop at the holding limit without consuming later proofs.
        for(int quest:quests){
            var result=RewardPointWallet.claimQuest(chr,quest);
            if(result==RewardPointWallet.Result.CAP_REACHED || result==RewardPointWallet.Result.RETRY)break;
        }
        RewardPointWallet.sync(chr);
    }
}
