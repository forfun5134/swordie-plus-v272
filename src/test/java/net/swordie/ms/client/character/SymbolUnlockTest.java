package net.swordie.ms.client.character;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/**
 * Symbol slots and the records the client checks before it equips a symbol: the slots of a kind open in order up to
 * the first Etc.wz/SymbolInfo.img addLine quest that isn't completed (272 0x1410b0f10), and an Arcane Symbol needs
 * its reqQuestOnProgress quest started, which GMS starts when the area is done.
 */
public class SymbolUnlockTest {

    private static final int VANISHING_JOURNEY = 1712001;
    private static final int CHU_CHU = 1712002;
    private static final int LACHELEIN = 1712003;
    private static final int ARCANA = 1712004;
    private static final int CERNIUM = 1713000;
    private static final int ARCUS = 1713001;
    private static final int ODIUM = 1713002;
    private static final int TALLAHART = 1714000;
    private static final int GEARDOCK = 1714001;

    private static Char newChar() {
        Char chr = new Char();
        chr.setAvatarData(new AvatarData());
        chr.getAvatarData().setCharacterStat(new CharacterStat(true));
        chr.setId(1000001);
        chr.setQuestManager(new QuestManager(chr));
        chr.getQuestManager().getQuests().put(QuestConstants.QUEST_ALERT,
                new Quest(QuestConstants.QUEST_ALERT, QuestStatus.Started));
        return chr;
    }

    private static void complete(Char chr, int... quests) {
        for (int q : quests) {
            chr.getQuestManager().getQuests().put(q, new Quest(q, QuestStatus.Completed));
        }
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

    /** Vanishing Journey and Lachelein skipped, Chu Chu not: only the first Arcane slot opens. */
    @Test
    public void arcaneSlotsStopAtTheFirstAreaNotDone() {
        Char chr = newChar();
        QuestManager qm = chr.getQuestManager();
        complete(chr, 1465, 34120, 34330);

        assertEquals(1, SymbolAreas.openSlots(qm, LACHELEIN));
        assertTrue(SymbolAreas.isSlotOpen(qm, VANISHING_JOURNEY));
        assertFalse(SymbolAreas.isSlotOpen(qm, CHU_CHU));
        assertFalse(SymbolAreas.isSlotOpen(qm, LACHELEIN));

        complete(chr, 34218);

        assertEquals(3, SymbolAreas.openSlots(qm, LACHELEIN));
        assertTrue(SymbolAreas.isSlotOpen(qm, CHU_CHU));
        assertTrue(SymbolAreas.isSlotOpen(qm, LACHELEIN));
        assertFalse(SymbolAreas.isSlotOpen(qm, ARCANA));
    }

    @Test
    public void basicSymbolUsesTheVanishingJourneySlot() {
        Char chr = newChar();
        complete(chr, 1465);

        assertTrue(SymbolAreas.isSlotOpen(chr.getQuestManager(), ArcaneRiverSkipModule.BASIC_SYMBOL));
    }

    @Test
    public void sacredAndGrandSacredSlotsFollowTheirOwnLines() {
        Char chr = newChar();
        QuestManager qm = chr.getQuestManager();
        complete(chr, 1484, 38120, 36996);

        assertEquals(2, SymbolAreas.openSlots(qm, CERNIUM));
        assertTrue(SymbolAreas.isSlotOpen(qm, ARCUS));
        assertFalse(SymbolAreas.isSlotOpen(qm, ODIUM));
        assertTrue(SymbolAreas.isSlotOpen(qm, TALLAHART));
        assertFalse(SymbolAreas.isSlotOpen(qm, GEARDOCK));
        assertEquals(0, SymbolAreas.openSlots(qm, VANISHING_JOURNEY));
    }

    /** 2026-11-11 2016 Channel 1.txt 20:21:01.417: the Chu Chu skip names 34221 in 1099, then starts it. */
    @Test
    public void doneAreaStartsItsSymbolRecordAfterTheAlert() {
        Char chr = newChar();
        complete(chr, 34218);
        List<OutPacket> sent = listen(chr);

        assertEquals(1, ArcaneRiverSkipModule.startSymbolQuests(chr, true));

        assertEquals(2, sent.size());
        assertBytes("B500 0D 4B040000 0900 7169643D3334323231", sent.get(0));
        assertBytes("B500 01 AD850000 01 0000", sent.get(1));
        assertTrue(chr.getQuestManager().hasQuestInProgress(34221));
    }

    /** A character that skipped before the record went out as a quest record gets it on login, once, without 1099. */
    @Test
    public void loginRepairStartsMissingRecordsOnce() {
        Char chr = newChar();
        complete(chr, 34120, 34218, 34330);
        List<OutPacket> sent = listen(chr);

        assertEquals(3, ArcaneRiverSkipModule.startSymbolQuests(chr, false));
        assertEquals(0, ArcaneRiverSkipModule.startSymbolQuests(chr, false));

        assertEquals(3, sent.size());
        QuestManager qm = chr.getQuestManager();
        assertTrue(qm.hasQuestInProgress(34162));
        assertTrue(qm.hasQuestInProgress(34221));
        assertTrue(qm.hasQuestInProgress(34343));
        assertFalse(qm.hasQuestInProgress(34458));
    }

    /** gms-1112-v272-friend1112/4.txt 17:27:19.235: the Arcana skip completes 34458, then starts it again. */
    @Test
    public void completedSymbolRecordIsStartedAgain() {
        Char chr = newChar();
        complete(chr, 34458, 34478);
        List<OutPacket> sent = listen(chr);

        ArcaneRiverSkipModule.startSymbolQuests(chr, true);

        assertEquals(QuestStatus.Started, chr.getQuestManager().getQuestById(34458).getStatus());
        assertBytes("B500 01 9A860000 01 0000", sent.get(sent.size() - 1));
    }

    @Test
    public void finishingTheSymbolQuestStartsTheRecord() {
        Char chr = newChar();
        listen(chr);

        ArcaneRiverSkipModule.onQuestCompleted(chr, 34330);

        assertTrue(chr.getQuestManager().hasQuestInProgress(34343));
        assertFalse(chr.getQuestManager().hasQuestInProgress(34221));
    }
}
