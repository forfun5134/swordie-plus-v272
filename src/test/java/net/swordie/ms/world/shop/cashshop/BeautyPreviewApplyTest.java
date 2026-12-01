package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.avatar.AvatarData;
import net.swordie.ms.client.character.avatar.AvatarLook;
import net.swordie.ms.client.character.avatar.EarStyle;
import net.swordie.ms.client.character.info.ZeroInfo;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.handlers.CashShopHandler;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import org.junit.Rule;
import org.junit.Test;

import java.io.StringReader;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.*;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

public class BeautyPreviewApplyTest {
    @Rule public StandInDatabase database = new StandInDatabase();
    private final List<OutPacket> sent = new ArrayList<>();

    private Char player(int job, int gender) {
        var chr = new Char() {
            @Override public World getWorld() { return null; }
            @Override public Account getAccount() { return null; }
            @Override public void write(OutPacket packet) {
                sent.add(packet);
                if (getClient() != null) getClient().write(packet);
            }
            @Override public void updateZeroInfo() {} // test the saved Zero fields, not unrelated field broadcasts
        };
        chr.setAvatarData(new AvatarData());
        var stats = new CharacterStat(true);
        stats.setJob(job); stats.setGender(gender); stats.setHair(30000); stats.setFace(20000);
        stats.setSkin(4); stats.setStr(123);
        chr.getAvatarData().setCharacterStat(stats);
        chr.getAvatarData().setAvatarLook(look(job, gender, 30000, 20000, false));
        chr.getAvatarData().getAvatarLook().getHairEquips().clear();
        chr.setInCashShop(true);
        return chr;
    }

    private static AvatarLook look(int job, int gender, int hair, int face, boolean secondary) {
        var look = new AvatarLook(true);
        look.setJob(job); look.setGender((byte) gender); look.setEncodedHair(hair); look.setEncodedFace(face);
        look.setEarStyle(EarStyle.Normal); look.setZeroBetaLook(secondary); look.setDressUp(secondary);
        look.setSkin((byte) 99); // ignored by the custom apply endpoint
        look.getHairEquips().add(1000000); // ignored equipment is never equipped or awarded
        return look;
    }

    private static byte[] body(AvatarLook look) {
        var packet = new OutPacket(0);
        look.encode(packet);
        return Arrays.copyOfRange(packet.getData(), 2, packet.getData().length);
    }

    private static BeautyCatalog catalog() throws Exception {
        return BeautyCatalog.read(new StringReader("5150040.male=30010\n5150040.female=31010,31110\n"
                + "5152053.male=20001\n5152053.female=21001"), 1, new BeautyCatalog.Styles() {
            public List<Integer> all(boolean hair) { throw new AssertionError(); }
            public boolean exists(int style) { return true; }
        });
    }

    @Test public void decodesTheActualAvatarEncoderWithoutImportingEquipmentOrSkin() {
        for (int job : new int[]{0, 3000, 3100, 3600, 6500, 10112}) {
            var data = body(look(job, 0, 30017, 20801, false));
            var preview = BeautyPreviewApply.decode(new InPacket(data)).orElseThrow();
            assertEquals(30017, preview.hair()); assertEquals(20801, preview.face());
            assertEquals(job, preview.job()); assertFalse(preview.secondary());
        }
    }

    @Test public void stripsTheNativeLookFlagFromTheReportedHairAndFaceBeforeValidation() throws Exception {
        byte[] bytes = body(look(3000, 1, 31110, 21001, false));
        var wire = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        wire.putInt(15, 1_000_031_110); // exact hair value reported by the live client
        wire.putInt(6, 1_000_021_001);
        var preview = BeautyPreviewApply.decode(new InPacket(bytes)).orElseThrow();
        assertEquals(31110, preview.hair()); assertEquals(21001, preview.face());
        var chr = player(3000, 1);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
        }
        assertEquals(31110, chr.getStat(Stat.hair)); assertEquals(21001, chr.getStat(Stat.face));
    }

    @Test public void stripsOnlyTheNativeFlagAndPreservesInnerMixedColours() throws Exception {
        int hair = AvatarLook.mixedId(30010, 7, 45), face = AvatarLook.mixedId(20001, 8, 25);
        byte[] bytes = body(look(3000, 0, hair, face, false));
        var wire = java.nio.ByteBuffer.wrap(bytes).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        wire.putInt(15, 1_000_000_000 + hair); wire.putInt(6, 1_000_000_000 + face);
        var preview = BeautyPreviewApply.decode(new InPacket(bytes)).orElseThrow();
        assertEquals(hair, preview.hair()); assertEquals(face, preview.face());
        var chr = player(3000, 0);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
        }
        assertEquals(hair, chr.getAvatarData().getAvatarLook().getEncodedHair());
        assertEquals(face, chr.getAvatarData().getAvatarLook().getEncodedFace());
    }

    @Test public void recognizesZeroBetaAndAngelicBusterDressPreviewFlags() {
        for (int job : new int[]{6500, 10112}) {
            var preview = BeautyPreviewApply.decode(new InPacket(body(look(job, 1, 31010, 21001, true)))).orElseThrow();
            assertTrue(preview.secondary());
        }
    }

    @Test public void acceptsFourTotemSlotsInTheV272Look() {
        var appearance = look(3000, 0, 30010, 20001, false);
        appearance.getTotems().addAll(List.of(1202000, 1202001, 1202002, 1202003));
        var preview = BeautyPreviewApply.decode(new InPacket(body(appearance))).orElseThrow();
        assertEquals(30010, preview.hair());
        assertEquals(20001, preview.face());
    }

    @Test public void truncatedOversizedAndInvalidModeRequestsAreRejected() {
        for (int size = 0; size < 701; size++) {
            assertTrue(BeautyPreviewApply.decode(new InPacket(new byte[size])).isEmpty());
        }
        assertTrue(BeautyPreviewApply.decode(new InPacket(new byte[2049])).isEmpty());
        byte[] complete = body(look(3000, 0, 30010, 20001, false));
        for (int size = 701; size < complete.length; size++) {
            assertTrue(BeautyPreviewApply.decode(new InPacket(Arrays.copyOf(complete, size))).isEmpty());
        }
        byte[] invalid = body(look(6500, 1, 31010, 21001, true));
        invalid[invalid.length - 104] = 2;
        assertTrue(BeautyPreviewApply.decode(new InPacket(invalid)).isEmpty());
        invalid[0] = 3;
        assertTrue(BeautyPreviewApply.decode(new InPacket(invalid)).isEmpty());
    }

    @Test public void appliesExactPreviewColoursToPersistentStatsAndLookAndIgnoresOtherFields() throws Exception {
        var chr = player(3000, 0);
        var preview = BeautyPreviewApply.decode(new InPacket(body(look(3000, 0, 30017, 20801, false)))).orElseThrow();
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
        }
        assertEquals(30017, chr.getStat(Stat.hair)); assertEquals(20801, chr.getStat(Stat.face));
        assertEquals(30017, chr.getAvatarData().getAvatarLook().getHair());
        assertEquals(4, chr.getStat(Stat.skin)); assertEquals(123, chr.getStat(Stat.str));
        assertEquals(3000, chr.getJob()); assertTrue(chr.getAvatarData().getAvatarLook().getHairEquips().isEmpty());
        assertEquals(OutHeader.CASH_SHOP_CHAR_STAT_CHANGED.getValue(), sent.getFirst().getHeader());
    }

    @Test public void validationIsAtomicAndRejectsWrongGenderMissingAndUnlistedStyles() throws Exception {
        for (var preview : List.of(
                new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20002, false),
                new BeautyPreviewApply.Preview(0, (short) 3000, 31010, 20001, false),
                new BeautyPreviewApply.Preview(1, (short) 3000, 31010, 21001, false),
                new BeautyPreviewApply.Preview(0, (short) 3500, 30010, 20001, false),
                new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20001, true))) {
            var chr = player(3000, 0);
            try (var module = mockStatic(BeautyModule.class)) {
                module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
                BeautyPreviewApply.apply(chr, preview, catalog());
            }
            assertEquals(30000, chr.getStat(Stat.hair)); assertEquals(20000, chr.getStat(Stat.face));
        }
        var chr = player(3000, 0);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(false);
            BeautyPreviewApply.apply(chr, new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20001, false), catalog());
            assertEquals(30000, chr.getStat(Stat.hair));
        }
    }

    @Test public void rejectsFieldSessionsAndKeepsUnchangedPartsOutsideTheCatalog() throws Exception {
        var chr = player(3000, 0);
        var preview = new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20000, false);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            chr.setInCashShop(false);
            BeautyPreviewApply.apply(chr, preview, catalog());
            assertEquals(30000, chr.getStat(Stat.hair));
            chr.setInCashShop(true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
            assertEquals(20000, chr.getStat(Stat.face));
        }
    }

    @Test public void betaChangesStayOnBetaAndAreCopiedToTheSavedZeroInfo() throws Exception {
        var chr = player(10112, 0);
        chr.getAvatarData().setZeroAvatarLook(look(10112, 1, 31000, 21000, true));
        chr.setZeroInfo(new ZeroInfo());
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            var preview = new BeautyPreviewApply.Preview(1, (short) 10112, 31010, 21001, true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
        }
        assertEquals(31010, chr.getZeroInfo().getSubHair()); assertEquals(21001, chr.getZeroInfo().getSubFace());
        assertEquals(30000, chr.getStat(Stat.hair)); assertEquals(20000, chr.getStat(Stat.face));
    }

    @Test public void dressUpChangesAreSavedWithoutChangingTheNormalAppearanceOrSavedSalonSlots() throws Exception {
        var chr = player(6500, 1);
        var album = chr.getBeautyAlbum();
        album.set(net.swordie.ms.client.character.BeautyAlbum.HAIR * 10000, 31000);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            var preview = new BeautyPreviewApply.Preview(1, (short) 6500, 31010, 21001, true);
            assertTrue(BeautyPreviewApply.apply(chr, preview, catalog()).contains("applied"));
        }
        assertEquals(31010, album.getDressHair()); assertEquals(21001, album.getDressFace());
        assertEquals(30000, chr.getStat(Stat.hair)); assertEquals(20000, chr.getStat(Stat.face));
        assertEquals(31000, album.get(net.swordie.ms.client.character.BeautyAlbum.HAIR * 10000));
        assertFalse(database.saved.isEmpty());
    }

    @Test public void exactMixedColoursSurviveApplication() throws Exception {
        var chr = player(3000, 0);
        int hair = AvatarLook.mixedId(30010, 2, 35), face = AvatarLook.mixedId(20001, 3, 40);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            assertTrue(BeautyPreviewApply.apply(chr,
                    new BeautyPreviewApply.Preview(0, (short) 3000, hair, face, false), catalog()).contains("applied"));
        }
        assertEquals(hair, chr.getAvatarData().getAvatarLook().getEncodedHair());
        assertEquals(face, chr.getAvatarData().getAvatarLook().getEncodedFace());
        assertEquals(30010, chr.getStat(Stat.hair)); assertEquals(20001, chr.getStat(Stat.face));
    }

    @Test public void customRequestIsHandledAndRepliesUnlockTheCashShop() throws Exception {
        var chr = player(3000, 0);
        var packet = new OutPacket(0);
        packet.encodeInt(3); packet.encodeArr(body(look(3000, 0, 30010, 20001, false)));
        var configured = catalog();
        try (var catalogs = mockStatic(BeautyCatalog.class); var module = mockStatic(BeautyModule.class)) {
            catalogs.when(BeautyCatalog::get).thenReturn(configured);
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            CashShopHandler.handleCashShopLookRequest(chr, new InPacket(Arrays.copyOfRange(packet.getData(), 2, packet.getData().length)));
        }
        assertEquals(30010, chr.getStat(Stat.hair));
        assertEquals(OutHeader.BROADCAST_MSG.getValue(), sent.getLast().getHeader());
        var invalid = new OutPacket(0); invalid.encodeInt(3); invalid.encodeByte(0);
        CashShopHandler.handleCashShopLookRequest(chr, new InPacket(Arrays.copyOfRange(invalid.getData(), 2, invalid.getData().length)));
        assertEquals(OutHeader.BROADCAST_MSG.getValue(), sent.getLast().getHeader());
    }

    @Test public void popupUsesAnInGameMessageAndNeverTheBrowserOpcode() {
        byte[] data = CCashShop.beautyApplyMessage("Beauty applied").getData();
        var packet = new InPacket(data);
        assertEquals(OutHeader.BROADCAST_MSG.getValue(), Short.toUnsignedInt(packet.decodeShort()));
        assertEquals(1, packet.decodeByte());
        assertEquals("Beauty applied", packet.decodeString());
        assertEquals(0, packet.getUnreadAmount());
        assertArrayEquals(new byte[]{(byte) 0x97, 0x0a, 4}, CCashShop.releaseRequestLock().getData());
    }

    @Test public void rejectedStylesReportTheExactIdsAndCauseWithoutChangingEitherPart() throws Exception {
        var chr = player(3000, 0);
        try (var module = mockStatic(BeautyModule.class)) {
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            String result = BeautyPreviewApply.apply(chr,
                    new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20002, false), catalog());
            assertTrue(result, result.contains("Face 20002 (base 20002)"));
            assertTrue(result, result.contains("not listed"));
            module.when(() -> BeautyModule.exists(30010)).thenReturn(false);
            result = BeautyPreviewApply.apply(chr,
                    new BeautyPreviewApply.Preview(0, (short) 3000, 30010, 20000, false), catalog());
            assertTrue(result, result.contains("Hair 30010 (base 30010)"));
            assertTrue(result, result.contains("missing from the server"));
        }
        assertEquals(30000, chr.getStat(Stat.hair)); assertEquals(20000, chr.getStat(Stat.face));
    }

    @Test public void cashShopStatsMatchTheDirectNativeDecoderAndTheReportedCrashValues() {
        // Independent wire fixture from the native decoder: uint64 mask, int32 face, int32 hair, then EOF.
        byte[] expected = java.util.HexFormat.of().parseHex("920a06000000000000001c5800004a790000");
        byte[] actual = CCashShop.beautyStatsChanged(22556, 31050).getData();
        assertArrayEquals(expected, actual);
        var packet = new InPacket(actual);
        assertEquals(2706, Short.toUnsignedInt(packet.decodeShort()));
        assertEquals(6L, packet.decodeLong());
        assertEquals(22556, packet.decodeInt());
        assertEquals(31050, packet.decodeInt());
        assertEquals(0, packet.getUnreadAmount());
    }

    @Test public void directCashShopStatReplyPreservesMixedColoursAndHasNoNormalStatWrapper() {
        int face = AvatarLook.mixedId(20001, 8, 25), hair = AvatarLook.mixedId(30010, 7, 45);
        var packet = new InPacket(CCashShop.beautyStatsChanged(face, hair).getData());
        packet.decodeShort();
        assertEquals(6L, packet.decodeLong());
        assertEquals(face, packet.decodeInt()); assertEquals(hair, packet.decodeInt());
        assertEquals(0, packet.getUnreadAmount());
    }

    @Test public void theUnpatchedSaveActionCannotApplyAnythingAndGetsAnUnlockingExplanation() {
        var chr = player(3000, 0);
        var packet = new OutPacket(0);
        packet.encodeInt(1); packet.encodeArr(body(look(3000, 0, 30010, 20001, false)));
        CashShopHandler.handleCashShopLookRequest(chr,
                new InPacket(Arrays.copyOfRange(packet.getData(), 2, packet.getData().length)));
        assertEquals(30000, chr.getStat(Stat.hair)); assertEquals(20000, chr.getStat(Stat.face));
        assertEquals(2, sent.size());
        assertEquals(OutHeader.CASH_SHOP_REQUEST_LOCK_RESULT.getValue(), sent.getFirst().getHeader());
        assertEquals(OutHeader.BROADCAST_MSG.getValue(), sent.getLast().getHeader());
        var reply = new InPacket(sent.getLast().getData()); reply.decodeShort();
        assertEquals(1, reply.decodeByte());
        assertTrue(reply.decodeString().contains("PatchBeautyClient.cmd"));
    }

    @Test public void applyAndBothRepliesPassThroughRealDispatchAndTheDefaultEncryptedTransport() throws Exception {
        var configured = catalog();
        byte[] seed = {(byte) 0xbc, 0x51, 0x42, (byte) 0xf2};
        var handler = new net.swordie.ms.connection.netty.ChannelHandler(false);
        var channel = new io.netty.channel.embedded.EmbeddedChannel(
                new net.swordie.ms.connection.netty.PacketEncoder(), handler);
        var client = new net.swordie.ms.client.Client(channel, seed.clone(), new byte[4]);
        var chr = player(3000, 0);
        chr.setClient(client); client.setChr(chr); client.setFieldTestGate(true);
        channel.attr(net.swordie.ms.connection.netty.NettyClient.CLIENT_KEY).set(client);
        channel.attr(net.swordie.ms.connection.netty.NettyClient.CRYPTO_KEY)
                .set(new net.swordie.ms.connection.crypto.MapleCrypto());
        var field = net.swordie.ms.connection.netty.ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        @SuppressWarnings("unchecked") var handlers =
                (Map<net.swordie.ms.handlers.header.InHeader, java.lang.reflect.Method>) field.get(null);
        var header = net.swordie.ms.handlers.header.InHeader.CASH_SHOP_LOOK_REQUEST;
        var previous = handlers.put(header, CashShopHandler.class.getMethod("handleCashShopLookRequest", Char.class, InPacket.class));
        try (var catalogs = mockStatic(BeautyCatalog.class); var module = mockStatic(BeautyModule.class)) {
            catalogs.when(BeautyCatalog::get).thenReturn(configured);
            module.when(() -> BeautyModule.exists(anyInt())).thenReturn(true);
            var request = new OutPacket(header.getValue());
            request.encodeInt(3); request.encodeArr(body(look(3000, 0, 30010, 20001, false)));
            handler.channelRead0(channel.pipeline().context(handler), new InPacket(request.getData()));
            assertEquals(30010, chr.getStat(Stat.hair)); assertEquals(3, sent.size());
            assertEquals(OutHeader.CASH_SHOP_REQUEST_LOCK_RESULT.getValue(), sent.get(1).getHeader());
            assertEquals(OutHeader.BROADCAST_MSG.getValue(), sent.get(2).getHeader());
            for (int i = 0; i < 3; i++) {
                io.netty.buffer.ByteBuf wire = channel.readOutbound();
                assertNotNull("Apply reply blocked by default filter", wire);
                try {
                    wire.skipBytes(4);
                    byte[] plain = new byte[wire.readableBytes()]; wire.readBytes(plain);
                    net.swordie.ms.connection.crypto.MapleCrypto.encInit(seed[0], plain, true);
                    net.swordie.ms.connection.crypto.MapleCrypto.getNewIv(seed);
                    assertArrayEquals(sent.get(i).getData(), plain);
                } finally { wire.release(); }
            }
            assertNull(channel.readOutbound());
        } finally {
            if (previous == null) handlers.remove(header); else handlers.put(header, previous);
            channel.pipeline().remove(handler); channel.finishAndReleaseAll();
        }
    }
}
