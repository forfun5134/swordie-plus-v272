package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.ServerFeatures.Feature;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.ResetClock;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * Item Burning Plus's requirements as the GMS v272 patch notes list them (Lv. 200+, A Greater Power, only in
 * Challenger World, not a Quanah World Leap character, once per account) and the period of its Event List entry
 * (202611110000 to 202702092359).
 */
public class ItemBurningPlusRefusalTest {

    private static final int A_GREATER_POWER = 1466;
    private static final int MAIN_RECORD = 102992;

    private boolean accountStarted;
    private AccountLedger old;

    @Before
    public void setUp() {
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.fixed(Instant.parse("2026-11-18T20:00:00Z"), ZoneOffset.UTC));
        old = ItemBurningPlus.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return accountStarted ? 1 : NONE;
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return true;
            }
        });
    }

    @After
    public void tearDown() {
        ItemBurningPlus.useLedger(old);
        FeatureOverrides.clear();
        ResetClock.useForTest(ResetClock.DEFAULT_ZONE, Clock.systemUTC());
    }

    private static Char character(WorldId world, boolean challenger, int level, boolean greaterPower) {
        FeatureOverrides.setWorld(world.getVal(), Map.<Feature, Object>of(Feature.CHALLENGER_WORLD, challenger));
        Char chr = MockUtil.createChar();
        chr.setId(1);
        chr.setAccount(new Account(7, world.getVal()));
        chr.setQuestManager(new QuestManager(chr));
        chr.getAvatarData().getCharacterStat().setLevel(level);
        chr.getAvatarData().getCharacterStat().setJob(312);
        if (greaterPower) {
            chr.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        }
        return chr;
    }

    @Test
    public void aChallengerOfLevel200WithAGreaterPowerCanStart() {
        Char chr = character(WorldId.Challenger, true, 200, true);
        assertNull(ItemBurningPlus.refusal(chr));
        assertTrue(ItemBurningPlus.canStart(chr));
    }

    @Test
    public void aWorldWithoutTheChallengerSettingRefusesEvenWhenNamedChallenger() {
        assertEquals(ItemBurningPlus.Refusal.WORLD, ItemBurningPlus.refusal(character(WorldId.Challenger, false, 200, true)));
        assertEquals(ItemBurningPlus.Refusal.WORLD, ItemBurningPlus.refusal(character(WorldId.Bera, false, 260, true)));
    }

    @Test
    public void aQuanahWorldLeapCharacterIsRefused() {
        Char chr = character(WorldId.Challenger, true, 200, true);
        chr.getAvatarData().getCharacterStat().setBurningType(BurningModule.TYPE_HYPER_CHALLENGER);
        assertEquals(ItemBurningPlus.Refusal.LEAP, ItemBurningPlus.refusal(chr));
    }

    @Test
    public void belowLevel200OrWithoutAGreaterPowerIsRefused() {
        assertEquals(ItemBurningPlus.Refusal.LEVEL, ItemBurningPlus.refusal(character(WorldId.Challenger, true, 199, true)));
        assertEquals(ItemBurningPlus.Refusal.QUEST, ItemBurningPlus.refusal(character(WorldId.Challenger, true, 200, false)));
    }

    @Test
    public void anotherCharacterOfAStartedAccountIsRefusedAndDoesNotTakePart() {
        accountStarted = true;
        Char chr = character(WorldId.Challenger, true, 200, true);
        assertEquals(ItemBurningPlus.Refusal.ACCOUNT, ItemBurningPlus.refusal(chr));
        assertFalse(ItemBurningPlus.participating(chr));
        Quest record = new Quest(MAIN_RECORD, QuestStatus.Started);
        record.putPropertiesEx(Map.of("start", "1"));
        chr.getQuestManager().getQuests().put(MAIN_RECORD, record);
        assertTrue(ItemBurningPlus.participating(chr));
    }

    @Test
    public void thePeriodIsTheEventListEntrys() {
        assertFalse(ItemBurningPlus.inPeriod(LocalDateTime.of(2026, 11, 10, 23, 59)));
        assertTrue(ItemBurningPlus.inPeriod(LocalDateTime.of(2026, 11, 11, 0, 0)));
        assertTrue(ItemBurningPlus.inPeriod(LocalDateTime.of(2027, 2, 9, 23, 59, 59)));
        assertFalse(ItemBurningPlus.inPeriod(LocalDateTime.of(2027, 2, 10, 0, 0)));
    }
}
