package net.swordie.ms.connection.netty;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import org.junit.Test;

import java.io.IOException;
import java.io.Reader;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.Assert.assertTrue;

/**
 * The v272 field gate drops every client request that is not on a test.fieldInAllow* list ("not handled"), so a new
 * @Handler whose header is not listed does nothing in game (the Continuous Ring did nothing that way). Every InHeader that has a
 * handler and a real opcode must be on an allow list of resources/server.defaults.properties or in EXCEPTIONS below,
 * each with the reason it stays off. A stale exception (listed now, or no handler left) fails too.
 */
public class FieldInGateCoverageTest {
    private static final Path HANDLERS = Paths.get("src/main/java/net/swordie/ms/handlers");
    private static final Path DEFAULTS = Paths.get("resources/server.defaults.properties");

    private static final String LOGIN = "login stage: sent before MIGRATE_IN switches the field gate on, so the gate never sees it";
    private static final String NO_SENDER = "unverified for v272: no v272 client sender writes this number (layouts-in.tsv); the handler is the v265 one";
    private static final String SHARED = "unverified for v272: the v272 sender shares a function with the next number and writes a literal that differs";

    /** Login-stage requests (login, world and character screens, MIGRATE_IN): sent before the gate is on. */
    private static final String[] LOGIN_STAGE = {"AUTH_FAILURE", "CHANGE_SPW_REQUEST", "CHAR_POSITION_CHANGE",
            "CHECK_LOGIN_AUTH_INFO", "CHECK_SPW_EXIST_REQUEST", "CHECK_SPW_REQUEST", "CLIENT_LOCALE_REPORT",
            "CREATE_NEW_CHARACTER", "LOGIN_FILE_CHECK_REPORT_SINK", "LOGIN_FILE_LIST_REPORT_SINK",
            "LOGIN_LOCALE_REPORT_SINK", "LOGIN_PANEL_NOTICE", "LOGIN_SCREEN_REPORT_SINK", "MIGRATE_IN", "PRIVATE_SERVER_PACKET", "QUICK_LOGIN_CANCEL",
            "QUICK_LOGIN_REQUEST", "QUICK_LOGIN_WORLD_CHANGE", "SELECT_CHARACTER", "SELECT_WORLD",
            "SERVER_STATUS_REQUEST", "SOCKET_NOTICE_151", "VIEW_CHANNEL_REQUEST", "WORLD_INFO_REQUEST",
            "WVS_SET_UP_STEP"};

    /** Header name to the reason it is not on an allow list. */
    static final Map<String, String> EXCEPTIONS = new TreeMap<>(Map.ofEntries(
            Map.entry("UNKNOWN_OPCODE_1930_SINK", "login-stage world list release in v265; v272 sender 0x142cf1610 writes two ints through a queue, name and stage not confirmed; the handler only discards"),
            Map.entry("UNKNOWN_OPCODE_212_SINK", NO_SENDER + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1892", NO_SENDER + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1893", NO_SENDER + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1894", NO_SENDER + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1898", SHARED + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1899", NO_SENDER + "; the handler only discards"),
            Map.entry("TELEMETRY_SNAPSHOT_1901", NO_SENDER + "; the handler only discards")));

    static {
        for (String name : LOGIN_STAGE) {
            EXCEPTIONS.put(name, LOGIN);
        }
    }

    @Test
    public void everyHandledHeaderIsAllowedOrExcusedWithAReason() throws IOException {
        Set<String> allowed = allowedNames();
        Set<String> handled = handledNames();
        Set<String> missing = new TreeSet<>();
        for (String name : handled) {
            if (!allowed.contains(name) && !EXCEPTIONS.containsKey(name)) {
                missing.add(name + " = " + InHeader.valueOf(name).getValue());
            }
        }
        assertTrue("These headers have an @Handler but the v272 field gate drops them (\"not handled\"). Add each to a "
                + "test.fieldInAllow* list in resources/server.defaults.properties after checking its v272 opcode and read order "
                + "(codex.sh opcode / client / layout), or to EXCEPTIONS with the reason: " + missing, missing.isEmpty());
    }

    @Test
    public void exceptionsAreStillNeeded() throws IOException {
        Set<String> allowed = allowedNames();
        Set<String> handled = handledNames();
        Set<String> stale = new TreeSet<>();
        for (Map.Entry<String, String> e : EXCEPTIONS.entrySet()) {
            assertTrue(e.getKey() + " needs a reason", !e.getValue().isBlank());
            if (allowed.contains(e.getKey()) || !handled.contains(e.getKey())) {
                stale.add(e.getKey());
            }
        }
        assertTrue("Exceptions that are now allowed, have no handler or are UNVERIFIED: " + stale, stale.isEmpty());
    }

    /** InHeader names with an @Handler (op or ops) and an opcode that is not UNVERIFIED_OP. */
    private static Set<String> handledNames() throws IOException {
        Set<String> names = new TreeSet<>();
        try (Stream<Path> files = Files.walk(HANDLERS)) {
            for (Path file : (Iterable<Path>) files.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String rel = Paths.get("src/main/java").relativize(file).toString().replace(java.io.File.separatorChar, '.');
                String className = rel.substring(0, rel.length() - ".java".length());
                Class<?> clazz;
                try {
                    clazz = Class.forName(className, false, FieldInGateCoverageTest.class.getClassLoader());
                } catch (ClassNotFoundException | LinkageError ex) {
                    continue;
                }
                for (Method method : clazz.getMethods()) {
                    Handler handler = method.getAnnotation(Handler.class);
                    if (handler == null) {
                        continue;
                    }
                    Set<InHeader> headers = new HashSet<>(Arrays.asList(handler.ops()));
                    if (handler.op() != InHeader.NO) {
                        headers.add(handler.op());
                    }
                    for (InHeader h : headers) {
                        if (h.getValue() != ServerConstants.UNVERIFIED_OP) {
                            names.add(h.name());
                        }
                    }
                }
            }
        }
        return names;
    }

    /** Names on any test.fieldInAllow* list of the committed defaults (not the machine's server.properties). */
    private static Set<String> allowedNames() throws IOException {
        Properties props = new Properties();
        try (Reader r = Files.newBufferedReader(DEFAULTS, StandardCharsets.UTF_8)) {
            props.load(r);
        }
        Set<String> names = new HashSet<>();
        for (String suffix : NettyClient.GATE_SUFFIXES) {
            String list = props.getProperty("test.fieldInAllow" + suffix, "");
            for (String raw : list.split(",")) {
                String name = raw.trim();
                int colon = name.indexOf(':');
                names.add(colon > 0 ? name.substring(0, colon) : name);
            }
        }
        return names;
    }
}
