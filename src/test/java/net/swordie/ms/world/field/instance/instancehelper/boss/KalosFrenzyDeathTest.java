package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.SpecialNode;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;
import org.junit.Before;
import org.junit.Test;
import org.mockito.Mockito;

import java.lang.reflect.Method;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNotDamaged;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Guardian's Frenzy's dome strike (KalosInstanceHelper.frenzyHit: the server's 999% hit on a character outside that
 * strike's dome) as GMS v272 ends a life: DEATH_COUNT_INFO_2, STAT_CHANGED hp=0, OPEN_UI_DEAD (Quanah Lethe.txt 18:05:51.150,
 * 272 End Bosses.txt 18:36:30.546). Under !god neither side sees a death: no packet, no HP lost, no life taken.
 */
public class KalosFrenzyDeathTest {

    private static final int EXTREME = 3;
    private static final int CHAR_ID = 0x00CB60E8;
    private static final int MAX_HP = 97_706;
    private static final int HP = 60_000;
    private static final int LIVES = 5;
    private static final int OUTSIDE_X = 5_000;
    private static final int DOME_X = 0;
    private static final int DOME_Y = 399;
    /** STAT_CHANGED after its opcode: exclusive byte, a 0, the stat count byte, then the long mask and the HP int. */
    private static final int MASK_AT = 2 + 3;
    private static final int HP_AT = MASK_AT + Long.BYTES;

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Field field;
    private Char chr;
    private Job job;
    private KalosInstanceHelper helper;

    @Before
    public void aCharacterInKalosPhaseTwo() throws Exception {
        FieldInfo info = mock(FieldInfo.class);
        field = new Field(BossConstants.KALOS_P2_FIELDS[EXTREME]) {
            @Override
            public void broadcastPacket(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public FieldInfo getInfo() {
                return info;
            }
        };
        SpecialNode node = mock(SpecialNode.class);
        QuestManager quests = mock(QuestManager.class);
        chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }

            @Override
            public int getTotalStat(BaseStat stat) {
                return 0;
            }

            @Override
            public int getMaxHP() {
                return MAX_HP;
            }

            @Override
            public SpecialNode getSpecialNode() {
                return node;
            }

            @Override
            public QuestManager getQuestManager() {
                return quests;
            }
        };
        chr.setId(CHAR_ID);
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.getAvatarData().getCharacterStat().setName("Frenzy");
        chr.setStat(Stat.mhp, MAX_HP);
        chr.setStat(Stat.hp, HP);
        chr.setDeathCount(LIVES);
        chr.setSkills(new HashSet<>());
        chr.setSkillCoolTimes(new ConcurrentHashMap<>());
        chr.setPosition(new Position(OUTSIDE_X, DOME_Y));
        chr.setField(field);
        Client client = mock(Client.class);
        when(client.getChr()).thenReturn(chr);
        chr.setClient(client);
        job = mock(Job.class, Mockito.withSettings().useConstructor(chr).defaultAnswer(Mockito.CALLS_REAL_METHODS));
        chr.setJobHandler(job);
        field.getChars().add(chr);

        Instance instance = mock(Instance.class);
        when(instance.getProperty(BossConstants.KALOS_MODE_KEY)).thenReturn(EXTREME);
        when(instance.getField(anyInt())).thenReturn(field);
        helper = new KalosInstanceHelper();
        Method setInstance = InstanceHelper.class.getDeclaredMethod("setInstance", Instance.class);
        setInstance.setAccessible(true);
        setInstance.invoke(helper, instance);
        domes().add(new int[]{DOME_X, DOME_Y});
        sent.clear();
    }

    @SuppressWarnings("unchecked")
    private List<int[]> domes() throws Exception {
        java.lang.reflect.Field domes = KalosInstanceHelper.class.getDeclaredField("domes");
        domes.setAccessible(true);
        return (List<int[]>) domes.get(helper);
    }

    private void strike() throws Exception {
        strike(0);
    }

    private void strike(int dome) throws Exception {
        Method frenzyHit = KalosInstanceHelper.class.getDeclaredMethod("frenzyHit", int.class);
        frenzyHit.setAccessible(true);
        frenzyHit.invoke(helper, dome);
    }

    private int indexOf(OutHeader header) {
        for (int i = 0; i < sent.size(); i++) {
            if (sent.get(i).getHeader() == header.getValue()) {
                return i;
            }
        }
        return -1;
    }

    private long count(OutHeader header) {
        return sent.stream().filter(p -> p.getHeader() == header.getValue()).count();
    }

    private static boolean isHpZero(OutPacket p) {
        if (p.getHeader() != OutHeader.STAT_CHANGED.getValue()) {
            return false;
        }
        ByteBuffer b = ByteBuffer.wrap(p.getData()).order(ByteOrder.LITTLE_ENDIAN);
        return b.getLong(MASK_AT) == Stat.hp.getVal() && b.getInt(HP_AT) == 0;
    }

    /** Every revive window follows an HP 0 directly, as the client must already be dead when it opens. */
    private void assertNoReviveWindowWithoutHpZero() {
        for (int i = 0; i < sent.size(); i++) {
            if (sent.get(i).getHeader() == OutHeader.OPEN_UI_DEAD.getValue()) {
                assertTrue("OPEN_UI_DEAD " + i + " without HP 0 right before it", i > 0 && isHpZero(sent.get(i - 1)));
            }
        }
    }

    @Test
    public void aStrikeOutsideTheDomesIsAGmsDeath() throws Exception {
        strike();

        assertEquals(0, chr.getHP());
        assertEquals(LIVES - 1, chr.getDeathCount());
        assertEquals(1, count(OutHeader.DEATH_COUNT_INFO_2));
        assertEquals(1, count(OutHeader.OPEN_UI_DEAD));
        int window = indexOf(OutHeader.OPEN_UI_DEAD);
        assertTrue(indexOf(OutHeader.DEATH_COUNT_INFO_2) < window - 1);
        assertTrue(isHpZero(sent.get(window - 1)));
        assertEquals(1, sent.stream().filter(KalosFrenzyDeathTest::isHpZero).count());
        assertNoReviveWindowWithoutHpZero();
    }

    @Test
    public void aStrikeInsideADomeIsNoHit() throws Exception {
        chr.setPosition(new Position(DOME_X, DOME_Y));
        strike();

        assertEquals(HP, chr.getHP());
        assertEquals(LIVES, chr.getDeathCount());
        assertTrue(sent.isEmpty());
    }

    /** 272 0x1431b2d70: strike n checks dome n only, so the first dome is no shelter from the second strike. */
    @Test
    public void aStrikeHitsWhoeverIsOutsideItsOwnDome() throws Exception {
        domes().add(new int[]{OUTSIDE_X, DOME_Y});
        chr.setPosition(new Position(DOME_X, DOME_Y));
        strike(0);
        assertEquals(HP, chr.getHP());

        strike(1);
        assertEquals(0, chr.getHP());
        assertEquals(LIVES - 1, chr.getDeathCount());
    }

    @Test
    public void aStrikeOnGodIsNoDeathOnEitherSide() throws Exception {
        chr.setInvincible(true);
        sent.clear();
        strike();

        assertEquals(HP, chr.getHP());
        assertEquals(LIVES, chr.getDeathCount());
        assertTrue("no HP, death count or revive window goes out", sent.isEmpty());
    }

    @Test
    public void aStrikeAfterTheGodBuffRanOutKillsAsTheClientCanBeHitAgain() throws Exception {
        chr.setInvincible(true);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option god = tsm.getOptByCTSAndSkill(IndieNotDamaged, Char.GOD_MODE_BUFF_ID);
        tsm.removeIndieStat(IndieNotDamaged, god);
        assertFalse(chr.isGodMode());
        sent.clear();
        strike();

        assertEquals(0, chr.getHP());
        assertEquals(LIVES - 1, chr.getDeathCount());
        assertEquals(1, count(OutHeader.OPEN_UI_DEAD));
        assertNoReviveWindowWithoutHpZero();
    }

    @Test
    public void theDeadTakeNoSecondStrikeNorARevivingHit() throws Exception {
        strike();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndieDamR, new Option(1, Job.MIGHT_OF_THE_NOVA_BUFF, 60), true);
        sent.clear();
        strike();
        chr.damage(1, true);
        HitInfo miss = new HitInfo();
        job.handleHit(chr.getClient(), miss);

        assertEquals("a revive skill fired by a hit on the dead would bring HP back under the window", 0, chr.getHP());
        assertEquals(LIVES - 1, chr.getDeathCount());
        assertTrue(sent.isEmpty());
    }
}
