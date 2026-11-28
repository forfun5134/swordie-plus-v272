package net.swordie.ms.client.character.skills;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.ItemBuffs;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.RelogBuffMemory.Kept;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import org.junit.Before;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

public class RelogBuffMemoryTest {

    private static final int LEGIONS_MIGHT_1 = 2023658;
    private static final int MVP_SUPERPOWER = 2023544;
    private static final int MVP_SUPERPOWER_CASH = 5880000;
    private static final int MASARAYU_BUFF = 2023520;
    private static final int MASARAYU_CASH = 5121057;
    private static final int PARTY_BEAR = 2022302;
    private static final int HEARTY_PARTY_BEAR = 5122000;
    private static final int CUTE_PARTY_BEAR = 2024307;
    private static final int CUTE_PARTY_BEAR_CASH = 5121171;
    private static final int SPARKLING_GOLD_STAR = 2003583;
    private static final int EXP_COUPON = 2450163;
    private static final int WEAPON_TEMPERING = 80002362;
    private static final int BLESS = 2311003;

    private static final long NOW = 1_800_000_000_000L;
    private static final int TEN_MINUTES = 600_000;

    private Char chr;
    private TemporaryStatManager tsm;

    @Before
    public void setUp() {
        chr = mock(Char.class);
        tsm = new TemporaryStatManager(chr);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
    }

    private static Option timed(int value, int reason, int durationMs, long start) {
        Option o = new Option(value, reason, durationMs);
        o.setInMillis(true);
        o.tStartLong = start;
        return o;
    }

    private void putItemBuff(CharacterTemporaryStat stat, int itemId, int value, int durationMs, long start) {
        tsm.putCharacterStatValue(stat, timed(value, ItemBuffs.reasonOf(itemId), durationMs, start), true);
    }

    @Test
    public void theTableHoldsTheListedBuffsOnly() {
        assertTrue(RelogBuffMemory.isKept(ItemBuffs.reasonOf(LEGIONS_MIGHT_1)));
        assertTrue(RelogBuffMemory.isKept(ItemBuffs.reasonOf(SPARKLING_GOLD_STAR)));
        assertTrue(RelogBuffMemory.isKept(WEAPON_TEMPERING));
        assertFalse(RelogBuffMemory.isKept(ItemBuffs.reasonOf(EXP_COUPON)));
        assertFalse(RelogBuffMemory.isKept(BLESS));
        assertFalse(RelogBuffMemory.isKept(-WEAPON_TEMPERING));
    }

    @Test
    public void aCashItemsStateChangeBuffIsKeptUnderTheBuffItsDataGives() {
        assertEquals(MASARAYU_BUFF, RelogBuffMemory.buffItemOf(MASARAYU_CASH));
        assertEquals(PARTY_BEAR, RelogBuffMemory.buffItemOf(HEARTY_PARTY_BEAR));
        assertEquals(CUTE_PARTY_BEAR, RelogBuffMemory.buffItemOf(CUTE_PARTY_BEAR_CASH));
        assertEquals(MVP_SUPERPOWER, RelogBuffMemory.buffItemOf(MVP_SUPERPOWER_CASH));
        assertEquals(SPARKLING_GOLD_STAR, RelogBuffMemory.buffItemOf(SPARKLING_GOLD_STAR));
        assertTrue(RelogBuffMemory.isKept(ItemBuffs.reasonOf(MASARAYU_CASH)));

        putItemBuff(CharacterTemporaryStat.IndiePAD, MASARAYU_CASH, 30, TEN_MINUTES, NOW);
        List<Kept> kept = RelogBuffMemory.snapshot(tsm, NOW);

        assertEquals(1, kept.size());
        assertEquals(ItemBuffs.reasonOf(MASARAYU_BUFF), kept.get(0).reason());
    }

    @Test
    public void aKeptBuffComesBackWithTheTimeItHadLeftAndItsValue() {
        long used = NOW - 100_000;
        putItemBuff(CharacterTemporaryStat.IndiePAD, LEGIONS_MIGHT_1, 30, TEN_MINUTES, used);
        putItemBuff(CharacterTemporaryStat.IndieMAD, LEGIONS_MIGHT_1, 30, TEN_MINUTES, used);

        String record = RelogBuffMemory.encode(RelogBuffMemory.snapshot(tsm, NOW));
        List<Kept> saved = RelogBuffMemory.decode(record, 0);
        assertEquals(2, saved.size());
        assertEquals(RelogBuffMemory.snapshot(tsm, NOW), saved);

        long login = NOW + 50_000;
        TemporaryStatManager after = new TemporaryStatManager(chr);
        List<Kept> restored = RelogBuffMemory.restore(after, saved, login);

        assertEquals(2, restored.size());
        Option pad = after.getOptByCTSAndSkill(CharacterTemporaryStat.IndiePAD, ItemBuffs.reasonOf(LEGIONS_MIGHT_1));
        Option mad = after.getOptByCTSAndSkill(CharacterTemporaryStat.IndieMAD, ItemBuffs.reasonOf(LEGIONS_MIGHT_1));
        assertEquals(30, pad.nOption);
        assertEquals(30, mad.nOption);
        assertEquals(TEN_MINUTES - 150_000, pad.tOption);
        assertEquals(used + TEN_MINUTES, pad.tStartLong + pad.tOption);
    }

    @Test
    public void aSkillBuffOnTheListIsKeptToo() {
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, timed(5, WEAPON_TEMPERING, TEN_MINUTES, NOW), true);

        List<Kept> kept = RelogBuffMemory.snapshot(tsm, NOW + 1_000);
        TemporaryStatManager after = new TemporaryStatManager(chr);
        RelogBuffMemory.restore(after, kept, NOW + 2_000);

        Option o = after.getOptByCTSAndSkill(CharacterTemporaryStat.IndieDamR, WEAPON_TEMPERING);
        assertEquals(TEN_MINUTES - 2_000, o.tOption);
        assertTrue(kept.stream().noneMatch(k -> k.stat() == CharacterTemporaryStat.IndieBuffIcon));
    }

    @Test
    public void aBuffThatRanOutWhileOfflineIsDropped() {
        putItemBuff(CharacterTemporaryStat.IndiePAD, LEGIONS_MIGHT_1, 30, TEN_MINUTES, NOW - 590_000);
        putItemBuff(CharacterTemporaryStat.IndieBDR, SPARKLING_GOLD_STAR, 20, TEN_MINUTES, NOW);
        List<Kept> saved = RelogBuffMemory.snapshot(tsm, NOW);
        assertEquals(2, saved.size());

        TemporaryStatManager after = new TemporaryStatManager(chr);
        List<Kept> restored = RelogBuffMemory.restore(after, saved, NOW + 10_000);

        assertEquals(1, restored.size());
        assertNull(after.getOptByCTSAndSkill(CharacterTemporaryStat.IndiePAD, ItemBuffs.reasonOf(LEGIONS_MIGHT_1)));
        assertEquals(TEN_MINUTES - 10_000, after.getOptByCTSAndSkill(CharacterTemporaryStat.IndieBDR,
                ItemBuffs.reasonOf(SPARKLING_GOLD_STAR)).tOption);
    }

    @Test
    public void anExpiredUnlistedOrPermanentBuffIsNotSaved() {
        putItemBuff(CharacterTemporaryStat.IndiePAD, LEGIONS_MIGHT_1, 30, TEN_MINUTES, NOW - TEN_MINUTES);
        putItemBuff(CharacterTemporaryStat.IndieEXP, EXP_COUPON, 100, TEN_MINUTES, NOW);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieMAD, timed(20, BLESS, TEN_MINUTES, NOW), true);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR, new Option(5, WEAPON_TEMPERING, 0), true);

        assertEquals(List.of(), RelogBuffMemory.snapshot(tsm, NOW));
    }

    @Test
    public void theRecordSkipsBadPartsAndKeepsWholeEntries() {
        Kept k = new Kept(CharacterTemporaryStat.IndiePAD, ItemBuffs.reasonOf(LEGIONS_MIGHT_1), 30, 0, NOW);
        assertEquals(List.of(k), RelogBuffMemory.decode("junk;Nope,1,2,3,4;" + RelogBuffMemory.encode(List.of(k)), 0));
        String one = RelogBuffMemory.encode(List.of(k));
        assertEquals(one, RelogBuffMemory.encode(List.of(k, k), one.length() + 1));
        assertEquals(List.of(), RelogBuffMemory.decode(null, 0));
    }

    @Test
    public void saveWritesTheRecordOnceTheLoginIsDoneAndOnlyWhenItChanges() {
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        long start = System.currentTimeMillis();
        putItemBuff(CharacterTemporaryStat.IndiePAD, LEGIONS_MIGHT_1, 30, TEN_MINUTES, start);
        RelogBuffMemory.keep(chr);
        verify(qm, never()).setHiddenRecord(eq(RelogBuffMemory.RECORD), anyString());

        when(chr.isInit()).thenReturn(true);
        RelogBuffMemory.keep(chr);
        String record = "IndiePAD," + ItemBuffs.reasonOf(LEGIONS_MIGHT_1) + ",30,0," + (start + TEN_MINUTES);
        verify(qm).setHiddenRecord(RelogBuffMemory.RECORD, record);

        when(qm.getHiddenRecord(RelogBuffMemory.RECORD)).thenReturn(record);
        RelogBuffMemory.keep(chr);
        verify(qm).setHiddenRecord(eq(RelogBuffMemory.RECORD), anyString());

        tsm.removeStatsBySkill(ItemBuffs.reasonOf(LEGIONS_MIGHT_1));
        RelogBuffMemory.keep(chr);
        verify(qm).setHiddenRecord(RelogBuffMemory.RECORD, "");
    }

    @Test
    public void aCharacterWithNoKeptBuffGetsNoRecord() {
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        when(chr.isInit()).thenReturn(true);
        RelogBuffMemory.keep(chr);
        verify(qm, never()).setHiddenRecord(eq(RelogBuffMemory.RECORD), anyString());
        assertEquals(List.of(), RelogBuffMemory.onLogin(chr));
    }

    @Test
    public void loginPutsTheSavedBuffsBack() {
        QuestManager qm = mock(QuestManager.class);
        when(chr.getQuestManager()).thenReturn(qm);
        long end = System.currentTimeMillis() + TEN_MINUTES;
        when(qm.getHiddenRecord(RelogBuffMemory.RECORD)).thenReturn(RelogBuffMemory.encode(List.of(
                new Kept(CharacterTemporaryStat.IndiePAD, ItemBuffs.reasonOf(MVP_SUPERPOWER), 30, 0, end))));

        List<Kept> restored = RelogBuffMemory.onLogin(chr);

        assertEquals(1, restored.size());
        Option o = tsm.getOptByCTSAndSkill(CharacterTemporaryStat.IndiePAD, ItemBuffs.reasonOf(MVP_SUPERPOWER));
        assertTrue(o.tOption > TEN_MINUTES - 5_000 && o.tOption <= TEN_MINUTES);
    }
}
