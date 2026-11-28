package net.swordie.ms.client.character;

import net.swordie.ms.client.*;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.connection.*;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.item.*;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.world.*;
import org.junit.*;
import java.lang.reflect.*;
import java.nio.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicCubeShopTest extends ItemHandlerModule {
    @Rule public StandInDatabase db = new StandInDatabase();
    private final Map<Integer,ItemInfo> savedItems=new HashMap<>();
    private final Map<Integer,EquipItemInfo> savedEquips=new HashMap<>();
    private final Map<Field,Object> savedFields=new HashMap<>();
    private Properties props;
    private final Map<String,Object> savedProps=new HashMap<>();
    private Map optionCache, oldOptionCache;
    private void replace(Class<?> c,String name,Object value) throws Exception {
        Field f=c.getDeclaredField(name);f.setAccessible(true);savedFields.put(f,f.get(null));f.set(null,value);
    }
    @Before public void fixtures() throws Exception {
        db.answer("SELECT GREATEST(",List.of(0L));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUBE_SHOP,true,
                ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,false,ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        Field f=net.swordie.ms.ServerSettings.class.getDeclaredField("PROPS");f.setAccessible(true);
        props=(Properties)f.get(null);
        replace(Item.class,"idAssigner",new net.swordie.ms.connection.db.IdAssigner<Item>(Item.class));
        replace(ItemData.class,"itemOffsets",new HashMap<Integer,Integer>());
        for(int id:new int[]{5062028,5062029,2710033,2710029,2710030,5062505,5062506}) {
            savedItems.put(id,ItemData.getItems().get(id));
            ItemInfo info=new ItemInfo();info.setItemId(id);info.setInvType(id/1000000==5?InvType.CASH:InvType.CONSUME);
            info.setCash(id/1000000==5);info.setSlotMax(100);ItemData.addItemInfo(info);
        }
        for(int id:new int[]{1002000,1002001}) {
            savedEquips.put(id,ItemData.getEquips().get(id));
            var info=new EquipItemInfo();info.setItemId(id);info.setrLevel((short)140);info.setTuc((short)7);
            info.setCash(id==1002001);info.setOptions(List.of(0,0,0,0,0,0,0));ItemData.getEquips().put(id,info);
        }
        Set<ItemOption> options=new HashSet<>();
        for(int id:new int[]{30001,40001}) {
            ItemOption o=new ItemOption();o.setId(id);o.setWeight(1);o.setOptionType(0);o.setString("STR");
            o.addStatValue(14,BaseStat.str,1);options.add(o);
        }
        replace(ItemData.class,"equipCubeItemOptions",options);
        f=ItemConstants.class.getDeclaredField("weightedItemOptionsCache");f.setAccessible(true);
        optionCache=(Map)f.get(null);oldOptionCache=new HashMap(optionCache);optionCache.clear();
    }
    @After public void restore() throws Exception {
        for(var e:savedFields.entrySet()) e.getKey().set(null,e.getValue());
        savedItems.forEach((id,v)->{if(v==null) ItemData.getItems().remove(id);else ItemData.getItems().put(id,v);});
        savedEquips.forEach((id,v)->{if(v==null) ItemData.getEquips().remove(id);else ItemData.getEquips().put(id,v);});
        savedProps.forEach((k,v)->{if(v==null)props.remove(k);else props.put(k,v);});
        optionCache.clear();optionCache.putAll(oldOptionCache);
        FeatureOverrides.clear();
    }
    private Char player(WorldType type) {
        Char chr=WorldTestUtil.player(type);chr.setUser(new User());chr.setSkills(Set.of());
        chr.getAvatarData().getCharacterStat().setMoney(20_000_000_000L);
        chr.getAccount().setNxPrepaid(100_000);
        var field=new net.swordie.ms.world.field.Field(100000000);field.setChannelInstance(new Channel(WorldId.Bera,1));
        chr.setField(field);
        Client c=new Client(null,new byte[4],new byte[4]) {
            @Override public World getWorld(){return chr.getWorld();}
            @Override public void write(Packet packet){}
        };
        c.setWorldId((byte)chr.getAccount().getWorldId());c.setChr(chr);chr.setClient(c);return chr;
    }
    private List<String> fixture(String name) throws Exception {
        try(var in=getClass().getResourceAsStream("/heroic-v271/"+name)) {
            assertNotNull(in);return new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines()
                    .filter(l->!l.startsWith("#")&&!l.startsWith("itemId")&&!l.isBlank()).toList();
        }
    }
    @Test public void officialOffersMatchTheIndependentPriceFixture() throws Exception {
        var offers=HeroicCubeShop.offers(WorldType.Reboot,false);
        var lines=fixture("cube-stock.tsv");assertEquals(lines.size(),offers.size());
        for(String line:lines) {
            var row=line.split("\\t");int id=Integer.parseInt(row[0]);
            var offer=offers.stream().filter(o->o.itemId()==id).findFirst().orElseThrow();
            assertEquals(Integer.parseInt(row[1]),offer.packSize());assertEquals(Long.parseLong(row[2]),offer.price());
            Char chr=player(WorldType.Reboot);long before=chr.getMoney();
            assertTrue(HeroicCubeShop.buy(chr,id,1));
            assertEquals(before-offer.price(),chr.getMoney());
            assertEquals(offer.packSize(),chr.getCashInventory().getItemByItemID(id).getQuantity());
        }
    }
    @Test public void customPricesAndDiscountsStayExplicitAndNeverSellBonusCubes() {
        for(boolean custom:List.of(false,true)) assertTrue(HeroicCubeShop.offers(WorldType.Reboot,custom).stream()
                .noneMatch(o->o.itemId()==5062505||o.itemId()==5062506));
        assertTrue(HeroicCubeShop.offers(WorldType.Normal,false).stream().anyMatch(o->o.itemId()==5062505));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUBE_SHOP,true,ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,true,ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        Char chr=player(WorldType.Reboot);
        assertEquals(25_000_000,HeroicCubeShop.quote(chr,5062028,1));
        assertEquals(40_000_000,HeroicCubeShop.quote(chr,5062029,1));
        assertEquals(225_000_000,HeroicCubeShop.quote(chr,5062028,10));
        assertEquals(1_062_500_000,HeroicCubeShop.quote(chr,5062028,50));
        assertEquals(2_000_000_000,HeroicCubeShop.quote(chr,5062028,100));
    }
    @Test public void invalidQuantityStockSpaceFundsAndStalePricesNeverCharge() {
        Char chr=player(WorldType.Reboot);long before=chr.getMoney();
        for(int n:new int[]{0,-1,Integer.MAX_VALUE,1001}) assertFalse(HeroicCubeShop.buy(chr,5062028,n));
        assertFalse(HeroicCubeShop.buy(chr,5062505,1));
        assertFalse(HeroicCubeShop.buy(chr,2710033,1));
        chr.getCashInventory().setSlots((short)0);assertFalse(HeroicCubeShop.buy(chr,5062028,1));
        chr.getCashInventory().setSlots((short)24);
        long quote=HeroicCubeShop.quote(chr,5062028,1);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUBE_SHOP,true,ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,true,ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        assertFalse(HeroicCubeShop.buy(chr,5062028,1,quote));
        assertEquals(before,chr.getMoney());assertTrue(chr.getCashInventory().getItems().isEmpty());
        chr.getAvatarData().getCharacterStat().setMoney(1);
        assertFalse(HeroicCubeShop.buy(chr,5062028,1));assertEquals(1,chr.getMoney());
    }
    @Test public void theShopSwitchIsRecheckedAtPurchaseTime() {
        Char chr=player(WorldType.Reboot);
        assertTrue(MenuModule.isHeroicCubeShopOn(chr));
        assertTrue(MenuModule.isHeroicCubeShopOn(player(WorldType.Normal)));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUBE_SHOP,false,ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,false,ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        assertFalse(HeroicCubeShop.buy(chr,5062028,1));
        assertFalse(MenuModule.isHeroicCubeShopOn(player(WorldType.Normal)));
        assertEquals(20_000_000_000L,chr.getMoney());
    }

    @Test public void theShopIsOpenByDefaultOnEveryWorldType() {
        assertTrue((Boolean) ServerFeatures.Feature.HEROIC_CUBE_SHOP.getDefaultValue());
        assertTrue(ServerFeatures.Feature.HEROIC_CUBE_SHOP.isApplicableTo(WorldType.Normal));
        assertTrue(ServerFeatures.Feature.HEROIC_CUBE_SHOP.isApplicableTo(WorldType.Reboot));
    }
    @Test public void nxPolicyMatchesVerifiedItemsAndKeepsCosmeticsAndPets() throws Exception {
        var lines=fixture("nx-enhancement-items.tsv"); assertTrue(lines.size()>=70);
        for(String line:lines) {
            String[] row=line.split("\\t");int id=Integer.parseInt(row[0]);
            assertEquals(row[2],Boolean.parseBoolean(row[1]),HeroicRules.allowsNxPurchase(WorldType.Reboot,id));
            assertTrue(HeroicRules.allowsNxPurchase(WorldType.Normal,id));
        }
    }
    @Test public void cashPurchaseBoundaryRejectsEnhancementBeforeDebit() throws Exception {
        var method=CashShopHandler.class.getDeclaredMethod("applyCost",Client.class,User.class,Account.class,int.class,CommodityItem.class,int.class);
        method.setAccessible(true);
        for(WorldType type:List.of(WorldType.Reboot,WorldType.Normal)) {
            Char chr=player(type);
            CommodityItem ci=new CommodityItem();ci.setItemId(5062028);ci.setOnSale(true);ci.setPrice(1200);ci.setCount(1);
            boolean paid=(boolean)method.invoke(null,chr.getClient(),chr.getUser(),chr.getAccount(),0x20,ci,1);
            assertEquals(type==WorldType.Normal,paid);assertEquals(type==WorldType.Normal?98_800:100_000,chr.getNX());
            ci.setItemId(5190000);
            assertTrue((boolean)method.invoke(null,chr.getClient(),chr.getUser(),chr.getAccount(),0x20,ci,1));
        }
    }
    /** v271 shows one NX balance (Prepaid + Credit) and its checkout sends NX Credit, so either NX type pays. */
    @Test public void nxCheckoutSpendsEitherNxTypeWithoutThePrepaidPreference() throws Exception {
        var method=CashShopHandler.class.getDeclaredMethod("applyCost",Client.class,User.class,Account.class,int.class,CommodityItem.class,int.class);
        method.setAccessible(true);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUBE_SHOP,true,ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,false,ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false,ServerFeatures.Feature.CASH_SHOP_PREFER_PREPAID,false));
        try {
            Char chr=player(WorldType.Reboot);
            CommodityItem ci=new CommodityItem();ci.setItemId(5190001);ci.setOnSale(true);ci.setPrice(1000);ci.setCount(1);
            assertTrue("NX Prepaid pays when NX Credit is empty",(boolean)method.invoke(null,chr.getClient(),chr.getUser(),chr.getAccount(),1,ci,1));
            assertEquals(99_000,chr.getAccount().getNxPrepaid());
            chr.getAccount().setNxCredit(5_000);
            assertTrue((boolean)method.invoke(null,chr.getClient(),chr.getUser(),chr.getAccount(),1,ci,1));
            assertEquals("NX Credit goes first without the preference",4_000,chr.getAccount().getNxCredit());
            assertEquals(99_000,chr.getAccount().getNxPrepaid());
            ci.setPrice(200_000);
            assertFalse((boolean)method.invoke(null,chr.getClient(),chr.getUser(),chr.getAccount(),1,ci,1));
            assertEquals(4_000,chr.getAccount().getNxCredit());assertEquals(99_000,chr.getAccount().getNxPrepaid());
        } finally {FeatureOverrides.clear();}
    }
    @Test public void purchasedRegularCubesRollOnlyMainPotentialAndKeepTheChoice() {
        for(int id:new int[]{5062028,5062029}) {
            Char chr=player(WorldType.Reboot);
            Equip eq=ItemData.getEquipDeepCopy(1002000,false);eq.setBagIndex(1);eq.setId(700);
            eq.setOptions(new ArrayList<>(List.of(40099,40099,40099,32001,32001,32001,0)));
            chr.getEquipInventory().getItems().add(eq);
            assertTrue(HeroicCubeShop.buy(chr,id,1));
            Item cube=chr.getCashInventory().getItemByItemID(id);
            assertFalse(handleCube(chr.getClient(),chr,(short)cube.getBagIndex(),id,cube,(short)1,1));
            assertEquals(40099,eq.getOption(0,false));
            assertEquals(40001,chr.getMemorialCubeInfo().getResult().getOption(0,false));
            assertArrayEquals(eq.getOptionBonus(),chr.getMemorialCubeInfo().getResult().getOptionBonus());
            ItemUpgradeHandler.handleUserMemorialCubeOptionRequest(chr,new InPacket(ByteBuffer.allocate(8)
                    .order(ByteOrder.LITTLE_ENDIAN).putInt(0).putInt(0).array()));
            assertEquals(40001,eq.getOption(0,false));assertArrayEquals(new int[]{32001,32001,32001},eq.getOptionBonus());
            assertFalse(chr.hasItem(id));
        }
    }
    @Test public void autoCubingCannotBuyPowerWithNxWhenCubesRunOut() {
        Char chr=player(WorldType.Reboot);Equip eq=ItemData.getEquipDeepCopy(1002000,false);
        eq.setOptions(new ArrayList<>(List.of(40099,40099,40099,0,0,0,0)));eq.setBagIndex(1);eq.setInvType(InvType.EQUIPPED);
        chr.getEquippedInventory().getItems().add(eq);
        var result=CubingModule.cube(chr,eq,false,Map.of(),1);
        assertEquals(0,result.cubesUsed);assertEquals(100_000,chr.getNX());assertEquals(20_000_000_000L,chr.getMoney());
    }
    private Object getOptionsFixture() {
        try {Field f=ItemData.class.getDeclaredField("equipCubeItemOptions");f.setAccessible(true);return f.get(null);}
        catch(ReflectiveOperationException e){throw new AssertionError(e);}
    }
    private Equip optimizeTarget(Char chr) {
        for (ItemOption option:((Set<ItemOption>)getOptionsFixture())) option.addStatValue(14,BaseStat.strR,12);
        chr.getAvatarData().getCharacterStat().setJob(112);
        Equip eq=ItemData.getEquipDeepCopy(1002000,false);
        eq.setOptions(new ArrayList<>(List.of(40099,40099,40099,0,0,0,0)));
        eq.setBagIndex(1);eq.setInvType(InvType.EQUIPPED);chr.getEquippedInventory().getItems().add(eq);
        return eq;
    }
    @Test public void optimizeWithoutCubesCannotChargeHeroicNxOrMesos() {
        Char chr=player(WorldType.Reboot); Equip eq=optimizeTarget(chr);
        var before=new ArrayList<>(eq.getOptions());
        assertEquals(0,AutoGearModule.cubeHigher(chr,eq,false,1));
        assertEquals(100_000,chr.getNX());assertEquals(20_000_000_000L,chr.getMoney());assertEquals(before,eq.getOptions());
    }
    @Test public void optimizeWithOwnedHeroicCubesWorksWithZeroNx() {
        Char chr=player(WorldType.Reboot); Equip eq=optimizeTarget(chr);
        assertTrue(HeroicCubeShop.buy(chr,5062028,1)); chr.getAccount().setNxPrepaid(0);
        long before=chr.getMoney();
        assertEquals(1,AutoGearModule.cubeHigher(chr,eq,false,1));
        assertEquals(0,chr.getNX());assertFalse(chr.hasItem(5062028));
        assertTrue(chr.getMoney()<before-24_000_000L);
        assertEquals(24_000_000L,AutoGearModule.cubeRevertTaxMesos(chr,eq,false));
    }
    @Test public void theMesoResetSettingAloneOpensTheMesoReset() {
        Char chr=player(WorldType.Reboot);Equip eq=optimizeTarget(chr);
        savedProps.put("enhance.heroic.mesoPotentialReset",props.put("enhance.heroic.mesoPotentialReset","false"));
        FeatureValues on=FeatureOverrides.worldValues(Map.of(ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,true));
        FeatureValues off=FeatureOverrides.worldValues(Map.of(ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        assertEquals(40_000_000L,potentialMesoResetCost(eq,false,on));
        assertEquals(-1L,potentialMesoResetCost(eq,false,off));
    }
    @Test public void optimizeCannotChargeWhenNoRollFitsAfterTheTax() {
        Char chr=player(WorldType.Reboot); Equip eq=optimizeTarget(chr);
        assertTrue(HeroicCubeShop.buy(chr,5062028,1));
        chr.getAvatarData().getCharacterStat().setMoney(24_000_000);
        assertEquals(0,AutoGearModule.cubeHigher(chr,eq,false,1));
        assertEquals(100_000,chr.getNX());assertEquals(24_000_000,chr.getMoney());assertTrue(chr.hasItem(5062028));
    }
    @Test public void heroicOptimizationFeeTracksConfiguredEconomyAndMenu() throws Exception {
        Char chr=player(WorldType.Reboot);Equip eq=optimizeTarget(chr);
        assertEquals(24_000_000L,AutoGearModule.cubeRevertTaxMesos(chr,eq,false));
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_CUSTOM_CUBE_PRICES,true,
                ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,false));
        assertEquals(50_000_000L,AutoGearModule.cubeRevertTaxMesos(chr,eq,false));
        try(var py=new org.python.util.PythonInterpreter()) {
            py.set("chr",chr);
            py.exec("""
                    class Capture:
                        def setSpeakerID(self, value): pass
                        def sendAskNumber(self,text,a,b,c): self.text=text; return 1
                    sm=Capture()
                    """);
            String script=java.nio.file.Files.readString(java.nio.file.Path.of("scripts/npc/optimize.py"));
            py.exec(script.substring(0,script.indexOf("choice = sm.sendNext")));
            py.exec("ask_cubes()");
            String text=py.eval("sm.text").toString();
            assertFalse(text.contains("then NX"));assertTrue(text.contains("50,000,000"));
        }
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_MESO_POTENTIAL_RESET,true));
        assertEquals(2*potentialMesoResetCost(eq,false,ServerFeatures.forCharacter(chr)),AutoGearModule.cubeRevertTaxMesos(chr,eq,false));
    }
    @Test public void scriptsCompileAndMenusShowTheCurrentWorldPrices() throws Exception {
        try (var py = new org.python.util.PythonInterpreter()) {
            for (String name : List.of("heroicCubeShop.py", "menu.py", "npc_9100019.py", "autoEnhance.py", "optimize.py")) {
                py.compile(java.nio.file.Files.readString(java.nio.file.Path.of("scripts/npc", name)), name);
            }
            py.exec("from net.swordie.ms.world import HeroicRules, WorldType\n"
                    + "from net.swordie.ms.client.character import HeroicCubeShop\n"
                    + "from net.swordie.ms.constants import ServerFeatures\n"
                    + "from net.swordie.ms.constants.ServerFeatures import Feature\n"
                    + "class MenuCapture:\n"
                    + "    def setSpeakerID(self, value): pass\n"
                    + "    def sendNext(self, text): self.text = text; return -1\n"
                    + "sm = MenuCapture()\nfmt = str\ndef bulk_line(): return ''\n"
                    + "DAMAGE_SKIN_NX = 500000\nSCISSORS_NX = 4000\n");
            String npc = java.nio.file.Files.readString(java.nio.file.Path.of("scripts/npc/npc_9100019.py"));
            String menu = npc.substring(npc.indexOf("sm.setSpeakerID(9100019)"), npc.lastIndexOf("if sel == 0:"));
            for (WorldType type : List.of(WorldType.Normal, WorldType.Reboot)) {
                py.set("chr", player(type)); py.exec(menu);
                String text = py.eval("sm.text").toString();
                assertEquals(type != WorldType.Reboot, text.contains("#L0#"));
                assertTrue(text.contains("Damage skins (500000 NX)"));
                assertTrue(text.contains("(4000 NX)"));
                assertFalse(text.contains("\\r\\n"));
            }
            py.set("chr", player(WorldType.Reboot));
            String cubes = java.nio.file.Files.readString(java.nio.file.Path.of("scripts/npc/heroicCubeShop.py"));
            py.exec(cubes.substring(cubes.indexOf("def heroic_shop():"), cubes.indexOf("if not MenuModule.isHeroicCubeShopOn(chr):")));
            py.exec("heroic_shop()");
            String text = py.eval("sm.text").toString();
            assertTrue(text.contains("12000000 mesos"));
            assertTrue(text.contains("22000000 mesos"));
            assertFalse(text.contains("\\r\\n"));
        }
    }

}
