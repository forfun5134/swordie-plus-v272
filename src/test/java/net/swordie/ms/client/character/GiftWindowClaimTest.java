package net.swordie.ms.client.character;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.FirstEnterRewardType;
import net.swordie.ms.handlers.user.UserHandler;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;

/** The gift box: the notifier window's claim and refusal, and the dialog's claim, give through one step. */
public class GiftWindowClaimTest {
    @Rule
    public StandInDatabase db = new StandInDatabase();

    private static final int GIFT_ID = 41;
    private static final int MESOS = 5000;
    private final List<OutPacket> sent = new ArrayList<>();
    private final Set<FirstEnterReward> gifts = new HashSet<>();

    private Char withMesoGift() {
        Char chr = spy(MockUtil.createChar());
        FirstEnterReward gift = new FirstEnterReward(chr.getId(), 0, MESOS, FirstEnterRewardType.Meso, "test");
        gift.setId(GIFT_ID);
        gift.setExpireTime(FileTime.fromType(FileTime.Type.MAX_TIME));
        gifts.add(gift);
        doReturn(gifts).when(chr).getFirstEnterRewards();
        doAnswer(i -> gifts.remove(i.<FirstEnterReward>getArgument(0))).when(chr).removeFirstEnterReward(any());
        doAnswer(i -> sent.add(i.getArgument(0))).when(chr).write(any(OutPacket.class));
        doReturn(true).when(chr).canAddMoney(anyLong());
        doAnswer(i -> null).when(chr).addMoney(anyLong());
        return chr;
    }

    @Test
    public void theWindowsClaimGivesAndSaysSo() {
        Char chr = withMesoGift();
        FirstEnterReward.claimFromWindow(chr, GIFT_ID, false);
        verify(chr).addMoney((long) MESOS);
        assertTrue(gifts.isEmpty());
        assertEquals(2, sent.size());
    }

    @Test
    public void aRefusalOnlyTakesTheGiftAway() {
        Char chr = withMesoGift();
        FirstEnterReward.claimFromWindow(chr, GIFT_ID, true);
        verify(chr, never()).addMoney(anyLong());
        assertTrue(gifts.isEmpty());
        assertEquals(1, sent.size());
    }

    @Test
    public void theDialogsClaimGivesTheSameWay() {
        Char chr = withMesoGift();
        assertNull(FirstEnterReward.claim(chr, GIFT_ID));
        verify(chr).addMoney((long) MESOS);
        assertTrue(gifts.isEmpty());
    }

    /** The claim as the 272 client sends it (0x144f5b930: the gift through 0x1407fe480 with mask 0, then 1). */
    private static InPacket claimRequest(byte answer) {
        OutPacket out = new OutPacket();
        out.encodeInt(GIFT_ID);
        out.encodeInt(FirstEnterRewardType.Meso.getVal());
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeFT(FileTime.fromType(FileTime.Type.MAX_TIME));
        out.encodeInt(0);
        out.encodeInt(0);
        out.encodeLong(MESOS);
        out.encodeLong(0);
        out.encodeInt(0);
        out.encodeInt(0);
        for (int i = 0; i < 3; i++) {
            out.encodeString("");
        }
        out.encodeInt(0);
        out.encodeInt(GIFT_ID);
        out.encodeByte(answer);
        return new InPacket(out.getData());
    }

    @Test
    public void theClientsClaimRequestReadsToTheAnswer() {
        Char chr = withMesoGift();
        InPacket in = claimRequest((byte) 1);
        UserHandler.handleFirstEnterRewardClaimRequest(chr, in);
        assertEquals(0, in.getUnreadAmount());
        verify(chr).addMoney((long) MESOS);
        assertTrue(gifts.isEmpty());
    }

    @Test
    public void theClientsRefusalTakesTheGiftAway() {
        Char chr = withMesoGift();
        UserHandler.handleFirstEnterRewardClaimRequest(chr, claimRequest((byte) 2));
        verify(chr, never()).addMoney(anyLong());
        assertTrue(gifts.isEmpty());
    }
}
