package net.swordie.ms.world.shop;

import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

/**
 * The three Operation Ultima shops V350 stocks (Bounty Coin 9063985, Meso 9063978, Alliance Credit 9063980), read back
 * from the migration: every row names an item the client has, and every row is priced exactly once. A row that loses its
 * price or names an item the client data does not have fails this test, which is what happens when the capture is re-cut.
 *
 * <p>The item check reads the item and equip dats of SWORDIE_DATA_DAT_DIR, so it skips on a machine without them (see
 * {@link GameDataAssume}); the price check needs no game data and always runs.
 */
public class UltimaShopsTest {

    private static final Path MIGRATION = Path.of("sql", "migration", "V350_Ultima_Shops.sql");

    /** shopid -> the rows the migration must carry: the capture's rows minus the greyed-out ones (no sell window). */
    private static final Map<Integer, Integer> EXPECTED_ROWS = Map.of(
            9063985, 20, // Bounty Coin Shop: 24 captured, 4 disabled
            9063978, 22, // Meso Shop: 23 captured, 1 disabled
            9063980, 25); // Alliance Credit Shop: 30 captured, 5 disabled

    /** Column order of the migration's INSERT, which this test parses positionally. */
    private record Row(int line, int shopId, int itemId, int buyLimit, int tabIndex, int itemPeriod, long price,
                       int tokenItemId, int tokenPrice, int pointQuestId, int pointPrice, int quantity,
                       int maxPerSlot) {
    }

    @Test
    public void everyRowNamesAClientItem() {
        GameDataAssume.dats(); // the item and equip dats; skipped when the test data folder has none
        List<Row> rows = rows();
        List<String> problems = new ArrayList<>();
        for (Row r : rows) {
            if (!exists(r.itemId())) {
                problems.add("line " + r.line() + ": shop " + r.shopId() + " item " + r.itemId()
                        + " is not in the client's item/equip data");
            }
        }
        assertEquals(String.join("\n", problems), 0, problems.size());
    }

    @Test
    public void everyRowHasExactlyOnePriceChannel() {
        List<String> problems = new ArrayList<>();
        for (Row r : rows()) {
            problems.addAll(priceProblems(r));
        }
        assertEquals(String.join("\n", problems), 0, problems.size());
    }

    @Test
    public void everyShopKeepsItsCapturedRows() {
        Map<Integer, Integer> counts = new LinkedHashMap<>();
        for (Row r : rows()) {
            counts.merge(r.shopId(), 1, Integer::sum);
        }
        assertEquals(EXPECTED_ROWS, counts);
    }

    /** The client shows no date restriction on these rows, so the INSERT leaves the sell window at its NULL default. */
    @Test
    public void theInsertLeavesTheSellWindowNull() throws IOException {
        for (String line : lines()) {
            String lower = line.toLowerCase();
            if (lower.trim().startsWith("--")) { // the header explains the sentinel window
                continue;
            }
            if (lower.contains("sellstart") || lower.contains("sellend")) {
                assertTrue("the migration must not set the sell window: " + line, false);
            }
        }
    }

    @Test
    public void aLostPriceOrAnUnknownItemIsCaught() {
        // a row that keeps no price at all, and one that names an item the client data has never had
        List<String> problems = new ArrayList<>(priceProblems(
                new Row(1, 9063978, 1672099, 1000000, 44, 0, 0, 0, 0, 0, 0, 1, 1)));
        assertTrue("a row without a price must be reported: " + problems, !problems.isEmpty());
        assertTrue("item 9999999 must not be in the client data", !exists(9999999));
    }

    /** @return every price problem of this row: none for a meso row or a point row, one otherwise */
    private static List<String> priceProblems(Row r) {
        List<String> problems = new ArrayList<>();
        boolean meso = r.price() > 0;
        boolean point = r.pointQuestId() != 0 || r.pointPrice() != 0;
        boolean token = r.tokenItemId() != 0 || r.tokenPrice() != 0;
        if (!meso && !point && !token) {
            problems.add("line " + r.line() + ": shop " + r.shopId() + " item " + r.itemId() + " has no price");
        } else if ((meso ? 1 : 0) + (point ? 1 : 0) + (token ? 1 : 0) > 1) {
            problems.add("line " + r.line() + ": shop " + r.shopId() + " item " + r.itemId()
                    + " has more than one price channel (meso " + r.price() + ", point " + r.pointQuestId() + ":"
                    + r.pointPrice() + ", token " + r.tokenItemId() + ":" + r.tokenPrice() + ")");
        } else if (point && (r.pointQuestId() == 0 || r.pointPrice() <= 0)) {
            problems.add("line " + r.line() + ": shop " + r.shopId() + " item " + r.itemId()
                    + " has an incomplete point price (" + r.pointQuestId() + ":" + r.pointPrice() + ")");
        }
        return problems;
    }

    private static boolean exists(int itemId) {
        return ItemConstants.isEquip(itemId)
                ? ItemData.getEquipInfoById(itemId) != null
                : ItemData.getItemInfoByID(itemId) != null;
    }

    /** The migration's value tuples, in file order. */
    private static List<Row> rows() {
        List<String> lines = lines();
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i).trim();
            if (!line.startsWith("(")) {
                continue;
            }
            String body = line.substring(1, line.lastIndexOf(')'));
            String[] cells = body.split(",");
            if (cells.length != 12) {
                throw new IllegalStateException("V319 line " + (i + 1) + " has " + cells.length + " columns: " + line);
            }
            rows.add(new Row(i + 1,
                    Integer.parseInt(cells[0].trim()), Integer.parseInt(cells[1].trim()),
                    Integer.parseInt(cells[2].trim()), Integer.parseInt(cells[3].trim()),
                    Integer.parseInt(cells[4].trim()), Long.parseLong(cells[5].trim()),
                    Integer.parseInt(cells[6].trim()), Integer.parseInt(cells[7].trim()),
                    Integer.parseInt(cells[8].trim()), Integer.parseInt(cells[9].trim()),
                    Integer.parseInt(cells[10].trim()), Integer.parseInt(cells[11].trim())));
        }
        return rows;
    }

    private static List<String> lines() {
        try {
            return Files.readAllLines(MIGRATION, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
