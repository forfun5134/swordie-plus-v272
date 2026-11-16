package net.swordie.webapi;

import net.swordie.ms.ServerConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/** The addresses and ranges in web.trustedProxies: websites and proxies that forward their visitors' requests. */
public final class TrustedProxies {

    private static final Logger log = LogManager.getLogger();
    private static final Pattern LITERAL = Pattern.compile("[0-9a-fA-F:.]+");

    private record Range(byte[] network, int prefixBits) {
        boolean contains(byte[] address) {
            if (address.length != network.length) {
                return false;
            }
            int fullBytes = prefixBits / Byte.SIZE;
            for (int i = 0; i < fullBytes; i++) {
                if (address[i] != network[i]) {
                    return false;
                }
            }
            int rest = prefixBits % Byte.SIZE;
            if (rest == 0) {
                return true;
            }
            int mask = (0xFF << (Byte.SIZE - rest)) & 0xFF;
            return (address[fullBytes] & mask) == (network[fullBytes] & mask);
        }
    }

    private static final class Setting {
        private static final TrustedProxies VALUE = new TrustedProxies(ServerConstants.WEB_TRUSTED_PROXIES);
    }

    private final List<Range> ranges = new ArrayList<>();

    public TrustedProxies(String list) {
        for (String part : list.split(",")) {
            String entry = part.trim();
            if (!entry.isEmpty()) {
                add(entry);
            }
        }
    }

    public static TrustedProxies fromSettings() {
        return Setting.VALUE;
    }

    private void add(String entry) {
        String host = entry;
        Integer bits = null;
        int slash = entry.indexOf('/');
        if (slash >= 0) {
            host = entry.substring(0, slash).trim();
            try {
                bits = Integer.parseInt(entry.substring(slash + 1).trim());
            } catch (NumberFormatException e) {
                log.error("web.trustedProxies: '" + entry + "' has no valid prefix length, skipped");
                return;
            }
        }
        byte[] network = literal(host);
        if (network == null) {
            log.error("web.trustedProxies: '" + entry + "' is not an IP address or CIDR range, skipped");
            return;
        }
        int max = network.length * Byte.SIZE;
        if (bits == null) {
            bits = max;
        }
        if (bits < 0 || bits > max) {
            log.error("web.trustedProxies: '" + entry + "' has a prefix length outside 0-" + max + ", skipped");
            return;
        }
        ranges.add(new Range(network, bits));
    }

    private static byte[] literal(String text) {
        if (!LITERAL.matcher(text).matches()) {
            return null;
        }
        try {
            return InetAddress.getByName(text).getAddress();
        } catch (UnknownHostException e) {
            return null;
        }
    }

    public boolean isEmpty() {
        return ranges.isEmpty();
    }

    public boolean contains(InetAddress address) {
        return address != null && contains(address.getAddress());
    }

    /** @param text an address as written in X-Forwarded-For; anything that isn't an IP is not trusted */
    public boolean contains(String text) {
        byte[] bytes = literal(text.trim());
        return bytes != null && contains(bytes);
    }

    private boolean contains(byte[] address) {
        if (address.length == 16 && isMappedV4(address)) {
            address = Arrays.copyOfRange(address, 12, 16);
        }
        for (Range range : ranges) {
            if (range.contains(address)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isMappedV4(byte[] address) {
        for (int i = 0; i < 10; i++) {
            if (address[i] != 0) {
                return false;
            }
        }
        return address[10] == (byte) 0xFF && address[11] == (byte) 0xFF;
    }
}
