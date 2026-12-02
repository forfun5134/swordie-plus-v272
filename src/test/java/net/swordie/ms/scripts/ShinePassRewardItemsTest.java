package net.swordie.ms.scripts;

import net.swordie.ms.client.character.BeautyMix;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.ColoringPrism;
import net.swordie.ms.client.character.items.GrowthPotions;
import net.swordie.ms.client.character.items.ItemBoxRewards;
import net.swordie.ms.client.character.items.SetBoxes;
import net.swordie.ms.client.character.items.SlotCoupons;
import net.swordie.ms.client.character.items.EternalSources;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.vmatrix.NodestoneModule;
import net.swordie.ms.connection.netty.NettyClient;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.BeforeClass;
import org.junit.Test;
import org.python.util.PythonInterpreter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies that every unique item ID in {@code resources/data/shine-pass-272.tsv} and every nested reward item
 * reachable from its boxes exists in game data and resolves to a working native handler, box/set table, or script,
 * and exercises the bespoke Shine Pass scripts and enhancement hooks.
 */
public class ShinePassRewardItemsTest {

    private static final Path SHINE_PASS_TABLE = Path.of("resources", "data", "shine-pass-272.tsv");
    private static final Path SCRIPT_DIR = Path.of("scripts", "item");

    @BeforeClass
    public static void loadStrings() {
        GameDataAssume.dats();
        if (StringData.getItemStrings().isEmpty()) {
            StringData.loadItemStrings();
        }
    }

    private static Set<Integer> uniqueItemIds() throws IOException {
        Set<Integer> ids = new LinkedHashSet<>();
        for (String line : Files.readAllLines(SHINE_PASS_TABLE, StandardCharsets.UTF_8)) {
            if (line.isBlank() || line.startsWith("#") || line.startsWith("group\t")) {
                continue;
            }
            String[] cols = line.split("\t");
            ids.add(Integer.parseInt(cols[3]));
        }
        return ids;
    }

    /** BFS across ItemBoxRewards and explicit-id SetBoxes starting from the Shine Pass reward IDs. */
    private static Set<Integer> reachableItemIds() throws IOException {
        Set<Integer> visited = new LinkedHashSet<>();
        Queue<Integer> queue = new ArrayDeque<>(uniqueItemIds());
        while (!queue.isEmpty()) {
            int id = queue.poll();
            if (!visited.add(id)) {
                continue;
            }
            ItemBoxRewards.Box box = ItemBoxRewards.get(id);
            if (box != null) {
                for (ItemBoxRewards.Reward reward : box.rewards()) {
                    if ("item".equals(reward.kind()) && !visited.contains(reward.itemId())) {
                        queue.add(reward.itemId());
                    }
                }
            }
            SetBoxes.SetBox setBox = SetBoxes.get(id);
            if (setBox != null && setBox.isIdList()) {
                for (String part : setBox.set().split(",")) {
                    int child = Integer.parseInt(part.trim());
                    if (!visited.contains(child)) {
                        queue.add(child);
                    }
                }
            }
        }
        return visited;
    }

    private static Path resolveScript(int itemId, ItemInfo ii) {
        if (ii != null && ii.getScript() != null && !ii.getScript().isEmpty()) {
            Path bySpec = SCRIPT_DIR.resolve(ii.getScript() + ".py");
            if (Files.isRegularFile(bySpec)) {
                return bySpec;
            }
        }
        Path byId = SCRIPT_DIR.resolve(itemId + ".py");
        if (Files.isRegularFile(byId)) {
            return byId;
        }
        Path byConsume = SCRIPT_DIR.resolve("consume_" + itemId + ".py");
        return Files.isRegularFile(byConsume) ? byConsume : null;
    }

    private static boolean usesNativelyWithoutScript(int itemId, ItemInfo ii) {
        int prefix = itemId / 1_000_000;
        if (prefix == 1 || prefix == 4) {
            return true;
        }
        int subPrefix = itemId / 10_000;
        // Chairs (301), Titles (370), Pets (500), Cash Effects (501), Beauty Coupons (515), Beauty Album Slots (555),
        // Scrolls/Flames (204), Karma Enhancement Scrolls (264), Cubes (271), Damage Skins (274), Mystical Familiar Cards,
        // Surprise Style Box (5222060, opened in Cash Shop locker), and Coloring Prisms (5782000-5782003)
        if (subPrefix == 301 || subPrefix == 370 || subPrefix == 500 || subPrefix == 501
                || subPrefix == 515 || subPrefix == 555 || subPrefix == 204
                || subPrefix == 264 || subPrefix == 271 || subPrefix == 274
                || itemId == ItemConstants.MYSTICAL_FAMILIAR_CARD
                || itemId == ItemConstants.MYSTICAL_FAMILIAR_CARD_2
                || itemId == ItemConstants.SURPRISE_STYLE_BOX) {
            return true;
        }
        if (BeautyMix.isMixItem(itemId) || ColoringPrism.isColoringPrism(itemId)) {
            return true;
        }
        if (ii == null) {
            return false;
        }
        boolean hasScript = ii.getScript() != null && !ii.getScript().isEmpty();
        if (!hasScript && (!ii.getSpecStats().isEmpty() || !ii.getItemRewardInfos().isEmpty()
                || ii.getCosmeticLook() > 0 || ii.getUseExp() > 0)) {
            return true;
        }
        return ii.getRidingSkillId() > 0 || ii.getIncHonorExp() > 0
                || ii.getSlotExpand() > 0 || ii.getMaplePoint() > 0;
    }

    private static boolean hasItemDataAndName(int itemId) {
        boolean hasItemData = itemId / 1_000_000 == 1
                ? ItemData.getEquipInfoById(itemId) != null
                : ItemData.getItemInfoByID(itemId) != null;
        return hasItemData && StringData.getItemStringById(itemId) != null;
    }

    private static boolean isHandled(int itemId) {
        ItemInfo ii = ItemData.getItemInfoByID(itemId);
        if (usesNativelyWithoutScript(itemId, ii)) {
            return true;
        }
        if (ItemBoxRewards.get(itemId) != null || SetBoxes.get(itemId) != null
                || SlotCoupons.handles(itemId) || EternalSources.handles(itemId)
                || GrowthPotions.isGrowthPotion(itemId) || NodestoneModule.isFixedNodestone(itemId)) {
            return true;
        }
        return resolveScript(itemId, ii) != null;
    }

    @Test
    public void everyShippedItemExistsInGameData() throws IOException {
        GameDataAssume.itemStringsAndSets();
        Set<Integer> ids = uniqueItemIds();
        assertFalse("shine-pass-272.tsv should not be empty", ids.isEmpty());
        List<String> missing = new ArrayList<>();
        for (int itemId : ids) {
            if (!hasItemDataAndName(itemId)) {
                missing.add(itemId + " (" + StringData.getItemStringById(itemId) + ")");
            }
        }
        assertTrue("Missing from ItemData/StringData: " + missing, missing.isEmpty());
    }

    @Test
    public void everyShippedItemHasAWorkingHandlerOrScript() throws IOException {
        Set<Integer> ids = uniqueItemIds();
        List<String> unhandled = new ArrayList<>();
        for (int itemId : ids) {
            if (!isHandled(itemId)) {
                unhandled.add(itemId + " (" + StringData.getItemStringById(itemId) + ")");
            }
        }
        assertTrue("Unhandled Shine Pass reward items (" + unhandled.size() + "): "
                + String.join(", ", unhandled), unhandled.isEmpty());
    }

    @Test
    public void everyNestedBoxAndSetSubItemExistsAndIsHandled() throws IOException {
        GameDataAssume.itemStringsAndSets();
        Set<Integer> allIds = reachableItemIds();
        List<String> missing = new ArrayList<>();
        List<String> unhandled = new ArrayList<>();
        for (int itemId : allIds) {
            if (!hasItemDataAndName(itemId)) {
                missing.add(itemId + " (" + StringData.getItemStringById(itemId) + ")");
                continue;
            }
            if (!isHandled(itemId)) {
                unhandled.add(itemId + " (" + StringData.getItemStringById(itemId) + ")");
            }
        }
        assertTrue("Missing nested Shine Pass sub-items: " + missing, missing.isEmpty());
        assertTrue("Unhandled nested Shine Pass sub-items (" + unhandled.size() + "): "
                + String.join(", ", unhandled), unhandled.isEmpty());
    }

    @Test
    public void everyResolvedScriptParses() throws Exception {
        Set<Integer> ids = reachableItemIds();
        try (PythonInterpreter py = new PythonInterpreter()) {
            for (int itemId : ids) {
                ItemInfo ii = ItemData.getItemInfoByID(itemId);
                Path script = resolveScript(itemId, ii);
                if (script == null) {
                    continue;
                }
                String source = Files.readString(script, StandardCharsets.UTF_8);
                assertFalse(itemId + " has an empty script: " + script, source.isBlank());
                assertNotNull(py.compile(source, script.toString()));
            }
        }
    }

    @Test
    public void leveledSymbolsInBoxesMatchTheirCouponLevels() {
        int[] arcaneLevel10Boxes = {2832136, 2832137, 2832138, 2832139, 2832140, 2832141};
        for (int boxId : arcaneLevel10Boxes) {
            ItemBoxRewards.Box box = ItemBoxRewards.get(boxId);
            assertNotNull("Missing box " + boxId, box);
            assertEquals(10, box.rewards().get(0).stars());
        }
        ItemBoxRewards.Box cernium = ItemBoxRewards.get(2639732);
        assertNotNull(cernium);
        assertEquals(1713000, cernium.rewards().get(0).itemId());
        assertEquals(5, cernium.rewards().get(0).stars());
    }

    @Test
    public void mysticalFamiliarCardOpcodeMatchesV272Client() {
        assertEquals(2071, InHeader.USER_MYSTICAL_FAMILIAR_CARD_USE_REQUEST.getValue());
        assertTrue(NettyClient.FIELD_TEST_IN_ALLOW.contains(InHeader.USER_MYSTICAL_FAMILIAR_CARD_USE_REQUEST.name()));
    }

    private static void runScript(ScriptManagerImpl sm, Char chr, int itemId, String file) {
        try (PythonInterpreter py = new PythonInterpreter()) {
            py.set("sm", sm);
            py.set("chr", chr);
            py.set("parentID", itemId);
            py.execfile(file);
        }
    }

    @Test
    public void expVoucherGrantsScaledExpForMultipleVouchers() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 200);
        when(chr.getJob()).thenReturn((short) 112); // Hero (non-Zero)
        when(sm.getQuantityOfItem(2637353)).thenReturn(5);
        when(sm.sendAskNumber(anyString(), anyInt(), anyInt(), anyInt())).thenReturn(3);

        runScript(sm, chr, 2637353, "scripts/item/consume_2637353.py");

        verify(sm).consumeItem(2637353, 3);
        verify(chr).addExp(7_404_000L * 3);
    }

    @Test
    public void expVoucherRefusesUnder200AndZeroWithoutAct2() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char low = mock(Char.class);
        when(low.getLevel()).thenReturn((short) 199);

        runScript(sm, low, 2637353, "scripts/item/consume_2637353.py");
        verify(low, never()).addExp(anyLong());
        verify(sm).sendSayOkay(contains("Lv. 200"));

        ScriptManagerImpl smZero = mock(ScriptManagerImpl.class);
        Char zero = mock(Char.class);
        QuestManager qm = mock(QuestManager.class);
        when(zero.getLevel()).thenReturn((short) 210);
        when(zero.getJob()).thenReturn((short) 10112);
        when(zero.getQuestManager()).thenReturn(qm);
        when(qm.hasQuestCompleted(40914)).thenReturn(false);

        runScript(smZero, zero, 2637353, "scripts/item/consume_2637353.py");
        verify(zero, never()).addExp(anyLong());
        verify(smZero).sendSayOkay(contains("Story Quest Act 2"));
    }

    @Test
    public void heliaBackgroundAndNinielPetsAndNodestoneAndPassesWork() {
        ScriptManagerImpl smBg = mock(ScriptManagerImpl.class);
        runScript(smBg, mock(Char.class), 2832201, "scripts/item/consume_2832201.py");
        verify(smBg).setQRValue(7295, "1018", false);
        verify(smBg).consumeItem();

        ScriptManagerImpl smPet = mock(ScriptManagerImpl.class);
        when(smPet.getEmptyInventorySlots(InvType.CASH)).thenReturn(3);
        runScript(smPet, mock(Char.class), 2832279, "scripts/item/consume_2832279.py");
        verify(smPet).consumeItem();
        verify(smPet).givePet(5004018);
        verify(smPet).givePet(5004019);
        verify(smPet).givePet(5004020);

        ScriptManagerImpl smNode = mock(ScriptManagerImpl.class);
        when(smNode.getQuantityOfItem(2436078)).thenReturn(15);
        runScript(smNode, mock(Char.class), 2436078, "scripts/item/consume_2436078.py");
        verify(smNode).openMultiNodestones(2436078, 15);

        for (int passId : new int[]{2637915, 2637920}) {
            ScriptManagerImpl smPass = mock(ScriptManagerImpl.class);
            runScript(smPass, mock(Char.class), passId, "scripts/item/consume_" + passId + ".py");
            verify(smPass, never()).consumeItem();
            verify(smPass, never()).consumeItem(anyInt());
            verify(smPass).sendSayOkay(contains("not open"));
        }
    }

    @Test
    public void zeroAbsoLabOrDominatorBoxOnlyOffersDominatorPendant() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char zero = mock(Char.class);
        when(zero.getJob()).thenReturn((short) 10112);
        when(sm.sendNext(anyString())).thenReturn(-1); // inspect menu without opening inventory

        runScript(sm, zero, 2637922, "scripts/item/consume_2637922.py");

        verify(sm).sendNext(contains("#t1122428#"));
        verify(sm).sendNext(contains("15-Star Unique"));
        verify(sm, never()).sendNext(contains("17-Star Unique"));
    }

    @Test
    public void rootAbyssBoxRequiresLevel150() {
        ScriptManagerImpl sm = mock(ScriptManagerImpl.class);
        Char chr = mock(Char.class);
        when(chr.getLevel()).thenReturn((short) 149);
        when(chr.getJob()).thenReturn((short) 112);

        runScript(sm, chr, 2439379, "scripts/item/consume_2439379.py");

        verify(sm).sendSayOkay(contains("Lv. 150"));
        verify(sm, never()).sendAskYesNo(anyString());
    }
}
