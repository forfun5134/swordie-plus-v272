package net.swordie.ms.handlers.user;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.RewardPointWallet;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.field.Field;
import org.junit.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/** USER_MIGRATE_TO_CASH_SHOP_REQUEST: the field-leave states GMS v272 sends before MIGRATE_COMMAND. */
public class CashShopEntryTest {

    /**
     * v272 GMS: lethe-friend 2026-11-11 1619 Channel 1.txt 16:20:45.364, 1928 Channel 1.txt 20:16:09.898 and 1111-night
     * 2026-11-11 2356 Channel 1.txt 00:47:50.700: the IncMobRateDummy and MobZoneState resets, then 1486 with int 0,
     * before MIGRATE_COMMAND (3 of 3 entries).
     */
    @Test
    public void enteringTheCashShopResetsTheTwoStatsThenSends1486BeforeTheMigrate() {
        Client c = mock(Client.class);
        Char chr = mock(Char.class, RETURNS_DEEP_STUBS);
        Field field = mock(Field.class);
        FieldInfo info = mock(FieldInfo.class);
        TemporaryStatManager tsm = mock(TemporaryStatManager.class);
        when(c.getChr()).thenReturn(chr);
        when(c.getChannelInstance()).thenReturn(mock(Channel.class));
        when(chr.getField()).thenReturn(field);
        when(chr.getInstance()).thenReturn(null);
        when(chr.getParty()).thenReturn(null);
        when(chr.getTemporaryStatManager()).thenReturn(tsm);
        when(field.getInfo()).thenReturn(info);
        when(field.isChannelField()).thenReturn(true);

        try (MockedStatic<Events> events = mockStatic(Events.class);
             MockedStatic<RewardPointWallet> wallet = mockStatic(RewardPointWallet.class);
             MockedStatic<ServerSettings> settings = mockStatic(ServerSettings.class)) {
            settings.when(() -> ServerSettings.getBoolean(anyString(), anyBoolean())).thenAnswer(a -> a.getArgument(1));
            MigrationHandler.handleUserMigrateToCashShopRequest(c, new InPacket(new byte[]{(byte) 0x8C, 0x54, (byte) 0xDC, 0x17, 0}));
        }

        InOrder order = inOrder(tsm, chr, c);
        order.verify(tsm).resetOnClient(CharacterTemporaryStat.IncMobRateDummy);
        order.verify(tsm).resetOnClient(CharacterTemporaryStat.MobZoneState);
        ArgumentCaptor<OutPacket> sent = ArgumentCaptor.forClass(OutPacket.class);
        order.verify(chr).write(sent.capture());
        PacketBytes.assertBytes("CF 05 00000000", sent.getValue());
        ArgumentCaptor<OutPacket> migrate = ArgumentCaptor.forClass(OutPacket.class);
        order.verify(c, atLeastOnce()).write(migrate.capture());
        List<OutPacket> after = migrate.getAllValues();
        assertEquals(OutHeader.MIGRATE_COMMAND.getValue(), after.get(after.size() - 1).getHeader());
    }
}
