package net.swordie.ms.handlers;

import io.netty.buffer.ByteBuf;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.crypto.MapleCrypto;
import net.swordie.ms.connection.netty.FieldGateMode;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.connection.netty.PacketEncoder;
import net.swordie.ms.connection.packet.Stage;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.EtcData;
import net.swordie.ms.loaders.containerclasses.CommodityItem;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.world.WorldType;
import net.swordie.ms.world.shop.cashshop.CashShop;
import net.swordie.ms.world.shop.cashshop.HeroicCatalog;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;

/**
 * Reads the native v271 commodity override grammar, through the actual field packet gate. Heroic worlds hide the
 * offers the client's data shows there but no route here delivers (CS_COMMODITY modified data, 0x1406307F0: int SN,
 * long flags, then one field per flag). Rows the client already leaves out of the world aren't sent.
 */
public class HeroicCashShopCatalogTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int KRONOS = 45;
    private static final int SOLD = 110300069; // Premium Water of Life
    private static final int UNSOLD = 110300074; // Respawn Token, as if the client listed it for Kronos
    private static final int OTHER_WORLDS = 110300075;
    private static final int OFF_SALE = 110300001;
    private static final int ORDINARY = 10000000;
    private static final int BLOCKED_NX = 10000001;
    private static final int ENDED = 10000002;
    private static final int MESO_UNROUTED = 87000099; // a meso serial no Heroic offer sells
    private static final int MESO_ROUTED = 87000122; // Monster Park Additional Entry Ticket
    private static final int PACKAGE = 170101273;
    private static final long ON_SALE_FLAG = 0x400;

    private Map<Integer, CommodityItem> commodities;
    private final Map<Integer, CommodityItem> saved = new HashMap<>();

    @Before @SuppressWarnings("unchecked") public void seedCommodities() throws Exception {
        Field field = EtcData.class.getDeclaredField("commodityItems");
        field.setAccessible(true);
        commodities = (Map<Integer, CommodityItem>) field.get(null);
        commodity(SOLD, 5689000, true, KRONOS);
        commodity(UNSOLD, 5510000, true, KRONOS);
        commodity(OTHER_WORLDS, 5130000, true, 1);
        commodity(OFF_SALE, 5062029, false, KRONOS);
        commodity(ORDINARY, 5252030, true, KRONOS);
        commodity(BLOCKED_NX, 5062009, true, KRONOS);
        commodity(ENDED, 5252030, true, KRONOS).setSaleEnd(1);
        commodity(MESO_UNROUTED, 5050100, true, KRONOS);
        commodity(MESO_ROUTED, 5252030, true, KRONOS);
        commodity(PACKAGE, 9106251, true, KRONOS);
    }

    private CommodityItem commodity(int sn, int itemId, boolean onSale, int world) {
        saved.put(sn, commodities.get(sn));
        var ci = new CommodityItem();
        ci.setSn(sn);
        ci.setItemId(itemId);
        ci.setPrice(1);
        ci.setOnSale(onSale);
        ci.setWorlds(new int[]{world});
        commodities.put(sn, ci);
        return ci;
    }

    @After public void restoreCommodities() {
        FeatureOverrides.clear();
        saved.forEach((sn, ci) -> {
            if (ci == null) {
                commodities.remove(sn);
            } else {
                commodities.put(sn, ci);
            }
        });
    }

    private static String sha256(byte[] bytes) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private void check(WorldType type, List<Integer> hidden) {
        FeatureOverrides.setWorld(WorldId.Kronos.getVal(), Map.of());
        var chr = WorldTestUtil.player(type, WorldId.Kronos);
        var character = new OutPacket();
        CharEncoder.encodeV271Minimal(chr, character);
        var channel = new EmbeddedChannel(new PacketEncoder());
        byte[] seed = new byte[4];
        var client = new Client(channel, seed.clone(), new byte[4]);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        channel.attr(NettyClient.CRYPTO_KEY).set(new MapleCrypto());
        client.setWorldId((byte) WorldId.Kronos.getVal());
        client.setChr(chr); chr.setClient(client); client.setFieldTestGate(true);
        boolean wasHold = FieldGateMode.isHold();
        FieldGateMode.setHold(true);
        try {
            client.write(Stage.setCashShop(chr, new CashShop(), HeroicCatalog.hiddenOffers(chr)));
            ByteBuf frame = channel.readOutbound();
            assertNotNull("The native catalog must pass the QA filter", frame);
            byte[] body;
            try {
                frame.skipBytes(4); body = new byte[frame.readableBytes()]; frame.readBytes(body);
            } finally { frame.release(); }
            MapleCrypto.encInit(seed[0], body, true);
            var packet = ByteBuffer.wrap(body).order(ByteOrder.LITTLE_ENDIAN);
            assertEquals(OutHeader.SET_CASH_SHOP.getValue(), packet.getShort());
            packet.position(2 + 8 + character.getLength());
            // the five body flags and the lists below are a GMS v272 SET_CASH_SHOP log, byte for byte
            // (CashShopListsGoldenTest holds the log; 6fbf52f6f)
            for (int flag : new int[]{0, 1, 0, 0, 1}) assertEquals(flag, packet.get());
            assertEquals(hidden.size(), packet.getShort());
            for (int sn : hidden) {
                assertEquals(sn, packet.getInt());
                assertEquals(ON_SALE_FLAG, packet.getLong());
                assertEquals(0, packet.get());
            }
            assertEquals(0, packet.getShort());
            // that log's body after its flags and two empty lists: 63 packages first, 4829 bytes, this SHA-256
            byte[] rest = new byte[packet.remaining()]; packet.get(rest);
            assertEquals(63, ByteBuffer.wrap(rest).order(ByteOrder.LITTLE_ENDIAN).getInt());
            assertEquals("Native decoder must consume the complete catalog", 4829, rest.length);
            assertEquals("a6ae0605e6d38c154d3d091cbbdcfc7672a2bab210e47e776377d8992a532d24", sha256(rest));
            client.write(new OutPacket(32760));
            assertNull("Unverified packets must remain blocked", channel.readOutbound());
        } finally { FieldGateMode.setHold(wasHold); chr.setClient(null); channel.finishAndReleaseAll(); }
    }

    @Test public void heroicWorldHidesTheOffersItDoesNotDeliver() {
        GameDataAssume.wz();
        check(WorldType.Reboot, List.of(BLOCKED_NX, MESO_UNROUTED, UNSOLD));
    }
    @Test public void interactiveWorldKeepsItsUnmodifiedCatalog() {GameDataAssume.wz(); check(WorldType.Normal, List.of()); }
}
