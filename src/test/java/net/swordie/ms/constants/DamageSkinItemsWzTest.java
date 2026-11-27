package net.swordie.ms.constants;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.WzXml;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.handlers.item.ItemHandler;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.ResetClock;
import org.junit.Rule;
import org.junit.Test;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamReader;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/**
 * Every v272 damage skin item gives a skin: the item each skin of Etc.wz/DamageSkin.img extracts to (extractID), and
 * every Consume item String.wz names as a damage skin, including the script-only ones without info/damageSkinID.
 * An item whose String.wz desc says its skin is applied for N days gives it for that many days; every other one is permanent.
 */
public class DamageSkinItemsWzTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static final Pattern DESC_DAYS = Pattern.compile("(?:active|applied|for)\\s+(\\d+)\\s+days?\\b");
    private static final int PRINCESS_NO_ITEM = 2432803;
    private static final Pattern NOT_A_SKIN = Pattern.compile(
            "box|coupon|scroll|storage|slot|selection|ticket|voucher|pouch|bundle|package|exchange|chest|bag|choice"
                    + "|extension|expansion|transfer|permit", Pattern.CASE_INSENSITIVE);

    /** Named as skins in String.wz, but DamageSkin.img has no skin of that name, or more than one. */
    private static final Set<Integer> NO_SINGLE_SKIN = Set.of(
            2432695, // Golden Week: no such skin
            2433708, // Remnant of the Goddess: skins 154 and 1029
            2435961, // Snowfield Monster: no such skin
            2436635, // Epic Lulz: skins 1087-1090
            2438660, // Stamp: skins 1332 and 1449
            2630842, // Bubblegum: no such skin
            2632375, // Snowstorm: skins 150 and 1424
            2637791, // Stained Glass (Unit): only the plain Stained Glass skin
            2637792
    );

    // Etc.wz/DamageSkin.img/267: Paper Ribbon Damage Skin (Unit), extractID 2632705, which has no info/damageSkinID
    private static final int PAPER_RIBBON_UNIT_ITEM = 2632705;
    private static final int PAPER_RIBBON_UNIT_SKIN = 267;
    // String.wz: Acorn Damage Skin (30 Days), script-only; Etc.wz/DamageSkin.img/1291 extracts to it
    private static final int ACORN_30_DAYS_ITEM = 2437491;
    private static final int ACORN_30_DAYS_SKIN = 1291;

    private static void readXml(Path file, int depth, BiConsumer<Deque<String>, String[]> onValue) throws Exception {
        XMLInputFactory f = XMLInputFactory.newInstance();
        try (InputStream in = Files.newInputStream(file)) {
            XMLStreamReader r = f.createXMLStreamReader(in);
            Deque<String> path = new ArrayDeque<>();
            while (r.hasNext()) {
                int ev = r.next();
                if (ev == XMLStreamConstants.START_ELEMENT) {
                    String name = r.getAttributeValue(null, "name");
                    String value = r.getAttributeValue(null, "value");
                    if (value != null && path.size() == depth) {
                        onValue.accept(path, new String[]{name, value});
                    }
                    path.addLast(name == null ? "" : name);
                } else if (ev == XMLStreamConstants.END_ELEMENT) {
                    path.removeLast();
                }
            }
        }
    }

    /** skin id -> its extractID item. */
    private static Map<Integer, Integer> skinItems() throws Exception {
        Map<Integer, Integer> skins = new TreeMap<>();
        readXml(WzXml.file("Etc.wz/DamageSkin.img.xml"), 2, (path, kv) -> {
            if ("extractID".equals(kv[0])) {
                skins.put(Integer.parseInt(path.getLast()), Integer.parseInt(kv[1]));
            }
        });
        return skins;
    }

    private static Map<Integer, String> consumeNames() throws Exception {
        Map<Integer, String> names = new HashMap<>();
        readXml(WzXml.file("String.wz/Consume.img.xml"), 2, (path, kv) -> {
            if ("name".equals(kv[0])) {
                names.put(Integer.parseInt(path.getLast()), kv[1]);
            }
        });
        return names;
    }

    private static boolean ownSkinId(int itemId) {
        ItemInfo ii = ItemData.getItemInfoByID(itemId);
        return ii != null && ii.getDamageSkinId() >= 0;
    }

    @Test
    public void everySkinsExtractItemGivesASkin() throws Exception {
        GameDataAssume.dats();
        Map<Integer, Integer> skins = skinItems();
        assertTrue("DamageSkin.img read " + skins.size() + " skins", skins.size() > 800);
        List<String> none = new ArrayList<>();
        for (var e : skins.entrySet()) {
            int item = e.getValue();
            int skin = item / 1000000 == 2 ? DamageSkinConstants.getDamageSkinIdByItemId(item) : Char.unitDamageSkinIdOf(item);
            if (skin < 0) {
                none.add(e.getValue() + " (skin " + e.getKey() + ")");
            }
        }
        assertEquals(List.of(), none);
    }

    @Test
    public void anExtractItemWithoutItsOwnSkinIdGivesItsSkin() throws Exception {
        GameDataAssume.dats();
        Map<Integer, Set<Integer>> byItem = new HashMap<>();
        skinItems().forEach((skin, item) -> byItem.computeIfAbsent(item, k -> new TreeSet<>()).add(skin));
        List<String> wrong = new ArrayList<>();
        for (var e : byItem.entrySet()) {
            int item = e.getKey();
            if (ItemData.getItemInfoByID(item) != null && !ownSkinId(item)
                    && !e.getValue().contains(DamageSkinConstants.getDamageSkinIdByItemId(item))) {
                wrong.add(item + " gives " + DamageSkinConstants.getDamageSkinIdByItemId(item) + ", data " + e.getValue());
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    public void everyConsumeItemNamedAsASkinGivesOne() throws Exception {
        GameDataAssume.dats();
        Map<Integer, String> names = consumeNames();
        List<String> none = new ArrayList<>();
        Set<Integer> stillNone = new TreeSet<>();
        int named = 0;
        for (var e : new TreeMap<>(names).entrySet()) {
            int id = e.getKey();
            String name = e.getValue();
            if (id / 1000000 != 2 || !name.toLowerCase().contains("damage skin") || NOT_A_SKIN.matcher(name).find()
                    || ItemData.getItemInfoByID(id) == null) {
                continue;
            }
            named++;
            boolean gives = DamageSkinConstants.getDamageSkinIdByItemId(id) >= 0;
            if (NO_SINGLE_SKIN.contains(id)) {
                if (!gives) {
                    stillNone.add(id);
                }
            } else if (!gives) {
                none.add(id + " " + name);
            }
        }
        assertTrue("String.wz named " + named + " skin items", named > 1500);
        assertEquals(List.of(), none);
        assertEquals(NO_SINGLE_SKIN, stillNone);
    }

    @Test
    public void everySkinHasAnItemForTheRandomBox() throws Exception {
        GameDataAssume.dats();
        List<Integer> missing = new ArrayList<>();
        for (int skin : skinItems().keySet()) {
            if (DamageSkinConstants.getFirstItemIdByDmgSkinId(skin) < 0) {
                missing.add(skin);
            }
        }
        assertEquals(List.of(), missing);
    }

    @Test
    public void aScriptOnlySkinItemIsSavedWithItsSkin() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8402, 0));
        chr.getQuestManager().addQuest(new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started));

        assertTrue(chr.addDamageSkin(PAPER_RIBBON_UNIT_ITEM));

        assertEquals(PAPER_RIBBON_UNIT_SKIN, chr.getDamageSkin().getDamageSkinID());
        assertTrue(CharEncoder.savedDamageSkins(chr).stream()
                .map(DamageSkinSaveData::getDamageSkinID).anyMatch(id -> id == PAPER_RIBBON_UNIT_SKIN));
    }

    private static Map<Integer, Integer> descDays() throws Exception {
        Map<Integer, Integer> days = new HashMap<>();
        readXml(WzXml.file("String.wz/Consume.img.xml"), 2, (path, kv) -> {
            Matcher m = "desc".equals(kv[0]) ? DESC_DAYS.matcher(kv[1]) : null;
            if (m != null && m.find()) {
                days.put(Integer.parseInt(path.getLast()), Integer.parseInt(m.group(1)));
            }
        });
        return days;
    }

    @Test
    public void everyTimedSkinItemGivesItsSkinForItsDays() throws Exception {
        GameDataAssume.dats();
        StringData.getItemStrings().putAll(consumeNames());
        Map<Integer, Integer> descDays = descDays();
        List<String> wrong = new ArrayList<>();
        int timed = 0;
        for (var e : new TreeMap<>(consumeNames()).entrySet()) {
            int id = e.getKey();
            String name = e.getValue().trim();
            if (id / 1000000 != 2 || !name.toLowerCase().contains("damage skin") || NOT_A_SKIN.matcher(name).find()
                    || ItemData.getItemInfoByID(id) == null || NO_SINGLE_SKIN.contains(id)
                    || DamageSkinConstants.getDamageSkinIdByItemId(id) < 0) {
                continue;
            }
            int days = descDays.getOrDefault(id, 0);
            timed += days > 0 ? 1 : 0;
            if (DamageSkinConstants.periodDays(id) != days) {
                wrong.add(id + " " + name + ": " + DamageSkinConstants.periodDays(id) + " days, desc says " + days);
            }
        }
        assertTrue("String.wz descs time " + timed + " skin items", timed > 60);
        assertEquals(List.of(), wrong);
    }

    @Test
    public void theScriptOnlySkinTableTimesEveryItemWithAPeriod() throws Exception {
        Map<Integer, Integer> descDays = descDays();
        List<String> wrong = new ArrayList<>();
        DataTable table = DataTable.read("damage-skin-periods-272");
        for (DataTable.Row r : table.rows()) {
            if (descDays.getOrDefault(r.i("item"), 0) != r.i("days")) {
                wrong.add(r.i("item") + " " + r.str("note"));
            }
        }
        assertTrue(table.rows().size() > 60);
        assertEquals(List.of(), wrong);
    }

    @Test
    public void princessNoDamageSkinItemIsPermanentDespiteItsName() throws Exception {
        assertTrue(DamageSkinConstants.getDamageSkinIdByItemId(PRINCESS_NO_ITEM) >= 0);
        assertEquals(0, DamageSkinConstants.periodDays(PRINCESS_NO_ITEM));
        assertNull(DamageSkinSaveData.usedFromItem(PRINCESS_NO_ITEM, 0).getDateExpire());
    }

    @Test
    public void aPermanentSkinItemHasNoPeriod() throws Exception {
        GameDataAssume.dats();
        StringData.getItemStrings().putAll(consumeNames());
        assertEquals(0, DamageSkinConstants.periodDays(PAPER_RIBBON_UNIT_ITEM));
        assertNull(DamageSkinSaveData.usedFromItem(PAPER_RIBBON_UNIT_ITEM, 0).getDateExpire());
    }

    @Test
    public void aThirtyDaySkinItemIsSavedUntilThirtyDaysLater() throws Exception {
        GameDataAssume.dats();
        GameDataAssume.wz();
        StringData.getItemStrings().putAll(consumeNames());
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8403, 0));
        chr.getQuestManager().addQuest(new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started));
        long before = ResetClock.millis();

        assertTrue(chr.addDamageSkin(ACORN_30_DAYS_ITEM));

        DamageSkinSaveData saved = chr.getSavedDamageSkinByItemID(ACORN_30_DAYS_ITEM);
        assertEquals(ACORN_30_DAYS_SKIN, saved.getDamageSkinID());
        long expire = saved.getDateExpire().toMillis();
        assertTrue(expire >= before + TimeUnit.DAYS.toMillis(30) && expire <= ResetClock.millis() + TimeUnit.DAYS.toMillis(30));
    }

    /** Item.wz Consume items with info/damageSkinID: item id -> {skin id, has a spec}. */
    private static Map<Integer, int[]> itemSkins() throws Exception {
        Map<Integer, int[]> out = new TreeMap<>();
        try (var files = Files.list(WzXml.file("Item.wz/Consume/0243.img.xml").getParent())) {
            for (Path f : (Iterable<Path>) files.filter(x -> x.toString().endsWith(".img.xml"))::iterator) {
                Map<Integer, Integer> skin = new HashMap<>();
                Set<Integer> spec = new TreeSet<>();
                Deque<String> stack = new ArrayDeque<>();
                XMLStreamReader r = XMLInputFactory.newInstance().createXMLStreamReader(Files.newInputStream(f));
                while (r.hasNext()) {
                    int ev = r.next();
                    if (ev == XMLStreamConstants.START_ELEMENT) {
                        String name = r.getAttributeValue(null, "name");
                        String value = r.getAttributeValue(null, "value");
                        if (stack.size() == 3 && "damageSkinID".equals(name)) {
                            skin.put(Integer.parseInt(new ArrayList<>(stack).get(1).trim()), Integer.parseInt(value));
                        }
                        if (stack.size() == 2 && "spec".equals(name)) {
                            spec.add(Integer.parseInt(new ArrayList<>(stack).get(1).trim()));
                        }
                        stack.addLast(name == null ? "" : name);
                    } else if (ev == XMLStreamConstants.END_ELEMENT) {
                        stack.removeLast();
                    }
                }
                skin.forEach((item, s) -> out.put(item, new int[]{s, spec.contains(item) ? 1 : 0}));
            }
        }
        return out;
    }

    @Test
    public void everyItemWithADamageSkinIdResolvesToItsSkinAndTheClientHasIt() throws Exception {
        GameDataAssume.dats();
        Set<Integer> clientSkins = new TreeSet<>(skinItems().keySet());
        // DamageSkin.img lacks these skins (their items are in Item.wz): the client cannot show them
        Set<Integer> notInClientData = new TreeSet<>();
        List<String> wrong = new ArrayList<>();
        Map<Integer, int[]> items = itemSkins();
        assertTrue("Item.wz read " + items.size() + " skin items", items.size() > 1500);
        for (var e : items.entrySet()) {
            int item = e.getKey();
            int skin = e.getValue()[0];
            if (DamageSkinConstants.getDamageSkinIdByItemId(item) != skin) {
                wrong.add(item + " resolves to " + DamageSkinConstants.getDamageSkinIdByItemId(item) + ", data " + skin);
            }
            if (!clientSkins.contains(skin) && skin != 0) {
                notInClientData.add(item);
            }
        }
        assertEquals(List.of(), wrong);
        assertEquals(Set.of(2438761, 2438806, 2438866, 2438867, 2438868, 2633985), notInClientData);
    }

    @Test
    public void everyItemWithoutASpecIsAUnitSkinItemAndNoScriptItemIs() throws Exception {
        GameDataAssume.dats();
        int unit = 0;
        List<String> wrong = new ArrayList<>();
        for (var e : itemSkins().entrySet()) {
            boolean noSpec = e.getValue()[1] == 0;
            unit += noSpec ? 1 : 0;
            if (DamageSkinConstants.isUnitSkinItem(e.getKey()) != noSpec) {
                wrong.add(e.getKey() + (noSpec ? " should be a unit skin item" : " should not be"));
            }
        }
        assertTrue("Item.wz has " + unit + " unit skin items", unit > 190);
        assertEquals(List.of(), wrong);
    }

    @Test
    public void yesOnTheReplacePromptAppliesASymbolSkinItemAsTheUnitSkinAndKeepsTheItem() {
        GameDataAssume.dats();
        GameDataAssume.wz();
        int symbolItem = 2740041; // Victoria Monster Collection Damage Skin (Symbol), skin 1578
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8404, 0));
        Item.setIdAssigner(new IdAssigner<>(Item.class));
        Item item = ItemData.getItemDeepCopy(symbolItem);
        chr.getConsumeInventory().addItem(item);
        OutPacket out = new OutPacket();
        out.encodeInt(0);
        out.encodeInt(item.getBagIndex());
        out.encodeInt(symbolItem);
        out.encodeInt(1578);

        ItemHandler.handleUserDamageSkinItemReplaceRequest(chr,
                new InPacket(out.getData()));

        assertEquals(1578, chr.getUnitDamageSkin().getDamageSkinID());
        assertTrue(chr.hasItem(symbolItem));
        assertTrue(CharEncoder.savedDamageSkins(chr).isEmpty());
    }
}
