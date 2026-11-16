package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.*;

/** Owner-approved adjustable equal defaults. Item identities come from the v271 Heroic icon groups. */
public final class HeroicCollectionRewards {
    public record ItemReward(int item,int quantity){}
    public record Bundle(List<ItemReward> items,long mesos){public Bundle{items=List.copyOf(items);}}
    private record Quantity(int amount,int weight){}
    private record Option(int item,int weight,List<Quantity> quantities){}
    private static final Supplier<Map<Integer,List<Option>>> TABLE=DataTable.cached("heroic-collection-rewards",t->{
        var map=new HashMap<Integer,List<Option>>();
        for(var r:t.rows()){
            int tier=r.i("tier"),group=r.i("group"),item=r.i("item_id"),weight=r.i("weight");var quantities=new ArrayList<Quantity>();var amounts=new HashSet<Integer>();
            if(tier<0 || tier>3 || group<0 || group>3 || weight<=0 || (group==3?item!=0:item<=0) || r.str("source_ref").isBlank())throw new IllegalArgumentException("Invalid collection reward");
            for(var entry:r.str("quantities").split(",")){
                var parts=entry.split(":");int amount=Integer.parseInt(parts[0]),w=Integer.parseInt(parts[1]);
                if(amount<=0 || amount>10_000_000 || w<=0 || !amounts.add(amount))throw new IllegalArgumentException("Invalid collection quantity");
                quantities.add(new Quantity(amount,w));
            }
            sum(quantities,Quantity::weight);var options=map.computeIfAbsent(tier*4+group,k->new ArrayList<>());
            if(options.stream().anyMatch(o->o.item()==item))throw new IllegalArgumentException("Duplicate collection reward");options.add(new Option(item,weight,List.copyOf(quantities)));
        }
        for(int key=0;key<16;key++)if(!map.containsKey(key))throw new IllegalArgumentException("Missing collection reward group");
        map.replaceAll((key,options)->{sum(options,Option::weight);return List.copyOf(options);});return Map.copyOf(map);
    });
    private HeroicCollectionRewards(){}
    private static <T> int sum(List<T> list,ToIntFunction<T> weight){int total=0;for(var x:list)total=Math.addExact(total,weight.applyAsInt(x));if(total<=0)throw new IllegalArgumentException("Empty weighted group");return total;}
    private static <T> T pick(List<T> list,ToIntFunction<T> weight,IntUnaryOperator rng){
        int total=sum(list,weight),ticket=rng.applyAsInt(total);if(ticket<0 || ticket>=total)throw new IllegalArgumentException("Invalid random ticket");
        for(var x:list){if(ticket<weight.applyAsInt(x))return x;ticket-=weight.applyAsInt(x);}throw new AssertionError();
    }
    public static Bundle roll(int tier,boolean box,double rate){return roll(tier,box,rate,bound->ThreadLocalRandom.current().nextInt(bound));}
    static Bundle roll(int tier,boolean box,double rate,IntUnaryOperator rng){
        if(tier<0 || tier>3 || !Double.isFinite(rate) || rate<1 || rate>10000 || rate!=Math.rint(rate))throw new IllegalArgumentException("Invalid collection reward inputs");
        List<ItemReward> items=new ArrayList<>();long mesos=0;
        for(int group=0;group<(box?4:3);group++){
            var option=pick(TABLE.get().get(tier*4+group),Option::weight,rng);int quantity=pick(option.quantities(),Quantity::weight,rng).amount();
            if(group==3)mesos=Math.multiplyExact(quantity,(long)rate);else items.add(new ItemReward(option.item(),quantity));
        }return new Bundle(items,mesos);
    }
    static String encode(Bundle bundle){var s=new StringJoiner(";");s.add(Long.toString(bundle.mesos()));bundle.items().forEach(i->s.add(i.item()+":"+i.quantity()));return s.toString();}
    static Bundle decode(String value){
        var fields=value.split(";");if(fields.length!=4)throw new IllegalArgumentException("Invalid collection reward snapshot");
        long mesos=Long.parseLong(fields[0]);if(mesos<0)throw new IllegalArgumentException("Negative collection reward");
        List<ItemReward> items=new ArrayList<>();for(int i=1;i<fields.length;i++){var f=fields[i].split(":");int id=Integer.parseInt(f[0]),q=Integer.parseInt(f[1]);if(id<=0 || q<=0)throw new IllegalArgumentException("Invalid saved item reward");items.add(new ItemReward(id,q));}
        return new Bundle(items,mesos);
    }
}
