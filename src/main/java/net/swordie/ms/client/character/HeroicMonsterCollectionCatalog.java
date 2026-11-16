package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import java.util.*;
import java.util.function.Supplier;

/** Literal v271 row/page data. Type 8 cells are blank placeholders, never required monsters. */
public final class HeroicMonsterCollectionCatalog {
    public record Cell(int position,int mob,int type){}
    public record Reward(int region,int page,int group,int record,int item,int quantity,int period,int minutes,int tier,List<Cell> cells,Set<Integer> required){
        public String key(){return region+":"+page+":"+group;}
        public String property(){return (group<0?"S:":"G:")+region+":"+page+":"+Math.max(0,group)+":0";}
    }
    private static final Supplier<Map<String,Reward>> TABLE=DataTable.cached("heroic-monster-collection",t->{
        var out=new LinkedHashMap<String,Reward>();
        for(var r:t.rows()){
            var cells=new ArrayList<Cell>();var required=new HashSet<Integer>();
            if(!r.str("positions").isBlank())for(var raw:r.str("positions").split(",")){
                var v=raw.split(":");var cell=new Cell(Integer.parseInt(v[0]),Integer.parseInt(v[1]),Integer.parseInt(v[2]));
                if(cell.position()<0 || cell.position()>=25 || cell.mob()<=0)throw new IllegalArgumentException("Invalid collection cell");
                cells.add(cell);if(cell.type()!=8)required.add(cell.mob());
            }
            var reward=new Reward(r.i("region"),r.i("page"),r.i("group"),r.i("record_id"),r.i("item_id"),r.i("quantity"),r.i("period_minutes"),r.i("cycle_minutes"),r.i("exploration_tier"),List.copyOf(cells),Set.copyOf(required));
            if(reward.region()<0 || reward.page()<0 || reward.group()<-1 || reward.group()>4 || reward.record()<=0 || reward.item()<=0 || reward.quantity()<=0 || reward.period()<0 || reward.minutes()<0 || r.str("source_ref").isBlank() || out.put(reward.key(),reward)!=null)throw new IllegalArgumentException("Invalid collection row");
        }
        for(var page:List.copyOf(out.values()))if(page.group()==-1){
            var cells=new ArrayList<Cell>();var required=new HashSet<Integer>();
            for(int group=0;group<5;group++){
                var row=out.get(page.region()+":"+page.page()+":"+group);if(row==null)throw new IllegalArgumentException("Missing collection row");
                cells.addAll(row.cells());required.addAll(row.required());
            }
            out.put(page.key(),new Reward(page.region(),page.page(),-1,page.record(),page.item(),page.quantity(),page.period(),0,-1,List.copyOf(cells),Set.copyOf(required)));
        }
        return Collections.unmodifiableMap(out);
    });
    private HeroicMonsterCollectionCatalog(){}
    public static Reward get(int region,int page,int group){return TABLE.get().get(region+":"+page+":"+group);}
    public static Collection<Reward> all(){return TABLE.get().values();}
    public static boolean contains(int mob){return all().stream().anyMatch(r->r.group()==-1 && r.required().contains(mob));}
}
