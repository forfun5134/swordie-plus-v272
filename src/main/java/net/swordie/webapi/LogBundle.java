package net.swordie.webapi;

import net.swordie.ms.Server;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.world.RestartManager;
import net.swordie.ms.world.SourceUpdate;
import net.swordie.ms.world.World;
import net.swordie.webapi.site.LogTail;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * The logs a bug report needs in one zip: the newest console logs, the error logs, the last build and info.txt. Every
 * line is scrubbed: secrets, database URLs, server.properties lines and public IPv4 and IPv6 addresses are taken out.
 */
public final class LogBundle {

    static final long MAX_BYTES = 25L << 20;
    /** Below this much room left, no further file goes in. */
    private static final long MIN_FILE_BYTES = 64L << 10;
    static final int CONSOLE_FILES = 3;
    static final int CRASH_FILES = 3;
    static final String IP = "<ip>";
    static final String PROPERTIES_LINE = "<server.properties line>";
    private static final int MIN_PROPERTIES_LINE = 8;
    private static final int OCTET_MAX = 0xFF;
    private static final DateTimeFormatter NAME_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmm");
    private static final Pattern IPV4 = Pattern.compile(
            "(?<![\\d.])(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})\\.(\\d{1,3})(?!\\.?\\d)");
    /** 2 to 7 colons of hex groups, maybe an IPv4 tail and a %zone; not inside a longer word or a time like 12:34:56. */
    private static final Pattern IPV6 = Pattern.compile("(?i)(?<![\\w:.%])(?:[0-9a-f]{0,4}:){2,7}"
            + "(?:\\d{1,3}(?:\\.\\d{1,3}){3}|[0-9a-f]{0,4})(?:%[\\w.-]+)?(?![\\w:])");
    /** fc00::/7, unique local IPv6 addresses. */
    private static final int ULA_MASK = 0xFE;
    private static final int ULA_PREFIX = 0xFC;
    private static final Pattern JDBC =Pattern.compile("(?i)jdbc:[^\\s\"'<>]+");
    private static final byte[] CUT = "[the start of this file was left out to keep the bundle small]\r\n"
            .getBytes(StandardCharsets.UTF_8);

    private LogBundle() {
    }

    public static String fileName(LocalDateTime now) {
        return "swordie-logs-" + now.format(NAME_TIME) + ".zip";
    }

    /** @return the files that go in, most wanted first: console logs (newest first), the build, error logs, crashes */
    static List<Path> pick(Path serverDir) throws IOException {
        Path logs = serverDir.resolve("logs");
        List<Path> files = new ArrayList<>(newest(logs.resolve("console"), "console-", "", CONSOLE_FILES));
        Path build = logs.resolve("build").resolve("last.txt");
        if (Files.isRegularFile(build)) {
            files.add(build);
        }
        if (Files.isDirectory(logs)) {
            try (Stream<Path> s = Files.list(logs)) {
                s.filter(Files::isRegularFile).filter(p -> isErrorLog(p.getFileName().toString())).sorted()
                        .forEach(files::add);
            }
        }
        files.addAll(newest(serverDir, "hs_err_pid", ".log", CRASH_FILES));
        return files;
    }

    private static boolean isErrorLog(String name) {
        String n = name.toLowerCase();
        return n.endsWith(".log") || n.endsWith(".txt") && n.contains("error");
    }

    private static List<Path> newest(Path dir, String prefix, String suffix, int n) throws IOException {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> s = Files.list(dir)) {
            return s.filter(Files::isRegularFile)
                    .filter(p -> p.getFileName().toString().startsWith(prefix)
                            && p.getFileName().toString().endsWith(suffix))
                    .sorted(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed())
                    .limit(n).toList();
        }
    }

    /** Takes secrets, server.properties lines and public addresses out of log lines. */
    static final class Scrubber {
        private final List<String> propertiesLines;

        Scrubber(List<String> propertiesLines) {
            this.propertiesLines = propertiesLines;
        }

        static Scrubber forServer(Path serverDir) throws IOException {
            Path file = serverDir.resolve("server.properties");
            List<String> lines = new ArrayList<>();
            if (Files.isRegularFile(file)) {
                for (String l : Files.readAllLines(file, StandardCharsets.ISO_8859_1)) {
                    String t = l.trim();
                    if (t.length() >= MIN_PROPERTIES_LINE && !t.startsWith("#") && !t.startsWith("!")
                            && t.contains("=")) {
                        lines.add(t);
                    }
                }
            }
            lines.sort(Comparator.comparingInt(String::length).reversed());
            return new Scrubber(lines);
        }

        String line(String text) {
            for (String p : propertiesLines) {
                if (text.contains(p)) {
                    text = text.replace(p, PROPERTIES_LINE);
                }
            }
            text = JDBC.matcher(LogTail.scrub(text)).replaceAll("jdbc:***");
            return ips(text);
        }
    }

    /**
     * @return the text with every public IPv4 and IPv6 address as {@value #IP} (loopback, private, link-local, unique
     * local fc00::/7 and the any address stay)
     */
    static String ips(String text) {
        Matcher m6 = IPV6.matcher(text);
        StringBuilder sb6 = new StringBuilder();
        while (m6.find()) {
            m6.appendReplacement(sb6, isPublic6(m6.group()) ? IP : Matcher.quoteReplacement(m6.group()));
        }
        m6.appendTail(sb6);
        Matcher m = IPV4.matcher(sb6);
        StringBuilder sb = new StringBuilder();
        while (m.find()) {
            m.appendReplacement(sb, isPublic(m) ? IP : Matcher.quoteReplacement(m.group()));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    /** A colon-separated candidate only; the bracketed literal parse decides (no DNS lookup for a [literal]). */
    private static boolean isPublic6(String candidate) {
        int zone = candidate.indexOf('%');
        String literal = zone < 0 ? candidate : candidate.substring(0, zone);
        InetAddress a;
        try {
            a = InetAddress.getByName("[" + literal + "]");
        } catch (UnknownHostException e) {
            return false;
        }
        if (a.isLoopbackAddress() || a.isAnyLocalAddress() || a.isLinkLocalAddress() || a.isSiteLocalAddress()) {
            return false;
        }
        return !(a instanceof Inet6Address) || (a.getAddress()[0] & ULA_MASK) != ULA_PREFIX;
    }

    private static boolean isPublic(Matcher m) {
        byte[] address = new byte[Integer.BYTES];
        for (int i = 0; i < address.length; i++) {
            int octet = Integer.parseInt(m.group(i + 1));
            if (octet > OCTET_MAX) {
                return false;
            }
            address[i] = (byte) octet;
        }
        try {
            InetAddress a = InetAddress.getByAddress(address);
            return !a.isLoopbackAddress() && !a.isSiteLocalAddress() && !a.isAnyLocalAddress();
        } catch (UnknownHostException e) {
            return true;
        }
    }

    /**
     * @return the zip: info.txt and the picked files (the end of each, as {@link LogTail#tail} reads it), scrubbed and
     * cut further so the whole stays within {@link #MAX_BYTES}
     */
    public static byte[] build(Path serverDir, String info) throws IOException {
        Scrubber scrubber = Scrubber.forServer(serverDir);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        long left = MAX_BYTES;
        try (ZipOutputStream zip = new ZipOutputStream(bytes, StandardCharsets.UTF_8)) {
            left -= put(zip, "info.txt", text(scrubber, info.lines().toList(), false, left));
            for (Path file : pick(serverDir)) {
                if (left < MIN_FILE_BYTES) {
                    break;
                }
                Map<String, Object> tail = LogTail.tail(file, Integer.MAX_VALUE, null);
                List<String> lines = new ArrayList<>();
                for (Object l : (List<?>) tail.get("lines")) {
                    lines.add(String.valueOf(l));
                }
                String name = serverDir.relativize(file).toString().replace('\\', '/');
                left -= put(zip, name, text(scrubber, lines, Boolean.TRUE.equals(tail.get("truncated")), left));
            }
        }
        return bytes.toByteArray();
    }

    /** @return the scrubbed lines, the last ones that fit in room bytes */
    private static byte[] text(Scrubber scrubber, List<String> lines, boolean cut, long room) {
        List<byte[]> kept = new ArrayList<>();
        long size = 0;
        for (int i = lines.size() - 1; i >= 0; i--) {
            byte[] line = (scrubber.line(lines.get(i)) + "\r\n").getBytes(StandardCharsets.UTF_8);
            if (size + line.length + CUT.length > room) {
                cut = true;
                break;
            }
            kept.add(line);
            size += line.length;
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream((int) size + CUT.length);
        if (cut) {
            out.writeBytes(CUT);
        }
        for (int i = kept.size() - 1; i >= 0; i--) {
            out.writeBytes(kept.get(i));
        }
        return out.toByteArray();
    }

    private static long put(ZipOutputStream zip, String name, byte[] data) throws IOException {
        zip.putNextEntry(new ZipEntry(name));
        zip.write(data);
        zip.closeEntry();
        return data.length;
    }

    /** The server's version, git head, Java, OS, uptime, worlds, channels and players online. */
    public static String info() {
        StringBuilder sb = new StringBuilder();
        sb.append("Server: Swordie Plus v").append(ServerConstants.VERSION).append('.')
                .append(ServerConstants.MINOR_VERSION).append("\r\n");
        Map<String, Object> git = SourceUpdate.forServer().check(false);
        sb.append("Source: ").append(git.get("git").equals(true) ? "git" : "not a git clone")
                .append(", branch ").append(git.get("branch")).append(", upstream ").append(git.get("upstream"))
                .append(", head ").append(git.get("head")).append(", ahead ").append(git.get("ahead"))
                .append(", behind ").append(git.get("behind")).append(" (at the last fetch), changed files ")
                .append(((List<?>) git.get("dirty")).size()).append(", update.pullSource ")
                .append(git.get("pullSource")).append("\r\n");
        if (git.get("error") != null) {
            sb.append("Source note: ").append(git.get("error")).append("\r\n");
        }
        sb.append("Java: ").append(System.getProperty("java.version")).append(" (")
                .append(System.getProperty("java.vendor")).append(")\r\n");
        sb.append("OS: ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.version"))
                .append(' ').append(System.getProperty("os.arch")).append("\r\n");
        Duration up = Duration.ofMillis(ManagementFactory.getRuntimeMXBean().getUptime());
        sb.append("Uptime: ").append(up.toHours()).append(" h ").append(up.toMinutesPart()).append(" min\r\n");
        Server server = Server.getInstance();
        int channels = 0;
        for (World w : server.getWorlds()) {
            channels += w.getChannels().size();
        }
        sb.append("Worlds: ").append(server.getWorlds().size()).append(", channels: ").append(channels).append("\r\n");
        sb.append("Players online: ").append(RestartManager.humansOnline()).append(" (characters online ")
                .append(server.getAllOnlineCharacters().size()).append(")\r\n");
        sb.append("Made: ").append(LocalDateTime.now().withNano(0)).append("\r\n");
        return sb.toString();
    }
}
