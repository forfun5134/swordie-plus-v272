package net.swordie.ms.life.drop;

import net.swordie.ms.loaders.DataTable;
import org.junit.Assert;
import org.junit.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * The generated catalog keeps to the nominal tiers, covers every class family at every armor tier, holds every item
 * the research names, and none of the excluded names or monster-specific special drops.
 */
public class EquipDropCatalogFileTest {

    private static final Set<Integer> ARMOR_TIERS = Set.of(10, 20, 40, 60, 80, 100, 110, 120, 130, 140);
    private static final int WEAPON_TIER_STEP = 10;
    private static final int LOWEST_TIER = 10;
    private static final int HIGHEST_TIER = 140;
    private static final int[] CLASS_FLAGS = {1, 2, 4, 8, 16};
    private static final int FIRST_CLASS_ARMOR_TIER = 20;
    private static final Path RESEARCH_NAMES = Path.of("docs", "equipment-drops", "research-names.tsv");
    private static final Path SPECIALS = Path.of("docs", "equipment-drops", "specials.tsv");
    private static final int SPECIALS_ITEM_COLUMN = 2;

    private static List<DataTable.Row> rows() {
        return DataTable.read("equip-drop-catalog").rows();
    }

    private static List<DataTable.Row> rows(String kind, int tier) {
        List<DataTable.Row> res = new ArrayList<>();
        for (DataTable.Row r : rows()) {
            if (r.str("kind").equals(kind) && r.i("tier") == tier) {
                res.add(r);
            }
        }
        return res;
    }

    @Test
    public void everyTierIsANominalTier() {
        Assert.assertFalse("the catalog is empty", rows().isEmpty());
        for (DataTable.Row r : rows()) {
            int tier = r.i("tier");
            boolean ok = r.str("kind").equals("armor") ? ARMOR_TIERS.contains(tier)
                    : tier % WEAPON_TIER_STEP == 0 && tier >= LOWEST_TIER && tier <= HIGHEST_TIER;
            Assert.assertTrue("line " + r.line() + ": tier " + tier, ok);
        }
    }

    @Test
    public void everyArmorTierHasEveryClassFamily() {
        for (int tier : ARMOR_TIERS) {
            if (tier < FIRST_CLASS_ARMOR_TIER) {
                continue;
            }
            for (int flag : CLASS_FLAGS) {
                boolean found = rows("armor", tier).stream().anyMatch(r -> (r.i("job") & flag) != 0);
                Assert.assertTrue("armor tier " + tier + " has nothing for job flag " + flag, found);
            }
        }
    }

    @Test
    public void everyWeaponTierHasWeapons() {
        for (int tier = LOWEST_TIER; tier <= HIGHEST_TIER; tier += WEAPON_TIER_STEP) {
            Assert.assertFalse("weapon tier " + tier + " is empty", rows("weapon", tier).isEmpty());
        }
    }

    @Test
    public void noRowIsListedTwice() {
        Set<Integer> seen = new HashSet<>();
        for (DataTable.Row r : rows()) {
            Assert.assertTrue("item " + r.i("item") + " listed twice", seen.add(r.i("item")));
        }
    }

    private static List<String[]> cells(Path file) throws IOException {
        List<String[]> res = new ArrayList<>();
        boolean header = true;
        for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            if (header) {
                header = false;
                continue;
            }
            res.add(line.split("\t", -1));
        }
        return res;
    }

    @Test
    public void noExcludedNameIsPresent() throws IOException {
        Set<String> exact = new HashSet<>();
        List<String> contains = new ArrayList<>();
        for (String[] c : cells(RESEARCH_NAMES)) {
            if (c[1].equals("exclude")) {
                exact.add(c[0].toLowerCase(Locale.ROOT));
            } else if (c[1].equals("contains")) {
                contains.add(c[0].toLowerCase(Locale.ROOT));
            }
        }
        Assert.assertFalse("the names file has no exclude rows", exact.isEmpty());
        for (DataTable.Row r : rows()) {
            String name = r.str("name").toLowerCase(Locale.ROOT);
            Assert.assertFalse("line " + r.line() + ": excluded " + r.str("name"), exact.contains(name));
            Assert.assertTrue("line " + r.line() + ": excluded family " + r.str("name"),
                    contains.stream().noneMatch(name::contains));
        }
    }

    @Test
    public void specialDropsStayWithTheirMonsterUnlessTheResearchNamesThem() throws IOException {
        Set<String> named = new HashSet<>();
        for (String[] c : cells(RESEARCH_NAMES)) {
            named.add(c[0].toLowerCase(Locale.ROOT));
        }
        Set<String> specials = new HashSet<>();
        for (String[] c : cells(SPECIALS)) {
            specials.add(c[SPECIALS_ITEM_COLUMN].toLowerCase(Locale.ROOT));
        }
        for (DataTable.Row r : rows()) {
            String name = r.str("name").toLowerCase(Locale.ROOT);
            Assert.assertTrue("line " + r.line() + ": special drop " + r.str("name"),
                    !specials.contains(name) || named.contains(name));
        }
    }

    @Test
    public void theResearchNamesAreAllPresent() throws IOException {
        List<String> names = new ArrayList<>();
        for (DataTable.Row r : rows()) {
            names.add(r.str("name").toLowerCase(Locale.ROOT));
        }
        List<String> missing = new ArrayList<>();
        boolean header = true;
        for (String line : Files.readAllLines(RESEARCH_NAMES, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            if (header) {
                header = false;
                continue;
            }
            String[] cells = line.split("\t", -1);
            if (cells[1].equals("contains") || cells[1].equals("exclude")) {
                continue;
            }
            String name = cells[0].toLowerCase(Locale.ROOT);
            boolean prefix = cells[1].equals("prefix");
            if (names.stream().noneMatch(n -> prefix ? n.startsWith(name) : n.equals(name))) {
                missing.add(cells[0]);
            }
        }
        Assert.assertTrue("not in the catalog: " + missing, missing.isEmpty());
    }
}
