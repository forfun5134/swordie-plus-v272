package net.swordie.ms.client.jobs.shine;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ConstelEagle;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ConstelHornedWhelk;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageAppear;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.ShineMageButterfly;

/**
 * Sia's constellation buffs as GMS v272 sends them (gms-1121-friend-classes/Sia Light.txt, a Sia with 136% buff
 * duration): Appear 22:08:52.860, Vega 22:08:56.356, Fomalhaut 22:09:01.686, Bellatrix 22:09:02.912.
 */
public class SiaConstellationBuffGoldenTest {

    private static final String GMS_APPEAR = "000000000010000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000010000000000000000"
            + "00000000000000000000000000000000010033f2da0a305c000000000000000000000000000000010000002c00000001"
            + "00000033f2da0a14000000d4ba460800000000305c000000000000000000000000000000000000000000000101010000"
            + "00000005ffffffff";
    private static final String GMS_VEGA = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000020000000000000000"
            + "0000000000000000000000000000000001002cf2da0a401f000000000000000000000000000000000000000000000000"
            + "0101000000000007ffffffff";
    private static final String GMS_FOMALHAUT = "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000080000000000000000"
            + "0000000000000000000000000000000001001dcbda0ae02e000000000000000000000000000000000000008501000001"
            + "0101000000000008ffffffff";
    private static final String GMS_BELLATRIX = "000000040000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000000"
            + "000000000000000000000000000000000000000000000000000000000000000000000000000000400000000000000000"
            + "0000000000000000000000000000000001001bcbda0a609f000000000000000000000000000000010000001a00000001"
            + "0000001bcbda0a0a00000038e2460800000000609f000000000000000000000000000000000000850100000101010000"
            + "0000000affffffff";

    private static final int BUFF_DURATION_R = 136;
    private static final int OPCODE_BYTES = 2;
    private static final int INDIE_TICK_AT = 203;
    private static final int BUFF_COUNT_FROM_END = 5;
    private static final int MAX_MP = 30_000;
    private static final int CONCH_HITS = 4;

    @Rule
    public StandInDatabase db = new StandInDatabase();

    private final List<byte[]> statSets = new ArrayList<>();
    private Char chr;
    private SiaAstelle sia;

    @Before
    public void aFourthJobSia() {
        GameDataAssume.skills();
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                byte[] data = outPacket.getData();
                int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
                if (op == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                    statSets.add(Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
                }
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return stat == BaseStat.buffTimeR ? BUFF_DURATION_R : 0;
            }
        };
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setQuestManager(new QuestManager(chr));
        chr.setId(18212);
        chr.setAccount(new Account(18213, WorldId.Bera.getVal()));
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new HashMap<>());
        chr.getAvatarData().getCharacterStat().setJob(18212);
        chr.getAvatarData().getCharacterStat().setLevel(260);
        sia = new SiaAstelle(chr);
        chr.setJobHandler(sia);
    }

    private void learn(int skillId, int level) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        skill.setCurrentLevel(level);
        chr.addSkill(skill);
    }

    private byte[] cast(int skillId, int slv) {
        learn(skillId, slv);
        statSets.clear();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        sia.handleSkill(chr, tsm, skillId, slv, null, new SkillUseInfo());
        Assert.assertEquals("buff packets", 1, statSets.size());
        return statSets.get(0);
    }

    /** Masks what depends on the moment and the rest of the character: the Indie entry's start tick and elapsed time, the
     * set's delay (GMS 389 ms on these direct casts, ours 0) and the count of the character's buffs. */
    private static String comparable(byte[] body) {
        byte[] b = body.clone();
        if (b.length > INDIE_TICK_AT + 2 * Integer.BYTES + V271LocalStatsReader.SET_TAIL_BYTES) {
            Arrays.fill(b, INDIE_TICK_AT, INDIE_TICK_AT + 2 * Integer.BYTES, (byte) 0);
        }
        int tail = b.length - V271LocalStatsReader.SET_TAIL_BYTES;
        Arrays.fill(b, tail, tail + Short.BYTES, (byte) 0);
        b[b.length - BUFF_COUNT_FROM_END] = 0;
        return HexFormat.of().formatHex(b);
    }

    private static void assertAsGms(String gms, byte[] ours) {
        V271LocalStatsReader.checkSetPacket(ours);
        Assert.assertEquals(comparable(HexFormat.of().parseHex(gms)), comparable(ours));
    }

    @Test
    public void bellatrixGivesTheStarlightLinkStatWithItsDamage() {
        byte[] body = cast(SiaAstelle.STELLAR_BELLATRIX, 20);
        assertAsGms(GMS_BELLATRIX, body);
        Assert.assertEquals(SiaAstelle.STELLAR_BELLATRIX, chr.getTemporaryStatManager().getOption(ShineMageButterfly).rOption);
    }

    @Test
    public void appearsMarkingLookLastsAsLongAsItsFinalDamage() {
        learn(SiaAstelle.APPEAR_PERSIST, 1);
        learn(SiaAstelle.APPEAR_ENHANCE, 1);
        byte[] body = cast(SiaAstelle.APPEAR, 20);
        assertAsGms(GMS_APPEAR, body);
        Assert.assertTrue(chr.getTemporaryStatManager().hasStat(ShineMageAppear));
    }

    @Test
    public void fomalhautsConchesTakeOneStackForTheSkillsOwnTime() {
        byte[] body = cast(SiaAstelle.STELLAR_FOMALHAUT, 20);
        assertAsGms(GMS_FOMALHAUT, body);
    }

    @Test
    public void vegasWingsNameTheirAttackSkill() {
        byte[] body = cast(SiaAstelle.STELLAR_VEGA, 30);
        assertAsGms(GMS_VEGA, body);
        Assert.assertEquals(SiaAstelle.VEGA_WINGS, chr.getTemporaryStatManager().getOption(ConstelEagle).rOption);
    }

    @Test
    public void theConchesHitPastTheCastsCooldownForNoMp() {
        learn(SiaAstelle.STELLAR_FOMALHAUT, 20);
        chr.getAvatarData().getCharacterStat().setMaxMp(MAX_MP);
        chr.getAvatarData().getCharacterStat().setMp(MAX_MP);
        SkillUseInfo sui = new SkillUseInfo();
        Assert.assertTrue(chr.payForSkill(SiaAstelle.STELLAR_FOMALHAUT, 20, new AttackInfo(), sui, SkillUseSource.SkillUseRequest));
        sia.handleSkill(chr, chr.getTemporaryStatManager(), SiaAstelle.STELLAR_FOMALHAUT, 20, null, sui);
        Assert.assertTrue(chr.getTemporaryStatManager().hasStat(ConstelHornedWhelk));
        Assert.assertTrue(chr.hasSkillOnCooldown(SiaAstelle.STELLAR_FOMALHAUT));
        long mp = chr.getStat(Stat.mp);
        for (int i = 0; i < CONCH_HITS; i++) {
            AttackInfo hit = new AttackInfo();
            hit.skillId = SiaAstelle.STELLAR_FOMALHAUT;
            hit.slv = 20;
            Assert.assertTrue("hit " + i, chr.payForSkill(SiaAstelle.STELLAR_FOMALHAUT, 20, hit, new SkillUseInfo(),
                    SkillUseSource.AttackUseRequest));
        }
        Assert.assertEquals(mp, chr.getStat(Stat.mp));
    }

    @Test
    public void withoutTheConchesAnAttackWithItsIdStillWaitsForTheCooldown() {
        learn(SiaAstelle.STELLAR_FOMALHAUT, 20);
        chr.getAvatarData().getCharacterStat().setMaxMp(MAX_MP);
        chr.getAvatarData().getCharacterStat().setMp(MAX_MP);
        Assert.assertTrue(chr.payForSkill(SiaAstelle.STELLAR_FOMALHAUT, 20, new AttackInfo(), new SkillUseInfo(),
                SkillUseSource.SkillUseRequest));
        AttackInfo hit = new AttackInfo();
        hit.skillId = SiaAstelle.STELLAR_FOMALHAUT;
        hit.slv = 20;
        Assert.assertFalse(chr.payForSkill(SiaAstelle.STELLAR_FOMALHAUT, 20, hit, new SkillUseInfo(),
                SkillUseSource.AttackUseRequest));
    }
}
