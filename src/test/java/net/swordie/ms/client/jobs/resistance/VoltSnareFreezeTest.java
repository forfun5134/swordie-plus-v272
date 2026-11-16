package net.swordie.ms.client.jobs.resistance;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.world.field.Field;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;

/**
 * Volt Snare freezes the mobs that live through its hit (Wild Hunter.txt 19:30:00.485: three mobs hit, the one that
 * died gets nothing, the other two get MOB_BIND_REGISTER, MOB_FREEZE_EFFECT and a Freeze set n 1 r 33121042 with their
 * own hit delay, 678 and 748, as the set's delay).
 */
public class VoltSnareFreezeTest {

    private static final int DARK_CONSTRUCT = 8644703;
    private static final int MAX_HP = 1000;
    private static final short FIRST_DELAY = 678;
    private static final short SECOND_DELAY = 748;
    private static final int MOB_ID_OFFSET = Short.BYTES;
    private static final int FREEZE_STAT_OFFSET = MOB_ID_OFFSET + Integer.BYTES + 5 * Integer.BYTES;

    private static final int LETHE_FREEZE_MOB = 0x008faf3c;
    private static final int LETHE_CHR_ID = 0x00c71368;
    private static final int LETHE_FREEZE_SKILL = 192121042;
    private static final int LETHE_FREEZE_SECONDS = 20;
    private static final short LETHE_FREEZE_DELAY = 0x61;
    private static final String GMS_FREEZE_EFFECT = "3caf8f0000000000";
    private static final String GMS_FREEZE_SET = "3caf8f00000800000000000000000000000000000000000001000000d288730b2800000000000000000061000201";

    private final List<OutPacket> broadcast = new ArrayList<>();
    private WildHunter wildHunter;
    private Field field;

    @Before
    public void aWildHunterWithVoltSnare() {
        GameDataAssume.skills();
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        Skill snare = SkillData.getSkillDeepCopyById(WildHunter.VOLT_SNARE);
        snare.setCurrentLevel(snare.getMaxLevel());
        chr.setSkills(new HashSet<>());
        chr.getSkills().add(snare);
        field = new Field(993217531) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                broadcast.add(outPacket);
            }
        };
        chr.setField(field);
        wildHunter = new WildHunter(chr);
        MobData.addMob(new MobInfo(DARK_CONSTRUCT));
    }

    private Mob mob(int objectId) {
        Mob mob = new Mob(DARK_CONSTRUCT);
        mob.setObjectId(objectId);
        mob.setMaxHp(MAX_HP);
        mob.setHp(MAX_HP);
        mob.setField(field);
        return mob;
    }

    private static MobAttackInfo hit(Mob mob, long damage, short delay) {
        MobAttackInfo mai = new MobAttackInfo();
        mai.mob = mob;
        mai.mobId = mob.getObjectId();
        mai.totalDamage = damage;
        mai.hitDelay = delay;
        return mai;
    }

    private List<OutPacket> of(OutHeader header) {
        return broadcast.stream().filter(p -> p.getHeader() == header.getValue()).toList();
    }

    private static int intAt(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8 | (b[at + 2] & 0xff) << 16 | (b[at + 3] & 0xff) << 24;
    }

    private static int shortAt(byte[] b, int at) {
        return (b[at] & 0xff) | (b[at + 1] & 0xff) << 8;
    }

    @Test
    public void theMobsThatLiveAreFrozenFromTheirOwnHitDelay() {
        Mob dies = mob(1);
        Mob first = mob(2);
        Mob second = mob(3);
        AttackInfo ai = new AttackInfo();
        ai.skillId = WildHunter.VOLT_SNARE;
        ai.mobAttackInfo.add(hit(dies, MAX_HP, (short) 608));
        ai.mobAttackInfo.add(hit(first, MAX_HP / 2, FIRST_DELAY));
        ai.mobAttackInfo.add(hit(second, MAX_HP / 2, SECOND_DELAY));

        wildHunter.snare(ai);

        assertFalse(dies.getTemporaryStat().hasCurrentMobStat(MobStat.Freeze));
        int timeMs = SkillData.getSkillInfoById(WildHunter.VOLT_SNARE).getValue(SkillStat.time, 1) * 1000;
        for (Mob mob : List.of(first, second)) {
            Option freeze = mob.getTemporaryStat().getCurrentOptionsByMobStat(MobStat.Freeze);
            assertNotNull(freeze);
            assertEquals(1, freeze.nOption);
            assertEquals(WildHunter.VOLT_SNARE, freeze.rOption);
            assertEquals(timeMs, freeze.tOption);
        }
        List<OutPacket> sets = of(OutHeader.MOB_STAT_SET);
        assertEquals(2, sets.size());
        assertEquals(2, of(OutHeader.MOB_BIND_REGISTER).size());
        assertEquals(2, of(OutHeader.MOB_FREEZE_EFFECT).size());
        short[] delays = {FIRST_DELAY, SECOND_DELAY};
        for (int i = 0; i < sets.size(); i++) {
            byte[] b = sets.get(i).getData();
            assertEquals(i + 2, intAt(b, MOB_ID_OFFSET));
            assertEquals(1, intAt(b, FREEZE_STAT_OFFSET));
            assertEquals(WildHunter.VOLT_SNARE, intAt(b, FREEZE_STAT_OFFSET + Integer.BYTES));
            int delayAt = FREEZE_STAT_OFFSET + 2 * Integer.BYTES + Short.BYTES + 2 * Integer.BYTES;
            assertEquals(delays[i], shortAt(b, delayAt));
        }
    }
    @Test
    public void aFreezeGoesOutAsBindFreezeThenStatWithNoCasterId() {
        Mob mob = mob(LETHE_FREEZE_MOB);
        mob.getTemporaryStat().addStatOptionsAndBroadcast(caster(), MobStat.Freeze,
                new Option(1, LETHE_FREEZE_SKILL, LETHE_FREEZE_SECONDS), LETHE_FREEZE_DELAY);
        List<Integer> order = broadcast.stream().map(p -> (int) p.getHeader()).toList();
        assertEquals(List.of(OutHeader.MOB_BIND_REGISTER.getValue(), OutHeader.MOB_FREEZE_EFFECT.getValue(),
                OutHeader.MOB_STAT_SET.getValue()).stream().map(Integer::valueOf).toList(), order);
        assertEquals(GMS_FREEZE_EFFECT, hex(broadcast.get(1).getData()));
        String set = hex(broadcast.get(2).getData());
        assertEquals(GMS_FREEZE_SET, set.substring(0, GMS_FREEZE_SET.length()));
    }

    private Char caster() {
        Char chr = new Char();
        chr.setId(LETHE_CHR_ID);
        return chr;
    }

    private static String hex(byte[] data) {
        StringBuilder sb = new StringBuilder();
        for (int i = MOB_ID_OFFSET; i < data.length; i++) {
            sb.append(String.format("%02x", data[i]));
        }
        return sb.toString();
    }
}
