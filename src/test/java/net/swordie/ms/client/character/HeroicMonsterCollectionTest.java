package net.swordie.ms.client.character;

import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicMonsterCollectionTest {
    @Test public void catalogUsesNativeRowsPagesPlaceholdersAndPouchIdentity(){
        var row=HeroicMonsterCollectionCatalog.get(0,0,0);
        assertEquals(2434929,row.item());assertEquals(60,row.minutes());assertEquals(0,row.tier());
        assertEquals(Set.of(1210102,6130101,2220100,2220110,8220007),row.required());
        var page=HeroicMonsterCollectionCatalog.get(9,0,-1);
        assertEquals(2434964,page.item());assertEquals(1440,page.period());assertEquals(191,page.record());
        assertEquals("G:0:0:0:0",row.property());assertEquals("S:9:0:0:0",page.property());
        assertEquals(396,HeroicMonsterCollectionCatalog.all().size());
        assertFalse(HeroicMonsterCollectionCatalog.all().stream().anyMatch(r->r.required().contains(9100049)));
        assertNull(HeroicMonsterCollectionCatalog.get(-1,0,0));
    }
}
