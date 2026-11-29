package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.ItemSkill;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.temp.V271LocalStatsReader;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.CommonItemSkillContinuous;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.atLeast;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * The Continuous Ring against GMS 272.1 (Ren, ring level 3): the stat at login, in a
 * boss waiting room, the time left on leaving the boss (34767), and the buff GMS
 * answers a ring request with.
 */
public class ContinuousRingTest {

    private static final int CHAR_ID = 1429;
    private static final int PREPARATION = 120000;
    private static final int OPCODE_BYTES = 2;
    /** The count of the character's buffs, five bytes from the end. */
    private static final int BUFF_COUNT_FROM_END = 5;

    private static final String LOGIN = "A5000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000001000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "000001000DC1C404C0D4010000000000"
            + "00000000000000000000000000000000"
            + "0000000000000101000000000001FFFF"
            + "FFFF";
    /** GMS's time here is -2: it readied the ring 2 ms into the second; the character had three buffs. */
    private static final String WAITING_ROOM = "A5000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000001000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "00000000000000000000000000000000"
            + "000000000DC1C404FEFFFFFF00000000"
            + "00000000000000000000000000010000"
            + "0000000000000101000000000003FFFF"
            + "FFFF";
    private static final int GMS_WAITING_ROOM_TIME = -2;
    private static final int GMS_WAITING_ROOM_BUFFS = 3;
    private static final int TIME_AT = 2 + V271LocalStatsReader.MASK_BYTES + 2 + 4;

    /** 80003342 at level 3 in GMS's answer: by Indie index, the value; every entry lasts 30000 ms. */
    private static final Map<Integer, Integer> GMS_BUFF = Map.of(0, 0, 1, 0, 35, 27, 40, 8, 41, 8, 64, 1);
    private static final int GMS_BUFF_MS = 30000;
    private static final int LEVEL_3_BOSS_DAMAGE = 27;
    private static final int LEVEL_3_ATTACK_R = 8;
    private static final int BUFF_SECONDS = 30;

    private static final int RING_OF_RESTRAINT_ITEM = 1113098;
    private static final int CONTINUOUS_RING_ITEM = 1113345;
    private static final int RING_SLOT = 12;
    private static final int SPECIAL_RING_SLOT = 63;
    private static final int RING_LEVEL = 3;
    private static final int PREPARATION_SECONDS = 120;

    private final List<Char> made = new ArrayList<>();

    @After
    public void forget() {
        made.forEach(ContinuousRing::onLogout);
    }

    private Char newChar() {
        Char chr = mock(Char.class);
        when(chr.getId()).thenReturn(CHAR_ID + made.size());
        TemporaryStatManager tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        made.add(chr);
        return chr;
    }

    private static List<byte[]> sent(Char chr) {
        ArgumentCaptor<OutPacket> captor = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, atLeast(0)).write(captor.capture());
        List<byte[]> out = new ArrayList<>();
        for (OutPacket packet : captor.getAllValues()) {
            byte[] data = packet.getData();
            int op = (data[0] & 0xff) | ((data[1] & 0xff) << 8);
            if (op == OutHeader.TEMPORARY_STAT_SET.getValue()) {
                out.add(data);
            }
        }
        return out;
    }

    private static byte[] last(Char chr) {
        List<byte[]> all = sent(chr);
        Assert.assertFalse("no buff packet", all.isEmpty());
        return all.get(all.size() - 1);
    }

    private static int intAt(byte[] b, int at) {
        return ByteBuffer.wrap(b, at, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
    }

    private static void check(byte[] data) {
        V271LocalStatsReader.checkSetPacket(Arrays.copyOfRange(data, OPCODE_BYTES, data.length));
    }

    @Test
    public void loginStatIsGmsBytes() {
        Char chr = newChar();
        ContinuousRing.start(chr, PREPARATION, 0, true);
        byte[] data = last(chr);
        check(data);
        Assert.assertEquals(LOGIN, HexFormat.of().withUpperCase().formatHex(data));
    }

    @Test
    public void waitingRoomReadiesTheRingAsGms() {
        Char chr = newChar();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        Assert.assertTrue(ContinuousRing.enter(s, true, true, false, 85000));
        byte[] data = last(chr);
        check(data);
        byte[] gms = HexFormat.of().parseHex(WAITING_ROOM);
        Assert.assertEquals(GMS_WAITING_ROOM_TIME, intAt(gms, TIME_AT));
        ByteBuffer.wrap(gms, TIME_AT, 4).order(ByteOrder.LITTLE_ENDIAN).putInt(ContinuousRing.JUST_READY);
        Assert.assertEquals(GMS_WAITING_ROOM_BUFFS, gms[gms.length - BUFF_COUNT_FROM_END]);
        gms[gms.length - BUFF_COUNT_FROM_END] = 1;
        Assert.assertArrayEquals(gms, data);
        Assert.assertTrue(s.isActive());
        Assert.assertFalse(s.isReady());
    }

    @Test
    public void preparationStopsForTheWholeBossAndGoesOnAfter() {
        Char chr = newChar();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        ContinuousRing.enter(s, true, true, false, 85233);
        Assert.assertFalse("the boss map in the same instance", ContinuousRing.enter(s, false, true, false, 90000));
        Assert.assertTrue(s.isInBoss());
        int before = sent(chr).size();
        Assert.assertTrue(ContinuousRing.enter(s, false, false, false, 300000));
        Assert.assertEquals(before + 1, sent(chr).size());
        Option o = ContinuousRing.option(s, 300000);
        Assert.assertEquals(1, o.nOption);
        Assert.assertEquals(ContinuousRing.PREPARING, o.xOption);
        Assert.assertEquals(PREPARATION - 85233, o.tOption);
        Assert.assertEquals(PREPARATION - 85233 - 1000, ContinuousRing.option(s, 301000).tOption);
        Assert.assertFalse(s.isActive());
    }

    @Test
    public void readyRingCountsItsTimeOutsideBosses() {
        Char chr = newChar();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        Assert.assertTrue(ContinuousRing.ready(s, ContinuousRing.generation(s), PREPARATION));
        Option o = ContinuousRing.option(s, PREPARATION);
        Assert.assertEquals(0, o.nOption);
        Assert.assertEquals(ContinuousRing.READY, o.xOption);
        Assert.assertEquals(ContinuousRing.JUST_READY, o.tOption);
        Assert.assertTrue(ContinuousRing.enter(s, true, true, false, PREPARATION + 36496));
        Assert.assertEquals(-36496, ContinuousRing.option(s, PREPARATION + 99999).tOption);
        int before = sent(chr).size();
        Assert.assertFalse("leaving a boss once ready sends nothing", ContinuousRing.enter(s, false, false, false,
                PREPARATION + 200000));
        Assert.assertEquals(before, sent(chr).size());
        Assert.assertTrue(ContinuousRing.enter(s, true, true, false, PREPARATION + 220000));
        Assert.assertEquals(-56496, ContinuousRing.option(s, PREPARATION + 220000).tOption);
    }

    @Test
    public void oldTimerDoesNotReadyTheRing() {
        Char chr = newChar();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        int old = ContinuousRing.generation(s);
        ContinuousRing.enter(s, true, true, false, 1000);
        ContinuousRing.enter(s, false, false, false, 2000);
        Assert.assertFalse(ContinuousRing.ready(s, old, PREPARATION));
        Assert.assertFalse(s.isReady());
    }

    @Test
    public void channelChangeOnlySetsTheStat() {
        Char chr = newChar();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        ContinuousRing.ready(s, ContinuousRing.generation(s), PREPARATION);
        int before = sent(chr).size();
        Assert.assertFalse(ContinuousRing.enter(s, false, false, true, PREPARATION + 5000));
        Assert.assertEquals(before, sent(chr).size());
        Option kept = chr.getTemporaryStatManager().getOption(CommonItemSkillContinuous);
        Assert.assertEquals(-5000, kept.tOption);
        Assert.assertEquals("the client gets the clock as it is", -5000, kept.withRemainingTime().tOption);
    }

    @Test
    public void ringStatOutlastsItsPreparationTime() {
        Char chr = newChar();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option(1, ContinuousRing.RING, PREPARATION);
        o.setInMillis(true);
        o.tStartLong = System.currentTimeMillis() - 2 * PREPARATION;
        tsm.putCharacterStatValue(CommonItemSkillContinuous, o, true);
        Assert.assertTrue(o.getRemainingTime() < 0);
        tsm.update();
        Assert.assertTrue("the ring keeps its own clock", tsm.hasStat(CommonItemSkillContinuous));
    }

    @Test
    public void ringBuffIsGmsAnswer() {
        Char chr = newChar();
        ContinuousRing.giveBuff(chr.getTemporaryStatManager(), LEVEL_3_BOSS_DAMAGE, LEVEL_3_ATTACK_R, LEVEL_3_ATTACK_R,
                BUFF_SECONDS);
        byte[] data = last(chr);
        check(data);
        byte[] body = Arrays.copyOfRange(data, OPCODE_BYTES, data.length);
        BitSet mask = V271LocalStatsReader.mask(body);
        BitSet want = new BitSet();
        GMS_BUFF.keySet().forEach(want::set);
        Assert.assertEquals(want, mask);
        byte[] skill = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(ContinuousRing.BUFF).array();
        Map<Integer, Integer> values = new TreeMap<>();
        for (int at = indexOf(body, skill, 0); at >= 0; at = indexOf(body, skill, at + 1)) {
            values.put(intAt(body, at - 8), intAt(body, at + 4));
            Assert.assertEquals(GMS_BUFF_MS, intAt(body, at + 16));
        }
        Assert.assertEquals(new TreeMap<>(GMS_BUFF), values);
    }

    private static int indexOf(byte[] b, byte[] what, int from) {
        outer:
        for (int i = from; i <= b.length - what.length; i++) {
            for (int j = 0; j < what.length; j++) {
                if (b[i + j] != what[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    @Test
    public void requestWhilePreparingGivesNothing() {
        Char chr = newChar();
        when(chr.getSkillLevel(ContinuousRing.RING)).thenReturn(3);
        ContinuousRing.start(chr, PREPARATION, System.currentTimeMillis(), false);
        ContinuousRing.onRequest(chr, ContinuousRing.RING);
        Assert.assertTrue(sent(chr).isEmpty());
    }

    private static SkillInfo buffAtLevel3() {
        SkillInfo buff = mock(SkillInfo.class);
        when(buff.getValue(SkillStat.indieBDR, RING_LEVEL)).thenReturn(LEVEL_3_BOSS_DAMAGE);
        when(buff.getValue(SkillStat.indiePadR, RING_LEVEL)).thenReturn(LEVEL_3_ATTACK_R);
        when(buff.getValue(SkillStat.indieMadR, RING_LEVEL)).thenReturn(LEVEL_3_ATTACK_R);
        when(buff.getValue(SkillStat.time, RING_LEVEL)).thenReturn(BUFF_SECONDS);
        return buff;
    }

    /** Once ready, every request gives the buff again, also after the last one ran out; the ring stays ready. */
    @Test
    public void readyRingGivesTheBuffAgainAfterItRanOut() {
        Char chr = newChar();
        when(chr.getSkillLevel(ContinuousRing.RING)).thenReturn(RING_LEVEL);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        ContinuousRing.State s = ContinuousRing.start(chr, PREPARATION, 0, false);
        ContinuousRing.ready(s, ContinuousRing.generation(s), PREPARATION);
        SkillInfo buff = buffAtLevel3();
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(ContinuousRing.BUFF)).thenReturn(buff);
            for (int use = 0; use < 3; use++) {
                int before = sent(chr).size();
                ContinuousRing.onRequest(chr, ContinuousRing.RING);
                Assert.assertEquals("one buff packet per request", before + 1, sent(chr).size());
                Assert.assertTrue(tsm.hasStatBySkillId(ContinuousRing.BUFF));
                tsm.removeStatsBySkill(ContinuousRing.BUFF);
            }
        }
        Assert.assertEquals(ContinuousRing.READY, tsm.getOption(CommonItemSkillContinuous).xOption);
    }

    /** An attack alone gives no buff, whatever the ring's state: GMS sends it only as the answer to the request. */
    @Test
    public void attackAloneGivesNoBuff() {
        Char chr = newChar();
        when(chr.getSkillLevel(ContinuousRing.RING)).thenReturn(RING_LEVEL);
        when(chr.getSkillLevel(ContinuousRing.BUFF)).thenReturn(RING_LEVEL);
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        ContinuousRing.start(chr, PREPARATION, System.currentTimeMillis(), false);
        SkillInfo buff = buffAtLevel3();
        try (var skills = mockStatic(SkillData.class)) {
            skills.when(() -> SkillData.getSkillInfoById(ContinuousRing.BUFF)).thenReturn(buff);
            new OzSkillHandler(chr).handleAttack(c, new AttackInfo());
        }
        Assert.assertTrue(sent(chr).isEmpty());
        Assert.assertFalse(chr.getTemporaryStatManager().hasStatBySkillId(ContinuousRing.BUFF));
    }

    private static EquipItemInfo gives(int skill) {
        EquipItemInfo info = mock(EquipItemInfo.class);
        when(info.getItemSkillsByEquipLv(anyInt())).thenReturn(List.of(new ItemSkill(skill, RING_LEVEL)));
        return info;
    }

    private static Equip worn(int itemId, int slot) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        equip.setBagIndex(-slot);
        return equip;
    }

    /** Ring of Restraint and the Continuous Ring worn together, either one in the special ring slot. */
    @Test
    public void ringPreparesInEitherSlotNextToRingOfRestraint() {
        for (int ringSlot : new int[]{SPECIAL_RING_SLOT, RING_SLOT}) {
            Char chr = newChar();
            when(chr.getSkillLevel(ContinuousRing.RING)).thenReturn(RING_LEVEL);
            when(chr.getSkillLevel(OzSkillHandler.RING_OF_RESTRAINT)).thenReturn(RING_LEVEL);
            Equip restraint = worn(RING_OF_RESTRAINT_ITEM, ringSlot == SPECIAL_RING_SLOT ? RING_SLOT : SPECIAL_RING_SLOT);
            Equip continuous = worn(CONTINUOUS_RING_ITEM, ringSlot);
            SkillInfo ring = mock(SkillInfo.class);
            when(ring.getValue(SkillStat.time, RING_LEVEL)).thenReturn(PREPARATION_SECONDS);
            EquipItemInfo restraintInfo = gives(OzSkillHandler.RING_OF_RESTRAINT);
            EquipItemInfo continuousInfo = gives(ContinuousRing.RING);
            try (var items = mockStatic(ItemData.class); var skills = mockStatic(SkillData.class)) {
                items.when(() -> ItemData.getEquipInfoById(RING_OF_RESTRAINT_ITEM)).thenReturn(restraintInfo);
                items.when(() -> ItemData.getEquipInfoById(CONTINUOUS_RING_ITEM)).thenReturn(continuousInfo);
                skills.when(() -> SkillData.getSkillInfoById(ContinuousRing.RING)).thenReturn(ring);

                ContinuousRing.onEquip(chr, restraint);
                Assert.assertNull(ContinuousRing.state(chr));
                ContinuousRing.onEquip(chr, continuous);
                ContinuousRing.State s = ContinuousRing.state(chr);
                Assert.assertNotNull("slot " + ringSlot, s);
                Assert.assertFalse(s.isActive());
                byte[] data = last(chr);
                Assert.assertEquals(PREPARATION, intAt(data, TIME_AT));

                ContinuousRing.onUnequip(chr, restraint);
                Assert.assertSame(s, ContinuousRing.state(chr));
                int before = sent(chr).size();
                ContinuousRing.onUnequip(chr, continuous);
                Assert.assertNull(ContinuousRing.state(chr));
                Assert.assertEquals("GMS sends nothing when it comes off", before, sent(chr).size());
                Option off = chr.getTemporaryStatManager().getOption(CommonItemSkillContinuous);
                Assert.assertEquals(0, off.rOption);
                Assert.assertEquals(0, off.nOption);
            }
        }
    }
}
