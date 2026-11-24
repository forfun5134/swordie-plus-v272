package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.NpcNoticePacket;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.client.character.modules.InventoryModule;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;

/** Hyper Burning MAX's gift window against GMS v272 (1111-night log 11-12 00:08:06-00:44:30, Challenger World). */
public class BurningGiftsGoldenTest {

    private final Map<String, Integer> records = new HashMap<>();
    private AccountLedger old;

    @Before
    public void memoryLedger() {
        old = BurningRewards.useLedger(new AccountLedger() {
            @Override
            public int read(int accId, String kind, String key, String period) {
                return records.getOrDefault(accId + "/" + key, NONE);
            }

            @Override
            public boolean write(int accId, String kind, String key, String period, int amount) {
                return records.putIfAbsent(accId + "/" + key, amount) == null;
            }
        });
    }

    @After
    public void restoreLedger() {
        BurningRewards.useLedger(old);
    }

    private static Char supported(int level) {
        Char chr = character(level);
        chr.getQuestManager().getQuests().put(101243, new Quest(101243, QuestStatus.Completed));
        return chr;
    }

    private static Char character(int level) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setLevel(level);
        cs.setBurningType(BurningModule.TYPE_HYPER_CHALLENGER);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(1000001);
        chr.setAccount(new Account(7, 52));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static String hex(String text) {
        StringBuilder sb = new StringBuilder();
        for (byte b : text.getBytes(StandardCharsets.US_ASCII)) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }

    private static String str(String text) {
        return String.format("%02X%02X", text.length() & 0xFF, text.length() >> 8) + hex(text);
    }

    /** 00:21:27.074, then 00:21:44.849 after the Burning Boss Accessory Box was taken. */
    @Test
    public void theLevel200Menu() {
        Char chr = character(201);
        String head = "Congratulations on reaching #b#eLv. 200#n#k!\r\nTake this gift I prepared to help you on your adventures!\r\n\r\n"
                + "#L1##b#e#i1712001:# #t1712001:# Lv. 10#n#k#l\r\n#L2##b#e#i2631527:##t2631527:# x40#n#k#l\r\n"
                + "#L3##b#e#i2439429:# #t2439429:##n#k#l\r\n";
        String tail = "\r\n#L100##n#k Thanks, but don't want it right now.#l";
        assertEquals(head + "#L4##b#e#i2637998:# #t2637998:##n#k#l\r\n" + tail, BurningGifts.menu(chr, 1));
        assertEquals("ok", BurningGifts.state(chr, 1, 4));
        assertEquals("needs", BurningGifts.state(chr, 1, 1));
        BurningRewards.claim(7, BurningGifts.reward(1, 4));
        assertEquals(head + "#L4##n#k#i2637998:# #t2637998:##n#k #r(Obtained)#k#l\r\n" + tail, BurningGifts.menu(chr, 1));
        assertEquals("obtained", BurningGifts.state(chr, 1, 4));
    }

    @Test
    public void aGiftThatDoesNotFitIsNotClaimed() {
        Char chr = character(201);
        try (var inventory = org.mockito.Mockito.mockStatic(InventoryModule.class)) {
            inventory.when(() -> InventoryModule.canHold(org.mockito.ArgumentMatchers.any(),
                    org.mockito.ArgumentMatchers.anyList())).thenReturn(false);
            assertFalse(BurningGifts.claim(chr, 1, 4));
            assertFalse(BurningGifts.claimAll(chr));
        }
        assertTrue(records.isEmpty());
        assertEquals("ok", BurningGifts.state(chr, 1, 4));
    }

    @Test
    public void onlyAHyperBurningCharacterAtTheGiftsLevelClaims() {
        Char plain = character(201);
        plain.getAvatarData().getCharacterStat().setBurningType(0);
        assertFalse(BurningGifts.claim(plain, 1, 4));
        assertFalse(BurningGifts.claimAll(plain));
        assertFalse(BurningGifts.claimSupport(plain));
        Char low = character(201);
        BurningRewards.Reward lv210 = BurningGifts.rewardsOf(BurningGifts.GIFT_LEVELS[1]).get(0);
        assertFalse(BurningGifts.claim(low, 2, lv210.slot()));
        assertTrue(records.isEmpty());
    }

    /** 00:21:41.468: one reward's question, with the Challenger window's end. */
    @Test
    public void theClaimQuestion() {
        assertEquals("\r\nDo you want to claim this reward now?\r\n\r\n#b#e#i2637998:# #t2637998:##n#k#e\r\n\r\n"
                        + "#k#n#r* Rewards can only be claimed once per account.#n#k\r\n"
                        + "#n#r* #eClaim the rewards#n by 3/9/2027 (Tue) 11:59 PM.\r\n"
                        + "    #eUse the rewards#n by 3/9/2027 (Tue) 11:59 PM.",
                BurningGifts.claimText(character(201), 1, 4));
    }

    /** 00:44:28.947: take all at Lv. 211, the Lv. 200 gifts already on the account. */
    @Test
    public void takeAllAtLevel210() {
        Char chr = supported(211);
        for (int slot = 1; slot <= 4; slot++) {
            BurningRewards.claim(7, BurningGifts.reward(1, slot));
        }
        assertEquals("Please accept the gifts to help you on your adventure.\r\n"
                        + "Would you like to receive all of the gifts below?\r\n\r\n"
                        + "#b#e#i2631527:# #t2631527# x40\r\n#b#e#i2632823:# #t2632823# x1\r\n#b#e#i2710041:# #t2710041# x40\r\n\r\n"
                        + "#n#r* The gifts can only be claimed #eonce per account#n.\r\n"
                        + "#n#r* #eClaim the gifts#n by 3/9/2027 (Tue) 11:59 PM.\r\n"
                        + "    #eUse the gifts#n by 3/9/2027 (Tue) 11:59 PM.\r\n"
                        + "#r* You cannot obtain items you do not meet the requirements for.",
                BurningGifts.claimAllText(chr));
        assertNull(BurningGifts.claimAllText(supported(199)));
    }

    /** 2026-11-13 2022 log 20:35:12.767: All Claim before the creation support gift was taken offers it, items by id. */
    @Test
    public void takeAllOffersTheSupportGift() {
        assertEquals("Please accept the gifts to help you on your adventure.\r\n"
                        + "Would you like to receive all of the gifts below?\r\n\r\n"
                        + "#b#e#i2433444:# #t2433444# x1\r\n#b#e#i2439178:# #t2439178# x1\r\n#b#e#i2632789:# #t2632789# x1\r\n"
                        + "#b#e#i2634979:# #t2634979# x1\r\n#b#e#i2637177:# #t2637177# x1\r\n\r\n"
                        + "#n#r* The gifts can only be claimed #eonce per account#n.\r\n"
                        + "#n#r* #eClaim the gifts#n by 3/9/2027 (Tue) 11:59 PM.\r\n"
                        + "    #eUse the gifts#n by 3/9/2027 (Tue) 11:59 PM.\r\n"
                        + "#r* You cannot obtain items you do not meet the requirements for.",
                BurningGifts.claimAllText(character(120)));
    }

    /** 1111-night log 00:27:59.696: a gift level's items by id (the symbol waits for its quest). */
    @Test
    public void takeAllOrdersItemsById() {
        assertEquals(List.of(2439429, 2631527, 2637998),
                BurningGifts.claimable(supported(205)).stream().map(BurningRewards.Reward::item).toList());
    }

    /**
     * 00:21:43.450 004, 00:44:30.047 102 in record 600941; the other levels' keys are UI.wz UIWindowEvent.img
     * QuanahBurning/step's qrexKeys (Lv. 215 151, Lv. 230 303-304, Lv. 250 501, Lv. 260 602), which the window's level
     * checks read. Numbered by gift index, the Lv. 230 rewards took 250's keys 501-502 and 250 showed checked.
     */
    @Test
    public void theClaimRecordKeys() {
        assertEquals("004", BurningGifts.key(0, 4));
        assertEquals("102", BurningGifts.key(1, 2));
        assertEquals("151", BurningGifts.key(2, 1));
        assertEquals("303", BurningGifts.key(5, 3));
        assertEquals("304", BurningGifts.key(5, 4));
        assertEquals("501", BurningGifts.key(9, 1));
        assertEquals("602", BurningGifts.key(11, 2));
    }

    /** The Lv. 230 gifts' places are UI.wz's: the Morass symbol 301, nodestones 302, the outfit coupon 303, the ring coupon 304. */
    @Test
    public void theLevel230GiftsTakeTheirOwnKeys() {
        List<Integer> slots = BurningGifts.rewardsOf(230).stream().map(BurningRewards.Reward::slot).toList();
        assertEquals(List.of(1, 2, 3, 4), slots);
    }

    /** A record our gift-index keys left (Lv. 230's rewards under 501-502) reads as the account's claims again. */
    @Test
    public void openingTheWindowMovesOldKeys() {
        Char chr = supported(230);
        chr.getQuestManager().addCustomQuest(new Quest(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), QuestStatus.NotStarted));
        for (BurningRewards.Reward r : BurningGifts.rewardsOf(230)) {
            BurningRewards.claim(7, r);
        }
        chr.getScriptManager().setQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), "501", "1");
        chr.getScriptManager().setQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), "502", "1");
        BurningGifts.syncRecord(chr);
        assertEquals("1", chr.getScriptManager().getQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), "303"));
        assertEquals("1", chr.getScriptManager().getQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), "304"));
        assertEquals("0", chr.getScriptManager().getQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), "501"));
    }

    /** 00:08:06.264: the creation support gift's five items in one effect, x1 each. */
    @Test
    public void theSupportGiftEffect() {
        List<Tuple<Integer, Integer>> items = BurningGifts.rewardsOf(30).stream()
                .map(r -> new Tuple<>(r.item(), r.count())).toList();
        assertBytes("EF04" + "0805" + "0A38250001000000" + "00" + "A421250001000000" + "00" + "793D280001000000" + "00"
                        + "E334280001000000" + "00" + "552C280001000000" + "00" + "FFFFFFFF",
                UserPacket.effect(Effect.gainQuestItem(items)));
    }

    /**
     * 00:08:06.264 (the support gift), 00:21:43.541 and 00:44:29.789: a gift's items expire as the Challenger window
     * ends, 2027-03-09 23:59; the symbol of 00:28:01.073 never.
     */
    @Test
    public void theGiftItemsExpireWithTheWindow() {
        Char chr = character(211);
        for (int item : new int[]{2439178, 2637998, 2632823}) {
            assertEquals(LocalDateTime.of(2027, 3, 9, 23, 59), BurningGifts.giftExpire(chr, item).toWireDateTime());
        }
        assertNull(BurningGifts.giftExpire(chr, 1712001));
    }

    /** 00:15:15.474: Lv. 200 reached, the Maple Administrator's 3 s notice. */
    @Test
    public void theLevel200Notice() {
        String text = "You've reached #rLv. 200#k!\r\nClick on #bHyper Burning MAX#k in the Event List\r\nand claim your #rrewards#k!";
        assertBytes("A002" + "00000000" + "507B8900" + str("Hyper Burning MAX") + "B80B0000" + str(text)
                        + "01000000" + "01000000" + "64000000" + "000000" + "00000000" + "00",
                NpcNoticePacket.show(BurningModule.giftNotice(200)));
    }
}
