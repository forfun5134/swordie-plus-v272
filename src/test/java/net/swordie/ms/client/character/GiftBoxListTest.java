package net.swordie.ms.client.character;

import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.enums.FirstEnterRewardPacketType;
import net.swordie.ms.enums.FirstEnterRewardType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.util.FileTime;
import org.junit.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.Assert.assertEquals;

/** The gift box packet, as the 272 client reads it (0x1460516e0, each gift through 0x1407fe960 with mask 9). */
public class GiftBoxListTest {
    private static final int GIFT_ID = 41;
    private static final int MESOS = 5000;
    private static final int EXP = 2_000_000_000;
    private static final byte LOAD = 9;
    private static final byte MESO_CLAIMED = 14;
    private static final byte NX_CLAIMED = 11;
    private static final byte ITEM_CLAIMED = 12;
    private static final int ITEM_ID = 2000005;
    private static final int ITEM_COUNT = 30;

    private static FirstEnterReward gift(int itemId, int quantity, FirstEnterRewardType type) {
        FirstEnterReward gift = new FirstEnterReward(1, itemId, quantity, type, "test gift");
        gift.setId(GIFT_ID);
        gift.setExpireTime(FileTime.fromType(FileTime.Type.MAX_TIME));
        return gift;
    }

    private static InPacket read(OutPacket packet) {
        assertEquals(OutHeader.FIRST_ENTER_REWARD.getValue(), packet.getHeader());
        return new InPacket(packet.getData());
    }

    /** Reads one gift and returns {type, item, count, points, mesos, exp, key}; the dates and texts are skipped. */
    private static long[] readGift(InPacket in) {
        assertEquals(GIFT_ID, in.decodeInt());
        for (int i = 0; i < 4; i++) {
            in.decodeFT();
        }
        int type = in.decodeInt();
        int item = in.decodeInt();
        int count = in.decodeInt();
        in.decodeInt();
        in.decodeFT();
        in.decodeInt();
        int points = in.decodeInt();
        long mesos = in.decodeLong();
        long exp = in.decodeLong();
        in.decodeInt();
        in.decodeInt();
        for (int i = 0; i < 3; i++) {
            in.decodeString();
        }
        assertEquals("test gift", in.decodeString());
        assertEquals(0, in.decodeInt());
        int key = in.decodeInt();
        return new long[]{type, item, count, points, mesos, exp, key};
    }

    private static InPacket list(FirstEnterReward gift) {
        Set<FirstEnterReward> gifts = new HashSet<>();
        gifts.add(gift);
        InPacket in = read(WvsContext.firstEnterReward(gifts, FirstEnterRewardPacketType.Load_Items, null));
        in.decodeShort();
        assertEquals(LOAD, in.decodeByte());
        in.decodeLong();
        assertEquals(1, in.decodeInt());
        return in;
    }

    @Test
    public void theListIsSentAtLogin() throws Exception {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        java.lang.reflect.Field gifts = Char.class.getDeclaredField("firstEnterRewards");
        gifts.setAccessible(true);
        gifts.set(chr, new HashSet<>(java.util.Collections.singleton(gift(0, MESOS, FirstEnterRewardType.Meso))));
        chr.checkFirstEnterReward();
        assertEquals(1, sent.size());
        InPacket in = read(sent.get(0));
        in.decodeShort();
        assertEquals(LOAD, in.decodeByte());
        in.decodeLong();
        assertEquals(1, in.decodeInt());
    }

    @Test
    public void aMesoGiftReadsToTheEnd() {
        InPacket in = list(gift(0, MESOS, FirstEnterRewardType.Meso));
        long[] g = readGift(in);
        assertEquals(FirstEnterRewardType.Meso.getVal(), g[0]);
        assertEquals(MESOS, g[4]);
        assertEquals(0, g[5]);
        assertEquals(GIFT_ID, g[6]);
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void expIsALongAfterTheMesos() {
        InPacket in = list(gift(0, EXP, FirstEnterRewardType.Exp));
        long[] g = readGift(in);
        assertEquals(0, g[4]);
        assertEquals(EXP, g[5]);
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void anItemGiftCarriesItsItemAndCount() {
        InPacket in = list(gift(ITEM_ID, ITEM_COUNT, FirstEnterRewardType.GameItem));
        long[] g = readGift(in);
        assertEquals(ITEM_ID, g[1]);
        assertEquals(ITEM_COUNT, g[2]);
        assertEquals(0, g[3]);
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void aMesoClaimNamesTheGiftAndTheAmount() {
        InPacket in = read(WvsContext.firstEnterReward(new HashSet<>(), FirstEnterRewardPacketType.Meso_Claimed, gift(0, MESOS,
                FirstEnterRewardType.Meso)));
        in.decodeShort();
        assertEquals(MESO_CLAIMED, in.decodeByte());
        assertEquals(GIFT_ID, in.decodeInt());
        assertEquals(MESOS, in.decodeLong());
        assertEquals(GIFT_ID, in.decodeInt());
        assertEquals(0, in.getUnreadAmount());
    }

    @Test
    public void aPointClaimAndAnItemClaimAreTwoInts() {
        InPacket nx = read(WvsContext.firstEnterReward(new HashSet<>(), FirstEnterRewardPacketType.Nx_Claimed, gift(0, MESOS,
                FirstEnterRewardType.MaplePoints)));
        nx.decodeShort();
        assertEquals(NX_CLAIMED, nx.decodeByte());
        assertEquals(GIFT_ID, nx.decodeInt());
        assertEquals(MESOS, nx.decodeInt());
        assertEquals(0, nx.getUnreadAmount());
        InPacket item = read(WvsContext.firstEnterReward(new HashSet<>(), FirstEnterRewardPacketType.Item_Claimed, gift(ITEM_ID, 1,
                FirstEnterRewardType.GameItem)));
        item.decodeShort();
        assertEquals(ITEM_CLAIMED, item.decodeByte());
        assertEquals(GIFT_ID, item.decodeInt());
        assertEquals(GIFT_ID, item.decodeInt());
        assertEquals(0, item.getUnreadAmount());
    }

    /** An empty gift box sends no list at login or on a warp. */
    @Test
    public void noGiftBoxListIsSentAtLoginOrAfterAGift() throws Exception {
        List<OutPacket> sent = new ArrayList<>();
        Char chr = new Char() {
            @Override
            public void write(OutPacket outPacket) {
                sent.add(outPacket);
            }
        };
        java.lang.reflect.Field gifts = Char.class.getDeclaredField("firstEnterRewards");
        gifts.setAccessible(true);
        gifts.set(chr, new HashSet<FirstEnterReward>());
        chr.checkFirstEnterReward();
        assertEquals(0, sent.size());
    }
}
