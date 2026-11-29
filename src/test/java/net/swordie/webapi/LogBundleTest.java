package net.swordie.webapi;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** The bug-report zip: which files go in and what is taken out of them. */
public class LogBundleTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    /** More than LogTail reads of one file (8 MB). */
    private static final int BIGGER_THAN_A_TAIL = 9 << 20;

    @Test
    public void publicAddressesGoPrivateOnesStay() {
        assertEquals("from <ip>:8484 and <ip>", LogBundle.ips("from 8.8.8.8:8484 and 203.0.113.7"));
        String local = "127.0.0.1 10.1.2.3 172.16.0.1 172.31.255.255 192.168.1.20 0.0.0.0";
        assertEquals(local, LogBundle.ips(local));
        assertEquals("<ip> <ip> 999.1.1.1 v1.2.3.4.5", LogBundle.ips("172.32.0.1 192.169.0.1 999.1.1.1 v1.2.3.4.5"));
    }

    @Test
    public void publicIpv6AddressesAreTakenOut() {
        assertEquals("from <ip> and [<ip>]:443 and <ip> and <ip>",
                LogBundle.ips("from 2001:4860:4860::8888 and [2a00:1450:4001:82a::200e]:443 and "
                        + "2606:4700:4700:0:0:0:0:1111 and ::ffff:8.8.8.8"));
        String local = "::1 fe80::1%eth0 FE80::abcd fd12:3456:789a::1 fc00::5 :: ::ffff:192.168.1.2 [::1]:8484";
        assertEquals(local, LogBundle.ips(local));
        String notAddresses = "at 12:34:56, Foo.java:123, a:b, std::vector, 1:2:3:4:5:6:7:8:9";
        assertEquals(notAddresses, LogBundle.ips(notAddresses));
    }

    @Test
    public void secretsAndServerPropertiesLinesAreTakenOut() {
        LogBundle.Scrubber s = new LogBundle.Scrubber(List.of("web.trustedProxies=203.0.113.7"));
        assertEquals("read <server.properties line> at start", s.line("read web.trustedProxies=203.0.113.7 at start"));
        assertFalse(s.line("password=hunter22 token: abcdef").contains("hunter22"));
        assertFalse(s.line("token: abcdef123").contains("abcdef123"));
        assertEquals("url jdbc:*** failed", s.line("url jdbc:mysql://127.0.0.1:3306/swordie?useSSL=false failed"));
        assertFalse(s.line("posting to https://discord.com/api/webhooks/123/abc").contains("/123/abc"));
        assertEquals("login from <ip>", s.line("login from 81.2.69.160"));
    }

    @Test
    public void picksTheNewestConsoleLogsTheBuildAndTheErrorLogs() throws Exception {
        Path dir = tmp.getRoot().toPath();
        Path console = Files.createDirectories(dir.resolve("logs/console"));
        for (int i = 1; i <= 5; i++) {
            Path f = Files.writeString(console.resolve("console-2026112" + i + "-1200.log"), "line " + i);
            f.toFile().setLastModified(1_700_000_000_000L + i * 1000L);
        }
        Files.createDirectories(dir.resolve("logs/build"));
        Files.writeString(dir.resolve("logs/build/last.txt"), "BUILD OK");
        Files.writeString(dir.resolve("logs/clienterror.txt"), "err");
        Files.writeString(dir.resolve("logs/unknown_packets.log"), "unknown");
        Files.writeString(dir.resolve("logs/v271-chardata-Someone.txt"), "char");
        Files.writeString(dir.resolve("hs_err_pid42.log"), "crash");
        Files.writeString(dir.resolve("server.properties"), "db.password=hunter22\r\n");
        List<String> names = LogBundle.pick(dir).stream().map(p -> dir.relativize(p).toString().replace('\\', '/'))
                .toList();
        assertEquals(List.of("logs/console/console-20261125-1200.log", "logs/console/console-20261124-1200.log",
                "logs/console/console-20261123-1200.log", "logs/build/last.txt", "logs/clienterror.txt",
                "logs/unknown_packets.log", "hs_err_pid42.log"), names);
    }

    @Test
    public void theZipIsScrubbedAndKeepsTheEndOfABigLog() throws Exception {
        Path dir = tmp.getRoot().toPath();
        Path console = Files.createDirectories(dir.resolve("logs/console"));
        Files.writeString(dir.resolve("server.properties"), "web.serviceKey=abcdefghijkl\r\n");
        StringBuilder big = new StringBuilder();
        while (big.length() < BIGGER_THAN_A_TAIL) {
            big.append("player joined from 8.8.4.4 with key web.serviceKey=abcdefghijkl\n");
        }
        big.append("the last line\n");
        Files.writeString(console.resolve("console-20261128-1200.log"), big);
        byte[] zip = LogBundle.build(dir, "Server: test\r\nOS from 1.1.1.1\r\n");
        assertTrue(zip.length < LogBundle.MAX_BYTES);
        Map<String, String> entries = unzip(zip);
        assertEquals(List.of("info.txt", "logs/console/console-20261128-1200.log"), List.copyOf(entries.keySet()));
        assertEquals("Server: test\r\nOS from <ip>\r\n", entries.get("info.txt"));
        String log = entries.get("logs/console/console-20261128-1200.log");
        assertTrue(log.startsWith("[the start of this file was left out"));
        assertTrue(log.endsWith("the last line\r\n"));
        assertFalse(log.contains("abcdefghijkl") || log.contains("8.8.4.4"));
        assertFalse(entries.containsKey("server.properties"));
        assertEquals("swordie-logs-20261128-0905.zip", LogBundle.fileName(LocalDateTime.of(2026, 11, 28, 9, 5)));
    }

    private static Map<String, String> unzip(byte[] zip) throws Exception {
        Map<String, String> res = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e = in.getNextEntry(); e != null; e = in.getNextEntry()) {
                res.put(e.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        return res;
    }
}
