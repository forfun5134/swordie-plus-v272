package net.swordie.ms.handlers.item;

import net.swordie.ms.client.*;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.*;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.*;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicV271EnhancementTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private EquipItemInfo oldEquip;
    private final Map<Integer,ItemInfo> oldItems = new HashMap<>();
    private Properties props;
    private final Map<String,Object> oldProps = new HashMap<>();
    @Before public void setup() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_MESO_FLAME,true,
                ServerFeatures.Feature.LUCK_BOOST,100,ServerFeatures.Feature.FREE_ENHANCE,false,
                ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS,false));
        var f=net.swordie.ms.ServerSettings.class.getDeclaredField("PROPS");f.setAccessible(true);props=(Properties)f.get(null);
        for(String k:List.of("enhance.heroic.mesoFlame","enhance.mesoFlameItemId")) oldProps.put(k,props.get(k));
        props.setProperty("enhance.heroic.mesoFlame","true");props.setProperty("enhance.mesoFlameItemId","2048753");
        oldEquip=ItemData.getEquips().get(1002000);
        var info=new EquipItemInfo();info.setItemId(1002000);info.setrLevel((short)140);info.setTuc((short)7);
        info.setBossReward(true);info.setOptions(List.of(0,0,0,0,0,0,0));ItemData.getEquips().put(1002000,info);
        for(int id:new int[]{2048753,2048716}) {
            oldItems.put(id,ItemData.getItems().get(id));var item=new ItemInfo();item.setItemId(id);
            item.setInvType(InvType.CONSUME);item.getScrollStats().put(ScrollStat.createType,id==2048753?7:6);
            ItemData.addItemInfo(item);
        }
    }
    @After public void restore() {
        oldProps.forEach((k,v)->{if(v==null)props.remove(k);else props.put(k,v);});
        if(oldEquip==null)ItemData.getEquips().remove(1002000);else ItemData.getEquips().put(1002000,oldEquip);
        oldItems.forEach((k,v)->{if(v==null)ItemData.getItems().remove(k);else ItemData.getItems().put(k,v);});
        FeatureOverrides.clear();
    }
    private Char player(WorldType type) {
        Char chr=WorldTestUtil.player(type);chr.setSkills(Set.of());chr.setUser(new User());
        chr.getAvatarData().getCharacterStat().setMoney(20_000_000);
        var field=new Field(100000000);field.setChannelInstance(new Channel(WorldId.Bera,1));
        chr.setField(field);
        Client c=new Client(null,new byte[4],new byte[4]) {
            @Override public World getWorld(){return chr.getWorld();}
            @Override public void write(Packet packet){}
        };c.setWorldId((byte)chr.getAccount().getWorldId());c.setChr(chr);chr.setClient(c);return chr;
    }
    private Equip gear(Char chr) {
        Equip e=ItemData.getEquipDeepCopy(1002000,false);e.setId(701);e.setBagIndex(1);e.setInvType(InvType.EQUIP);
        e.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));e.setfSTR(1234);
        e.setExGradeOption(34);chr.getEquipInventory().getItems().add(e);return e;
    }
    private void reset(Char chr,int count,int id) {
        var b=ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(0).putInt(0).putInt(-id).putShort((short)1).put((byte)0).put((byte)count);
        ItemUpgradeHandler.handleUserExItemUpgradeItemUseRequest(chr.getClient(),new InPacket(b.array()));
    }
    private void choose(Char chr,int pick) {
        ItemUpgradeHandler.handleUserMemorialExUpgradeItemOptionRequest(chr,new InPacket(
                ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(pick).array()));
    }
    @Test public void baselineAndExplicitCustomSettingsAreKeptDistinct() {
        for(WorldType type:List.of(WorldType.Normal,WorldType.Reboot)) {
            Char chr=player(type);
            assertEquals(2048753,ItemUpgradeHandler.mesoFlameItemId(chr));
            assertEquals(3_000_000,ItemUpgradeHandler.mesoFlameCost(chr));
        }
        props.setProperty("enhance.mesoFlameItemId","2048716");
        assertEquals(2048716,ItemUpgradeHandler.mesoFlameItemId(player(WorldType.Reboot)));
        assertEquals(2048716,ItemUpgradeHandler.mesoFlameItemId(player(WorldType.Normal)));
        props.setProperty("enhance.heroic.mesoFlame","false");
        assertEquals(0,ItemUpgradeHandler.mesoFlameItemId(player(WorldType.Reboot)));
    }
    @Test public void oneAndThreeResetsRetainOriginalAndChargeExactlyOnce() {GameDataAssume.wz();
        for(int count:List.of(1,3)) for(int pick:List.of(-1,0,count-1)) {
            Char chr=player(WorldType.Reboot);Equip e=gear(chr);reset(chr,count,2048753);
            var pending=chr.getMemorialFlameInfo();assertNotNull(pending);
            assertEquals(count,pending.getResults().size());assertEquals(1234,e.getfSTR());assertEquals(34,e.getExGradeOption());
            assertEquals(20_000_000L-3_000_000L*count,chr.getMoney());
            for(Equip result:pending.getResults()) {
                assertNotSame(e,result);int lines=0;
                for(long ex=result.getExGradeOption();ex>0;ex/=1000) {
                    assertTrue(ex%10>=4 && ex%10<=7);lines++;
                } assertEquals(4,lines);
            }
            long expected=pick<0?34:pending.getResult(pick).getExGradeOption();
            choose(chr,pick);assertEquals(expected,e.getExGradeOption());assertNull(chr.getMemorialFlameInfo());
            choose(chr,0);assertEquals(expected,e.getExGradeOption());
            assertEquals(20_000_000L-3_000_000L*count,chr.getMoney());
        }
    }
    @Test public void invalidRequestsAndInsufficientFundsDoNotRollOrCharge() {
        Char chr=player(WorldType.Reboot);Equip e=gear(chr);
        for(int count:List.of(-1,0,2,4)) reset(chr,count,2048753);
        reset(chr,1,2048716);assertNull(chr.getMemorialFlameInfo());assertEquals(20_000_000,chr.getMoney());
        chr.getAvatarData().getCharacterStat().setMoney(2_999_999);
        reset(chr,1,2048753);assertNull(chr.getMemorialFlameInfo());assertEquals(2_999_999,chr.getMoney());
        assertEquals(34,e.getExGradeOption());
        chr.getAvatarData().getCharacterStat().setMoney(20_000_000);e.setCash(true);
        reset(chr,1,2048753);assertNull(chr.getMemorialFlameInfo());assertEquals(20_000_000,chr.getMoney());
    }
    @Test public void transitionDiscardsPendingChoiceButKeepsPaidOriginal() {GameDataAssume.wz();
        Char chr=player(WorldType.Reboot);Equip e=gear(chr);reset(chr,3,2048753);
        chr.clearPendingEnhancementChoices();
        assertNull(chr.getMemorialFlameInfo());choose(chr,0);
        assertEquals(34,e.getExGradeOption());assertEquals(11_000_000,chr.getMoney());
    }
    @Test public void retryPaysForANewIndependentSet() {GameDataAssume.wz();
        Char chr=player(WorldType.Reboot);Equip e=gear(chr);reset(chr,1,2048753);
        var first=chr.getMemorialFlameInfo();reset(chr,3,2048753);
        assertNotSame(first,chr.getMemorialFlameInfo());assertEquals(3,chr.getMemorialFlameInfo().getResults().size());
        assertEquals(8_000_000,chr.getMoney());assertEquals(34,e.getExGradeOption());
    }
    @Test public void starForceTablesAndCustomSuccessOverrideRemainUnchanged() {
        Char chr=player(WorldType.Reboot);Equip e=gear(chr);
        for(int[] row:new int[][]{{0,950,0},{14,300,0},{15,300,30},{17,150,80},{20,300,150},{21,150,150},{29,10,200}}) {
            e.setChuc((short)row[0],false);
            assertArrayEquals(new int[]{row[1],row[2]},GameConstants.starForceChances(e,0,false,false,ServerFeatures.forCharacter(chr)));
            assertArrayEquals(new int[]{1000,0},GameConstants.starForceChances(e,0,false,true,ServerFeatures.forCharacter(chr)));
        }
        e.setChuc((short)17,false);assertArrayEquals(new int[]{150,80},GameConstants.starForceChances(e,0,true,false,ServerFeatures.forCharacter(chr)));
    }
}
