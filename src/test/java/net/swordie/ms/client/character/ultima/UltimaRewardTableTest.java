package net.swordie.ms.client.character.ultima;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import org.junit.Assert;
import org.junit.Test;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads the built reward section back with the table's wire format and checks every row against the tables the claims pay
 * from, so a change to {@code ultima-supplies-272.tsv} or {@code ultima-archive-272.tsv} reaches the slots.
 */
public class UltimaRewardTableTest {

    @Test
    public void theWholeTreeIsSentWhenTheDataFileIsThere() throws Exception {
        byte[] tree = java.nio.file.Files.readAllBytes(java.nio.file.Path.of(
                net.swordie.ms.ServerConstants.RESOURCES_DIR, "ultima", "dailydata-693.bin"));
        OutPacket table = UltimaRewardTable.table();
        Assert.assertNotNull("the 693 table the Supply Report icons bind to", table);
        byte[] sent = table.getData();
        Assert.assertEquals("opcode and the tree", tree.length + 2, sent.length);
        Assert.assertArrayEquals("the tree is sent whole", tree,
                java.util.Arrays.copyOfRange(sent, 2, sent.length));
    }

    @Test
    public void rewardRowsComeFromTheDataTables() {
        OutPacket section = new OutPacket(OutHeader.ULTIMA_DAILY_ATTEND_TABLE);
        section.encodeInt(UltimaRewardTable.REWARD_SECTION);
        UltimaRewardTable.rewardSection().write(section);
        byte[] data = section.getData();
        // the opcode, then the reward section
        Reader reader = new Reader(data, 2);

        Assert.assertEquals(UltimaRewardTable.REWARD_SECTION, reader.int32());
        Node root = reader.node();
        Assert.assertEquals(3, root.tables.size());

        Node items = root.tables.get("item");
        List<UltimaReport.Supply> supplies = UltimaReport.supplies();
        Assert.assertEquals(60, supplies.size());
        // 62 rows: 61 and 62 are past the ladder's last step and are sent as GMS sends them
        Assert.assertEquals(62, items.tables.size());
        for (UltimaReport.Supply supply : supplies) {
            Node row = items.tables.get(String.valueOf(supply.level()));
            Assert.assertNotNull("item/" + supply.level(), row);
            Assert.assertEquals("item/" + supply.level() + "/id", supply.item(), row.ints.get("id").intValue());
            Assert.assertEquals("item/" + supply.level() + "/count", supply.count(), row.ints.get("count").intValue());
            Assert.assertEquals(UltimaRewardTable.REWARD_INVENTORY, row.ints.get("inven").intValue());
            Assert.assertEquals(UltimaRewardTable.REWARD_EXPIRY, row.strings.get("expireDate"));
        }
        // the table's own first and last rows
        Assert.assertEquals(2437095, items.tables.get("1").ints.get("id").intValue());
        Assert.assertEquals(1, items.tables.get("1").ints.get("count").intValue());
        Assert.assertEquals(2710054, items.tables.get("60").ints.get("id").intValue());
        Assert.assertEquals(20, items.tables.get("60").ints.get("count").intValue());

        Node archives = root.tables.get("item2");
        List<UltimaArchive.Reward> rewards = UltimaArchive.rewards();
        Assert.assertEquals(6, rewards.size());
        Assert.assertEquals(rewards.size(), archives.tables.size());
        for (UltimaArchive.Reward reward : rewards) {
            Node row = archives.tables.get(String.valueOf(reward.tier()));
            Assert.assertEquals("item2/" + reward.tier() + "/id", reward.item(), row.ints.get("id").intValue());
            Assert.assertEquals("item2/" + reward.tier() + "/count", reward.count(), row.ints.get("count").intValue());
            Assert.assertEquals("item2/" + reward.tier() + "/inven", reward.inven(), row.ints.get("inven").intValue());
            if (reward.expire().isBlank()) {
                Assert.assertNull("item2/" + reward.tier() + " has no expireDate", row.strings.get("expireDate"));
            } else {
                Assert.assertEquals("item2/" + reward.tier() + "/expireDate", reward.expire(),
                        row.strings.get("expireDate"));
            }
        }
        Assert.assertEquals(2832303, archives.tables.get("1").ints.get("id").intValue());
        Assert.assertEquals(3019832, archives.tables.get("2").ints.get("id").intValue());
        Assert.assertEquals(3, archives.tables.get("2").ints.get("inven").intValue());
        Assert.assertNull(archives.tables.get("2").strings.get("expireDate"));
        Assert.assertEquals(2832308, archives.tables.get("6").ints.get("id").intValue());

        Assert.assertEquals(UltimaRewardTable.REWARD_EXPIRY, root.tables.get("validDate").strings.get("endTime"));
    }

    /** One node as the wire format writes it: two int groups, a string group and a table group. */
    private static final class Node {
        final Map<String, Integer> ints = new LinkedHashMap<>();
        final Map<String, String> strings = new LinkedHashMap<>();
        final Map<String, Node> tables = new LinkedHashMap<>();
    }

    private static final class Reader {
        private final byte[] data;
        private int pos;

        Reader(byte[] data, int pos) {
            this.data = data;
            this.pos = pos;
        }

        int int32() {
            int value = (data[pos] & 0xff) | (data[pos + 1] & 0xff) << 8 | (data[pos + 2] & 0xff) << 16
                    | (data[pos + 3] & 0xff) << 24;
            pos += 4;
            return value;
        }

        String string() {
            int length = (data[pos] & 0xff) | (data[pos + 1] & 0xff) << 8;
            pos += 2;
            String value = new String(data, pos, length, StandardCharsets.ISO_8859_1);
            pos += length;
            return value;
        }

        Node node() {
            Node node = new Node();
            int firstInts = int32();
            for (int i = 0; i < firstInts; i++) {
                node.ints.put(string(), int32());
            }
            int secondInts = int32();
            for (int i = 0; i < secondInts; i++) {
                node.ints.put(string(), int32());
            }
            int stringCount = int32();
            for (int i = 0; i < stringCount; i++) {
                node.strings.put(string(), string());
            }
            int tableCount = int32();
            for (int i = 0; i < tableCount; i++) {
                node.tables.put(string(), node());
            }
            return node;
        }
    }
}
