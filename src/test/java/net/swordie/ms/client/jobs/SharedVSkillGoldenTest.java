package net.swordie.ms.client.jobs;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.client.jobs.resistance.demon.Lethe;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.damage.DamageCalc;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.handlers.user.SkillHandler;
import net.swordie.ms.util.Rect;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The 5th job skills every class (or every magician) shares, as GMS v272 sends them to a Lethe
 * (gms-1113-v272-lethe-skip-arcane/2026-11-13 2046 Channel 1 (2).txt and gms-1117-v272-quanah-lethe/Quanah Lethe.txt).
 */
public class SharedVSkillGoldenTest {

    /** Mana Overload, 20:50:46.054 (cooldown 56050 ms, a low level): ManaOverload n 1 alone */
    private static final String GMS_MANA_OVERLOAD = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000040000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000010008D6D7170000000000000000000000000000000000000000000000000001"
            + "0101000000000003FFFFFFFF";
    /** Ethereal Form, 20:50:56.836: EtherealForm n 1 for its 3 s with IndieNotDamaged for as long */
    private static final String GMS_ETHEREAL_FORM = "000000000000040000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000040000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "00000000000000000000000000000000010044D6D717B80B0000000000000000E3FF0000000000010000003200000001"
            + "00000044D6D71701000000DD44A20D00000000B80B000000000000000000000000000000000000000000000101010000"
            + "00000004FFFFFFFF";
    /** Erda Shower, 20:50:33.252: one orb from each of the 3 monsters hit (type 42, keys 2 to 4) */
    private static final String[] GMS_ERDA_ORBS = {
            "0189BBC70041BCE2022A0000000C88D71701020000000000000000000000260000000600000033000000B40300000000"
                    + "00000000000094E8A10D000000000000000000000000000048FFFFFF11FEFFFF9FFFFFFF7CFEFFFF",
            "0189BBC70048BCE2022A0000000C88D71701030000000000000000000000300000000600000035000000550300000000"
                    + "00000000000094E8A10D0000000000000000000000000000B2FFFFFF11FEFFFF090000007CFEFFFF",
            "0189BBC7004DBCE2022A0000000C88D717010400000000000000000000002C0000000600000033000000460300000000"
                    + "00000000000094E8A10D00000000000000000000000000005400000011FEFFFFAE0000007CFEFFFF"};
    private static final int LETHE_CHAR_ID = 0x00C7BB89;
    private static final int[] MOB_IDS = {0x02E2BC41, 0x02E2BC48, 0x02E2BC4D};
    private static final int FIRST_GMS_ORB_KEY = 2;
    private static final int OPCODE_BYTES = 2;
    /** byMob, owner, mob, type, skill, 1 (an atom follows), key, 0, inc */
    private static final int ORB_FIXED_HEAD = 1 + 4 + 4 + 4 + 4 + 1 + 4 + 4 + 4;
    /** first and second impact, angle, start delay, x, y, then the create time */
    private static final int ORB_MOTION_BYTES = 6 * 4;
    private static final int ORB_CREATE_TIME = 4;
    private static final int ORB_RECT_BYTES = 16;
    private static final int ERDA_SHOWER_COOLDOWN_MS = 38_000;
    private static final int ERDA_SHOWER_CUT_MS = 2_000; // Skill.wz 400001036 x 2 s per orb
    private static final int TIMER_LEEWAY_MS = 200;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<byte[]> statSets = new ArrayList<>();
    private final List<byte[]> cooldowns = new ArrayList<>();
    private Char chr;
    private Lethe lethe;
    private Field field;

    @Before
    public void aFourthJobLethe() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                byte[] data = outPacket.getData();
                int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
                byte[] body = Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
                if (op == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                    statSets.add(body);
                } else if (op == OutHeader.COOLTIME_SET_MS.getValue()) {
                    cooldowns.add(body);
                }
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setJob(JobEnum.LETHE_4.getJobId());
        chr.getAvatarData().getCharacterStat().setLevel(200);
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(LETHE_CHAR_ID);
        chr.setAccount(new Account(LETHE_CHAR_ID + 1, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        lethe = new Lethe(chr);
        chr.setJobHandler(lethe);
        field = mock(Field.class);
    }

    private void learn(int skillId, int level) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(level);
        chr.addSkill(skill);
    }

    private byte[] cast(int skillId, int slv) {
        learn(skillId, slv);
        statSets.clear();
        lethe.handleSkill(chr, chr.getTemporaryStatManager(), skillId, slv, null, new SkillUseInfo());
        Assert.assertEquals("buff packets", 1, statSets.size());
        return statSets.get(0);
    }

    /** The parts that depend on the moment and the rest of the character: Indie start ticks and time since, and the buff count. */
    private static String comparable(byte[] body, int... tickAt) {
        byte[] b = body.clone();
        for (int at : tickAt) {
            Arrays.fill(b, at, at + Integer.BYTES, (byte) 0);
        }
        b[b.length - 5] = 0;
        return HexFormat.of().formatHex(b);
    }

    @Test
    public void manaOverloadSendsOnlyItsStatWithNOneAtEveryLevel() {
        byte[] gms = HexFormat.of().parseHex(GMS_MANA_OVERLOAD);
        for (int slv : new int[]{4, 30}) {
            chr.getTemporaryStatManager().removeStatsBySkill(Job.MANA_OVERLOAD);
            byte[] ours = cast(Job.MANA_OVERLOAD, slv);
            V271LocalStatsReader.checkSetPacket(ours);
            Assert.assertEquals("level " + slv, comparable(gms), comparable(ours));
        }
    }

    @Test
    public void etherealFormMakesTheCasterInvincibleForItsTime() {
        byte[] gms = HexFormat.of().parseHex(GMS_ETHEREAL_FORM);
        byte[] ours = cast(Job.ETHEREAL_FORM, 1);
        V271LocalStatsReader.checkSetPacket(ours);
        int tick = 203;
        Assert.assertEquals(comparable(gms, tick, tick + Integer.BYTES), comparable(ours, tick, tick + Integer.BYTES));
    }

    private static Mob mobAt(int objectId, int x, int y) {
        Mob mob = mock(Mob.class);
        when(mob.getObjectId()).thenReturn(objectId);
        when(mob.getPosition()).thenReturn(new Position(x, y));
        return mob;
    }

    /** Mob 8641000 as GMS's log has it: the stand/0 box of Mob.wz, and the move action byte's low bit for facing left. */
    private static Mob mobWithBox(int objectId, int x, int y, int moveAction) {
        Mob mob = mobAt(objectId, x, y);
        MobInfo info = mock(MobInfo.class);
        when(info.getFrameBox()).thenReturn(new Rect(-39, -107, 48, 0));
        when(mob.getMobInfo()).thenReturn(info);
        when(mob.getMoveAction()).thenReturn((byte) moveAction);
        return mob;
    }

    private static int[] rectOf(byte[] body) {
        int at = body.length - 16;
        return new int[]{intAt(body, at), intAt(body, at + 4), intAt(body, at + 8), intAt(body, at + 12)};
    }

    private List<byte[]> erdaShowerHits(Mob... mobs) {
        chr.setField(field);
        chr.setForceAtomKeyCounter(FIRST_GMS_ORB_KEY);
        AttackInfo attack = new AttackInfo();
        attack.skillId = Job.ERDA_SHOWER;
        for (Mob mob : mobs) {
            MobAttackInfo mai = new MobAttackInfo();
            mai.mob = mob;
            attack.mobAttackInfo.add(mai);
        }
        ((Job) lethe).sendErdaShowerAtoms(chr, attack);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(field, atLeastOnce()).broadcastPlayerEffect(sent.capture(), any(Char.class));
        List<byte[]> bodies = new ArrayList<>();
        for (OutPacket p : sent.getAllValues()) {
            byte[] data = p.getData();
            Assert.assertEquals(OutHeader.CREATE_FORCE_ATOM.getValue(), (data[0] & 0xff) | ((data[1] & 0xff) << 8));
            bodies.add(Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
        }
        return bodies;
    }

    /** CREATE_FORCE_ATOM (FieldPacket.createForceAtom): the random motion, the create time and the rect left out */
    private static String orbWithoutRandomParts(byte[] body) {
        byte[] b = body.clone();
        Arrays.fill(b, ORB_FIXED_HEAD, ORB_FIXED_HEAD + ORB_MOTION_BYTES + ORB_CREATE_TIME, (byte) 0);
        Arrays.fill(b, b.length - ORB_RECT_BYTES, b.length, (byte) 0);
        return HexFormat.of().formatHex(b);
    }

    private static int intAt(byte[] b, int at) {
        return ByteBuffer.wrap(b, at, Integer.BYTES).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    @Test
    public void erdaShowerSendsAnOrbFromEachMonsterHit() {
        List<byte[]> ours = erdaShowerHits(mobWithBox(MOB_IDS[0], -136, -388, 4), mobWithBox(MOB_IDS[1], -39, -388, 5),
                mobWithBox(MOB_IDS[2], 123, -388, 5));
        Assert.assertEquals(GMS_ERDA_ORBS.length, ours.size());
        for (int i = 0; i < ours.size(); i++) {
            byte[] gms = HexFormat.of().parseHex(GMS_ERDA_ORBS[i]);
            byte[] b = ours.get(i);
            Assert.assertEquals(orbWithoutRandomParts(gms), orbWithoutRandomParts(b));
            // Etc.wz ForceAtomInfo.img/42: GMS's 168 orbs (HEXA STAT Increase.txt and two more) all fall in these ranges
            int first = intAt(b, ORB_FIXED_HEAD);
            int second = intAt(b, ORB_FIXED_HEAD + 4);
            int angle = intAt(b, ORB_FIXED_HEAD + 8);
            int delay = intAt(b, ORB_FIXED_HEAD + 12);
            Assert.assertTrue(first >= 35 && first <= 50);
            Assert.assertTrue(second >= 5 && second <= 7);
            Assert.assertTrue(angle >= 30 && angle <= 70);
            Assert.assertTrue(delay >= 720 && delay <= 960);
            int bottom = intAt(b, b.length - 4);
            Assert.assertEquals("the box stands on the monster", -388, bottom);
        }
        // the mob's stand/0 box (-39,-107,48,0) at its position. Facing right (move action 4, 20:50:32.560) it is mirrored:
        // -136 gives (-184,-97), standing at -39 facing left (5, 32.572) (-78,9). The third is 90 wide on GMS (not a rule).
        Assert.assertArrayEquals(new int[]{-184, -495, -97, -388}, rectOf(ours.get(0)));
        Assert.assertArrayEquals(new int[]{-78, -495, 9, -388}, rectOf(ours.get(1)));
        int[] third = rectOf(ours.get(2));
        Assert.assertEquals(84, third[0]);
        Assert.assertEquals(-495, third[1]);
        Assert.assertEquals(-388, third[3]);
    }

    @Test
    public void aMonsterWithNoFrameBoxGetsTheStandInBox() {
        List<byte[]> ours = erdaShowerHits(mobAt(MOB_IDS[0], 100, -388));
        Assert.assertArrayEquals(new int[]{55, -498, 145, -388}, rectOf(ours.get(0)));
    }

    @Test
    public void eachOrbThatArrivesTakesTwoSecondsOffTheCooldown() {
        learn(Job.ERDA_SHOWER, 1);
        chr.addSkillCoolTime(Job.ERDA_SHOWER, ERDA_SHOWER_COOLDOWN_MS);
        cooldowns.clear();
        lethe.onErdaShowerOrbCollected();
        lethe.onErdaShowerOrbCollected();
        Assert.assertEquals(2, cooldowns.size());
        for (int i = 0; i < cooldowns.size(); i++) {
            byte[] b = cooldowns.get(i);
            Assert.assertEquals(1, intAt(b, 0));
            Assert.assertEquals(Job.ERDA_SHOWER, intAt(b, 4));
            int expected = ERDA_SHOWER_COOLDOWN_MS - (i + 1) * ERDA_SHOWER_CUT_MS;
            Assert.assertTrue("left " + intAt(b, 8), Math.abs(intAt(b, 8) - expected) <= TIMER_LEEWAY_MS);
        }
    }

    @Test
    public void anOrbAfterTheCooldownEndedSendsNothing() {
        learn(Job.ERDA_SHOWER, 1);
        lethe.onErdaShowerOrbCollected();
        Assert.assertTrue(cooldowns.isEmpty());
    }

    /** GMS summons 400001041 for a Lethe (Quanah Lethe.txt 17:40:33.233) and 400001040 for Ren, Erel Light and Hayato */
    @Test
    public void trueArachnidReflectionSummonsTheMagicSpiderForMagicians() {
        Assert.assertEquals(Job.TRUE_ARACHNID_REFLECTION_SUMMON_2, Job.trueArachnidReflectionSummon(JobEnum.LETHE_4.getJobId()));
        Assert.assertEquals(Job.TRUE_ARACHNID_REFLECTION_SUMMON_1, Job.trueArachnidReflectionSummon(JobEnum.REN_4.getJobId()));
        Assert.assertEquals(Job.TRUE_ARACHNID_REFLECTION_SUMMON_1, Job.trueArachnidReflectionSummon(JobEnum.EREL_LIGHT_4.getJobId()));
        Assert.assertEquals(Job.TRUE_ARACHNID_REFLECTION_SUMMON_1, Job.trueArachnidReflectionSummon(JobEnum.HAYATO_4.getJobId()));
    }

    /** The collision handler still ends an Erda Shower orb (type 42 like Shadow Bite) and cuts the cooldown. */
    @Test
    public void anErdaShowerOrbCollisionStillCutsTheCooldown() {
        learn(Job.ERDA_SHOWER, 1);
        chr.addSkillCoolTime(Job.ERDA_SHOWER, ERDA_SHOWER_COOLDOWN_MS);
        cooldowns.clear();
        var orb = ForceAtomInfo.scattered(9,
                ForceAtomEnum.ERDA_SHOWER, 0, 0, new Position());
        chr.addForceAtom(new ForceAtom(true, chr.getId(), 5,
                ForceAtomEnum.ERDA_SHOWER, false, chr.getId(), Job.ERDA_SHOWER, orb,
                new Rect(), 0, 0, null, 0, null, 0));
        ByteBuffer b = ByteBuffer.allocate(64).order(ByteOrder.LITTLE_ENDIAN);
        b.putInt(1).putInt(Job.ERDA_SHOWER).putInt(0);
        b.putInt(9).put((byte) 0).putInt(5).putInt(0).putInt(chr.getId()).putInt(0).putInt(0).put((byte) 1).putInt(Job.ERDA_SHOWER);
        byte[] d = new byte[b.position()];
        b.flip();
        b.get(d);
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        chr.setDamageCalc(new DamageCalc(chr, 1, 2, 3));
        SkillHandler.handleForceAtomCollision(c, new InPacket(d));
        Assert.assertEquals(1, cooldowns.size());
        Assert.assertNull(chr.getForceAtomByKey(9));
    }
}
