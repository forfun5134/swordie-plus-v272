package net.swordie.ms.client.character;

import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.field.Field;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.*;

/**
 * The Blueberry Farm: GMS v272 patch notes ("Blueberry Farm") and a GMS v272 run (Hayato ToO Quests Boss Kai.txt,
 * 09:17:36 pass, 09:17:48 entry, 09:20:10 the Giant Blueberry, 09:20:15 out at the entrance).
 */
public class BlueberryFarmTest {

    private static final int HERO = 112;
    private static final int ZERO = 10112;
    private static final long NOW = 1_800_000_000_000L;
    private static final long MIN = 60_000L;

    @Rule
    public StandInDatabase database = new StandInDatabase();

    @Test
    public void levelsAbove279EarnLevel279ExpOnlyInTheFarm() {
        assertEquals(279, BlueberryFarm.expLevel(295, true));
        assertEquals(279, BlueberryFarm.expLevel(280, true));
        assertEquals(270, BlueberryFarm.expLevel(270, true));
        assertEquals(295, BlueberryFarm.expLevel(295, false));
    }

    @Test
    public void theMobExpRateOfALevel295CharacterInTheFarmIsLevel279s() {
        Char chr = MockUtil.createChar();
        chr.getAvatarData().getCharacterStat().setLevel(295);
        chr.setField(new Field(100000000));
        int outside = chr.getCurrentLevelExpRate();
        chr.setField(new Field(BlueberryFarm.FARM));
        int inside = chr.getCurrentLevelExpRate();
        chr.getAvatarData().getCharacterStat().setLevel(279);
        assertEquals(chr.getCurrentLevelExpRate(), inside);
        chr.getAvatarData().getCharacterStat().setLevel(295);
        chr.setField(new Field(100000000));
        assertEquals(outside, chr.getCurrentLevelExpRate());
    }

    @Test
    public void onlyLevels260To300MayEnter() {
        assertNotNull(BlueberryFarm.levelRefusal(259, HERO, false));
        assertNull(BlueberryFarm.levelRefusal(260, HERO, false));
        assertNull(BlueberryFarm.levelRefusal(300, HERO, false));
        assertNotNull(BlueberryFarm.levelRefusal(301, HERO, false));
    }

    /** "Zero characters must be Lv. 260 and have completed Act 2": Act 2 ends with 40914, not 40905 (Act 1). */
    @Test
    public void aZeroNeedsStoryQuestAct2() {
        assertNotNull(BlueberryFarm.levelRefusal(270, ZERO, false));
        assertNull(BlueberryFarm.levelRefusal(270, ZERO, true));
        assertEquals(40914, BlueberryFarm.ZERO_STORY);
        Char zero = player(new Field(100000000));
        zero.getAvatarData().getCharacterStat().setJob(ZERO);
        zero.getQuestManager().getQuests().put(40905, new Quest(40905, QuestStatus.Completed));
        assertNotNull("Act 1 only", BlueberryFarm.levelRefusal(zero));
        zero.getQuestManager().getQuests().put(40914, new Quest(40914, QuestStatus.Completed));
        assertNull(BlueberryFarm.levelRefusal(zero));
    }

    @Test
    public void aFreshPassLetsYouInUntilItsEntryWindowEnds() {
        long limit = NOW + BlueberryFarm.ENTRY_WINDOW_MS;
        assertTrue(BlueberryFarm.passInUse(true, limit, 0, 0, NOW + 23 * 60 * MIN));
        assertFalse(BlueberryFarm.passInUse(true, limit, 0, 0, limit));
        assertEquals(30 * MIN, BlueberryFarm.remainingMs(0, NOW));
        assertEquals(30 * MIN, BlueberryFarm.remainingMs(0, 0, NOW));
    }

    /** The 30 minutes run from the first entry (enterTimeBefKey), also while the character is outside. */
    @Test
    public void reEntryKeepsTheSameEndOfTheThirtyMinutes() {
        long limit = NOW + BlueberryFarm.ENTRY_WINDOW_MS;
        assertTrue(BlueberryFarm.passInUse(true, limit, 3, NOW, NOW + 29 * MIN));
        assertEquals(10 * MIN, BlueberryFarm.remainingMs(NOW, NOW + 20 * MIN));
        assertEquals(10 * MIN, BlueberryFarm.remainingMs(3, NOW, NOW + 20 * MIN));
        assertFalse(BlueberryFarm.passInUse(true, limit, 3, NOW, NOW + 30 * MIN));
        assertEquals(0, BlueberryFarm.remainingMs(NOW, NOW + 31 * MIN));
        assertEquals(0, BlueberryFarm.remainingMs(3, NOW, NOW + 31 * MIN));
    }

    @Test
    public void theNextPassWorksOnceTheHarvestIsDoneOrTheLimitEnded() {
        long limit = NOW + BlueberryFarm.ENTRY_WINDOW_MS;
        assertTrue("used and not done", BlueberryFarm.passInUse(true, limit, 3, NOW, NOW + 10 * MIN));
        assertFalse("harvest 100%", BlueberryFarm.passInUse(false, limit, BlueberryFarm.DONE_WAVE, NOW, NOW + 10 * MIN));
        assertFalse("limit ended", BlueberryFarm.passInUse(true, limit, 3, NOW, NOW + 31 * MIN));
        assertFalse("never used a pass", BlueberryFarm.passInUse(false, 0, 0, 0, NOW));
    }

    /** GMS: the wave counter moves at these Blueberry counts (waves 2 to 16), the Giant Blueberry is wave 16. */
    @Test
    public void theWavesAreGmssFifteenThenTheGiant() {
        int[] gms = {50, 100, 150, 200, 250, 350, 450, 550, 650, 750, 900, 1050, 1200, 1350, 1500};
        for (int w = 1; w <= gms.length; w++) {
            assertEquals("wave " + w, gms[w - 1], BlueberryFarm.killsThrough(w));
        }
        assertEquals(16, BlueberryFarm.BOSS_WAVE);
        assertEquals(1501, BlueberryFarm.TOTAL_MOBS);
        assertEquals(50, BlueberryFarm.toSpawn(1, 0, false));
        assertEquals("re-entry: the wave's rest", 30, BlueberryFarm.toSpawn(6, 320, false));
        assertEquals(1, BlueberryFarm.toSpawn(16, 1500, false));
        assertEquals(0, BlueberryFarm.toSpawn(16, 1500, true));
    }

    /** GMS: 1% at the 16th Blueberry, 99% from the 1486th, 100% only with the Giant. */
    @Test
    public void theProgressIsGmss() {
        assertEquals(0, BlueberryFarm.progress(15));
        assertEquals(1, BlueberryFarm.progress(16));
        assertEquals(98, BlueberryFarm.progress(1485));
        assertEquals(99, BlueberryFarm.progress(1486));
        assertEquals(99, BlueberryFarm.progress(1500));
        assertEquals(100, BlueberryFarm.progress(1501));
        for (int n = 1; n <= 1500; n++) {
            assertEquals("kill " + n, (n - 1) / 15, BlueberryFarm.progress(n));
        }
    }

    /**
     * The record through a whole harvest, against GMS's strings at the pass, the entry and the Giant's kill. The
     * character had harvested before (GMS 09:17:37: the record from the 11-18 run).
     */
    @Test
    public void aWholeHarvestWritesGmssRecord() {
        Char chr = player(new Field(100000000));
        chr.getQuestManager().getQuestById(BlueberryFarm.RECORD).setQrValue("timeLimit=2611191907;wave=17;access=0;"
                + "normal=1500;rMap=410000500;totalKill=1501;restoreProgress=100;boss=1;enterTimeBefKey=26/11/18/19/07");
        BlueberryFarm.openPass(chr, NOW);
        BlueberryFarm.setReturnMap(chr);
        String limit = BlueberryFarm.timeLimitValue(NOW + BlueberryFarm.ENTRY_WINDOW_MS);
        assertEquals("timeLimit=" + limit + ";wave=0;access=1;normal=0;rMap=100000000;totalKill=0;restoreProgress=0;"
                + "boss=0;enterTimeBefKey=26/11/18/19/07", record(chr));
        assertTrue(BlueberryFarm.passInUse(chr, NOW + MIN));

        chr.setField(new Field(BlueberryFarm.FARM));
        BlueberryFarm.enter(chr);
        String entered = BlueberryFarm.enterTimeValue(System.currentTimeMillis());
        assertTrue(record(chr), record(chr).endsWith(";enterTimeBefKey=" + entered));
        assertTrue(record(chr).contains(";wave=1;"));

        List<Integer> waveAt = new ArrayList<>();
        for (int n = 1; n <= 1500; n++) {
            if (BlueberryFarm.count(chr, false)) {
                waveAt.add(n);
            }
        }
        assertEquals(List.of(50, 100, 150, 200, 250, 350, 450, 550, 650, 750, 900, 1050, 1200, 1350, 1500), waveAt);
        assertEquals("timeLimit=" + limit + ";wave=16;access=1;normal=1500;rMap=100000000;totalKill=1500;"
                + "restoreProgress=99;boss=0;enterTimeBefKey=" + entered, record(chr));

        assertFalse(BlueberryFarm.count(chr, true));
        assertEquals("timeLimit=" + limit + ";wave=17;access=0;normal=1500;rMap=100000000;totalKill=1501;"
                + "restoreProgress=100;boss=1;enterTimeBefKey=" + entered, record(chr));
        assertFalse("the next pass works", BlueberryFarm.passInUse(chr, System.currentTimeMillis()));
    }

    /** Leaving and coming back keeps the 30 minutes' first entry; the new pass starts a fresh harvest. */
    @Test
    public void reEntryKeepsTheFirstEntryTime() {
        Char chr = player(new Field(BlueberryFarm.FARM));
        BlueberryFarm.openPass(chr, NOW);
        BlueberryFarm.enter(chr);
        String first = value(chr, "enterTimeBefKey");
        for (int n = 0; n < 60; n++) {
            BlueberryFarm.count(chr, false);
        }
        BlueberryFarm.enter(chr);
        assertEquals(first, value(chr, "enterTimeBefKey"));
        assertEquals("2", value(chr, "wave"));
        assertEquals("60", value(chr, "normal"));
    }

    /** GMS: the Giant Blueberry's kill paid exactly 480 Blueberries' EXP; its forced EXP is the same. */
    @Test
    public void theGiantPays480Blueberries() {
        Mob giant = new Mob(BlueberryFarm.GIANT_BLUEBERRY);
        giant.setField(new Field(BlueberryFarm.FARM));
        Mob berry = new Mob(BlueberryFarm.BLUEBERRY);
        berry.setField(new Field(BlueberryFarm.FARM));
        assertEquals(1_775_159L * 480, BlueberryFarm.killExp(giant, 1_775_159L));
        assertEquals(1_775_159L, BlueberryFarm.killExp(berry, 1_775_159L));
        giant.setField(new Field(100000000));
        assertEquals(1_775_159L, BlueberryFarm.killExp(giant, 1_775_159L));
    }

    @Test
    public void theEntryShowsTheNoticeTheWindowAndTheClock() {
        List<OutPacket> packets = BlueberryFarm.entryPackets(30 * MIN);
        assertEquals(OutHeader.PROGRESS_MESSAGE_FONT.getValue(), packets.get(0).getHeader());
        assertEquals(OutHeader.OPEN_UI.getValue(), packets.get(1).getHeader());
        assertEquals(OutHeader.CLOCK.getValue(), packets.get(2).getHeader());
        assertEquals(5000, BlueberryFarm.EXIT_DELAY_MS);
    }

    @Test
    public void noExpBuffEffectsInTheFarm() {
        Char outside = player(new Field(100000000));
        Char inside = player(new Field(BlueberryFarm.FARM));
        outside.getBaseStats().put(BaseStat.expR, 200L); // +100% from buffs
        inside.getBaseStats().put(BaseStat.expR, 200L);
        outside.addExp(1000);
        inside.addExp(1000);
        long out = outside.getAvatarData().getCharacterStat().getExp();
        long in = inside.getAvatarData().getCharacterStat().getExp();
        assertEquals("the buff's 100% shows outside", 2000, out);
        assertEquals("and not in the farm", 1000, in);
    }

    private static String record(Char chr) {
        return chr.getQuestManager().getQuestById(BlueberryFarm.RECORD).getQRValue();
    }

    private static String value(Char chr, String key) {
        return chr.getQuestManager().getQuestById(BlueberryFarm.RECORD).getProperty(key);
    }

    private static Char player(Field field) {
        Char chr = MockUtil.createChar();
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(270);
        chr.getAvatarData().getCharacterStat().setJob(HERO);
        chr.getAvatarData().getCharacterStat().setExp(0);
        chr.setField(field);
        // the farm's record as the login loads it (an ex record), so no quest data is read
        chr.getQuestManager().getQuests().put(BlueberryFarm.RECORD, new Quest(BlueberryFarm.RECORD, QuestStatus.Started));
        return chr;
    }
}
