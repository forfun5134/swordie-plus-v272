package net.swordie.ms.handlers.item;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.items.MemorialCubeInfo;
import net.swordie.ms.connection.InPacket;
import org.junit.Assert;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** The cube before/after window's choice, from the inventory and from the Enhance window. */
public class CubePickTest {

    // an equip's 7 option slots: 3 potential lines, 3 bonus lines, the fusion anvil
    private static final List<Integer> BEFORE = List.of(20041, 20041, 20041, 0, 0, 0, 0);
    private static final List<Integer> AFTER_0 = List.of(40041, 20041, 20041, 0, 0, 0, 0);
    private static final List<Integer> AFTER_1 = List.of(40041, 40041, 20041, 0, 0, 0, 0);

    @Test
    public void afterCardIsKept() {
        Equip equip = equip(BEFORE);
        Char chr = charWith(equip);
        Assert.assertTrue(ItemUpgradeHandler.applyMemorialCubePick(chr, 1));
        Assert.assertEquals(AFTER_1, equip.getOptions());
        verify(chr).setMemorialCubeInfo(null);
    }

    @Test
    public void beforeIsKept() {
        Equip equip = equip(BEFORE);
        Char chr = charWith(equip);
        Assert.assertTrue(ItemUpgradeHandler.applyMemorialCubePick(chr, -1));
        Assert.assertEquals(BEFORE, equip.getOptions());
    }

    @Test
    public void noWaitingResult() {
        Char chr = mock(Char.class);
        Assert.assertFalse(ItemUpgradeHandler.applyMemorialCubePick(chr, 0));
    }

    @Test
    public void enhanceWindowPickIsTheCubeCallsSubCallOne() {
        Equip equip = equip(BEFORE);
        Char chr = charWith(equip);
        Client c = mock(Client.class);
        when(c.getChr()).thenReturn(chr);
        // Glowing Cube family method, sub-call 1, mask 1, pick 0; then B, reply header 555, call id 7
        ItemHandler.handlePotentialRpcRequest(c, new InPacket(bytes(
                "FE AF E5 FB 01 00 01 00 00 00 00 00 2B 02 07 00 00 00")));
        Assert.assertEquals(AFTER_0, equip.getOptions());
    }

    private static Equip equip(List<Integer> options) {
        Equip equip = spy(new Equip());
        equip.setOptions(new ArrayList<>(options));
        doNothing().when(equip).updateToChar(any());
        return equip;
    }

    private static Char charWith(Equip equip) {
        Equip after0 = new Equip();
        after0.setOptions(new ArrayList<>(AFTER_0));
        Equip after1 = new Equip();
        after1.setOptions(new ArrayList<>(AFTER_1));
        MemorialCubeInfo mci = new MemorialCubeInfo(equip, 5062009, List.of(after0, after1), (short) 1);
        Inventory equipped = mock(Inventory.class);
        when(equipped.getItems()).thenReturn(new ArrayList<>(List.<Item>of(equip)));
        Inventory equipTab = mock(Inventory.class);
        when(equipTab.getItems()).thenReturn(new ArrayList<>());
        Char chr = mock(Char.class);
        when(chr.getMemorialCubeInfo()).thenReturn(mci);
        when(chr.getEquippedInventory()).thenReturn(equipped);
        when(chr.getEquipInventory()).thenReturn(equipTab);
        return chr;
    }

    private static byte[] bytes(String hex) {
        String[] parts = hex.trim().split("\\s+");
        byte[] b = new byte[parts.length];
        for (int i = 0; i < parts.length; i++) {
            b[i] = (byte) Integer.parseInt(parts[i], 16);
        }
        return b;
    }
}
