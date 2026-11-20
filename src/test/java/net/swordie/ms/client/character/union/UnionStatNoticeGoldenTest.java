package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.handlers.user.UnionHandler;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.containerclasses.QuestInfo;
import net.swordie.ms.mockutil.MockUtil;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
 * GMS answers UNION_STAT_REQUEST 104 with the rank record carrying notice=1, so the client asks (and shows the stats-reset
 * notice) once: gms-1111-v272-fixed 1622 16:22:55.035, gms-1111-v272-lethe-friend 1619 16:19:27.559. Later logins
 * carry "notice=1;cRank=103;rank=402" (lethe-friend 1621 16:21:33.478).
 */
public class UnionStatNoticeGoldenTest {

    private static final String RANKS = "cRank=103;rank=402";
    private static final String WITH_NOTICE = "notice=1;cRank=103;rank=402";
    private static final String WITH_NOTICE_MESSAGE = "B500" + "0D53490000" + "1B00"
            + "6E6F746963653D313B6352616E6B3D3130333B72616E6B3D343032";
    private static final int LEGION_RANK = 402;
    /** UNION_STAT_REQUEST 104 (the account and character ids here are the test's own). */
    private static final String REQUEST = "68000000 01000000 02000000";

    private final Map<Integer, QuestInfo> oldInfos = new HashMap<>();

    /** initUnion's records and the quest alert record, as Quest.wz entries with no requirements or rewards. */
    @Before
    public void questInfos() {
        for (int id : List.of(QuestConstants.UNION_QUEST, QuestConstants.UNION_RANK, QuestConstants.UNION_PRESET,
                QuestConstants.QUEST_ALERT)) {
            QuestInfo info = new QuestInfo();
            info.setQuestID(id);
            oldInfos.put(id, QuestData.getBaseQuests().put(id, info));
        }
    }

    @After
    public void restoreQuestInfos() {
        oldInfos.forEach((id, old) -> {
            if (old == null) {
                QuestData.getBaseQuests().remove(id);
            } else {
                QuestData.getBaseQuests().put(id, old);
            }
        });
    }

    @Test
    public void noticeOnANewRecord() {
        Quest record = new Quest(QuestConstants.UNION_RANK, QuestStatus.Started);
        Union.markStatNoticeSeen(record);
        assertBytes("B500" + "0D53490000" + "0800" + "6E6F746963653D31",
                WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    @Test
    public void noticeGoesInFrontOfTheRanks() {
        Quest record = new Quest(QuestConstants.UNION_RANK, QuestStatus.Started);
        record.setQrValue(RANKS);
        Union.markStatNoticeSeen(record);
        assertBytes(WITH_NOTICE_MESSAGE, WvsContext.message(MessagePacket.questRecordExMessage(record)));
    }

    @Test
    public void theLoginRankRecordKeepsNoticeAndCRank() {
        Char chr = character(loaded(WITH_NOTICE));
        chr.sendUnionRankRecord();
        assertBytes(WITH_NOTICE_MESSAGE, sent(chr, 1).get(0));
    }

    @Test
    public void theRequestStoresNoticeAndTheNextLoginKeepsIt() {
        Char first = character(loaded(RANKS));
        UnionHandler.handleUnionStatRequest(first, new InPacket(UnionStatPacketTest.bytes(REQUEST)));
        assertBytes(WITH_NOTICE_MESSAGE, sent(first, 1).get(0));
        String saved = first.getQuestManager().getQuestById(QuestConstants.UNION_RANK).getQRValue();
        assertEquals(WITH_NOTICE, saved);

        Char next = character(loaded(saved));
        next.sendUnionRankRecord();
        assertBytes(WITH_NOTICE_MESSAGE, sent(next, 1).get(0));
    }

    @Test
    public void theRequestWithoutALegionStoresNothing() {
        Char chr = character(null, false);
        UnionHandler.handleUnionStatRequest(chr, new InPacket(UnionStatPacketTest.bytes(REQUEST)));
        assertNull(chr.getQuestManager().getQuestById(QuestConstants.UNION_RANK));
        verify(chr, never()).write(any(OutPacket.class));
    }

    @Test
    public void initUnionAfterANoticeOnlyRecordSetsTheRank() {
        Char chr = character(loaded("notice=1"));
        chr.getUnion().setUnionRank(0);
        doReturn(mock(UnionRaid.class)).when(chr).getUnionRaid();
        chr.getQuestManager().initUnion();
        Quest record = chr.getQuestManager().getQuestById(QuestConstants.UNION_RANK);
        assertEquals("1", record.getProperty(Union.STAT_NOTICE_KEY));
        assertEquals("101", record.getProperty(Union.RANK_RECORD_KEY));
    }

    /** The record as the database load leaves it: the value only, no parsed keys. */
    private static Quest loaded(String value) {
        Quest record = new Quest(QuestConstants.UNION_RANK, QuestStatus.Started);
        record.setQrValue(value);
        return record;
    }

    private static Char character(Quest rankRecord) {
        return character(rankRecord, true);
    }

    private static Char character(Quest rankRecord, boolean legionFounded) {
        Union union = new Union();
        union.setUnionRank(LEGION_RANK);
        Char chr = spy(MockUtil.createChar());
        chr.setQuestManager(new QuestManager(chr));
        if (rankRecord != null) {
            chr.getQuestManager().getQuests().put(QuestConstants.UNION_RANK, rankRecord);
        }
        if (legionFounded) {
            chr.getQuestManager().getQuests().put(QuestConstants.UNION_START_QUEST,
                    new Quest(QuestConstants.UNION_START_QUEST, QuestStatus.Completed));
        }
        doReturn(union).when(chr).getUnion();
        doNothing().when(chr).write(any(OutPacket.class));
        return chr;
    }

    private static List<OutPacket> sent(Char chr, int count) {
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        verify(chr, times(count)).write(sent.capture());
        return sent.getAllValues();
    }

}
