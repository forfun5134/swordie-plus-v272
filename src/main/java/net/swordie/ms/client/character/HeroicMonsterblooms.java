package net.swordie.ms.client.character;

import net.swordie.ms.loaders.DataTable;
import java.util.*;
import java.util.function.Supplier;

/** Existing solo-server bloom pools, shared by the atomic Heroic item route. */
final class HeroicMonsterblooms {
    record Profile(boolean fixed,boolean consumeDuplicate,int boxChance,List<Integer> mobs) {}
    private static final Supplier<Map<Integer,Profile>> TABLE=DataTable.cached("heroic-monsterblooms",table->{
        Map<Integer,Profile> result=new HashMap<>();
        for(var row:table.rows()){
            var mobs=Arrays.stream(row.str("mobs").split(",")).map(Integer::parseInt)
                    .filter(HeroicMonsterCollectionCatalog::contains).distinct().toList();
            var profile=new Profile(row.i("fixed")==1,row.i("consume_duplicate")==1,row.i("box_chance"),mobs);
            if(mobs.isEmpty() || profile.fixed() && mobs.size()!=1 || profile.boxChance()<0 || profile.boxChance()>100
                    || row.str("source_ref").isBlank() || result.put(row.i("item_id"),profile)!=null)
                throw new IllegalArgumentException("Invalid Monsterbloom profile");
        }
        return Map.copyOf(result);
    });
    private HeroicMonsterblooms() {}
    static Profile get(int item){return TABLE.get().get(item);}
}
