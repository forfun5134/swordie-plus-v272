package net.swordie.ms.client.jobs.resistance.demon;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Edict: Fel Storm's count against the GMS v272 Lethe logs (2026-11-11 2016/2234/2356 Channel 1, Lethe level 260,
 * Quanah World Start/Bosses, MoveToQuanahWorld, Skip to Limina): 386 orders, every one sent when an imp or charge
 * brought the count to 30 or more, none after any of the 1424 Fel Storm attacks; each cast takes 30 off the count.
 */
public class LetheFelStormGoldenTest {

    private static final int STORM_LEVEL = 20;
    private static final int STORM_IMPS = 30;
    private static final int STORM_ATTACKS = 4;
    private static final int FULL_BUFF_TIME_R = 100;
    /** v272 Skill.wz/19211.img/skill/192110005/common: dummyStr, the imp waves (x is STORM_IMPS). */
    private static final int STORM_WAVES = 4;
    private static final List<Integer> DEFINED = List.of(Lethe.EDICT_FEL_STORM, Lethe.HEXA_EDICT_FELL_STORM,
            Lethe.EDICT_DREAD_ADVANCE, Lethe.ASSIZE);

    /** 2026-11-11 2016 Channel 1.txt 20:20:18.554, the order right after the count reached 30 (body). */
    private static final String STORM_ORDER = "B55D730B010000000000B55D730BC7020000D8F7FFFFFFFF0000000004000000FFFFFFFF"
            + "00000000000000000000000000000000000000000000000000000000000000000000000000";

    private Char chr;
    private TemporaryStatManager tsm;
    private Lethe lethe;

    private Field offsets;
    private Object savedOffsets;

    @Before
    @SuppressWarnings("unchecked")
    public void setUp() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = offsets.get(null);
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        SkillInfo storm = define(Lethe.EDICT_FEL_STORM, testOffsets);
        storm.getSkillStatInfo().put(SkillStat.x, String.valueOf(STORM_IMPS));
        storm.getSkillStatInfo().put(SkillStat.dummyStr, String.valueOf(STORM_WAVES));
        storm.addExtraSkillInfo(Lethe.EDICT_FEL_STORM, 0);
        define(Lethe.HEXA_EDICT_FELL_STORM, testOffsets).addExtraSkillInfo(Lethe.HEXA_EDICT_FELL_STORM, 0);
        define(Lethe.EDICT_DREAD_ADVANCE, testOffsets).addExtraSkillInfo(Lethe.EDICT_DREAD_ADVANCE_2, 0);
        define(Lethe.ASSIZE, testOffsets);
        offsets.set(null, testOffsets);

        chr = mock(Char.class);
        when(chr.getSkillLevel(Lethe.EDICT_FEL_STORM)).thenReturn(STORM_LEVEL);
        when(chr.getPosition()).thenReturn(new Position(711, -2088));
        when(chr.isLeft()).thenReturn(true);
        when(chr.getTotalStat(BaseStat.buffTimeR)).thenReturn(FULL_BUFF_TIME_R);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        lethe = new Lethe(chr);
    }

    private static SkillInfo define(int id, Map<Integer, Integer> testOffsets) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(id);
        si.setRootId(id / 10000);
        si.setMaxLevel(STORM_LEVEL);
        SkillData.getSkillInfos().put(id, si);
        testOffsets.put(id, 0);
        return si;
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        DEFINED.forEach(SkillData.getSkillInfos()::remove);
    }

    private List<String> orders() {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(sent.capture());
        return sent.getAllValues().stream().filter(p -> p.getHeader() == OutHeader.REGISTER_EXTRA_SKILL.getValue())
                .map(LetheFelStormGoldenTest::body).toList();
    }

    private static String body(OutPacket packet) {
        byte[] data = packet.getData();
        StringBuilder sb = new StringBuilder();
        for (int i = Short.BYTES; i < data.length; i++) {
            sb.append(String.format("%02X", data[i] & 0xff));
        }
        return sb.toString();
    }

    private int count() {
        return tsm.getOption(CharacterTemporaryStat.DemonMageCommandSummonStorm).nOption - 1;
    }

    private void attacks(int n) {
        for (int i = 0; i < n; i++) {
            lethe.countImp(tsm, false);
        }
    }

    @Test
    public void felStormsOwnHitNeverOrdersItAgain() {
        assertTrue(lethe.registersExtraSkills(Lethe.EDICT_FEL_STORM));
        assertTrue(lethe.registersExtraSkills(Lethe.HEXA_EDICT_FELL_STORM));
        assertFalse(lethe.registersExtraSkills(Lethe.EDICT_DREAD_ADVANCE));
        assertFalse(lethe.registersExtraSkills(Lethe.ASSIZE));
    }

    @Test
    public void theThirtiethImpOrdersFelStormAsGmsDoes() {
        attacks(STORM_IMPS - 1);
        assertEquals(List.of(), orders());
        attacks(1);
        assertEquals(List.of(STORM_ORDER), orders());
        assertEquals(STORM_IMPS, count());
    }

    /** 2026-11-11 2356 Channel 1.txt 24:42:05.567-24:42:14.843: no cast came, so each later attack ordered it again. */
    @Test
    public void anUnansweredOrderIsRepeatedOncePerAttack() {
        attacks(STORM_IMPS + 2);
        assertEquals(3, orders().size());
    }

    /** Quanah World Bosses.txt 22:02:00.721: two imps and a charge in one attack, one order. */
    @Test
    public void oneAttackOrdersItOnce() {
        attacks(STORM_IMPS - 1);
        boolean called = lethe.countImp(tsm, false);
        called = lethe.countImp(tsm, called);
        lethe.countImp(tsm, called);
        assertEquals(1, orders().size());
        assertEquals(STORM_IMPS + 2, count());
    }

    /** 2026-11-11 2016 Channel 1.txt 20:26:08.828-20:26:09.095: the cast takes 30 off, the storm's four hits count on from there. */
    @Test
    public void theCastTakesThirtyOffAndTheStormsHitsCannotOrderAnother() {
        attacks(STORM_IMPS + 2);
        lethe.felStormCast(tsm, STORM_IMPS);
        assertEquals(2, count());
        int before = orders().size();
        attacks(STORM_ATTACKS);
        assertEquals(before, orders().size());
        assertEquals(2 + STORM_ATTACKS, count());
    }
}
