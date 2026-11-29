package net.swordie.ms.world.field;

import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.challenger.ChallengerSeason;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.BossCooldown;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;
import net.swordie.ms.world.shop.NpcShopDlg;
import net.swordie.ms.world.shop.NpcShopItem;
import org.junit.Test;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.mockutil.StandInDatabase;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** The Genesis Pass Plus shop (npc 9063976), its premium pass and its boss missions. */
public class GenesisPassPlusTest {

    @org.junit.Rule
    public StandInDatabase database = new StandInDatabase();

    @org.junit.Before
    public void itemIds() {
        Item.setIdAssigner(new IdAssigner<>(Item.class));
    }

    @Test
    public void theShopHasGmsRowsChargedInAdversaryCoins() {        NpcShopDlg shop = GenesisPassPlus.shop();

        assertEquals(GenesisPassPlus.SHOP_NPC, shop.getNpcTemplateID());
        assertEquals(2, shop.getItems().size());
        NpcShopItem flame = shop.getItems().get(0);
        assertEquals(2536012, flame.getItemID());
        assertEquals(GenesisPassPlus.COIN_RECORD, flame.getPointQuestID());
        assertEquals(25, flame.getPointPrice());
        NpcShopItem cube = shop.getItems().get(1);
        assertEquals(2710085, cube.getItemID());
        assertEquals(GenesisPassPlus.COIN_RECORD, cube.getPointQuestID());
        assertEquals(25, cube.getPointPrice());
    }

    @Test
    public void theShopEncodesBothRowsForTheClient() {
        NpcShopDlg shop = GenesisPassPlus.shop();
        var out = new OutPacket();
        shop.encode(out, List.of());

        byte[] data = out.getData();
        assertTrue("the encoded shop is not empty", data.length > 0);
        // the row count follows the four v265 header fields (4, 4, "" (2 bytes), 4)
        assertEquals(2, (data[14] & 0xFF) | (data[15] & 0xFF) << 8);
    }

    @Test
    public void coinsComeFromRecord600522() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = player("PlusCoins");

        assertEquals(0, GenesisPassPlus.coins(chr));

        chr.getScriptManager().setQRValue(GenesisPassPlus.COIN_RECORD, "point", "750");
        assertEquals(750, GenesisPassPlus.coins(chr));
    }

    @Test
    public void eachMissionOpensOnItsDate() {
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-12-18T00:00:00Z"), ZoneOffset.UTC));

        assertTrue(GenesisPassPlus.unlocked(GenesisPassPlus.mission(2), ChallengerSeason.nowUtc()));
        assertTrue("an open mission stays open", GenesisPassPlus.unlocked(GenesisPassPlus.mission(1), ChallengerSeason.nowUtc()));
        assertFalse(GenesisPassPlus.unlocked(GenesisPassPlus.mission(3), ChallengerSeason.nowUtc()));
    }

    @Test
    public void theBaseClaimPaysOnceAndRefusesBeforeTheBossIsCleared() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2027-01-15T00:00:00Z"), ZoneOffset.UTC));
        Char chr = applied();

        assertEquals(GenesisPassPlus.Claim.NOT_CLEARED, GenesisPassPlus.claimBase(chr, 6));

        GenesisPassPlus.onBossKilled(chr, 6);
        assertEquals(GenesisPassPlus.Claim.GIVEN, GenesisPassPlus.claimBase(chr, 6));
        assertEquals("Bellona's base reward is 500 Adversary Coins", 500, GenesisPassPlus.coins(chr));
        assertEquals(GenesisPassPlus.Claim.ALREADY_CLAIMED, GenesisPassPlus.claimBase(chr, 6));
        assertEquals(500, GenesisPassPlus.coins(chr));
    }

    @Test
    public void aMissionDoesNotClearBeforeItOpens() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2026-12-18T00:00:00Z"), ZoneOffset.UTC));
        Char chr = applied();

        GenesisPassPlus.onBossKilled(chr, 3);
        assertEquals("Kalos has not opened yet", "",
                String.valueOf(chr.getScriptManager().getQRValue(GenesisPassPlus.CLEAR_RECORD, "b3")));

        GenesisPassPlus.onBossKilled(chr, 2);
        assertEquals("1", chr.getScriptManager().getQRValue(GenesisPassPlus.CLEAR_RECORD, "b2"));
    }

    @Test
    public void premiumCoinsNeedThePremiumTicket() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2027-01-15T00:00:00Z"), ZoneOffset.UTC));
        Char chr = applied();
        GenesisPassPlus.onBossKilled(chr, 6);

        assertEquals(GenesisPassPlus.Claim.NO_PREMIUM, GenesisPassPlus.claimPremium(chr, 6));

        chr.getScriptManager().setQRValue(GenesisPassPlus.COIN_RECORD, GenesisPassPlus.PREMIUM_KEY, "1");
        assertEquals(GenesisPassPlus.Claim.GIVEN, GenesisPassPlus.claimPremium(chr, 6));
        assertEquals(1500, GenesisPassPlus.coins(chr));
        assertEquals(GenesisPassPlus.Claim.ALREADY_CLAIMED, GenesisPassPlus.claimPremium(chr, 6));
    }

    @Test
    public void theSixBossesMapToTheirMissions() {
        assertEquals(1, GenesisPassPlus.missionOf(BossConstants.BLACK_MAGE_P4));
        assertEquals(2, GenesisPassPlus.missionOf(BossCooldown.Seren.getTemplateIds().iterator().next()));
        assertEquals(3, GenesisPassPlus.missionOf(BossCooldown.Kalos.getTemplateIds().iterator().next()));
        assertEquals(4, GenesisPassPlus.missionOf(BossCooldown.FirstAdversary.getTemplateIds().iterator().next()));
        assertEquals(5, GenesisPassPlus.missionOf(BossCooldown.Kaling.getTemplateIds().iterator().next()));
        assertEquals("an ordinary monster ends no mission", 0, GenesisPassPlus.missionOf(100100));
    }

    @Test
    public void thePremiumTicketUnlocksThePremiumRowsOnce() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = applied();
        Item ticket = new Item(GenesisPassPlus.PREMIUM_ITEM, 1, 0, FileTime.MAX_TIME(), InvType.CASH, true,
                Item.Type.ITEM);
        ticket.setQuantity(1);
        chr.getInventoryByType(InvType.CASH).addItem(ticket);

        assertFalse(GenesisPassPlus.isPremium(chr));
        GenesisPassPlus.usePremiumTicket(chr, ticket);

        assertTrue(GenesisPassPlus.isPremium(chr));
        assertNull(chr.getInventoryByType(InvType.CASH).getItemByItemID(GenesisPassPlus.PREMIUM_ITEM));
    }

    @Test
    public void thePremiumTicketNeedsThePassFirst() {
        Char chr = player("NoPass");
        Item ticket = new Item(GenesisPassPlus.PREMIUM_ITEM, 1, 0, FileTime.MAX_TIME(), InvType.CASH, true,
                Item.Type.ITEM);
        ticket.setQuantity(1);
        chr.getInventoryByType(InvType.CASH).addItem(ticket);

        GenesisPassPlus.usePremiumTicket(chr, ticket);

        assertFalse(GenesisPassPlus.isPremium(chr));
        assertNotNull("the ticket is kept", chr.getInventoryByType(InvType.CASH).getItemByItemID(GenesisPassPlus.PREMIUM_ITEM));
    }

    @Test
    public void thePremiumTicketCostsThirtyThousandCash() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = applied();
        Account account = new Account(1, 0);
        account.setNxPrepaid(40_000);
        chr.setAccount(account);

        assertEquals("Genesis Pass Plus Premium Rewards unlocked.", GenesisPassPlus.buyPremium(chr));
        assertTrue(GenesisPassPlus.isPremium(chr));
        assertEquals(10_000, account.getNxPrepaid());
    }

    @Test
    public void thePremiumTicketRefusesWithoutCashOrPass() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        Char chr = applied();
        Account account = new Account(1, 0);
        account.setNxPrepaid(100);
        chr.setAccount(account);
        assertTrue(GenesisPassPlus.buyPremium(chr).contains("costs"));
        assertFalse(GenesisPassPlus.isPremium(chr));

        chr = player("NoPass2");
        Account rich = new Account(2, 0);
        rich.setNxPrepaid(40_000);
        chr.setAccount(rich);
        assertEquals("Apply the Genesis Pass first.", GenesisPassPlus.buyPremium(chr));
        assertEquals(40_000, rich.getNxPrepaid());
    }

    @Test
    public void theWindowButtonsClaimTheRowsTheyName() {
        GameDataAssume.wz(); // reads quest or item data from the client files
        ResetClock.useForTest(ZoneOffset.UTC, Clock.fixed(Instant.parse("2027-01-15T00:00:00Z"), ZoneOffset.UTC));
        Char chr = applied();
        GenesisPassPlus.onBossKilled(chr, 6);

        // button 2106 is receiveNormal6 (UI.wz UIWindowEvent4.img/2606GenesisPassPlus)
        GenesisPassPlus.onButton(chr, GenesisPass.PLUS_WINDOW, 2106);
        assertEquals("Bellona's base reward", 500, GenesisPassPlus.coins(chr));

        GenesisPassPlus.onButton(chr, GenesisPass.PLUS_WINDOW, 2106);
        assertEquals("no second payout", 500, GenesisPassPlus.coins(chr));

        // 2116 is receivePremium6; premium is still locked
        GenesisPassPlus.onButton(chr, GenesisPass.PLUS_WINDOW, 2116);
        assertEquals(500, GenesisPassPlus.coins(chr));

        GenesisPassPlus.onButton(chr, GenesisPass.PLUS_WINDOW, 3000);
        assertNotNull("button 3000 opens the Adversary shop", chr.getShop());
    }

    private static Char applied() {
        Char chr = player("PlusClaim");
        chr.getScriptManager().setQRValue(GenesisPass.RECORD, "passUse", "1");
        return chr;
    }

    private static Char player(String name) {
        Char chr = MockUtil.createPlayer(1, 2, name, 260);
        chr.setQuestManager(new QuestManager(chr));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        return chr;
    }
}
