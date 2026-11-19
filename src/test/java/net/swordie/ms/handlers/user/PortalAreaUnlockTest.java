package net.swordie.ms.handlers.user;

import io.netty.channel.embedded.EmbeddedChannel;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.netty.ChannelHandler;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.scripts.ScriptInfo;
import net.swordie.ms.scripts.ScriptManagerImpl;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.instance.Instance;
import net.swordie.ms.world.field.instance.instancehelper.boss.LimboInstanceHelper;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.ByteArrayOutputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

/**
 * USER_PORTAL_AREA_REQUEST locks the client's area requests until EXCL_REQUEST_2: exactly one goes out for each request,
 * whether the portal's script runs, throws or is refused.
 */
public class PortalAreaUnlockTest {

    /** Limbo Normal, Specters A and B. */
    private static final int LIMBO_PHASE_1 = 410009100;
    /** 410009100's pt04: portal 16, type 16, an empty script. */
    private static final int PT04_ID = 16;
    private static final String PT04 = "pt04";
    /** GMS 272 End Bosses 18:46:04.809, In 422 after its opcode: field key 0x19, pt04, x 463, y 64. */
    private static final String GMS_PT04_REQUEST = "19 04 00 70 74 30 34 CF 01 40 00";
    private static final int GMS_FIELD_KEY = 0x19;
    private static final int UNSCRIPTED_ID = 3;
    private static final String UNSCRIPTED = "area_without_a_script";
    private static final int NPC_ID = 9010000;
    private static final long SCRIPT_WAIT_MS = 15_000;
    private static final long POLL_MS = 20;
    private static final long SETTLE_MS = 300;
    /** In 422 with only the field key: the portal name is cut off. */
    private static final String TRUNCATED_REQUEST = "19";

    private final List<OutPacket> sent = new CopyOnWriteArrayList<>();
    private Char chr;
    private ScriptManagerImpl sm;
    private FieldInfo info;
    private Map<InHeader, Method> handlers;
    private Method previousHandler;

    @Before
    public void setUp() {
        chr = spy(MockUtil.createChar());
        doAnswer(inv -> sent.add(inv.getArgument(0))).when(chr).write(any(OutPacket.class));
        doNothing().when(chr).dispose();
        sm = new ScriptManagerImpl(chr);
        doReturn(sm).when(chr).getScriptManager();
        Field field = mock(Field.class);
        info = mock(FieldInfo.class);
        when(field.getInfo()).thenReturn(info);
        when(field.getId()).thenReturn(LIMBO_PHASE_1);
        doReturn(field).when(chr).getField();
        doReturn(LIMBO_PHASE_1).when(chr).getFieldID();
    }

    @After
    public void tearDown() {
        if (handlers != null) {
            if (previousHandler == null) {
                handlers.remove(InHeader.USER_PORTAL_AREA_REQUEST);
            } else {
                handlers.put(InHeader.USER_PORTAL_AREA_REQUEST, previousHandler);
            }
        }
    }

    @Test
    public void aTruncatedRequestThroughTheDispatcherUnlocksOnce() throws Exception {
        dispatch(TRUNCATED_REQUEST);
        assertEquals(1, unlocks());
    }

    @Test
    public void aMissingPortalThroughTheDispatcherUnlocksOnce() throws Exception {
        dispatch(GMS_PT04_REQUEST);
        assertEquals(1, unlocks());
    }

    @Test
    public void aKnownPortalThroughTheDispatcherUnlocksOnce() throws Exception {
        portal(UNSCRIPTED_ID, UNSCRIPTED);
        dispatch(HexFormat.of().formatHex(request(UNSCRIPTED).getData()));
        assertEquals(1, unlocksAfterScript());
    }

    @Test
    public void aDroppedRequestThroughTheDispatcherUnlocksOnce() throws Exception {
        replaceHandler(null);
        receive(GMS_PT04_REQUEST);
        assertEquals(1, unlocks());
    }

    /** Sends an area request through the packet dispatcher, as the server receives it, to the real handler. */
    private void dispatch(String bodyHex) throws Exception {
        replaceHandler(MigrationHandler.class.getMethod("handleUserPortalAreaRequest", Char.class, InPacket.class));
        receive(bodyHex);
    }

    @SuppressWarnings("unchecked")
    private void replaceHandler(Method method) throws ReflectiveOperationException {
        var field = ChannelHandler.class.getDeclaredField("handlers");
        field.setAccessible(true);
        handlers = (Map<InHeader, Method>) field.get(null);
        previousHandler = method == null ? handlers.remove(InHeader.USER_PORTAL_AREA_REQUEST)
                : handlers.put(InHeader.USER_PORTAL_AREA_REQUEST, method);
    }

    private void receive(String bodyHex) {
        ChannelHandler handler = new ChannelHandler(false);
        EmbeddedChannel channel = new EmbeddedChannel(handler);
        Client client = new Client(channel, new byte[4], new byte[4]);
        client.setChr(chr);
        doReturn(client).when(chr).getClient();
        client.setFieldTestGate(false);
        channel.attr(NettyClient.CLIENT_KEY).set(client);
        int op = InHeader.USER_PORTAL_AREA_REQUEST.getValue();
        String header = String.format("%02x%02x", op & 0xff, (op >> 8) & 0xff);
        handler.channelRead0(channel.pipeline().context(handler),
                new InPacket(HexFormat.of().parseHex(header + bodyHex.replace(" ", ""))));
    }

    @Test
    public void anUnscriptedAreaPortalRunsUndefinedAndUnlocksOnce() throws InterruptedException {
        portal(UNSCRIPTED_ID, UNSCRIPTED);
        MigrationHandler.handleUserPortalAreaRequest(chr, request(UNSCRIPTED));
        assertEquals(1, unlocksAfterScript());
    }

    @Test
    public void aThrowInThePortalScriptStillUnlocksOnce() throws InterruptedException {
        portal(PT04_ID, PT04);
        LimboInstanceHelper helper = mock(LimboInstanceHelper.class);
        doThrow(new IllegalStateException("fall failed")).when(helper).onAreaPitFall(chr);
        limbo(helper);
        MigrationHandler.handleUserPortalAreaRequest(chr, new InPacket(bytes(GMS_PT04_REQUEST)));
        assertEquals(1, unlocksAfterScript());
    }

    @Test
    public void theScriptsOwnUnlockIsTheOnlyOne() throws InterruptedException {
        portal(PT04_ID, PT04);
        LimboInstanceHelper helper = mock(LimboInstanceHelper.class);
        doAnswer(inv -> chr.unlockPortalArea()).when(helper).onAreaPitFall(chr);
        limbo(helper);
        MigrationHandler.handleUserPortalAreaRequest(chr, new InPacket(bytes(GMS_PT04_REQUEST)));
        assertEquals(1, unlocksAfterScript());
    }

    @Test
    public void aRefusedStartUnlocksAtOnce() {
        portal(PT04_ID, PT04);
        ScriptInfo npc = new ScriptInfo(ScriptType.Npc, null, NPC_ID, "talk");
        npc.setActive(true);
        sm.getScripts().put(ScriptType.Npc, npc);
        MigrationHandler.handleUserPortalAreaRequest(chr, new InPacket(bytes(GMS_PT04_REQUEST)));
        assertEquals(1, unlocks());
    }

    @Test
    public void aMissingPortalUnlocksAtOnce() {
        MigrationHandler.handleUserPortalAreaRequest(chr, new InPacket(bytes(GMS_PT04_REQUEST)));
        assertEquals(1, unlocks());
    }

    private void portal(int id, String name) {
        Portal portal = new Portal(id);
        portal.setName(name);
        portal.setScript("");
        when(info.getPortalByName(name)).thenReturn(portal);
    }

    private void limbo(LimboInstanceHelper helper) {
        Instance instance = mock(Instance.class);
        when(instance.getInstanceHelper()).thenReturn(helper);
        doReturn(instance).when(chr).getInstance();
    }

    private long unlocks() {
        return sent.stream().filter(p -> p.getHeader() == OutHeader.EXCL_REQUEST_2.getValue()).count();
    }

    /** The unlocks once the script has run (scripts run on their own threads). */
    private long unlocksAfterScript() throws InterruptedException {
        long end = System.currentTimeMillis() + SCRIPT_WAIT_MS;
        while (unlocks() == 0 && System.currentTimeMillis() < end) {
            Thread.sleep(POLL_MS);
        }
        Thread.sleep(SETTLE_MS);
        return unlocks();
    }

    /** An area request as the client writes it: field key, portal name, x, y. */
    private static InPacket request(String portalName) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] name = portalName.getBytes(StandardCharsets.US_ASCII);
        out.write(GMS_FIELD_KEY);
        out.write(name.length);
        out.write(0);
        out.writeBytes(name);
        out.writeBytes(new byte[]{0, 0, 0, 0});
        return new InPacket(out.toByteArray());
    }

    private static byte[] bytes(String hex) {
        String s = hex.replace(" ", "");
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) {
            b[i] = (byte) Integer.parseInt(s.substring(i * 2, i * 2 + 2), 16);
        }
        return b;
    }
}
