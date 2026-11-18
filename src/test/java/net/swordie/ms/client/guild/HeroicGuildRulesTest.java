package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.*;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.client.guild.result.GuildResult;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.social.module.GuildModule;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.*;
import net.swordie.ms.world.*;
import org.junit.*;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicGuildRulesTest {
    @Rule public StandInDatabase db=new StandInDatabase();
    private final Map<Integer,SkillInfo> old=new HashMap<>();
    private java.lang.reflect.Field offsets;
    private Object oldOffsets;
    private List<String[]> rows;
    @Before public void fixture() throws Exception {
        try(var in=getClass().getResourceAsStream("/heroic-v271/guild-skills.tsv")){
            rows=new String(in.readAllBytes(),java.nio.charset.StandardCharsets.UTF_8).lines()
                    .filter(l->!l.startsWith("#")&&!l.startsWith("world")&&!l.isBlank()).map(l->l.split("\\t",-1)).toList();
        }
        offsets=SkillData.class.getDeclaredField("skillOffsets");offsets.setAccessible(true);oldOffsets=offsets.get(null);
        var map=new HashMap<Integer,Integer>();
        if(oldOffsets!=null)map.putAll((Map<Integer,Integer>)oldOffsets);
        for(var row:rows) {
            int id=Integer.parseInt(row[1]);if(old.containsKey(id))continue;
            old.put(id,SkillData.getSkillInfos().get(id));map.put(id,0);
            var si=new SkillInfo();si.setSkillId(id);si.setRootId(9100);si.setMaxLevel(Integer.parseInt(row[2]));
            si.setPsd(id/1000==91000);
            for(String value:row[5].split(",")) {
                String[] kv=value.split("=");try{si.getSkillStatInfo().put(SkillStat.valueOf(kv[0]),kv[1]);}catch(IllegalArgumentException ignored){}
            }
            for(String value:row[4].split(","))if(!value.isEmpty()){
                String[] kv=value.split("=");si.getReqSkills().put(Integer.parseInt(kv[0]),Integer.parseInt(kv[1]));
            }
            SkillData.getSkillInfos().put(id,si);
        }
        offsets.set(null,map);
    }
    @After public void restore() throws Exception {
        offsets.set(null,oldOffsets);old.forEach((id,v)->{if(v==null)SkillData.getSkillInfos().remove(id);else SkillData.getSkillInfos().put(id,v);});
    }
    private Guild guild(WorldType type) {
        Guild g=new Guild(true){@Override public WorldType getWorldType(){return type;}};
        g.setId(100);g.setLevel(30);g.setMembers(new HashSet<>());g.setSkills(new HashMap<>());return g;
    }
    private Char player(WorldType type,Guild g) {
        Char c=WorldTestUtil.player(type);c.setSkills(Set.of());c.setGuild(g);return c;
    }
    private GuildSkill add(Guild g,int id,int level) {
        GuildSkill s=new GuildSkill();s.setSkillID(id);s.setLevel(level);g.addGuildSkill(s);return s;
    }
    @Test public void definitionsMatchIndependentWorldCapsAndPrerequisites() {
        for(var world:List.of(WorldType.Normal,WorldType.Reboot)) {
            var defs=HeroicGuildRules.definitions(world);String label=world==WorldType.Reboot?"heroic":"interactive";
            assertEquals(rows.stream().filter(r->r[0].equals(label)).count(),defs.size());
            for(var row:rows)if(row[0].equals(label)) {
                var d=defs.get(Integer.parseInt(row[1]));assertNotNull(d);
                assertEquals(Integer.parseInt(row[2]),d.maxLevel());assertEquals(Integer.parseInt(row[3]),d.requiredGuildLevel());
                var req=new HashMap<Integer,Integer>();
                if(!row[4].isEmpty())for(var token:row[4].split(",")){var kv=token.split("=");req.put(Integer.parseInt(kv[0]),Integer.parseInt(kv[1]));}
                assertEquals(req,d.prerequisites());
            }
        }
        assertEquals(1,HeroicGuildRules.definitions(WorldType.Reboot).get(91000016).maxLevel());
        assertFalse(HeroicGuildRules.definitions(WorldType.Reboot).containsKey(91000035));
        for(int id:new int[]{91000012,91000014,91000035,91000038,91000041,91000043})
            assertFalse(HeroicGuildRules.allows(WorldType.Reboot,id,1));
        assertFalse(HeroicGuildRules.allows(WorldType.Reboot,91000016,2));
    }
    @Test public void unavailableAndOverCapSkillsNeverSpendPoints() {
        Guild g=guild(WorldType.Reboot);Char c=player(WorldType.Reboot,g);
        for(int id:new int[]{91000012,91000035,91000043})GuildModule.increaseGuildSkillLevel(c,g,id);
        assertEquals(0,g.getSpentSp());assertTrue(g.getSkills().isEmpty());
        GuildModule.setGuildSkillLevel(c,g,91000016,11);
        assertEquals(0,g.getSpentSp());assertTrue(g.getSkills().isEmpty());
        GuildModule.increaseGuildSkillLevel(c,g,91000016);
        assertEquals(1,g.getSkillById(91000016).getLevel());assertEquals(1,g.getSpentSp());
        GuildModule.increaseGuildSkillLevel(c,g,91000016);assertEquals(1,g.getSpentSp());
    }
    @Test public void bothSpecialPowersInHistorySupplyOnlyHeroicVariant() {
        Guild g=guild(WorldType.Reboot);Char c=player(WorldType.Reboot,g);
        add(g,91000016,1);add(g,91000035,1);add(g,91000012,1);add(g,91000043,5);
        assertEquals(25,GuildModule.getStarForceBonus(c));assertEquals(30,GuildModule.getArcaneForceBonus(c,1));
        assertEquals(0,GuildModule.getArcaneForceBonus(c,0));assertEquals(1,g.getSpentSp());
        assertEquals(Set.of(91000016),g.getVisibleSkills().keySet());assertEquals(4,g.getSkills().size());
    }
    @Test public void repeatedRebuildAndLeavePreserveUnrelatedSkills() {
        Guild g=guild(WorldType.Reboot);Char c=player(WorldType.Reboot,g);
        add(g,91000042,1);add(g,91000028,1);
        Skill other=new Skill();other.setSkillId(123456);other.setCurrentLevel(7);c.getSkills().add(other);
        for(int i=0;i<3;i++){c.initBaseStats();assertEquals(Long.valueOf(10),c.getBaseStats().get(BaseStat.pad));}
        GuildModule.dropGuildStats(c,g);c.setGuild(null);assertEquals(Long.valueOf(0),c.getBaseStats().get(BaseStat.pad));
        c.setGuild(g);c.initBaseStats();assertEquals(Long.valueOf(10),c.getBaseStats().get(BaseStat.pad));
        assertSame(other,c.getSkill(123456));assertEquals(7,other.getCurrentLevel());
    }
    @Test public void interactiveHistoricalMappingRemainsUnfiltered() {
        Guild g=guild(WorldType.Normal);Char c=player(WorldType.Normal,g);
        add(g,91000028,1);add(g,91000042,1);add(g,91000035,1);
        c.initBaseStats();assertEquals(Long.valueOf(16),c.getBaseStats().get(BaseStat.pad));
        assertEquals(15,GuildModule.getStarForceBonus(c));assertEquals(3,g.getVisibleSkills().size());
    }
    @Test public void resetPacketListsOnlyVisibleSkillsWithMatchingCount() {
        Guild g=guild(WorldType.Reboot);add(g,91000012,1);add(g,91000016,1);
        OutPacket out=new OutPacket();GuildResult.resetSkillDone(g,List.copyOf(g.getVisibleSkills().keySet()),0).encode(out);InPacket in=new InPacket(out.getData());
        in.decodeInt();assertEquals(100,in.decodeInt());assertEquals(1,in.decodeInt());assertEquals(91000016,in.decodeInt());
        assertEquals(0,in.decodeShort());
    }
    @Test public void unavailableLegacyMovementCannotUseTheScriptRoute() {
        Guild g=guild(WorldType.Reboot);Char c=player(WorldType.Reboot,g);
        GuildMember gm=new GuildMember(g);gm.setChr(c);gm.setCharID(c.getId());gm.setGrade(1);
        g.getMembers().add(gm);add(g,91001017,1);
        assertEquals("You can't use that guild skill.",GuildModule.useMoveSkill(c,91001017,999));
    }
    @Test public void guildLevelAndPrerequisitesGateLearningAndEffectsMatchData() {
        Guild g=guild(WorldType.Reboot);Char c=player(WorldType.Reboot,g);g.setLevel(4);
        GuildModule.increaseGuildSkillLevel(c,g,91000042);assertTrue(g.getSkills().isEmpty());
        g.setLevel(30);GuildModule.increaseGuildSkillLevel(c,g,91000017);assertTrue(g.getSkills().isEmpty());
        add(g,91000029,1);GuildModule.increaseGuildSkillLevel(c,g,91000017);
        assertEquals(1,g.getSkillById(91000017).getLevel());
        for(int[] pair:new int[][]{{91000042,10},{91000044,13},{91000017,15}}) {
            assertEquals(Map.of(BaseStat.pad,pair[1],BaseStat.mad,pair[1]),
                    HeroicGuildRules.definitions(WorldType.Reboot).get(pair[0]).maxLevelStats());
            assertEquals(pair[1],SkillData.getSkillInfoById(pair[0]).getValue(SkillStat.padX,1));
            assertEquals(pair[1],SkillData.getSkillInfoById(pair[0]).getValue(SkillStat.madX,1));
        }
    }
    // v271's Guild window has no control to learn a normal skill: they come with the guild level, like Noblesse
    @Test public void normalSkillsComeWithTheGuildLevel() {
        Guild g=guild(WorldType.Reboot);g.setLevel(10);
        g.syncLevelSkills(false);
        for(int id:new int[]{91000011,91000026,91000027,91000016,91000042,91001016,91000008,91000029})
            assertEquals(id+"",1,g.getSkillById(id).getLevel());
        for(int id:new int[]{91000044,91000015,91000033,91000017,91000028,91000035})
            assertNull(id+"",g.getSkillById(id));
    }
    @Test public void interactiveGuildsGetTheInteractiveSet() {
        Guild g=guild(WorldType.Normal);g.setLevel(5);
        g.syncLevelSkills(false);
        for(int id:new int[]{91000011,91000026,91000027,91000028,91000035,91001016})
            assertEquals(id+"",1,g.getSkillById(id).getLevel());
        for(int id:new int[]{91000016,91000042,91000008})
            assertNull(id+"",g.getSkillById(id));
    }
    // Skill.wz 9100.img/91001036 reqGuildLv 30; GMS v272 level-30 guilds hold it at 1 (Erel Light.txt 18:52:48.327)
    @Test public void levelThirtyBringsTheDemonMountInBothWorlds() {
        for(var world:List.of(WorldType.Normal,WorldType.Reboot)) {
            Guild g=guild(world);g.setLevel(29);g.syncLevelSkills(false);
            assertNull(world+"",g.getSkillById(91001036));
            g.setLevel(30);g.syncLevelSkills(false);
            assertEquals(world+"",1,g.getSkillById(91001036).getLevel());
        }
    }
    @Test public void aLevelUpGrantsThatLevelsSkills() {
        Guild g=guild(WorldType.Reboot);g.setLevel(4);g.syncLevelSkills(false);
        assertNull(g.getSkillById(91000042));
        g.addGuildPoints(GameConstants.getExpRequiredForNextGuildLevel(4)-g.getPoints());
        assertEquals(5,g.getLevel());assertEquals(1,g.getSkillById(91000042).getLevel());
    }
    // at server start the guild's world isn't registered yet, so the starting world gives its own type
    @Test public void aStartingWorldSyncsItsGuildsWithItsOwnType() {
        Guild g=new Guild(true);g.setId(101);g.setLevel(5);g.setMembers(new HashSet<>());g.setSkills(new HashMap<>());
        g.syncLevelSkills(WorldType.Reboot,false);
        assertEquals(1,g.getSkillById(91000042).getLevel());assertNull(g.getSkillById(91000028));
    }
}
