package net.swordie.ms.client.character.ultima;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;

/**
 * The DailyAttend_2026_06 table (OutHeader 693), sent once per channel entry. The Operation Ultima windows resolve
 * their reward icons through it: the Supply Report (1795) and the Ultima Archive (1797) bind each slot by path
 * ({@code itemIDRtPath = "DailyAttend_2026_06/item/<n>/id"} in UIWindowEvent3.img/2606UltimaStepUpReward,
 * {@code .../item2/<k>/id} in 2606UltimaArchive), so without it every reward slot draws empty. The claims do not
 * depend on it.
 *
 * <p>Wire format:
 * <pre>
 * packet  := section*
 * section := int32 id, node
 * node    := int32 n1, n1 x (str name, int32 value)
 *            int32 n2, n2 x (str name, int32 value)
 *            int32 n3, n3 x (str name, str value)
 *            int32 n4, n4 x (str name, node)
 * str     := uint16 length, bytes
 * </pre>
 * The reward data is section id 3 with three child nodes: {@code item} (one node per ladder step), {@code item2} (one
 * node per archive tier) and {@code validDate}. Each reward node is {@code n1 = 3} (count, id, inven) and
 * {@code n3 = 1} (expireDate).
 *
 * <p>The client parses the other sections (quest ids, tileData, Config, Hero, Utility) before the reward section and
 * does not accept the reward section alone, and those sections are not in our data yet. Until they are, the table
 * is sent only when {@code resources/ultima/dailydata-693.bin} holds the whole tree; otherwise nothing is sent.
 */
public final class UltimaRewardTable {

    /** Section id of the reward block. */
    static final int REWARD_SECTION = 3;
    private static final String DATA_FILE = "dailydata-693.bin";
    private static final Logger log = LogManager.getLogger(UltimaRewardTable.class);
    private static volatile byte[] tree;
    /** Both reward tables are USE-tab items; the client draws the icon only, the claim grants the item. */
    static final int REWARD_INVENTORY = 2;
    /** The reward rows' expireDate and the section's validDate/endTime: the event's item expiry. */
    static final String REWARD_EXPIRY = "20270210020000";

    private UltimaRewardTable() {
    }

    /** @return the channel-entry packet, or null when the whole tree is not available */
    public static OutPacket table() {
        byte[] bytes = tree();
        if (bytes.length == 0) {
            return null;
        }
        OutPacket packet = new OutPacket(OutHeader.ULTIMA_DAILY_ATTEND_TABLE);
        packet.encodeArr(bytes);
        return packet;
    }

    private static byte[] tree() {
        byte[] bytes = tree;
        if (bytes == null) {
            Path path = Path.of(ServerConstants.RESOURCES_DIR, "ultima", DATA_FILE);
            bytes = new byte[0];
            if (Files.isRegularFile(path)) {
                try {
                    bytes = Files.readAllBytes(path);
                } catch (IOException e) {
                    log.error("Could not read " + path + "; the Ultima reward slots will not draw", e);
                }
            } else {
                log.info("No " + path + ": the Ultima reward slots draw empty (the claims still pay)");
            }
            tree = bytes;
        }
        return bytes;
    }

    /** Section 3's root: the two reward tables and the date the client checks them against. */
    static Node rewardSection() {
        Node root = Node.of();
        root.table("item", rewardRows());
        root.table("item2", archiveRows());
        root.table("validDate", Node.of().string("endTime", REWARD_EXPIRY));
        return root;
    }

    /** item/<level>: the Supply Report's 60 slots, from the same table the ladder's claims pay out. */
    static Node rewardRows() {
        Node rows = Node.of();
        for (UltimaReport.Supply supply : UltimaReport.supplies()) {
            rows.table(String.valueOf(supply.level()), row(supply.count(), supply.item()));
        }
        // GMS's table has 62 rows; 61 and 62 are past the ladder's 60 steps and are sent all the same
        rows.table("61", row(1, UNUSED_61_ITEM));
        rows.table("62", row(1, UNUSED_62_ITEM));
        return rows;
    }

    /** Rows 61 and 62 (2831239 x1 and 2049793 x1), which no ladder step reaches. */
    private static final int UNUSED_61_ITEM = 2831239;
    private static final int UNUSED_62_ITEM = 2049793;

    /** item2/<tier>: the Archive's six slots, from the same table the archive's claims pay out. */
    static Node archiveRows() {
        Node rows = Node.of();
        for (UltimaArchive.Reward reward : UltimaArchive.rewards()) {
            rows.table(String.valueOf(reward.tier()),
                    row(reward.count(), reward.item(), reward.inven(), reward.expire()));
        }
        return rows;
    }

    /** One reward as the ladder carries it: USE tab, the event's expiry. */
    static Node row(int count, int itemId) {
        return row(count, itemId, REWARD_INVENTORY, REWARD_EXPIRY);
    }

    /** One reward with its own envelope; a blank expiry writes no expireDate, as GMS's SETUP row does. */
    static Node row(int count, int itemId, int inven, String expireDate) {
        Node row = Node.of()
                .integer("count", count)
                .integer("id", itemId)
                .integer("inven", inven);
        if (expireDate != null && !expireDate.isBlank()) {
            row.string("expireDate", expireDate.trim());
        }
        return row;
    }

    /**
     * One node of the tree: the four ordered groups the wire format writes. GMS writes every group's names in string
     * order (item rows are keyed 1, 10, 11, ..., 19, 2, 20, ...; Config's fields sort too), which is what a sorted map
     * emits, so the writer sorts as well.
     */
    static final class Node {
        /** The reward nodes carry no entries in the tree's second int group, so its count is always 0. */
        private static final int SECOND_INT_GROUP_SIZE = 0;

        private final Map<String, Integer> ints = new TreeMap<>();
        private final Map<String, String> strings = new TreeMap<>();
        private final Map<String, Node> tables = new TreeMap<>();

        static Node of() {
            return new Node();
        }

        Node integer(String name, int value) {
            ints.put(name, value);
            return this;
        }

        Node string(String name, String value) {
            strings.put(name, value);
            return this;
        }

        Node table(String name, Node child) {
            tables.put(name, child);
            return this;
        }

        void write(OutPacket outPacket) {
            outPacket.encodeInt(ints.size());
            for (Map.Entry<String, Integer> entry : ints.entrySet()) {
                outPacket.encodeString(entry.getKey());
                outPacket.encodeInt(entry.getValue());
            }
            outPacket.encodeInt(SECOND_INT_GROUP_SIZE);
            outPacket.encodeInt(strings.size());
            for (Map.Entry<String, String> entry : strings.entrySet()) {
                outPacket.encodeString(entry.getKey());
                outPacket.encodeString(entry.getValue());
            }
            outPacket.encodeInt(tables.size());
            for (Map.Entry<String, Node> entry : tables.entrySet()) {
                outPacket.encodeString(entry.getKey());
                entry.getValue().write(outPacket);
            }
        }
    }
}
