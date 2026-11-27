package net.swordie.ms.client.character.skills.vmatrix;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterMutation;
import net.swordie.ms.client.character.RebirthModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.union.Union;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.field.Field;
import org.junit.*;

import java.util.Collections;
import java.util.Map;

import static org.junit.Assert.*;

/** A rebirth takes the equipped Special Node off; an unequip that can't be saved leaves it on and the rebirth goes on. */
public class SpecialNodeRebirthTest {
    private static final int FATAL_STRIKE = 30000023, FATAL_STRIKE_BUFF = 400007013;
    private static final String NODE_WRITE = "INSERT INTO heroic_matrix_special_nodes";
    @Rule public StandInDatabase db = new StandInDatabase();
    private static final int HEROIC_MARKER = 80000186, HEROIC_PASSIVE = 80000187;
    private final Map<Integer, SkillInfo> savedInfo = new java.util.HashMap<>();
    private java.lang.reflect.Field offsets;
    private Object savedOffsets;

    @Before public void setup() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new java.util.HashMap<>();
        if (savedOffsets != null) testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        for (int id : new int[]{FATAL_STRIKE_BUFF, HEROIC_MARKER, HEROIC_PASSIVE}) {
            testOffsets.put(id, 0);
            savedInfo.put(id, SkillData.getSkillInfos().get(id));
            var info = new SkillInfo();
            info.setSkillId(id);
            info.setRootId(id / 100);
            info.setMaxLevel(id == HEROIC_PASSIVE ? 300 : 1);
            info.setPsd(id == HEROIC_PASSIVE);
            SkillData.getSkillInfos().put(id, info);
        }
        offsets.set(null, testOffsets);
        V271Matrix.loadFrom(new WzFile("src/test/resources/heroic-v271/matrix/Etc.wz").getChild("VCore.img"));
        db.answer("FROM characters ch JOIN accounts", Collections.singletonList(101));
        db.answer("SELECT id FROM skills", Collections.singletonList(7L));
        db.answer("SELECT id FROM quests", Collections.singletonList(8L));
    }

    @After public void restore() throws Exception {
        FeatureOverrides.clear();
        offsets.set(null, savedOffsets);
        savedInfo.forEach((id, info) -> {
            if (info == null) SkillData.getSkillInfos().remove(id);
            else SkillData.getSkillInfos().put(id, info);
        });
    }

    private Char withFatalStrikeOn() {
        Char chr = WorldTestUtil.player(WorldType.Reboot);
        chr.setUserId(301);
        chr.getAvatarData().getCharacterStat().setJob(112);
        chr.getAvatarData().getCharacterStat().setLevel((short) 255);
        chr.getAvatarData().getCharacterStat().setHp(50);
        chr.getQuestManager().getQuests().put(QuestConstants.FIFTH_JOB_QUEST,
                new Quest(QuestConstants.FIFTH_JOB_QUEST, QuestStatus.Completed));
        var points = new Quest(V271Matrix.POINT_QUEST, QuestStatus.Started);
        points.setQrValue("vPoint=0;vMig=1");
        chr.getQuestManager().getQuests().put(V271Matrix.POINT_QUEST, points);
        Skill skill = SkillData.getSkillDeepCopyById(FATAL_STRIKE_BUFF);
        skill.setCurrentLevel(1);
        chr.addSkill(skill);
        long expiry = ResetClock.millis() + 86_400_000L;
        CharacterMutation.LOCK.lock();
        try {
            V271SpecialNodes.publish(chr, Map.of(FATAL_STRIKE, new V271SpecialNodes.Owned(FATAL_STRIKE, expiry, true)));
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        return chr;
    }

    private static boolean nodeOn(Char chr) {
        return V271SpecialNodes.owned(chr).get(FATAL_STRIKE).active();
    }

    private int failedWrites() {
        return (int) db.events.stream().filter("failed"::equals).count();
    }

    @Test public void unequipTakesTheNodeOffAndKeepsItOwned() {
        Char chr = withFatalStrikeOn();
        assertTrue(V271Matrix.unequipActiveSpecial(chr));
        assertFalse(nodeOn(chr));
        assertEquals(0, chr.getSkillLevel(FATAL_STRIKE_BUFF));
    }

    @Test public void aRolledBackUnequipIsTriedOnceMoreThenReported() {
        db.failOn(NODE_WRITE);
        Char chr = withFatalStrikeOn();
        assertFalse(V271Matrix.unequipActiveSpecial(chr));
        assertEquals(2, failedWrites());
        assertTrue(nodeOn(chr));
        assertEquals(1, chr.getSkillLevel(FATAL_STRIKE_BUFF));
    }

    @Test public void anExpiredNodeOnAnotherWorldIsLeftAlone() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        var record = new Quest(V271Matrix.POINT_QUEST, QuestStatus.Started);
        record.setQrValue("vPoint=0;vMig=1;sp" + FATAL_STRIKE + "=" + (ResetClock.millis() - 60_000L) + ";spOn=" + FATAL_STRIKE);
        chr.getQuestManager().getQuests().put(V271Matrix.POINT_QUEST, record);
        assertTrue(V271Matrix.unequipActiveSpecial(chr));
        assertEquals(FATAL_STRIKE, chr.getQuestManager().getQuestById(V271Matrix.POINT_QUEST).getIntProperty("spOn"));
    }

    private static boolean reborn(Char chr) {
        GameDataAssume.wz();
        chr.setUser(new User());
        chr.getAccount().setUnion(new Union());
        chr.setJobHandler(new Job(chr) { public boolean isHandlerOfJob(short id) { return true; } });
        var field = new Field(100000000);
        field.setChannelInstance(new Channel(WorldId.Bera, 1));
        chr.setField(field);
        FeatureOverrides.setWorld(WorldId.Bera.getVal(), Map.of(ServerFeatures.Feature.REBIRTH, true,
                ServerFeatures.Feature.SWORDIE_COINS, false));
        return RebirthModule.rebirth(chr);
    }

    @Test public void rebirthGoesOnWhenTheNodeCantBeTakenOff() {
        db.failOn(NODE_WRITE);
        Char chr = withFatalStrikeOn();
        assertTrue(reborn(chr));
        assertEquals(10, chr.getLevel());
        assertTrue(nodeOn(chr));
    }

    @Test public void rebirthGoesOnWhenTheUnequipThrows() {
        Char chr = withFatalStrikeOn();
        CharacterMutation.LOCK.lock();
        try {
            CharacterMutation.quarantine(chr);
        } finally {
            CharacterMutation.LOCK.unlock();
        }
        assertTrue(reborn(chr));
        assertEquals(10, chr.getLevel());
        assertTrue(nodeOn(chr));
    }
}
