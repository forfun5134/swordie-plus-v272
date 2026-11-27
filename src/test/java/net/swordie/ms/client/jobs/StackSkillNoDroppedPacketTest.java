package net.swordie.ms.client.jobs;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.adventurer.pirate.Cannoneer;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.jianghu.MoXuan;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.function.Function;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/** STACK_SKILL_REQUEST_RESULT has no 272 opcode: stack refills send no packet the client lacks. */
public class StackSkillNoDroppedPacketTest {

    private Char chr;
    private final List<OutPacket> sent = new ArrayList<>();

    @Before
    public void aCharacter() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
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

    private <T extends Job> T handler(Function<Char, T> create, int... skillIds) {
        for (int id : skillIds) {
            learn(id);
        }
        T job = create.apply(chr);
        chr.setJobHandler(job);
        return job;
    }

    private void assertNoDroppedPacket() {
        long n = sent.stream().filter(p -> p.getHeader() == OutHeader.STACK_SKILL_REQUEST_RESULT.getValue()).count();
        assertEquals(0, n);
    }

    @Test
    public void weaponAuraSendsNoPacketTheClientLacks() {
        learn(Job.WEAPON_AURA);
        Job.initWeaponAuraStack(chr);
        Job.addWeaponAuraStack(chr);
        assertNoDroppedPacket();
    }

    @Test
    public void cannoneerStacksSendNoPacketTheClientLacks() {
        Cannoneer c = handler(Cannoneer::new, Cannoneer.MONKEY_MORTAR, Cannoneer.HEXA_ROLLING_RAINBOW_2);
        c.fillStacksOnWaitingRoomEntry();
        c.increaseMonkeyMortar();
        c.increaseRollingRainbow();
        assertNoDroppedPacket();
    }

    @Test
    public void renRiotousHeartSendsNoPacketTheClientLacks() {
        Ren ren = handler(Ren::new, Ren.RIOTOUS_HEART);
        ren.fillStacksOnWaitingRoomEntry();
        assertTrue(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.RenPlumSwordForm3Stack));
        assertNoDroppedPacket();
    }

    @Test
    public void moXuanArrowFlightSendsNoPacketTheClientLacks() {
        MoXuan mo = handler(MoXuan::new, MoXuan.SECRET_ART_ARROW_FLIGHT);
        mo.fillStacksOnWaitingRoomEntry();
        mo.increaseArrowFlight();
        assertTrue(chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.StackOverTimeSkill));
        assertNoDroppedPacket();
    }
}
