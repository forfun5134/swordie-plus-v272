package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.mockito.MockedStatic;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mockStatic;

/**
 * The Beyond Burning window's records (UI.wz UIWindowEvent.img burningBeyond): the once-move step it opens on, which
 * enables Receive/Claim All, and the reached step records' start value.
 */
public class BeyondWindowRecordTest {

    private final MockedStatic<QuestData> questData = mockStatic(QuestData.class);

    {
        questData.when(() -> QuestData.getQuestInfoById(anyInt())).thenReturn(null);
        questData.when(() -> QuestData.createQuestFromId(anyInt())).thenCallRealMethod();
    }

    @After
    public void closeQuestData() {
        questData.close();
    }

    private final Map<String, Integer> ledger = new HashMap<>();
    private AccountLedger old;

    @Before
    public void memoryLedger() {
        old = BurningRewards.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return ledger.getOrDefault(accId + "/" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return ledger.putIfAbsent(accId + "/" + key, amount) == null;
            }
        });
    }

    @After
    public void restoreLedger() {
        BurningRewards.useLedger(old);
    }

    /** The world pays Burning level rewards: the Beyond gifts are level rewards, behind that setting. */
    @Before
    public void levelRewardsOn() {
        levelRewards(true);
    }

    @After
    public void clearWorldSettings() {
        FeatureOverrides.clear();
    }

    private static void levelRewards(boolean on) {
        FeatureOverrides.setWorld(WORLD, Map.of(Feature.BURNING, true, Feature.BURNING_LEVEL_REWARDS, on));
    }

    private static final int WORLD = 1;

    private static Char character(int type, int level) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setBurningType(type);
        cs.setBurningStartLevel(261);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setAccount(new Account(7, WORLD));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static String record(Char chr, int id) {
        Quest quest = chr.getQuestManager().getQuestById(id);
        return quest == null ? null : quest.getQRValue();
    }

    @Test
    public void theWindowOpensOnTheReachedStep() {
        Char chr = character(BurningModule.TYPE_BEYOND, 270);

        BurningModule.prepareBeyondWindow(chr);

        assertEquals("startlevel=260;before=270", record(chr, 102450));
    }

    @Test
    public void theOpenedWindowFollowsTheLevel() {
        Char chr = character(BurningModule.TYPE_BEYOND, 270);
        BurningModule.prepareBeyondWindow(chr);
        chr.getAvatarData().getCharacterStat().setLevel(273);

        BurningGifts.onButton(chr, 1663, BurningGifts.BUTTON_OPENED);

        assertEquals("startlevel=260;before=273", record(chr, 102450));
    }

    @Test
    public void aReachedStepRecordCarriesTheStartValue() {
        Char chr = character(BurningModule.TYPE_BEYOND, 278);

        BurningGifts.prepareBeyond(chr);

        assertEquals("start=1", record(chr, 102688));
        assertEquals("start=1", record(chr, 102697));
        assertEquals("start=1", record(chr, 103048));
        assertEquals("start=1", record(chr, 103055));
        assertNull(record(chr, 103056));
    }

    @Test
    public void aLevelUpStartsTheNewStep() {
        GameDataAssume.wz();
        Char chr = character(BurningModule.TYPE_BEYOND, 272);
        BurningGifts.prepareBeyond(chr);
        // 103050 is the Lv. 273 step (UI.wz burningBeyond step 13)
        assertNull(record(chr, 103050));

        // as Char#addExp does: the new level is the character's before the level-up hooks run
        chr.getAvatarData().getCharacterStat().setLevel(273);
        BurningGifts.onLevelUp(chr, 272, 273);

        assertEquals("start=1", record(chr, 103050));
        assertEquals("startlevel=260;before=273", record(chr, 102450));
    }

    @Test
    public void theReceiveButtonClaimsItsStep() {
        // the gifts are given only when their items load
        GameDataAssume.dats();
        Char chr = character(BurningModule.TYPE_BEYOND, 271);
        BurningGifts.prepareBeyond(chr);

        BurningGifts.onButton(chr, 1663, 1);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "611"));

        BurningGifts.onButton(chr, 1663, 2);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "621"));

        BurningGifts.onButton(chr, 1663, 11);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "711"));

        BurningGifts.onButton(chr, 1663, 12);
        assertEquals("0", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "721"));
    }

    @Test
    public void aCharacterSetAsBeyondLaterClaimsOnlyFromItsStartLevel() {
        // the gifts are given only when their items load
        GameDataAssume.dats();
        Char chr = character(BurningModule.TYPE_BEYOND, 271);
        chr.getAvatarData().getCharacterStat().setBurningStartLevel(270);
        BurningGifts.prepareBeyond(chr);
        assertNull("no step below the start", record(chr, 102688));

        BurningGifts.onButton(chr, 1663, BurningGifts.BUTTON_ALL);

        assertEquals("0", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "611"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "701"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningRewards.BEYOND_RECORD, "711"));
    }

    @Test
    public void aWorldWithoutLevelRewardsOffersNoBeyondGifts() {
        levelRewards(false);
        Char chr = character(BurningModule.TYPE_BEYOND, 271);
        BurningGifts.prepareBeyond(chr);

        BurningGifts.onButton(chr, 1663, 1);

        assertNull(record(chr, BurningRewards.BEYOND_RECORD));
        assertNull(record(chr, 102688));
        assertEquals(0, ledger.size());
    }

    @Test
    public void aCharacterOutsideTheEventCannotClaim() {
        Char chr = character(BurningModule.TYPE_NONE, 270);

        BurningGifts.onButton(chr, 1663, BurningGifts.BUTTON_SUPPORT);

        assertNull(record(chr, BurningRewards.BEYOND_RECORD));
        assertNull(record(chr, 102450));
    }
}
