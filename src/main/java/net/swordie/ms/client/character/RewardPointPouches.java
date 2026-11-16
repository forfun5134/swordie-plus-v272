package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

/** Owner-approved equal defaults; weights are configurable, not represented as official probabilities. */
public final class RewardPointPouches {
    public record Outcome(int amount,int weight){}
    public static final class Distribution {
        private final List<Outcome> outcomes;private final int total,maximum;
        public Distribution(List<Outcome> outcomes){
            if(outcomes.isEmpty())throw new IllegalArgumentException("Empty RP distribution");
            this.outcomes=List.copyOf(outcomes);int sum=0,max=0;Set<Integer> values=new HashSet<>();
            for(var o:outcomes){
                if(o.amount()<=0 || o.amount()>5000 || o.weight()<=0 || !values.add(o.amount()))throw new IllegalArgumentException("Invalid RP outcome");
                sum=Math.addExact(sum,o.weight());max=Math.max(max,o.amount());
            }total=sum;maximum=max;
        }
        public int totalWeight(){return total;}
        public int maximum(){return maximum;}
        public int pick(int ticket){
            if(ticket<0 || ticket>=total)throw new IllegalArgumentException("RP ticket outside distribution");
            for(var o:outcomes){if(ticket<o.weight())return o.amount();ticket-=o.weight();}
            throw new AssertionError("Invalid RP distribution");
        }
        public int roll(){return pick(ThreadLocalRandom.current().nextInt(total));}
    }
    private static final Supplier<Map<Integer,Distribution>> TABLE=DataTable.cached("heroic-rp-pouches",table->{
        Map<Integer,List<Outcome>> rows=new LinkedHashMap<>();
        for(var r:table.rows()){
            int id=r.i("item_id"),amount=r.i("amount");
            boolean valid=switch(id){
                case 2434933 -> Set.of(5,8,10,12,15).contains(amount);
                case 2434934 -> amount>=20 && amount<=45 && amount%5==0;
                case 2434935 -> amount>=40 && amount<=60 && amount%5==0;
                case 2434936 -> amount>=110 && amount<=200 && amount%10==0;
                default -> false;
            };
            if(!valid || r.str("source_ref").isBlank())throw new IllegalArgumentException("Unknown RP pouch outcome");
            rows.computeIfAbsent(id,k->new ArrayList<>()).add(new Outcome(amount,r.i("weight")));
        }
        Map<Integer,Distribution> out=new HashMap<>();rows.forEach((id,values)->out.put(id,new Distribution(values)));return Map.copyOf(out);
    });
    private RewardPointPouches(){}
    public static Distribution distribution(int item){return TABLE.get().get(item);}
}
