package net.swordie.ms.world.shop.cashshop;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.BeautyModule;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.ItemConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.TreeSet;

/** Appearance previews supplied to the native Cash Shop. This is a server catalog, not a GMS rotation. */
public final class BeautyCatalog {
    private static final Logger log = LogManager.getLogger(BeautyCatalog.class);
    // Real FILETIMEs, rather than the inventory's special permanent-expiration sentinel.
    private static final long START = 116444736000000000L; // 1970-01-01
    private static final long END = 157469184000000000L; // 2100-01-01
    private final long version;
    private final Map<Integer, Entry> entries;

    public record Entry(int couponId, List<Integer> male, List<Integer> female) {
        public Entry {
            male = List.copyOf(male);
            female = List.copyOf(female);
            var sharedMale = male.stream().filter(female::contains).toList();
            var sharedFemale = female.stream().filter(male::contains).toList();
            if (!sharedMale.equals(sharedFemale)) {
                throw new IllegalArgumentException("Shared male/female styles have a different order for " + couponId);
            }
        }

        /** v271.5 decoder 0x1403e1fb0. Group order matters: previews index male=0, female=1. */
        public void encode(OutPacket packet) {
            packet.encodeInt(0); // static data (valid until END)
            packet.encodeInt(couponId);
            packet.encodeInt(0);
            packet.encodeLong(START);
            packet.encodeLong(END);
            packet.encodeInt(2);
            encodeGroup(packet, 0, male);
            encodeGroup(packet, 1, female);
        }

        private static void encodeGroup(OutPacket packet, int gender, List<Integer> styles) {
            packet.encodeByte(gender);
            packet.encodeInt(0);
            packet.encodeInt(styles.size());
            for (int style : styles) {
                packet.encodeInt(style);
                packet.encodeInt(0);
            }
        }
    }

    /** Isolated from the game-data loader so configuration and the wire format can be checked without WZ files. */
    public interface Styles {
        List<Integer> all(boolean hair);
        boolean exists(int style);
    }

    private BeautyCatalog(long version, Map<Integer, Entry> entries) {
        this.version = version;
        this.entries = Collections.unmodifiableMap(new TreeMap<>(entries));
    }

    public long version() { return version; }
    public List<Entry> entries() { return List.copyOf(entries.values()); }
    public Entry find(int couponId) { return entries.get(couponId); }

    /** Whether this gender can apply a colour variant of a listed style. Existence is checked separately. */
    public boolean offers(int look, int gender) {
        if (gender != 0 && gender != 1) return false;
        boolean hair = ItemConstants.isHair(look);
        if (!hair && !ItemConstants.isFace(look)) return false;
        int actualGender = styleGender(look);
        if (actualGender != 2 && actualGender != gender) return false;
        int style = hair ? look / 10 : look - look / 100 % 10 * 100;
        for (Entry entry : entries.values()) {
            if ((entry.couponId() / 1000 == 5150) != hair) continue;
            for (int listed : gender == 0 ? entry.male() : entry.female()) {
                if (style == (hair ? listed / 10 : listed - listed / 100 % 10 * 100)) return true;
            }
        }
        return false;
    }

    /** Values are 'all' or comma-separated full appearance IDs; an empty value means no styles for that gender. */
    public static BeautyCatalog read(Reader reader, long version, Styles styles) throws IOException {
        Properties properties = new Properties();
        properties.load(reader);
        TreeSet<Integer> ids = new TreeSet<>();
        for (String key : properties.stringPropertyNames()) {
            String[] parts = key.split("\\.", -1);
            if (parts.length != 2 || !parts[1].equals("male") && !parts[1].equals("female")) {
                throw new IllegalArgumentException("Invalid Beauty catalog key: " + key);
            }
            int id = Integer.parseInt(parts[0]);
            if (id / 1000 != 5150 && id / 1000 != 5152) {
                throw new IllegalArgumentException("Expected a hair/face coupon ID: " + key);
            }
            ids.add(id);
        }
        Map<Integer, Entry> entries = new TreeMap<>();
        for (int id : ids) {
            String male = properties.getProperty(id + ".male");
            String female = properties.getProperty(id + ".female");
            if (male == null || female == null) {
                throw new IllegalArgumentException("Both gender lists are required for coupon " + id);
            }
            boolean hair = id / 1000 == 5150;
            entries.put(id, new Entry(id, resolve(male, hair, 0, styles), resolve(female, hair, 1, styles)));
        }
        return new BeautyCatalog(version, entries);
    }

    private static List<Integer> resolve(String value, boolean hair, int gender, Styles source) {
        // Keep the configured order, including the relative order of shared male/female IDs (client requirement).
        List<Integer> result = new ArrayList<>();
        boolean all = value.trim().equalsIgnoreCase("all");
        List<Integer> values = all ? source.all(hair)
                : value.isBlank() ? List.of()
                : Arrays.stream(value.split(",", -1)).map(String::trim).map(Integer::parseInt).toList();
        for (int style : values) {
            if (!(hair ? ItemConstants.isHair(style) : ItemConstants.isFace(style)) || !source.exists(style)) {
                throw new IllegalArgumentException("Missing or incorrect Beauty appearance: " + style);
            }
            int styleGender = styleGender(style);
            if (styleGender != 2 && styleGender != gender) {
                if (all) continue;
                throw new IllegalArgumentException("Beauty appearance " + style + " is not for gender " + gender);
            }
            if (!result.contains(style)) result.add(style);
        }
        return result;
    }

    /** v271.5 0x1403a6f00: 0 male, 1 female, 2 unisex. Applies to every face/hair ID range. */
    static int styleGender(int style) {
        int block = style / 1000 % 10;
        if (ItemConstants.isHair(style)) {
            return switch (block) {
                case 0, 3, 5, 6 -> 0;
                case 1, 4, 7, 8 -> 1;
                default -> 2;
            };
        }
        if (ItemConstants.isFace(style)) {
            return switch (block) {
                case 0, 3, 5, 7 -> 0;
                case 1, 4, 6, 8 -> 1;
                default -> 2;
            };
        }
        return 2;
    }

    private static final class Loaded {
        private static final BeautyCatalog INSTANCE = load();
    }

    public static BeautyCatalog get() { return Loaded.INSTANCE; }

    private static BeautyCatalog load() {
        Path file = Path.of(ServerSettings.getString("cashShop.beautyCatalog",
                ServerConstants.RESOURCES_DIR + "/data/cashshop-beauty.properties"));
        try (Reader reader = Files.newBufferedReader(file)) {
            long version = START + Files.getLastModifiedTime(file).toMillis() * 10000;
            BeautyCatalog catalog = read(reader, version, new Styles() {
                @Override public boolean exists(int style) { return BeautyModule.exists(style); }
                @Override public List<Integer> all(boolean hair) {
                    List<Integer> result = new ArrayList<>();
                    for (int block : hair ? BeautyModule.getHairBlocks() : BeautyModule.getFaceBlocks()) {
                        for (int style : hair ? BeautyModule.getHairStyles(block, 0) : BeautyModule.getFaceStyles(block, 0)) {
                            result.add(style);
                        }
                    }
                    return result;
                }
            });
            log.info("[Cash Shop] Loaded {} Beauty coupon preview lists", catalog.entries.size());
            return catalog;
        } catch (IOException | IllegalArgumentException e) {
            log.error("Could not load Beauty catalog {}: {}", file, e.getMessage());
            return new BeautyCatalog(START, Map.of());
        }
    }
}

