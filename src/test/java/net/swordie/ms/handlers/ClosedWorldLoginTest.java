package net.swordie.ms.handlers;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.Server;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.QuickStart;
import net.swordie.ms.client.User;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.LoginType;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.world.World;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** A closed world is one this start doesn't run: Luna (30) here, with only Bera open. */
public class ClosedWorldLoginTest {
    @Rule public StandInDatabase database = new StandInDatabase();

    private static final int CLOSED = WorldId.LunaEU.getVal();
    private static final int OPEN = WorldId.Bera.getVal();
    private final List<OutPacket> sent = new ArrayList<>();
    private World bera;

    @Before public void openBera() {
        bera = new World(WorldId.Bera, "Bera", 0, "", 100, 100, 0, 0, false, WorldType.Normal);
        Server.getInstance().getWorlds().add(bera);
    }
    @After public void closeBera() { Server.getInstance().getWorlds().remove(bera); }

    private Client client() {
        EmbeddedChannel channel = new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                sent.add((OutPacket) message);
                promise.setSuccess();
            }
        });
        return new Client(channel, new byte[4], new byte[4]);
    }

    @Test public void aClosedWorldIsNotListed() {
        LoginHandler.handleWorldListRequest(client(), new InPacket(new byte[0]));
        List<Integer> listed = sent.stream().filter(p -> p.getHeader() == OutHeader.WORLD_INFORMATION.getValue())
                .map(p -> (int) p.getData()[Short.BYTES]).filter(id -> id != -1).toList();
        assertEquals(List.of(OPEN), listed);
    }

    @Test public void aLoginToAClosedWorldIsRefused() {
        Client c = client();
        User user = new User();
        user.setId(1);
        c.setUser(user);
        LoginHandler.handleSelectWorld(c, new InPacket(new byte[]{1, (byte) CLOSED, 0}));
        assertNull(c.getAccount());
        OutPacket last = sent.get(sent.size() - 1);
        assertEquals(OutHeader.SELECT_CHARACTER_RESULT.getValue(), last.getHeader());
        assertEquals(LoginType.UnauthorizedUser.getValue(), last.getData()[Short.BYTES]);
    }

    @Test public void quickStartRecordsInAClosedWorldAreLeftOut() {
        var closed = new QuickStart.Entry(CLOSED, 0, 7);
        var open = new QuickStart.Entry(OPEN, 1, 8);
        var records = new QuickStart.Records(open, closed).inWorlds(id -> Server.getInstance().getWorldById(id) != null);
        assertEquals(open, records.last());
        assertEquals(QuickStart.Entry.NONE, records.favourite());
        assertEquals(open, records.target());
        assertTrue(new QuickStart.Records(closed, closed).inWorlds(id -> id == OPEN).target().world() < 0);
    }
}
