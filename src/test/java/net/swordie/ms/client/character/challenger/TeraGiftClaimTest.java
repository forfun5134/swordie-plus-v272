package net.swordie.ms.client.character.challenger;

import net.swordie.ms.client.character.AccountLedger;
import net.swordie.ms.client.character.BurningModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.challenger.ChallengerWorld.TeraGiftClaim;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.when;

public class TeraGiftClaimTest {
    private static final int ACCOUNT = 7;
    private static final int CHARACTER = 70;

    private final Map<String, Integer> saved = new HashMap<>();
    private AccountLedger old;
    private QuestInfo oldRecord;
    private MockedStatic<InventoryModule> inventory;
    private final List<Item> gift = List.of(new Item());

    @Before
    public void setUp() {
        QuestInfo record = new QuestInfo();
        record.setQuestID(ChallengerWorld.TERA_GIFT_RECORD);
        oldRecord = QuestData.getBaseQuests().put(ChallengerWorld.TERA_GIFT_RECORD, record);
        old = ChallengerWorld.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return saved.getOrDefault(key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                saved.put(key, amount);
                return true;
            }
        });
        inventory = mockStatic(InventoryModule.class);
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(true);
        inventory.when(() -> InventoryModule.addItems(any(), anyList(), anyBoolean())).thenReturn(true);
    }

    @After
    public void tearDown() {
        inventory.close();
        ChallengerWorld.useLedger(old);
        if (oldRecord == null) {
            QuestData.getBaseQuests().remove(ChallengerWorld.TERA_GIFT_RECORD);
        } else {
            QuestData.getBaseQuests().put(ChallengerWorld.TERA_GIFT_RECORD, oldRecord);
        }
    }

    private static Char chr(int burningType) {
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        when(chr.getId()).thenReturn(CHARACTER);
        when(chr.getAccount().getId()).thenReturn(ACCOUNT);
        when(chr.getAvatarData().getCharacterStat().getBurningType()).thenReturn(burningType);
        when(chr.getQuestManager()).thenReturn(new QuestManager(chr));
        return chr;
    }

    private void verifyGiven(int count) {
        inventory.verify(() -> InventoryModule.addItems(any(), anyList(), anyBoolean()), count == 0 ? never() : times(count));
    }

    @Test
    public void aTeraCharacterClaimsOnceAndTheEntryShowsDone() {
        Char chr = chr(BurningModule.TYPE_TERA);
        assertFalse(ChallengerWorld.isTeraGiftClaimed(chr));
        assertEquals(TeraGiftClaim.GIVEN, ChallengerWorld.claimTeraGift(chr, gift));
        assertTrue(ChallengerWorld.isTeraGiftDone(chr));
        assertEquals("1", chr.getQuestManager().getQuestById(ChallengerWorld.TERA_GIFT_RECORD)
                .getProperty(ChallengerWorld.TERA_GIFT_DONE_KEY));
        assertEquals(TeraGiftClaim.CLAIMED, ChallengerWorld.claimTeraGift(chr, gift));
        verifyGiven(1);
    }

    @Test
    public void theAccountRecordStopsASecondClaimWhenTheQuestRecordWasLost() {
        assertEquals(TeraGiftClaim.GIVEN, ChallengerWorld.claimTeraGift(chr(BurningModule.TYPE_TERA), gift));
        assertEquals(TeraGiftClaim.CLAIMED, ChallengerWorld.claimTeraGift(chr(BurningModule.TYPE_TERA), gift));
        verifyGiven(1);
    }

    @Test
    public void aCharacterGivenTheGiftOnEnteringTheGameHasClaimedIt() {
        saved.put(ChallengerWorld.TERA_GIFT_KEY + ":" + CHARACTER, 1);
        Char chr = chr(BurningModule.TYPE_TERA);
        assertTrue(ChallengerWorld.isTeraGiftClaimed(chr));
        assertTrue(ChallengerWorld.isTeraGiftDone(chr));
        assertEquals(TeraGiftClaim.CLAIMED, ChallengerWorld.claimTeraGift(chr, gift));
        verifyGiven(0);
    }

    @Test
    public void anUnreadableAccountRecordRefusesWithoutMarkingDone() {
        saved.put(ChallengerWorld.TERA_GIFT_KEY + ":" + CHARACTER, Integer.MAX_VALUE);
        Char chr = chr(BurningModule.TYPE_TERA);
        assertEquals(TeraGiftClaim.CLAIMED, ChallengerWorld.claimTeraGift(chr, gift));
        assertFalse(ChallengerWorld.isTeraGiftDone(chr));
        verifyGiven(0);
    }

    @Test
    public void aFullInventorySavesNothing() {
        inventory.when(() -> InventoryModule.canHold(any(), anyList())).thenReturn(false);
        Char chr = chr(BurningModule.TYPE_TERA);
        assertEquals(TeraGiftClaim.NO_ROOM, ChallengerWorld.claimTeraGift(chr, gift));
        assertTrue(saved.isEmpty());
        assertFalse(ChallengerWorld.isTeraGiftDone(chr));
        verifyGiven(0);
    }

    @Test
    public void onlyTeraBurningCharactersCanClaim() {
        Char chr = chr(BurningModule.TYPE_HYPER_CHALLENGER);
        assertEquals(TeraGiftClaim.NOT_TERA, ChallengerWorld.claimTeraGift(chr, gift));
        assertTrue(saved.isEmpty());
        verifyGiven(0);
    }
}
