package net.swordie.webapi.routes;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.enums.WorldId;
import net.swordie.ms.world.Channel;
import net.swordie.ms.world.World;
import net.swordie.webapi.WebApi;
import jakarta.ws.rs.Path;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** The port list the launcher's relay reads, for the running worlds only. */
public class StatusPortsRouteTest {
    private static final String SHIFT = "test.clientPortShift";
    private static final int BERA = WorldId.Bera.getVal();
    private static final int AURORA = WorldId.Aurora.getVal();
    private static final int KRONOS = WorldId.Kronos.getVal();

    private final List<World> added = new ArrayList<>();
    private Properties settings;
    private String savedShift;

    @Before
    public void twoRunningWorlds() throws Exception {
        Field props = ServerSettings.class.getDeclaredField("PROPS");
        props.setAccessible(true);
        settings = (Properties) props.get(null);
        savedShift = settings.getProperty(SHIFT);
        settings.remove(SHIFT);
    }

    @After
    public void restore() {
        Server.getInstance().getWorlds().removeAll(added);
        if (savedShift == null) {
            settings.remove(SHIFT);
        } else {
            settings.setProperty(SHIFT, savedShift);
        }
    }

    @Test
    public void defaultPortsAreDialledAsTheyListen() {
        run(BERA, "Bera", 8585, 8586);
        run(AURORA, "Aurora", 10185, 10186);
        Map<String, Object> answer = new StatusRoute().getPorts();

        assertEquals(Map.of("listen", ServerConstants.LOGIN_PORT, "dial", ServerConstants.LOGIN_PORT),
                answer.get("login"));
        assertEquals(List.of(Map.of("channel", 1, "listen", 10185, "dial", 10185),
                Map.of("channel", 2, "listen", 10186, "dial", 10186)), channels(answer, AURORA));
        assertEquals("Bera", world(answer, BERA).get("name"));
    }

    @Test
    public void aShiftedTestServerIsDialledInTheClientRange() {
        run(BERA, "Bera", 18585, 18586);
        run(AURORA, "Aurora", 20185, 20186);
        settings.setProperty(SHIFT, "10000");
        Map<String, Object> shifted = new StatusRoute().getPorts();

        assertEquals(Map.of("channel", 1, "listen", 18585, "dial", 8585), channels(shifted, BERA).get(0));
        assertEquals(Map.of("channel", 1, "listen", 20185, "dial", 20185), channels(shifted, AURORA).get(0));
    }

    @Test
    public void aClosedWorldIsAbsent() {
        run(BERA, "Bera", 8585);
        assertNull(world(new StatusRoute().getPorts(), KRONOS));
    }

    @Test
    public void aTestServerServesIt() throws Exception {
        Field paths = WebApi.class.getDeclaredField("LAUNCHER_PATHS");
        paths.setAccessible(true);
        String path = StatusRoute.class.getAnnotation(Path.class).value().replaceAll("^/+|/+$", "");
        assertTrue(((Set<?>) paths.get(null)).contains(path));
    }

    private void run(int id, String name, int... ports) {
        World world = mock(World.class);
        when(world.getWorldId()).thenReturn(WorldId.fromVal(id));
        when(world.getName()).thenReturn(name);
        List<Channel> channels = new ArrayList<>();
        for (int i = 0; i < ports.length; i++) {
            Channel channel = mock(Channel.class);
            when(channel.getChannelId()).thenReturn(i + 1);
            when(channel.getPort()).thenReturn(ports[i]);
            channels.add(channel);
        }
        when(world.getChannels()).thenReturn(channels);
        added.add(world);
        Server.getInstance().getWorlds().add(world);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> world(Map<String, Object> answer, int id) {
        return ((List<Map<String, Object>>) answer.get("worlds")).stream().filter(w -> w.get("id").equals(id))
                .findFirst().orElse(null);
    }

    @SuppressWarnings("unchecked")
    private static List<Map<String, Object>> channels(Map<String, Object> answer, int id) {
        return (List<Map<String, Object>>) world(answer, id).get("channels");
    }
}
