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
 * The DailyAttend_2026_06 table GMS sends once per channel entry (OutHeader 693). It is the tree the Operation Ultima
 * windows resolve their reward icons through: without it every reward slot of the Supply Report (1795) and the Ultima
 * Archive (1797) draws empty.
 *
 * <p>Why the slots need it: their client data binds each slot by path, not by its own itemID. In
 * UIWindowEvent3.img/2606UltimaStepUpReward, {@code itemslot:1} carries
 * {@code itemIDRtPath = "DailyAttend_2026_06/item/1/id"} (and {@code itemCountRtPath = ".../item/1/count"}); the six
 * slots of 2606UltimaArchive carry {@code .../item2/1/id} .. {@code .../item2/6/id}. The 2026-11-23 capture names the
 * same tree in an NPC notice: {@code #irt{DailyAttend_2026_06/item/#R600525Exday#/id}}.
 *
 * <p>Where GMS sends it: at channel entry, in the burst of static content tables (0x024D, 0x024E, 0x0250, 0x0265,
 * 0x0260, 0x027D, 0x0269, 0x027F, 0x02A4, 0x02B0, then 0x02B5), not on opening a window. The packet is 38,708 bytes
 * and byte-identical in the 2026-11-22 and 2026-11-23 captures (both characters) and in the 15 v272 logins on record,
 * so it carries event content, not character state.
 *
 * <p>Wire format, decoded from the capture (a chart parse of the whole packet consumes exactly 38,708 bytes):
 * <pre>
 * packet  := section*
 * section := int32 id, node
 * node    := int32 n1, n1 x (str name, int32 value)
 *            int32 n2, n2 x (str name, int32 value)
 *            int32 n3, n3 x (str name, str value)
 *            int32 n4, n4 x (str name, node)
 * str     := uint16 length, bytes
 * </pre>
 * The reward data is section id 3 with three child nodes: {@code item} (one node per ladder step, keyed by the step),
 * {@code item2} (one node per archive tier, keyed by the tier) and {@code validDate}. Each reward node is
 * {@code n1 = 3} (count, id, inven), {@code n3 = 1} (expireDate):
 * <pre>
 * 01 00 "1" 03 00 00 00 05 00 "count" 01 00 00 00 02 00 "id" E7 2F 25 00 05 00 "inven" 02 00 00 00
 *            00 00 00 00 01 00 00 00 0A 00 "expireDate" 0E 00 "20270210020000" 00 00 00 00
 * </pre>
 */
public final class UltimaRewardTable {

    /** Section id and node shape of the reward block, as GMS writes them (capture offset 0x211 onward). */
    static final int REWARD_SECTION = 3;
    /** The captured 693 packet, stored under resources/ultima; GMS sends the same bytes to every client. */
    private static final String CAPTURED_FILE = "dailydata-693.bin";
    private static final Logger log = LogManager.getLogger(UltimaRewardTable.class);
    private static volatile byte[] captured;
    /** Both reward tables are USE-tab items; the client draws the icon only, the claim grants the item. */
    static final int REWARD_INVENTORY = 2;
    /** The reward rows' expireDate and the section's validDate/endTime: the event's item expiry, from the capture. */
    static final String REWARD_EXPIRY = "20270210020000";

    private UltimaRewardTable() {
    }

    /** The packet GMS sends at channel entry: the captured tree, byte for byte. */
    public static OutPacket table() {
        OutPacket outPacket = new OutPacket(OutHeader.ULTIMA_DAILY_ATTEND_TABLE);
        outPacket.encodeArr(captured());
        return outPacket;
    }

    /** The captured packet, whose header section the client parses before the reward tables (a lone section crashed it). */
    private static byte[] captured() {
        byte[] bytes = captured;
        if (bytes == null) {
            try {
                bytes = Files.readAllBytes(Path.of(ServerConstants.RESOURCES_DIR, "ultima", CAPTURED_FILE));
            } catch (IOException e) {
                log.error("Could not read " + CAPTURED_FILE + "; the Ultima reward slots will not draw", e);
                bytes = new byte[0];
            }
            captured = bytes;
        }
        return bytes;
    }

    /** Section 3 as our tables write it; the golden test proves it still equals the capture's own reward section. */
    static byte[] rewardSectionBytes() {
        OutPacket section = new OutPacket(OutHeader.ULTIMA_DAILY_ATTEND_TABLE);
        section.encodeInt(REWARD_SECTION);
        rewardSection().write(section);
        return section.getData();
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
        // the capture carries 62 rows; 61 and 62 are past the ladder's 60 steps, and GMS sends them all the same, so
        // they are kept to keep the packet identical to the one the client already accepts
        rows.table("61", row(1, UNUSED_61_ITEM));
        rows.table("62", row(1, UNUSED_62_ITEM));
        return rows;
    }

    /** The capture's rows 61 and 62 (2831239 x1 and 2049793 x1), which no ladder step reaches. */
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
     * emits, so the writer sorts as well and the bytes line up with the capture.
     */
    static final class Node {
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
            outPacket.encodeInt(0); // second int group: unused by the reward nodes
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
