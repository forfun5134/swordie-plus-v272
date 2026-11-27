package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.*;
import net.swordie.ms.constants.BossLootConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class PowerCrystalSalesTest {
    private Item crystal(int item,int boss){var i=new Item(item,1,-1,FileTime.MAX_TIME(),InvType.ETC,false,Item.Type.ITEM);i.setQuantity(1);i.setPowerCrystalInfo(new PowerCrystal(boss,1,20));return i;}
    @Test public void metadataSeparatesDailyWeeklyAndMonthly(){
        assertEquals(PowerCrystalSales.Kind.DAILY,PowerCrystalSales.kind(crystal(4001886,9210000)));
        assertEquals(PowerCrystalSales.Kind.WEEKLY,PowerCrystalSales.kind(crystal(4001928,9210029)));
        assertEquals(PowerCrystalSales.Kind.MONTHLY,PowerCrystalSales.kind(crystal(4001928,9210041)));
        assertEquals(PowerCrystalSales.Kind.MONTHLY,PowerCrystalSales.kind(crystal(4001928,9210057)));
        assertEquals(PowerCrystalSales.Kind.UNKNOWN,PowerCrystalSales.kind(crystal(4001886,9210041)));
        assertEquals(PowerCrystalSales.Kind.UNKNOWN,PowerCrystalSales.kind(crystal(4001928,123)));
    }
    @Test public void everyBossCrystalDropIsSellableAsItsResetKind(){
        Set<Integer> bosses=new TreeSet<>();
        for(var e:BossLootConstants.getPowerCrystalMesos())bosses.add(e.getKey());
        for(var bc:BossCooldown.values())bosses.addAll(bc.getTemplateIds());
        List<String> wrong=new ArrayList<>();int checked=0;
        for(int mob:bosses){
            if(mob==BossLootConstants.BLACK_MAGE_EXTREME_ICON || BossLootConstants.getPowerCrystalMesoByTemplateId(mob)<=0)continue;
            boolean weeklyItem=BossLootConstants.isWeeklyCrystal(mob);
            int item=weeklyItem?ItemConstants.INTENSE_POWER_CRYSTAL_WEEKLY:ItemConstants.INTENSE_POWER_CRYSTAL;
            var kind=PowerCrystalSales.kind(crystal(item,(int)BossLootConstants.crystalFor(mob,0)[0]));
            var bc=BossCooldown.byTemplateId(BossLootConstants.lootId(mob));checked++;
            if(kind==PowerCrystalSales.Kind.UNKNOWN || weeklyItem==(kind==PowerCrystalSales.Kind.DAILY)
                    || bc!=null && !kind.name().equals(bc.getLimit().name()))wrong.add(mob+" "+item+" "+kind+" "+bc);
        }
        assertTrue("bosses checked: "+checked,checked>=80);
        assertEquals(List.of(),wrong);
    }
    @Test public void hardHillaCygnusAndChaosPinkBeanDropTheDailyCrystal(){
        for(int boss:new int[]{9210007,9210026,9210027,9210028})
            assertEquals(PowerCrystalSales.Kind.DAILY,PowerCrystalSales.kind(crystal(ItemConstants.INTENSE_POWER_CRYSTAL,boss)));
    }
    @Test public void dailyAndMonthlyBypassFourteenWeeklySales(){
        var weekly=Collections.nCopies(14,100L);
        assertTrue(PowerCrystalSales.evaluate(PowerCrystalSales.Kind.DAILY,10,20,weekly).allowed());
        assertTrue(PowerCrystalSales.evaluate(PowerCrystalSales.Kind.MONTHLY,500,20,weekly).allowed());
        assertFalse(PowerCrystalSales.evaluate(PowerCrystalSales.Kind.WEEKLY,100,20,weekly).allowed());
    }
    @Test public void replacementPaysOnlyPositiveDifferenceEvenAtWorldLimit(){
        var weekly=Collections.nCopies(14,100L);
        var quote=PowerCrystalSales.evaluate(PowerCrystalSales.Kind.WEEKLY,150,180,weekly);
        assertTrue(quote.allowed());assertTrue(quote.replacement());assertEquals(50,quote.mesos());
        assertFalse(PowerCrystalSales.evaluate(PowerCrystalSales.Kind.DAILY,150,180,weekly).allowed());
        assertFalse(PowerCrystalSales.evaluate(PowerCrystalSales.Kind.WEEKLY,100,180,weekly).allowed());
    }
}
