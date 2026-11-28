package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import org.junit.*;
import java.lang.reflect.Field;
import java.util.*;
import static org.junit.Assert.*;

public class HeroicPassivesTest {
    @Rule public StandInDatabase db = new StandInDatabase();
    private Field offsets;
    private Object savedOffsets;
    private final Map<Integer, SkillInfo> savedInfo = new HashMap<>();
    private static final int MARKER = 80000186, PASSIVE = 80000187;
    @Before public void localWzFixture() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        for (int id : List.of(MARKER, PASSIVE)) {
            testOffsets.put(id, 0);
            savedInfo.put(id, SkillData.getSkillInfos().get(id));
            SkillInfo si = new SkillInfo();
            si.setSkillId(id); si.setRootId(800001); si.setMaxLevel(id == MARKER ? 1 : 300);
            if (id == PASSIVE) {
                si.setPsd(true);
                // Extracted from local v271 Skill_00008/800001.img.xml, not a corrected retail formula.
                si.getSkillStatInfo().put(SkillStat.mhpX, "200");
                si.getSkillStatInfo().put(SkillStat.mmpX, "100");
                si.getSkillStatInfo().put(SkillStat.padX, "5");
                si.getSkillStatInfo().put(SkillStat.madX, "5");
                String fd = "15-(d(x/300)*10)+(d(x/100)*5)+(d(x/150)*5)+(d(x/200)*5)+(d(x/250)*10)";
                si.getSkillStatInfo().put(SkillStat.mdR, fd);
                si.getSkillStatInfo().put(SkillStat.pdR, fd);
            }
            SkillData.getSkillInfos().put(id, si);
        }
        offsets.set(null, testOffsets);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of());
    }
    @After public void restore() throws Exception {
        FeatureOverrides.clear();
        offsets.set(null, savedOffsets);
        savedInfo.forEach((id, si) -> {
            if (si == null) SkillData.getSkillInfos().remove(id);
            else SkillData.getSkillInfos().put(id, si);
        });
    }
    private Char player(WorldType type, int level) {
        Char chr = WorldTestUtil.player(type);
        chr.setSkills(Set.of());
        chr.getAvatarData().getCharacterStat().setLevel((short) level);
        return chr;
    }
    @Test public void requiredSkillsCoverEveryBoundary() {
        for (int level : new int[]{1,99,100,149,150,199,200,249,250,300}) {
            assertEquals(Map.of(MARKER, 1, PASSIVE, 1), HeroicPassives.requiredSkills(WorldType.Reboot, level));
            assertTrue(HeroicPassives.requiredSkills(WorldType.Normal, level).isEmpty());
            assertEquals(level, HeroicPassives.statLevel(level));
        }
        assertEquals(1, HeroicPassives.statLevel(0));
        assertEquals(300, HeroicPassives.statLevel(301));
    }
    @Test public void creationWithoutClientUsesExplicitWorldAndDoesNotSendPackets() {
        Char chr = player(WorldType.Normal, 1);
        HeroicPassives.sync(chr, WorldType.Reboot);
        assertEquals(1, chr.getSkill(PASSIVE).getCurrentLevel());
        assertEquals(1, chr.getSkill(MARKER).getCurrentLevel());
    }
    @Test public void loginRepairsMissingSkillsWithoutRequiringALevelUp() {
        Char chr = player(WorldType.Reboot, 250);
        HeroicPassives.sync(chr);
        assertEquals(1, chr.getSkill(PASSIVE).getCurrentLevel());
        assertEquals(1, chr.getSkill(MARKER).getCurrentLevel());
        assertEquals(List.of(45), chr.getNonAddBaseStats().get(BaseStat.fd));
    }
    @Test public void repeatedSyncAndLevelChangesDoNotStackStatsOrLoseOtherSkills() {
        Char chr = player(WorldType.Reboot, 1);
        Skill unrelated = new Skill(); unrelated.setSkillId(123456); unrelated.setCurrentLevel(7);
        chr.getSkills().add(unrelated);
        int[] levels = {1,99,100,149,150,199,200,249,250,300};
        // The actual local formula agrees with the official v251 bands through v271.
        int[] localFd = {15,15,20,20,25,25,35,35,45,45};
        for (int i = 0; i < levels.length; i++) {
            chr.getAvatarData().getCharacterStat().setLevel((short) levels[i]);
            HeroicPassives.sync(chr); HeroicPassives.sync(chr);
            assertEquals(1, chr.getSkill(PASSIVE).getCurrentLevel());
            assertEquals(3, chr.getSkills().size());
            assertSame(unrelated, chr.getSkill(123456));
            assertEquals(Long.valueOf(200), chr.getBaseStats().get(BaseStat.mhp));
            assertEquals(Long.valueOf(100), chr.getBaseStats().get(BaseStat.mmp));
            assertEquals(Long.valueOf(5), chr.getBaseStats().get(BaseStat.pad));
            assertEquals(Long.valueOf(5), chr.getBaseStats().get(BaseStat.mad));
            assertEquals("level " + levels[i], List.of(localFd[i]), chr.getNonAddBaseStats().get(BaseStat.fd));
            assertEquals(localFd[i], SkillData.getSkillInfoById(PASSIVE).getValue(SkillStat.pdR, levels[i]));
            assertEquals(localFd[i], SkillData.getSkillInfoById(PASSIVE).getValue(SkillStat.mdR, levels[i]));
        }
    }
    @Test public void interactiveSkillsRemainUntouched() {
        Char chr = player(WorldType.Normal, 200);
        HeroicPassives.sync(chr);
        assertTrue(chr.getSkills().isEmpty());
        assertTrue(chr.getBaseStats().isEmpty());
    }
    @Test public void actualRebirthResetsOnlyTheLevelBasedHeroicPassive() {
        GameDataAssume.wz();
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(
                ServerFeatures.Feature.REBIRTH,true,
                ServerFeatures.Feature.REBIRTH_RESET_STATS,true,
                ServerFeatures.Feature.SWORDIE_COINS,false));
        try {
            Char chr=player(WorldType.Reboot,255);
            chr.setUser(new User());
            chr.getAvatarData().getCharacterStat().setJob(112);
            chr.getAvatarData().getCharacterStat().setHp(50);
            var field=new net.swordie.ms.world.field.Field(100000000);
            field.setChannelInstance(new Channel(WorldId.Bera,1));
            chr.setField(field);
            Skill unrelated=new Skill();unrelated.setSkillId(123456);unrelated.setCurrentLevel(7);chr.getSkills().add(unrelated);
            HeroicPassives.sync(chr);
            assertEquals(1,chr.getSkill(PASSIVE).getCurrentLevel());
            assertEquals(List.of(45),chr.getNonAddBaseStats().get(BaseStat.fd));
            assertTrue(RebirthModule.rebirth(chr));
            assertEquals(10,chr.getLevel());assertEquals(1,chr.getSkill(PASSIVE).getCurrentLevel());
            assertEquals(List.of(15),chr.getNonAddBaseStats().get(BaseStat.fd));
            assertSame(unrelated,chr.getSkill(123456));
        } finally {FeatureOverrides.clear();}
    }

}
