package net.swordie.ms.client.character.familiar;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.life.Familiar;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class FamiliarPolicyTest {
    @Rule public StandInDatabase db=new StandInDatabase();
    @Before public void bera(){FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());}
    @After public void restore(){FeatureOverrides.clear();}
    private Char player(WorldType world){
        var chr=WorldTestUtil.player(world);
        chr.getFamiliarCodexManager().setFamiliars(new HashSet<>());
        return chr;
    }
    private void official(){FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE,true));}
    private Familiar familiar(Char chr,int id){
        var f=new Familiar(100100,"",chr,0);f.setId(id);chr.addFamiliar(f);return f;
    }
    @Test public void everyPresetKeepsConveniencesUnlessExplicitlyEnabled(){
        for(var preset:ServerFeatures.Preset.values())assertEquals(false,preset.getValues().get(ServerFeatures.Feature.HEROIC_FAMILIAR_OFFICIAL_LIKE));
        var chr=player(WorldType.Reboot);assertFalse(FamiliarPolicy.officialLike(chr));
        official();assertTrue(FamiliarPolicy.officialLike(chr));assertFalse(FamiliarPolicy.officialLike(player(WorldType.Normal)));
    }
    @Test public void registrationStartsAtOneOnlyForOptedInHeroic(){
        official();var chr=player(WorldType.Reboot);var f=familiar(chr,1);
        assertEquals(1,f.getLevel());assertFalse(f.levelToCap());assertEquals(1,f.getLevel());
        assertEquals(5,familiar(player(WorldType.Normal),2).getLevel());
        FeatureOverrides.setWorld(WorldId.Bera.getVal(),Map.of());assertEquals(5,familiar(player(WorldType.Reboot),3).getLevel());
    }
    @Test public void changingModePreservesExistingLevelsAndSlotUnlocks(){
        GameDataAssume.wz();
        var chr=player(WorldType.Reboot);var f=familiar(chr,1);
        chr.getQuestManager().getQuests().put(64996,new Quest(64996,QuestStatus.Completed));
        official();assertFalse(f.levelToCap());assertEquals(5,f.getLevel());assertEquals(3,FamiliarPolicy.summonSlots(chr));
        var fresh=player(WorldType.Reboot);fresh.getFamiliarCodexManager().initQuestsForSlots();
        assertEquals(1,FamiliarPolicy.summonSlots(fresh));assertFalse(fresh.getQuestManager().hasQuestCompleted(64996));
    }
    @Test public void setupAndSavedPresetsCannotUseLockedDuplicateOrForeignSlots(){
        GameDataAssume.wz();
        official();var chr=player(WorldType.Reboot);familiar(chr,11);familiar(chr,12);familiar(chr,13);
        assertArrayEquals(new int[]{11,0,0},FamiliarPolicy.filterSetup(chr,new int[]{11,12,13}));
        chr.getQuestManager().getQuests().put(65456,new Quest(65456,QuestStatus.Completed));
        assertEquals(2,FamiliarPolicy.summonSlots(chr));
        assertArrayEquals(new int[]{11,0,0},FamiliarPolicy.filterSetup(chr,new int[]{11,11,13}));
        FamiliarPresets.setFamiliarPreset(chr,1,new int[]{12,999,13});FamiliarPresets.selectFamiliarPreset(chr,1);
        assertArrayEquals(new int[]{12,0,0},chr.getFamiliarCodexManager().getActiveFamiliars());
        assertEquals(1,chr.getFamiliarCodexManager().getActiveFamiliarsToSummon().size());
    }
    @Test public void officialExpUsesV271ThresholdsAndNeverTheCustomCurve(){
        official();var f=familiar(player(WorldType.Reboot),1);
        assertEquals(300,f.getLvMaxExp());f.setLevel(2);assertEquals(600,f.getLvMaxExp());
        f.setLevel(3);assertEquals(1200,f.getLvMaxExp());f.setLevel(4);assertEquals(2400,f.getLvMaxExp());
        assertEquals(2600,FamiliarPolicy.experienceRequired(5));assertEquals(2800,FamiliarPolicy.experienceRequired(6));
        assertThrows(IllegalArgumentException.class,()->FamiliarPolicy.experienceRequired(0));
    }
    @Test public void officialModeDisablesAutomaticRegistrationAndBulkExtraction(){
        official();var chr=player(WorldType.Reboot);
        assertFalse(chr.getFamiliarCodexManager().registerCard(2870000,1));
        assertArrayEquals(new int[]{0,0},chr.getFamiliarCodexManager().extractDuplicates());
    }
    @Test public void onlyServerConfirmedKillsWhileSummonedGiveOneExp(){
        official();var chr=player(WorldType.Reboot);var f=familiar(chr,1);var field=new Field(100000000);field.setChannelInstance(new Channel(WorldId.Bera,1));chr.setField(field);f.setField(field);
        chr.getFamiliarCodexManager().setActiveFamiliars(new int[]{1,0,0});
        var mob=new Mob(100100){@Override public boolean isDead(){return true;}};mob.setField(field);
        FamiliarPolicy.onKill(chr,mob);assertEquals(0,f.getLvExp());
        chr.getFamiliarCodexManager().setFamiliarsSummoned(true);
        var alive=new Mob(100100);alive.setField(field);FamiliarPolicy.onKill(chr,alive);assertEquals(0,f.getLvExp());
        f.setLvExp(299);FamiliarPolicy.onKill(chr,mob);assertEquals(2,f.getLevel());assertEquals(0,f.getLvExp());
        FamiliarPolicy.onKill(chr,mob);assertEquals(1,f.getLvExp());
        var elsewhere=new Field(100000001);mob.setField(elsewhere);FamiliarPolicy.onKill(chr,mob);assertEquals(1,f.getLvExp());
    }
}
