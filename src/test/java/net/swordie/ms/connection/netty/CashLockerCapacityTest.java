package net.swordie.ms.connection.netty;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.User;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.trunk.Trunk;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.CCashShop;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.shop.cashshop.CashItemInfo;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class CashLockerCapacityTest {
    @Test public void configuredCapacityIsBoundedByTheNativeUnsignedCount() {
        assertEquals(200, GameConstants.MAX_LOCKER_SIZE);
        assertEquals(200, GameConstants.MAX_LOCKER_BATCH_SIZE);
        try (var settings = mockStatic(ServerSettings.class)) {
            for (int value : new int[]{-1, 0, 1000, 40_000, 65_535, 65_536, Integer.MAX_VALUE}) {
                settings.when(() -> ServerSettings.getInt("cashShop.lockerLimit", GameConstants.MAX_LOCKER_SIZE)).thenReturn(value);
                assertEquals(Math.max(1, Math.min(65_535, value)), GameConstants.lockerLimit());
            }
        }
    }

    @Test public void lockerFullCheckUsesTheSameConfiguredCapacityAsThePacket() {
        var trunk = new Trunk(4);
        trunk.setLocker(new ArrayList<>(Collections.nCopies(39_999, null)));
        try (var settings = mockStatic(ServerSettings.class)) {
            settings.when(() -> ServerSettings.getInt("cashShop.lockerLimit", GameConstants.MAX_LOCKER_SIZE)).thenReturn(40_000);
            assertFalse(trunk.isFullLocker());
            trunk.getLocker().add(null);
            assertTrue(trunk.isFullLocker());
        }
    }

    @Test public void fortyThousandRealLockerRecordsRetainTheirCountAndUseTheWideFrame() {
        var trunk = new Trunk(4);
        var entries = new ArrayList<CashItemInfo>(40_000);
        for (int n = 1; n <= 40_000; n++) {
            var item = new Item(5150040, 1, n, FileTime.fromType(FileTime.Type.MAX_TIME), InvType.CASH,
                    true, Item.Type.ITEM);
            item.setId(n); item.setQuantity(1); item.setOwner("");
            var entry = new CashItemInfo(false);
            entry.setItem(item); entry.setBuyCharacterID(""); entries.add(entry);
        }
        trunk.setLocker(entries);
        var account = mock(Account.class); var user = mock(User.class);
        when(account.getTrunk()).thenReturn(trunk); when(account.getUser()).thenReturn(user);
        var single = new OutPacket(0); entries.getFirst().encode(single);
        int recordBytes = single.getData().length - 2;
        try (var settings = mockStatic(ServerSettings.class)) {
            settings.when(() -> ServerSettings.getInt("cashShop.lockerLimit", GameConstants.MAX_LOCKER_SIZE)).thenReturn(40_000);
            byte[] bytes = CCashShop.loadLockerDone(account).getData();
            var packet = new InPacket(bytes);
            packet.decodeShort(); assertEquals(4, packet.decodeByte());
            packet.decodeShort(); packet.decodeShort(); packet.decodeInt();
            assertEquals(40_000, Short.toUnsignedInt(packet.decodeShort()));
            assertEquals(40_000 * recordBytes, packet.getUnreadAmount());
            for (int n = 1; n <= 40_000; n++) {
                assertEquals(n, packet.decodeLong()); packet.decodeArr(recordBytes - 8);
            }
            assertEquals(0, packet.getUnreadAmount());
            byte[] header = PacketEncoder.frameHeader(new byte[]{1, 2, 3, 4}, bytes.length, false);
            assertEquals(8, header.length);
            var little = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN);
            assertEquals(bytes.length, little.getInt(4) ^ Short.toUnsignedInt(little.getShort(0)));
        }
    }
}
