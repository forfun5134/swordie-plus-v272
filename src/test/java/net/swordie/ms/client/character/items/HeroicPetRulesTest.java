package net.swordie.ms.client.character.items;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.HeroicPetLife;
import net.swordie.ms.client.character.PetPackageModule;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.life.PetHandler;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.life.pet.PetSkill;
import net.swordie.ms.loaders.*;
import net.swordie.ms.loaders.containerclasses.*;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.lang.reflect.Field;
import java.nio.file.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicPetRulesTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private Field offsets;
    private Object savedOffsets;
    private Map<Integer,SetItemInfo> sets;
    private Map<Integer,PetInfo> pets;
    private final Map<Integer,SetItemInfo> savedSets = new HashMap<>();
    private final Map<Integer,PetInfo> savedPets = new HashMap<>();
    private final Map<Integer,SkillInfo> savedSkills = new HashMap<>();
    private final Set<Integer> blocked = new HashSet<>();
    @Before @SuppressWarnings("unchecked") public void fixture() throws Exception {
        offsets=SkillData.class.getDeclaredField("skillOffsets"); offsets.setAccessible(true);
        savedOffsets=SkillOffsets.real();
        Map<Integer,Integer> testOffsets=new HashMap<>();
        if (savedOffsets!=null) testOffsets.putAll((Map<Integer,Integer>)savedOffsets);
        var petMethod=ItemData.class.getDeclaredMethod("getPets"); petMethod.setAccessible(true);
        pets=(Map<Integer,PetInfo>)petMethod.invoke(null);
        Field field=EtcData.class.getDeclaredField("setItemInfos"); field.setAccessible(true);
        sets=(Map<Integer,SetItemInfo>)field.get(null);
        for (String line:Files.readAllLines(Path.of("src/test/resources/heroic-v271/pet-effects.tsv")).subList(1,
                Files.readAllLines(Path.of("src/test/resources/heroic-v271/pet-effects.tsv")).size())) {
            String[] c=line.split("\\t");
            int pid=Integer.parseInt(c[0]), sid=Integer.parseInt(c[1]), n=Integer.parseInt(c[2]), sk=Integer.parseInt(c[3]);
            if (!savedSets.containsKey(sid)) {savedSets.put(sid,sets.get(sid)); sets.put(sid,new SetItemInfo(sid));}
            SetItemInfo set=sets.get(sid); set.addItemId(pid); set.addEffectActiveSkill(n,sk,1);
            if (!savedPets.containsKey(pid)) {
                savedPets.put(pid,pets.get(pid));
                PetInfo pi=new PetInfo(); pi.setItemID(pid); pi.setSetItemID(sid);
                pi.setWonderGrade((short)(c[6].equals("both")?0:6)); pets.put(pid,pi);
            }
            if (!savedSkills.containsKey(sk)) {
                savedSkills.put(sk,SkillData.getSkillInfos().get(sk));
                SkillInfo si=new SkillInfo(); si.setSkillId(sk); si.setRootId(sk/10000); si.setMaxLevel(1); si.setPsd(true);
                si.getSkillStatInfo().put(SkillStat.padX,c[4]); si.getSkillStatInfo().put(SkillStat.madX,c[5]);
                SkillData.getSkillInfos().put(sk,si); testOffsets.put(sk,0);
            }
            if (!c[6].equals("both")) blocked.add(sk);
        }
        offsets.set(null,testOffsets);
    }
    @Before public void bera() {
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),java.util.Map.of());
    }
    @After public void restore() throws Exception {
        FeatureOverrides.clear();
        offsets.set(null,savedOffsets);
        savedSets.forEach((k,v)->{if(v==null)sets.remove(k);else sets.put(k,v);});
        savedPets.forEach((k,v)->{if(v==null)pets.remove(k);else pets.put(k,v);});
        savedSkills.forEach((k,v)->{if(v==null)SkillData.getSkillInfos().remove(k);else SkillData.getSkillInfos().put(k,v);});
    }
    private Char player(WorldType type) {
        Char chr=WorldTestUtil.player(type); chr.setSkills(Set.of()); chr.getCashInventory().setSlots((short)96);
        return chr;
    }
    private Pet add(Char chr,int id,int idx) {
        PetItem item=new PetItem(); item.setItemId(id); item.setId(id); item.setQuantity(1); item.setInvType(InvType.CASH);
        item.setBagIndex(idx+1); chr.getCashInventory().getItems().add(item);
        for(PetSkill skill:PetSkill.values()) item.addPetSkill(skill);
        item.setAutoBuffSkill(1001003); item.setAutoBuffSkill2(2001002);
        Pet pet=new Pet(id,chr.getId()); pet.setIdx(idx); pet.setItem(item); chr.addPet(pet); item.activatePet(chr,pet);
        return pet;
    }
    private void remove(Char chr,Pet pet) {pet.getItem().deactivatePet(chr,pet);chr.removePet(pet);}
    private long attack(Char chr) {return chr.getBaseStats().getOrDefault(BaseStat.pad,0L);}
    @Test public void allVerifiedLunaCombatSkillsAreFilteredWithoutBlanketPetBan() {
        Set<Integer> candidates=new HashSet<>(blocked); candidates.add(80000020); candidates.add(1001003);
        assertEquals(Set.of(80000020,1001003),HeroicPetRules.allowedSetSkills(WorldType.Reboot,candidates));
        assertEquals(candidates,HeroicPetRules.allowedSetSkills(WorldType.Normal,candidates));
        assertEquals(53,blocked.size());
    }
    @Test public void heroicLunaActivationAndReplacementNeverGrantAttack() {
        Char chr=player(WorldType.Reboot);
        Pet one=add(chr,5002423,0),two=add(chr,5002424,1),three=add(chr,5002425,2);
        assertEquals(0,attack(chr));
        remove(chr,three); remove(chr,two); HeroicPetRules.reconcile(chr);
        assertEquals(0,attack(chr));
        remove(chr,one); add(chr,5002254,0); chr.initBaseStats(); HeroicPetRules.reconcile(chr);
        assertEquals(0,attack(chr));
        assertTrue(chr.getSkills().stream().noneMatch(s->blocked.contains(s.getSkillId())));
    }
    @Test public void staleSavedLunaRecordsAreRemovedAtRebuildWithoutLosingUnrelatedSkills() {
        Char chr=player(WorldType.Reboot);
        for(int id:List.of(80000840,80000841,80000842)) chr.addSkill(id,1,1);
        Skill unrelated=new Skill(); unrelated.setSkillId(123456); unrelated.setCurrentLevel(7); chr.getSkills().add(unrelated);
        chr.initBaseStats(); chr.initBaseStats();
        assertEquals(0,attack(chr)); assertSame(unrelated,chr.getSkill(123456));
        assertEquals(1,chr.getSkills().size());
    }
    @Test public void allowedSetReconcilesThreeToTwoToOneAndRelog() {
        Char chr=player(WorldType.Reboot);
        Pet one=add(chr,5000243,0),two=add(chr,5000244,1),three=add(chr,5000245,2);
        assertEquals(15,attack(chr));
        remove(chr,three); assertEquals(8,attack(chr));
        remove(chr,two); assertEquals(3,attack(chr));
        chr.getSkills().clear(); chr.getPets().clear(); // persisted activeState survives relog, live pets rebuild later
        chr.initBaseStats(); assertEquals(3,attack(chr));
        HeroicPetRules.reconcile(chr); HeroicPetRules.reconcile(chr); assertEquals(3,attack(chr));
        one.getItem().setActiveState((byte)0); chr.initBaseStats(); assertEquals(0,attack(chr));
    }
    @Test public void expiredPetCannotRestoreSetBonusesFromStaleActiveState() {
        Char chr=player(WorldType.Reboot);Pet pet=add(chr,5000243,0);assertEquals(3,attack(chr));
        pet.getItem().setDateDead(FileTime.fromEpochMillis(ResetClock.millis()-1000));
        chr.initBaseStats();assertEquals(0,attack(chr));
    }
    @Test public void threePetsStillSummonWithoutPetSnackAndExpiredPetStaysAsDoll() {
        GameDataAssume.wz();
        Char chr=player(WorldType.Reboot);var field=new net.swordie.ms.world.field.Field(100000000){@Override public FieldInfo getInfo(){return new FieldInfo(100000000);}};
        field.setChannelInstance(new Channel(WorldId.Bera,1));chr.setField(field);
        chr.setPosition(new Position(0,0));chr.setIgnoredItems(Set.of());
        for(int i=0;i<3;i++){Pet pet=add(chr,5000243+i,i);pet.getItem().setName("Pet");remove(chr,pet);}
        assertEquals(0,chr.getCashInventory().getQuantity(5460000));
        var client=new Client(null,new byte[4],new byte[4]);client.setChr(chr);
        for(int slot=1;slot<=3;slot++){
            var bytes=java.nio.ByteBuffer.allocate(6).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(0).putShort((short)slot).array();
            PetHandler.handleUserActivatePetRequest(client,new InPacket(bytes));
        }
        assertEquals(3,chr.getPets().size());var expired=(PetItem)chr.getCashInventory().getItemBySlot(1);
        expired.setDateDead(FileTime.fromEpochMillis(ResetClock.millis()-1000));
        HeroicPetLife.expire(chr);assertEquals(2,chr.getPets().size());assertEquals(0,expired.getActiveState());assertTrue(chr.getCashInventory().getItems().contains(expired));
        var bytes=java.nio.ByteBuffer.allocate(6).order(java.nio.ByteOrder.LITTLE_ENDIAN).putInt(0).putShort((short)1).array();
        PetHandler.handleUserActivatePetRequest(client,new InPacket(bytes));assertEquals(2,chr.getPets().size());
    }
    @Test public void ordinaryCapabilitiesAndPricesArePreserved() {
        Char chr=player(WorldType.Reboot); Pet pet=add(chr,5002423,0);
        long price=PetPackageModule.getPrice(5002423);
        int flags=pet.getItem().getPetSkill();
        HeroicPetRules.reconcile(chr);
        assertEquals(flags,pet.getItem().getPetSkill());
        assertTrue(pet.getItem().hasPetSkill(PetSkill.ITEM_PICKUP));
        assertTrue(pet.getItem().hasPetSkill(PetSkill.AUTO_MOVE));
        assertTrue(pet.getItem().hasPetSkill(PetSkill.EXPANDED_AUTO_MOVE));
        assertEquals(1001003,pet.getItem().getAutoBuffSkill()); assertEquals(2001002,pet.getItem().getAutoBuffSkill2());
        assertEquals(price,PetPackageModule.getPrice(5002423));
    }
    @Test public void interactiveActivationAndReconciliationKeepExistingEffects() {
        Char chr=player(WorldType.Normal); add(chr,5002423,0); add(chr,5002424,1); add(chr,5002425,2);
        assertEquals(36,attack(chr)); // levels 1-3 together (8 + 10 + 18), as GMS lists a set's reached levels
        HeroicPetRules.reconcile(chr); chr.initBaseStats(); assertEquals(36,attack(chr));
    }
    @Test public void petShopMenuUsesWorldSpecificBenefits() throws Exception {
        try (var py=new org.python.util.PythonInterpreter()) {
            String script=Files.readString(Path.of("scripts/npc/petPackage.py"));
            py.compile(script,"petPackage.py");
            py.exec("class Capture:\n    def sendNext(self,text): self.text=text; return -1\nsm=Capture()\n");
            for (WorldType type:List.of(WorldType.Reboot,WorldType.Normal)) {
                py.set("chr",player(type)); py.exec(script);
                String note=py.eval("TIER_NOTES['LUNA']").toString();
                assertEquals(type==WorldType.Reboot,note.contains("unavailable in Heroic"));
                assertEquals(type==WorldType.Normal,note.contains("+8 to +18"));
                assertFalse(py.eval("sm.text").toString().contains("\\r\\n"));
            }
        }
    }

}
