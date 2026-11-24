package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.modules.InventoryModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/**
 * A Hyper Burning MAX character's (type 5) gift window, UIMake 1346 HyperStepup, against GMS v272 (1117-evening
 * Challenger World 4 Events, a new Hayato in the Challenger World: Event List 2/1 at Lv. 30 18:16:16.996 and at
 * Lv. 200 18:28:49.079).
 */
public class HyperStepupGiftsGoldenTest {

    private static final int HAYATO = 4100;
    private static final int A_GREATER_POWER = 1466;
    private static final int HYPER_STEPUP_RECORD = 600194;
    /** UI.wz HyperStepup/step/1 questID: the Lv. 200 gift tab. */
    private static final int LV_200_GIFT_QUEST = 101244;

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

    private static Char character(int level) {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        CharacterStat cs = new CharacterStat(true);
        cs.setJob(HAYATO);
        cs.setLevel(level);
        cs.setBurningType(BurningModule.TYPE_HYPER_MAX);
        chr.getAvatarData().setCharacterStat(cs);
        chr.setId(13115878);
        chr.setAccount(new Account(7, 52));
        chr.setQuestManager(new QuestManager(chr));
        return chr;
    }

    private static Char supported(int level) {
        Char chr = character(level);
        chr.getQuestManager().getQuests().put(BurningGifts.SUPPORT_QUEST,
                new Quest(BurningGifts.SUPPORT_QUEST, QuestStatus.Completed));
        chr.getQuestManager().getQuests().put(A_GREATER_POWER, new Quest(A_GREATER_POWER, QuestStatus.Completed));
        return chr;
    }

    private static List<OutPacket> listen(Char chr) {
        List<OutPacket> sent = new ArrayList<>();
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        client.setFieldTestGate(true);
        chr.setClient(client);
        return sent;
    }

    @Test
    public void aTypeFiveCharacterHasTheHyperStepupWindow() {
        assertEquals(1346, BurningGifts.windowOf(character(30)).ui());
        assertEquals(HYPER_STEPUP_RECORD, BurningGifts.claimRecord(character(30)));
    }

    /** 18:16:17.027-18:16:17.059: CLOSE_UI 1663, CLOSE_UI 140145, OPEN_UI 1346 (the guide was already read here). */
    @Test
    public void theEventListEntryOpensTheHyperStepupWindow() {
        Char chr = character(30);
        chr.getQuestManager().addCustomQuest(new Quest(BurningGifts.PROGRESS_RECORD, QuestStatus.NotStarted));
        chr.getQuestManager().addCustomQuest(new Quest(HYPER_STEPUP_RECORD, QuestStatus.NotStarted));
        chr.getScriptManager().setQRValue(BurningGifts.PROGRESS_RECORD, "guide", "1");
        List<OutPacket> sent = listen(chr);
        BurningGifts.onEventListEntry(chr);
        assertEquals(3, sent.size());
        assertBytes("FF04" + "7F060000", sent.get(0));
        assertBytes("FF04" + "71230200", sent.get(1));
        assertBytes("FE04" + "42050000", sent.get(2));
    }

    @Test
    public void theOtherWindowsButtonsAreNotItsOwn() {
        Char chr = character(200);
        List<OutPacket> sent = listen(chr);
        BurningGifts.onButton(chr, BurningGifts.GiftWindow.QUANAH_BURNING.ui(), BurningGifts.BUTTON_OPENED);
        assertTrue(sent.isEmpty());
    }

    /** 18:16:19.978: take all at Lv. 30, the creation support gift, used by 2/10/2027 2:00 AM. */
    @Test
    public void takeAllAtLevel30() {
        assertEquals("Please accept the gifts to help you on your adventure.\r\n"
                        + "Would you like to receive all of the gifts below?\r\n\r\n"
                        + "#b#e#i2433444:# #t2433444# x1\r\n#b#e#i2439178:# #t2439178# x1\r\n#b#e#i2632789:# #t2632789# x1\r\n"
                        + "#b#e#i2634979:# #t2634979# x1\r\n#b#e#i2637177:# #t2637177# x1\r\n\r\n"
                        + "#n#r* The gifts can only be claimed #eonce per account#n.\r\n"
                        + "#n#r* #eClaim the gifts#n by 2/9/2027 (Tue) 11:59 PM.\r\n"
                        + "    #eUse the gifts#n by 2/10/2027 (Wed) 2:00 AM.\r\n"
                        + "#r* You cannot obtain items you do not meet the requirements for.",
                BurningGifts.claimAllText(character(30)));
    }

    /** 18:28:50.040: take all at Lv. 200. */
    @Test
    public void takeAllAtLevel200() {
        assertEquals("Please accept the gifts to help you on your adventure.\r\n"
                        + "Would you like to receive all of the gifts below?\r\n\r\n"
                        + "#b#e#i2439429:# #t2439429# x1\r\n#b#e#i2631527:# #t2631527# x40\r\n"
                        + "#b#e#i2637998:# #t2637998# x1\r\n#b#e#i1712001# #t1712001# Lv. 10\r\n\r\n"
                        + "#n#r* The gifts can only be claimed #eonce per account#n.\r\n"
                        + "#n#r* #eClaim the gifts#n by 2/9/2027 (Tue) 11:59 PM.\r\n"
                        + "    #eUse the gifts#n by 2/10/2027 (Wed) 2:00 AM.\r\n"
                        + "#r* You cannot obtain items you do not meet the requirements for.",
                BurningGifts.claimAllText(supported(200)));
    }

    /** 18:16:21.596 and 18:28:50.712: the gift items expire 2027-02-10 02:00, the symbol never. */
    @Test
    public void theGiftItemsExpireAtTheUseByTime() {
        Char chr = character(200);
        for (int item : new int[]{2439178, 2631527}) {
            assertEquals(LocalDateTime.of(2027, 2, 10, 2, 0), BurningGifts.giftExpire(chr, item).toWireDateTime());
        }
        assertNull(BurningGifts.giftExpire(chr, 1712001));
    }

    /** 18:28:50.680-18:28:50.712: record 600194 takes 002, 003, 004, then 001 with the symbol. */
    @Test
    public void takeAllMarksTheHyperStepupRecordByPlace() {
        // the gifts are given only when their items load
        GameDataAssume.dats();
        Char chr = supported(200);
        chr.getQuestManager().addCustomQuest(new Quest(HYPER_STEPUP_RECORD, QuestStatus.NotStarted));
        chr.getQuestManager().addCustomQuest(new Quest(LV_200_GIFT_QUEST, QuestStatus.NotStarted));
        List<OutPacket> sent = listen(chr);
        try (var inventory = Mockito.mockStatic(InventoryModule.class)) {
            inventory.when(() -> InventoryModule.canHold(ArgumentMatchers.any(), ArgumentMatchers.anyList()))
                    .thenReturn(true);
            assertTrue(BurningGifts.claimAll(chr));
        }
        for (String key : new String[]{"001", "002", "003", "004"}) {
            assertEquals("1", chr.getScriptManager().getQRValue(HYPER_STEPUP_RECORD, key));
            assertEquals("", chr.getScriptManager().getQRValue(BurningGifts.GiftWindow.QUANAH_BURNING.claimRecord(), key));
        }
        List<String> texts = sent.stream()
                .map(p -> new String(p.getData(), StandardCharsets.ISO_8859_1)).toList();
        assertTrue(firstWith(texts, "002=1") < firstWith(texts, "003=1"));
        assertTrue(firstWith(texts, "004=1") < firstWith(texts, "001=1"));
    }

    private static int firstWith(List<String> texts, String part) {
        for (int i = 0; i < texts.size(); i++) {
            if (texts.get(i).contains(part)) {
                return i;
            }
        }
        return Integer.MAX_VALUE;
    }

    /** A level's tab ticks once its last item is taken: its gift quest completes, as the creation support gift's does. */
    @Test
    public void theLevelTicksWhenEveryItemIsClaimed() {
        // the gifts are given only when their items load
        GameDataAssume.dats();
        Char chr = supported(200);
        chr.getQuestManager().addCustomQuest(new Quest(HYPER_STEPUP_RECORD, QuestStatus.NotStarted));
        chr.getQuestManager().addCustomQuest(new Quest(LV_200_GIFT_QUEST, QuestStatus.NotStarted));
        listen(chr);
        try (var inventory = Mockito.mockStatic(InventoryModule.class)) {
            inventory.when(() -> InventoryModule.canHold(ArgumentMatchers.any(), ArgumentMatchers.anyList()))
                    .thenReturn(true);
            assertTrue(BurningGifts.claimAll(chr));
        }
        assertEquals(QuestStatus.Completed, chr.getQuestManager().getQuestById(LV_200_GIFT_QUEST).getStatus());
    }

    /** While one of its items is still unclaimed, a level's gift quest stays open and the tab isn't ticked. */
    @Test
    public void theLevelWaitsWhileAnItemIsLeft() {
        Char chr = supported(200);
        chr.getQuestManager().addCustomQuest(new Quest(LV_200_GIFT_QUEST, QuestStatus.NotStarted));
        boolean left = true;
        for (var reward : BurningGifts.rewardsOf(200)) {
            if (left) {
                left = false;
                continue;
            }
            records.put(7 + "/" + reward.key(), reward.count());
        }
        BurningGifts.completeLevelIfDone(chr, 200);
        assertEquals(QuestStatus.NotStarted, chr.getQuestManager().getQuestById(LV_200_GIFT_QUEST).getStatus());
    }
}
