package net.swordie.ms.connection.netty;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.handlers.ClientRequestLock;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A 272 request that sets the client's request lock is answered with EXCL_REQUEST when it is dropped or fails. */
public class RequestLockReleaseTest {
    @Rule public StandInDatabase database = new StandInDatabase();
    /** EXCL_REQUEST as GMS v272 sends it (lethe-friend 2016 Channel 1 20:31:44.578). */
    private static final String GMS_UNLOCK = "b100ffffffff";
    /** EXCL_REQUEST_2 (Out 178): clears the area portal lock (0x145f1fa00, ctx+0x2568). */
    private static final String AREA_UNLOCK = "b200";
    private static final String FAILURE = "request lock test handler failed";
    /** 272 sender 0x145f22c40: 4 tick, 4, 4, 1, then the lock; no handler on our side. */
    private static final int UNNAMED_LOCKING_REQUEST = 388;
    /** 272 0x140565000 (inventory lock mode 0x141017a40, lock and unlock): 4 tick, 1 type 9, 2 equip slot, 8 SN, 4 item id; lock via 0x14056a150. */
    private static final int ITEM_LOCK_REQUEST = 738;
    private static final String LOCK_EQUIP_IN_SLOT_3 = "00000000" + "09" + "0300" + "0000000000000000" + "f0dd1300";
    private final byte[] seed = {(byte) 0xbc, 0x51, 0x42, (byte) 0xf2};
    private ChannelHandler handler;
    private EmbeddedChannel channel;
    private Client client;
    private Map<InHeader, Method> handlers;
    private final Map<InHeader, Method> replaced = new EnumMap<>(InHeader.class);
    private static int handled;

    public static void failingHandler(Char chr, InPacket inPacket) {
        handled++;
        throw new IllegalStateException(FAILURE);
    }

    public static void quietHandler(Char chr, InPacket inPacket) {
        handled++;
        inPacket.decodeInt();
    }

    @Before @SuppressWarnings("unchecked")
    public void setup() throws Exception {
        handler = new ChannelHandler(false);
        channel = new EmbeddedChannel(new PacketEncoder(), handler);
        client = new Client(channel, seed.clone(), new byte[4]);
        var chr = new Char() { @Override public String getName() { return "RequestLock"; } };
        chr.setAvatarData(WorldTestUtil.player(WorldType.Reboot).getAvatarData());
        chr.setQuestManager(new QuestManager(chr));
        chr.setClient(client);
        client.setChr(chr);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        var field = ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        handlers = (Map<InHeader, Method>) field.get(null);
        handled = 0;
        client.setFieldTestGate(false);
    }

    @After public void cleanup() {
        replaced.forEach((header, method) -> {
            if (method == null) {
                handlers.remove(header);
            } else {
                handlers.put(header, method);
            }
        });
        channel.finishAndReleaseAll();
    }

    private void handle(InHeader header, String handlerName) throws NoSuchMethodException {
        Method method = handlerName == null ? null
                : getClass().getMethod(handlerName, Char.class, InPacket.class);
        Method previous = method == null ? handlers.remove(header) : handlers.put(header, method);
        replaced.putIfAbsent(header, previous);
    }

    private String lastFailure(InHeader header) {
        return PacketMetrics.INSTANCE.receivedRows(0).stream()
                .filter(row -> header.name().equals(row.get("header")))
                .map(row -> (Map<?, ?>) row.get("lastFailure"))
                .map(failure -> failure == null ? null : String.valueOf(failure.get("message")))
                .findFirst().orElse(null);
    }

    private void receive(int op, String body) {
        String header = String.format("%02x%02x", op & 0xff, (op >> 8) & 0xff);
        handler.channelRead0(channel.pipeline().context(handler), new InPacket(HexFormat.of().parseHex(header + body)));
    }

    private List<String> sent() {
        var result = new ArrayList<String>();
        ByteBuf wire;
        while ((wire = channel.readOutbound()) != null) {
            try {
                wire.skipBytes(4);
                byte[] plain = new byte[wire.readableBytes()];
                wire.readBytes(plain);
                MapleCrypto.encInit(seed[0], plain, true);
                MapleCrypto.getNewIv(seed);
                result.add(HexFormat.of().formatHex(plain));
            } finally {
                wire.release();
            }
        }
        return result;
    }

    @Test public void theClientSendersThatSetTheLockAreKnown() {
        assertTrue(ClientRequestLock.isLocking(InHeader.USER_BAG_ITEM_USE_REQUEST.getValue()));
        assertTrue(ClientRequestLock.isLocking(UNNAMED_LOCKING_REQUEST));
        assertNull(InHeader.getInHeaderByOp(UNNAMED_LOCKING_REQUEST));
    }

    @Test public void aLockingRequestWithNoHandlerIsUnlocked() {
        receive(UNNAMED_LOCKING_REQUEST, "00000000" + "03000000" + "05000000" + "01");
        assertEquals(List.of(GMS_UNLOCK), sent());
    }

    @Test public void anItemLockRequestIsUnlocked() {
        assertNull(InHeader.getInHeaderByOp(ITEM_LOCK_REQUEST));
        receive(ITEM_LOCK_REQUEST, LOCK_EQUIP_IN_SLOT_3);
        assertEquals(List.of(GMS_UNLOCK), sent());
        receive(ITEM_LOCK_REQUEST, LOCK_EQUIP_IN_SLOT_3);
        assertEquals(List.of(GMS_UNLOCK), sent());
    }

    @Test public void anItemLockRequestTheFieldGateDropsIsUnlocked() {
        client.setFieldTestGate(true);
        receive(ITEM_LOCK_REQUEST, LOCK_EQUIP_IN_SLOT_3);
        assertEquals(List.of(GMS_UNLOCK), sent());
    }

    @Test public void aLockingRequestTheFieldGateDropsIsUnlocked() {
        client.setFieldTestGate(true);
        receive(UNNAMED_LOCKING_REQUEST, "00000000" + "03000000" + "05000000" + "01");
        assertEquals(List.of(GMS_UNLOCK), sent());
    }

    @Test public void aLockingRequestWhoseHandlerFailsIsUnlocked() throws Exception {
        handle(InHeader.USER_BAG_ITEM_USE_REQUEST, "failingHandler");
        receive(InHeader.USER_BAG_ITEM_USE_REQUEST.getValue(), "00000000" + "0500" + "57ff2e00" + "03");
        assertEquals(1, handled);
        assertEquals(FAILURE, lastFailure(InHeader.USER_BAG_ITEM_USE_REQUEST));
        assertEquals(List.of(GMS_UNLOCK), sent());
    }

    @Test public void aLockingRequestWhoseHandlerAnswersGetsNoExtraUnlock() throws Exception {
        handle(InHeader.USER_BAG_ITEM_USE_REQUEST, "quietHandler");
        receive(InHeader.USER_BAG_ITEM_USE_REQUEST.getValue(), "00000000");
        assertEquals(1, handled);
        assertEquals(List.of(), sent());
    }

    @Test public void aFailingRequestThatHoldsNoLockGetsNoUnlock() throws Exception {
        handle(InHeader.USER_CHAT, "failingHandler");
        receive(InHeader.USER_CHAT.getValue(), "00000000");
        assertFalse(ClientRequestLock.isLocking(InHeader.USER_CHAT.getValue()));
        assertEquals(1, handled);
        assertEquals(List.of(), sent());
    }

    @Test public void aDroppedAreaPortalRequestGetsTheAreaUnlockOnce() throws Exception {
        handle(InHeader.USER_PORTAL_AREA_REQUEST, null);
        receive(InHeader.USER_PORTAL_AREA_REQUEST.getValue(), "00");
        assertEquals(List.of(AREA_UNLOCK), sent());
    }
}
