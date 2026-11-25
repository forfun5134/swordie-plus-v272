package net.swordie.ms.world;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.*;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.item.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.util.FileTime;
import org.junit.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicEnhancementTest extends ItemHandlerModule {
    @Rule public StandInDatabase db = new StandInDatabase();
    private EquipItemInfo oldEquip;
    private final Map<Integer,ItemInfo> oldItems = new HashMap<>();
    private final Map<Integer,String> oldNames = new HashMap<>();
    private java.lang.reflect.Field settings;
    private Properties props;
    private Object oldReset;
    @Before public void fixtures() throws Exception {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.FREE_ENHANCE, true,
                ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET, true, ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED, true,
                ServerFeatures.Feature.STAR_FORCE_ALWAYS_SUCCEEDS, true));
        settings = net.swordie.ms.ServerSettings.class.getDeclaredField("PROPS"); settings.setAccessible(true);
        props = (Properties) settings.get(null);
        oldReset = props.put("enhance.heroic.mesoPotentialReset","true");
        oldEquip = ItemData.getEquips().get(1002000);
        var eq = new EquipItemInfo(); eq.setItemId(1002000); eq.setrLevel((short)140); eq.setTuc((short)7);
        eq.setOptions(List.of(0,0,0,0,0,0,0)); ItemData.getEquips().put(1002000, eq);
        itemInfo(2049700, "Bonus Potential Scroll", InvType.CONSUME);
        itemInfo(2049400, "Potential Scroll", InvType.CONSUME);
        itemInfo(2049701, "Star Force Test Coupon", InvType.CONSUME);
        ItemData.getItems().get(2049701).getScrollStats().put(ScrollStat.forceUpgrade,5);
    }
    private void itemInfo(int id, String name, InvType inv) {
        oldItems.put(id,ItemData.getItems().get(id)); oldNames.put(id,StringData.itemStrings.get(id));
        ItemInfo info = new ItemInfo(); info.setItemId(id); info.setInvType(inv); info.setSlotMax(100);
        info.getScrollStats().put(ScrollStat.success,0);
        ItemData.addItemInfo(info); StringData.itemStrings.put(id,name);
    }
    @After public void restore() {
        if(oldReset == null) props.remove("enhance.heroic.mesoPotentialReset"); else props.put("enhance.heroic.mesoPotentialReset",oldReset);
        if(oldEquip == null) ItemData.getEquips().remove(1002000); else ItemData.getEquips().put(1002000,oldEquip);
        oldItems.forEach((id,v)->{if(v==null) ItemData.getItems().remove(id); else ItemData.getItems().put(id,v);});
        oldNames.forEach((id,v)->{if(v==null) StringData.itemStrings.remove(id); else StringData.itemStrings.put(id,v);});
        FeatureOverrides.clear();
    }
    private Char player(WorldType type) {
        Char chr=WorldTestUtil.player(type); chr.setUser(new User()); chr.setSkills(Set.of());
        chr.getAvatarData().getCharacterStat().setMoney(1_000_000_000L);
        chr.getAccount().setNxPrepaid(100_000);
        Client c = new Client(null,new byte[4],new byte[4]) {
            @Override public World getWorld() { return chr.getWorld(); }
            @Override public void write(Packet packet) {}
        };
        c.setWorldId((byte) chr.getAccount().getWorldId()); c.setChr(chr); chr.setClient(c);
        return chr;
    }
    private Equip gear(Char chr, boolean worn) {
        Equip eq=ItemData.getEquipDeepCopy(1002000,false);
        eq.setId(700); eq.setBagIndex(1); eq.setInvType(worn?InvType.EQUIPPED:InvType.EQUIP);
        eq.setDateExpire(FileTime.fromType(FileTime.Type.MAX_TIME));
        chr.getInventoryByType(eq.getInvType()).getItems().add(eq); return eq;
    }
    private Item consumable(Char chr,int id) {
        Item item=new Item(id,1,-1,FileTime.fromType(FileTime.Type.MAX_TIME),InvType.CONSUME,false,Item.Type.ITEM);
        item.setQuantity(3); chr.getConsumeInventory().getItems().add(item); return item;
    }
    private InPacket scrollRequest() {
        return new InPacket(ByteBuffer.allocate(9).order(ByteOrder.LITTLE_ENDIAN).putInt(0).putShort((short)1).putShort((short)1).put((byte)0).array());
    }
    @Test public void worldActionMatrix() {
        for (var action:HeroicRules.Enhancement.values()) {
            assertTrue(HeroicRules.allowsEnhancement(WorldType.Normal,action));
            boolean allowed=Set.of(HeroicRules.Enhancement.REGULAR_POTENTIAL,HeroicRules.Enhancement.STAR_FORCE,
                    HeroicRules.Enhancement.FLAME).contains(action);
            assertEquals(allowed,HeroicRules.allowsEnhancement(WorldType.Reboot,action));
        }
    }
    @Test public void ordinaryPotentialOpcodeCannotApplyBonusScroll() {
        Char chr=player(WorldType.Reboot); Equip eq=gear(chr,false);
        eq.setOption(0,10001,false);
        Item scroll=consumable(chr,2049700);
        var before=new ArrayList<>(eq.getOptions());
        ItemUpgradeHandler.handleUserItemOptionUpgradeItemUseRequest(chr.getClient(),scrollRequest());
        assertEquals(3,scroll.getQuantity()); assertEquals(before,eq.getOptions());
        assertEquals(1_000_000_000L,chr.getMoney());
    }
    @Test public void blockedHandlersDoNotConsumeOrFlagOrdinaryRequests() {
        Char chr=player(WorldType.Reboot); Equip eq=gear(chr,false); Item item=consumable(chr,2049700);
        var before=new ArrayList<>(eq.getOptions());
        ItemUpgradeHandler.handleGoldHammerRequest(chr,new InPacket());
        ItemUpgradeHandler.handleUserUpgradeItemUseRequest(chr.getClient(),new InPacket());
        ItemUpgradeHandler.handleUserUpgradeAssistItemUseRequest(chr.getClient(),new InPacket());
        ItemUpgradeHandler.handleUserAdditionalSlotExtendItemUseRequest(chr,new InPacket());
        doEnchantScrollUpgrade(chr.getClient(),new InPacket(),chr);
        assertFalse(applyAssistScroll(chr,2049700,eq));
        handlePotentialMesoReset(chr.getClient(),chr,-2,(short)1,3);
        assertTrue(handleBonusCube(chr.getClient(),chr,(short)1,ItemConstants.BONUS_GLOWING_CUBE,item,(short)1,1));
        assertEquals(3,item.getQuantity()); assertEquals(before,eq.getOptions());
        assertEquals(1_000_000_000L,chr.getMoney()); assertNull(chr.getMemorialCubeInfo());
    }
    @Test public void customEnhanceAndOptimizeCannotGrantOrCubeBonusPotential() {
        Char chr=player(WorldType.Reboot); Equip eq=gear(chr,true);
        assertTrue(AutoEnhanceModule.getBonusPotentialCandidates(chr).isEmpty());
        assertFalse(AutoEnhanceModule.addBonusPotential(chr,eq).startsWith("Added"));
        eq.setOption(0,10001,true);
        var before=new ArrayList<>(eq.getOptions());
        assertTrue(CubingModule.getCandidates(chr,true).isEmpty());
        assertEquals(0,CubingModule.cube(chr,eq,true,Map.of("Rank",4),50).cubesUsed);
        assertEquals(0,AutoGearModule.cubeHigher(chr,eq,true,50));
        assertEquals(0,AutoGearModule.cubeAll(chr,50,50,50).cubes);
        assertEquals(before,eq.getOptions()); assertEquals(100_000,chr.getNX());
        assertEquals(1_000_000_000L,chr.getMoney());
    }
    @Test public void planningAndStaleExecutionCannotScrollHeroicGear() throws Exception {
        Char chr=player(WorldType.Normal); Equip eq=gear(chr,true);
        eq.setChuc((short)GameConstants.getMaxStars(eq),false);
        var old=AutoEnhanceModule.getPlan(chr,1,AutoEnhanceModule.Mode.NORMAL,true);
        assertNotNull(old); assertTrue(old.scrolls>0);
        var field=World.class.getDeclaredField("worldType"); field.setAccessible(true);
        field.set(chr.getWorld(),WorldType.Reboot);
        int slots=eq.getTuc(), str=eq.getiStr();
        assertTrue(AutoEnhanceModule.getPlans(chr,AutoEnhanceModule.Mode.CLEAN_SLATE,true).isEmpty());
        Equip preview=AutoEnhanceModule.maxedCopy(chr,eq);
        assertEquals(slots,preview.getTuc()); assertEquals(str,preview.getiStr());
        AutoEnhanceModule.enhance(chr,List.of(old));
        assertEquals(slots,eq.getTuc()); assertEquals(str,eq.getiStr()); assertEquals(0,eq.getCuc());
        assertEquals(1_000_000_000L,chr.getMoney());
    }
    @Test public void starForceCouponWorksWithUnspentSlots() {
        Char chr=player(WorldType.Reboot); Equip eq=gear(chr,false); Item item=consumable(chr,2049701);
        int slots=eq.getTuc();
        ItemUpgradeHandler.handleUserHyperUpgradeItemUseRequest(chr,scrollRequest());
        assertEquals(5,eq.getChuc()); assertEquals(slots,eq.getTuc()); assertEquals(2,item.getQuantity());
        assertTrue(AutoEnhanceModule.getPlans(chr,AutoEnhanceModule.Mode.NORMAL).isEmpty()); // only worn items
    }
    @Test public void regularPotentialScrollStillTakesItsNormalAttemptInBothWorlds() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.SCROLLS_ALWAYS_SUCCEED, false));
        for(WorldType type:List.of(WorldType.Normal,WorldType.Reboot)) {
            Char chr=player(type); Equip eq=gear(chr,false); Item item=consumable(chr,2049400);
            ItemUpgradeHandler.handleUserItemOptionUpgradeItemUseRequest(chr.getClient(),scrollRequest());
            assertEquals(2,item.getQuantity()); assertEquals(0,eq.getOption(0,false));
        }
    }
    @Test public void heroicPlanKeepsStarForceAndNeverQuotesSlotScrolling() {
        Char chr=player(WorldType.Reboot); Equip eq=gear(chr,true);
        var plan=AutoEnhanceModule.getPlan(chr,1,AutoEnhanceModule.Mode.BEST);
        assertNotNull(plan); assertTrue(plan.stars>0);
        assertEquals(0,plan.scrolls); assertEquals(0,plan.cleanSlates); assertNull(plan.scroll);
        var preview=AutoEnhanceModule.maxedCopy(chr,eq);
        assertEquals(eq.getTuc(),preview.getTuc()); assertEquals(0,preview.getCuc());
        assertEquals(0,eq.getChuc());
    }
    @Test public void transferHammerCannotCarryLegacyBonusPotential() {
        Char chr=player(WorldType.Reboot); Equip from=gear(chr,false), to=gear(chr,false);
        to.setBagIndex(2); to.setId(701);
        from.setChuc((short)1,false); from.setOption(0,10001,true);
        var original=new ArrayList<>(to.getOptions());
        var packet=new InPacket(ByteBuffer.allocate(6).order(ByteOrder.LITTLE_ENDIAN)
                .putShort((short)1).putShort((short)1).putShort((short)2).array());
        ItemUpgradeHandler.handleUserToadsHammerRequest(chr,packet);
        assertEquals(original,to.getOptions()); assertEquals(1,from.getQuantity()); assertEquals(0,to.getChuc());
    }

}
