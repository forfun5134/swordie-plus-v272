package net.swordie.ms.client.jobs.adventurer.warrior;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.world.field.Field;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.IntStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** Blitz Burst (Skill.wz 500001016): registered as an extra skill by its skillList attacks once per cooltimeMS, lands only on their hits. */
public class BlitzBurstTest {

    /** Skill.wz 1141000 HEXA Raging Blow: in Blitz Burst's skillList */
    private static final int HEXA_RAGING_BLOW = 1141000;
    /** Skill.wz 400011124 Sword Illusion's cast: not in the skillList (its slashes 400011125/126 are) */
    private static final int SWORD_ILLUSION_CAST = 400011124;
    private static final int SWORD_ILLUSION_SLASH = 400011125;
    private static final int MOB_TEMPLATE = 100100;
    private static final int OPCODE_BYTES = 2;
    private static final int NOTHING = 0;

    /** Skill.wz 50000.img 500001016 common: mobCount 15, cooltimeMS 1800, lt (-1200,-800), rb (1200,800) */
    private static final int MOB_COUNT = 15;
    private static final int COOLTIME_MS = 1800;
    private static final Rect BOX = new Rect(-1200, -800, 1200, 800);

    private Char chr;
    private Hero hero;
    private Field field;
    private int nextObjectId = 1000;
    private java.lang.reflect.Field offsets;
    private Object savedOffsets;
    private SkillInfo savedInfo;
    private Map<Integer, Set<Integer>> triggers;
    private Set<Integer> savedTriggers;

    @SuppressWarnings("unchecked")
    @Before
    public void aHeroWithBlitzBurst() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = offsets.get(null);
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        testOffsets.put(Warrior.BLITZ_BURST, 0);
        offsets.set(null, testOffsets);
        savedInfo = SkillData.getSkillInfos().get(Warrior.BLITZ_BURST);
        SkillInfo si = new SkillInfo();
        si.setSkillId(Warrior.BLITZ_BURST);
        si.setMaxLevel(30);
        si.getSkillStatInfo().put(SkillStat.mobCount, String.valueOf(MOB_COUNT));
        si.getSkillStatInfo().put(SkillStat.cooltimeMS, String.valueOf(COOLTIME_MS));
        si.addRect(BOX);
        SkillData.getSkillInfos().put(Warrior.BLITZ_BURST, si);
        java.lang.reflect.Field cache = SkillData.class.getDeclaredField("triggerSkills");
        cache.setAccessible(true);
        triggers = (Map<Integer, Set<Integer>>) cache.get(null);
        savedTriggers = triggers.get(Warrior.BLITZ_BURST);
        triggers.put(Warrior.BLITZ_BURST, Set.of(HEXA_RAGING_BLOW, SWORD_ILLUSION_SLASH));

        chr = spy(new Char());
        chr.setId(1);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.setQuestManager(new QuestManager(chr));
        hero = new Hero(chr);
        chr.setJobHandler(hero);
        Skill burst = new Skill();
        burst.setSkillId(Warrior.BLITZ_BURST);
        burst.setCurrentLevel(30);
        chr.getSkills().add(burst);
        field = new Field(100000000);
        chr.setField(field);
        chr.setPosition(new Position(0, 0));
    }

    @After
    public void restore() throws Exception {
        LIVE.clear();
        offsets.set(null, savedOffsets);
        if (savedInfo == null) {
            SkillData.getSkillInfos().remove(Warrior.BLITZ_BURST);
        } else {
            SkillData.getSkillInfos().put(Warrior.BLITZ_BURST, savedInfo);
        }
        if (savedTriggers == null) {
            triggers.remove(Warrior.BLITZ_BURST);
        } else {
            triggers.put(Warrior.BLITZ_BURST, savedTriggers);
        }
    }

    private static final Map<Integer, Mob> LIVE = new HashMap<>();

    private int mobAt(int x, int y) {
        Mob mob = new Mob(MOB_TEMPLATE);
        mob.setHp(1);
        LIVE.put(nextObjectId, mob);
        mob.setObjectId(nextObjectId++);
        mob.setPosition(new Position(x, y));
        field.getLifes().put(mob.getObjectId(), mob);
        return mob.getObjectId();
    }

    private static AttackInfo attack(int skillId, int... mobIds) {
        AttackInfo ai = new AttackInfo();
        ai.skillId = skillId;
        for (int id : mobIds) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.mobId = id;
            mai.mob = LIVE.get(id);
            mai.damages = new long[]{1};
            ai.mobAttackInfo.add(mai);
        }
        return ai;
    }

    private static List<Integer> hit(AttackInfo ai) {
        return ai.mobAttackInfo.stream().map(mai -> mai.mobId).toList();
    }

    private List<OutPacket> sent() {
        ArgumentCaptor<OutPacket> packets = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(packets.capture());
        return packets.getAllValues();
    }

    /** The skill the attack has the client make as an extra skill (REGISTER_EXTRA_SKILL's main skill); 0 for none. */
    private int stabRegisteredBy(AttackInfo ai) {
        int before = sent().size();
        hero.afterAttackDamage(null, ai);
        List<OutPacket> sent = sent();
        if (sent.size() == before) {
            return NOTHING;
        }
        assertEquals(before + 1, sent.size());
        OutPacket packet = sent.get(before);
        assertEquals(OutHeader.REGISTER_EXTRA_SKILL.getValue(), packet.getHeader());
        return ByteBuffer.wrap(packet.getData(), OPCODE_BYTES, Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    @Test
    public void aListedAttackThatLandsAsksForTheStabOncePerCooltime() {
        int mob = mobAt(100, 0);
        assertEquals(Warrior.BLITZ_BURST, stabRegisteredBy(attack(HEXA_RAGING_BLOW, mob)));
        assertEquals(NOTHING, stabRegisteredBy(attack(HEXA_RAGING_BLOW, mob)));
    }

    @Test
    public void anUnlistedOrMissedAttackAsksForNothing() {
        int mob = mobAt(100, 0);
        assertEquals(NOTHING, stabRegisteredBy(attack(SWORD_ILLUSION_CAST, mob)));
        assertEquals(NOTHING, stabRegisteredBy(attack(HEXA_RAGING_BLOW)));
        assertEquals(NOTHING, stabRegisteredBy(attack(Warrior.BLITZ_BURST, mob)));
        assertEquals(Warrior.BLITZ_BURST, stabRegisteredBy(attack(SWORD_ILLUSION_SLASH, mob)));
    }

    @Test
    public void theStabIsItsOwnExtraSkillAimedAtTheTriggersHits() {
        int first = mobAt(100, 0);
        int second = mobAt(-100, 0);
        chr.setPosition(new Position(40, 55));
        assertEquals(Warrior.BLITZ_BURST, stabRegisteredBy(attack(HEXA_RAGING_BLOW, first, second)));
        OutPacket expected = FieldPacket.registerExtraSkill(Warrior.BLITZ_BURST, new ExtraSkillInfo(Warrior.BLITZ_BURST,
                new Position(40, 55), chr.isLeft(), 0, 1).withTargets(List.of(first, second)));
        assertArrayEquals(expected.getData(), sent().get(0).getData());
    }

    @Test
    public void theStabIsNotAFinalAttackAndRegistersNoFurtherStab() {
        int mob = mobAt(100, 0);
        assertEquals(0, hero.getFinalAttackSkill(attack(HEXA_RAGING_BLOW, mob)));
        for (int stab : new int[]{Warrior.BLITZ_BURST, Warrior.BLITZ_BURST_2, Warrior.BLITZ_BURST_3}) {
            assertTrue(stab + " registers no extra skill of its own", hero.registersExtraSkills(stab));
        }
        assertTrue(sent().isEmpty());
    }

    @Test
    public void theStabLandsOnlyOnTheTriggersHitsInsideItsSkillWzBox() {
        int hitNear = mobAt(BOX.getRight() / 2, 0);
        int hitOutside = mobAt(BOX.getRight() + 500, 0);
        int notHit = mobAt(-100, 0);
        hero.afterAttackDamage(null, attack(SWORD_ILLUSION_SLASH, hitNear, hitOutside));

        AttackInfo stab = attack(Warrior.BLITZ_BURST, hitNear, hitOutside, notHit);
        hero.keepLandingHits(stab);
        assertEquals(List.of(hitNear), hit(stab));

        AttackInfo again = attack(Warrior.BLITZ_BURST, hitNear);
        hero.keepLandingHits(again);
        assertTrue("one stab per registration", again.mobAttackInfo.isEmpty());
    }

    @Test
    public void theStabHitsAtMostItsMobCount() {
        int[] mobs = IntStream.range(0, MOB_COUNT + 5).map(i -> mobAt(i, 0)).toArray();
        hero.afterAttackDamage(null, attack(HEXA_RAGING_BLOW, mobs));
        AttackInfo stab = attack(Warrior.BLITZ_BURST, mobs);
        hero.keepLandingHits(stab);
        assertEquals(MOB_COUNT, stab.mobAttackInfo.size());
    }

    @Test
    public void otherAttacksKeepTheirHits() {
        int far = mobAt(5000, 0);
        AttackInfo other = attack(HEXA_RAGING_BLOW, far);
        hero.keepLandingHits(other);
        assertEquals(List.of(far), hit(other));
    }

    @Test
    public void aStabIsNotAskedForWhenEveryHitMobDied() {
        int dead = mobAt(100, 0);
        int killed = mobAt(-100, 0);
        LIVE.get(dead).setHp(0);
        AttackInfo ai = attack(HEXA_RAGING_BLOW, dead, killed);
        ai.mobAttackInfo.get(1).mobDies = true;
        ai.mobAttackInfo.add(attack(HEXA_RAGING_BLOW, 99999).mobAttackInfo.get(0));
        assertEquals(NOTHING, stabRegisteredBy(ai));
        int alive = mobAt(50, 0);
        assertEquals("the cooldown was not started", Warrior.BLITZ_BURST, stabRegisteredBy(attack(HEXA_RAGING_BLOW, alive)));
    }

    @Test
    public void theStabIsAimedOnlyAtHitMobsStillAlive() {
        int alive = mobAt(100, 0);
        int dead = mobAt(-100, 0);
        int killed = mobAt(60, 0);
        LIVE.get(dead).setHp(0);
        AttackInfo ai = attack(HEXA_RAGING_BLOW, dead, alive, killed);
        ai.mobAttackInfo.get(2).mobDies = true;
        assertEquals(Warrior.BLITZ_BURST, stabRegisteredBy(ai));
        OutPacket expected = FieldPacket.registerExtraSkill(Warrior.BLITZ_BURST, new ExtraSkillInfo(Warrior.BLITZ_BURST,
                chr.getPosition(), chr.isLeft(), 0, 1).withTargets(List.of(alive)));
        assertArrayEquals(expected.getData(), sent().get(0).getData());
    }
}
