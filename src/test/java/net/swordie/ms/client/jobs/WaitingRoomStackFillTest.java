package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.adventurer.archer.BowMaster;
import net.swordie.ms.client.jobs.adventurer.pirate.Buccaneer;
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.function.Function;

/** Entering a boss waiting room fills every stored-use skill the character has to its skill-data maximum. */
public class WaitingRoomStackFillTest {

    private Char chr;

    @Before
    public void aCharacter() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0; // gear and potential stats come from the database
            }
        };
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        chr.setField(new Field(100000000));
    }

    private void learn(int skillId) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(skill.getMaxLevel());
        chr.getSkills().add(skill);
    }

    private Job handler(Function<Char, Job> create, int skillId) {
        learn(skillId);
        Job job = create.apply(chr);
        chr.setJobHandler(job);
        return job;
    }

    private int stackOverTime() {
        return chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.StackOverTimeSkill).nOption;
    }

    @Test
    public void mightyMjolnirIsFilledToY() {
        handler(Paladin::new, Paladin.MIGHTY_MJOLNIR).fillStacksOnWaitingRoomEntry();
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.y, Paladin.MIGHTY_MJOLNIR), stackOverTime());
        Assert.assertTrue(stackOverTime() > 0);
    }

    @Test
    public void serpentVortexIsFilledToY() {
        handler(Buccaneer::new, Buccaneer.SERPENT_VORTEX).fillStacksOnWaitingRoomEntry();
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.y, Buccaneer.SERPENT_VORTEX), stackOverTime());
        Assert.assertTrue(stackOverTime() > 0);
    }

    @Test
    public void divinePunishmentIsFilledToY() {
        handler(Bishop::new, Bishop.DIVINE_PUNIHSMENT).fillStacksOnWaitingRoomEntry();
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.y, Bishop.DIVINE_PUNIHSMENT), stackOverTime());
        Assert.assertTrue(stackOverTime() > 0);
    }

    @Test
    public void cannonOfMassDestructionIsFilledToY() {
        handler(Cannoneer::new, Cannoneer.BIG_HUGE_GIGANTIC_ROCKET).fillStacksOnWaitingRoomEntry();
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.y, Cannoneer.BIG_HUGE_GIGANTIC_ROCKET), stackOverTime());
        Assert.assertTrue(stackOverTime() > 0);
    }

    @Test
    public void warpIsFilledToV() {
        handler(Kinesis::new, Kinesis.WARP).fillStacksOnWaitingRoomEntry();
        int charges = chr.getTemporaryStatManager().getOption(CharacterTemporaryStat.KinesisTeleport).nOption;
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.v, Kinesis.WARP), charges);
        Assert.assertTrue(charges > 0);
    }

    @Test
    public void silhouetteMirageGetsAllItsClonesWhileItIsOn() {
        Job bowMaster = handler(BowMaster::new, BowMaster.SILHOUETTE_MIRAGE);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option(1, BowMaster.SILHOUETTE_MIRAGE, 0);
        o.xOption = 0;
        tsm.putCharacterStatValue(CharacterTemporaryStat.SilhouetteMirage, o);

        bowMaster.fillStacksOnWaitingRoomEntry();

        int clones = tsm.getOption(CharacterTemporaryStat.SilhouetteMirage).xOption;
        Assert.assertEquals(chr.getSkillStatValue(SkillStat.x, BowMaster.SILHOUETTE_MIRAGE), clones);
        Assert.assertTrue(clones > 0);
    }

    @Test
    public void silhouetteMirageIsNotStartedByTheWaitingRoom() {
        handler(BowMaster::new, BowMaster.SILHOUETTE_MIRAGE).fillStacksOnWaitingRoomEntry();
        Assert.assertFalse(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.SilhouetteMirage));
    }

    @Test
    public void aSkillNotLearnedIsLeftAlone() {
        Job paladin = new Paladin(chr);
        chr.setJobHandler(paladin);
        paladin.fillStacksOnWaitingRoomEntry();
        Assert.assertFalse(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.StackOverTimeSkill));
    }
}
