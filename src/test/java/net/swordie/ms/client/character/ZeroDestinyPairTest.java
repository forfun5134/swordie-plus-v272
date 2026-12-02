package net.swordie.ms.client.character;

import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.constants.JobConstants.JobEnum;
import net.swordie.ms.loaders.ItemData;
import org.junit.Assert;
import org.junit.Test;
import org.mockito.MockedStatic;
import org.mockito.Mockito;
import org.python.util.PythonInterpreter;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyShort;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** [Destiny Weapon] The Adversary's Weapon (35857) on Zero: the worn Genesis pair becomes the Destiny pair in place. */
public class ZeroDestinyPairTest {

    private static final String SCRIPT = "scripts/quest/q35857e.py";
    private static final int QUEST = 35857;
    private static final int TRACKER = 35858;
    private static final int GENESIS_LAZULI = 1572010;
    private static final int GENESIS_LAPIS = 1562010;
    private static final int DESTINY_LAZULI = 1572011;
    private static final int DESTINY_LAPIS = 1562011;
    private static final int GENESIS_SWORD = 1302355;
    private static final short DESTINY_STARS = 22;
    private static final int LAZULI_SLOT = 11;
    private static final int LAPIS_SLOT = 10;
    private static final int FREE_SLOTS = 5;

    private static Equip equip(int itemId) {
        Equip equip = mock(Equip.class);
        when(equip.getItemId()).thenReturn(itemId);
        return equip;
    }

    private static Char zero(Equip lazuli, Equip lapis, int freeSlots) {
        Char chr = mock(Char.class);
        Inventory equipped = mock(Inventory.class);
        Inventory equipInv = mock(Inventory.class);
        when(chr.getJob()).thenReturn((short) JobEnum.ZERO_4.getJobId());
        when(chr.getEquippedInventory()).thenReturn(equipped);
        when(chr.getEquipInventory()).thenReturn(equipInv);
        when(equipInv.getEmptySlots()).thenReturn(freeSlots);
        when(chr.getEquippedItemByBodyPart(BodyPart.Weapon)).thenReturn(lazuli);
        when(chr.getEquippedItemByBodyPart(BodyPart.Shield)).thenReturn(lapis);
        when(equipped.getItemByItemID(lazuli.getItemId())).thenReturn(lazuli);
        when(equipped.getItemByItemID(lapis.getItemId())).thenReturn(lapis);
        return chr;
    }

    @Test
    public void theGenesisPairTurnsIntoTheDestinyPairWhereItIsWorn() {
        Equip lazuli = equip(GENESIS_LAZULI);
        Equip lapis = equip(GENESIS_LAPIS);
        Equip nextLazuli = equip(DESTINY_LAZULI);
        Equip nextLapis = equip(DESTINY_LAPIS);
        Char chr = zero(lazuli, lapis, FREE_SLOTS);
        try (MockedStatic<ItemData> data = mockStatic(ItemData.class)) {
            data.when(() -> ItemData.getEquipDeepCopy(DESTINY_LAZULI, false)).thenReturn(nextLazuli);
            data.when(() -> ItemData.getEquipDeepCopy(DESTINY_LAPIS, false)).thenReturn(nextLapis);
            Assert.assertTrue(ZeroWeaponModule.replacePair(chr, DESTINY_LAZULI, DESTINY_LAPIS, DESTINY_STARS));
        }
        verify(nextLazuli).copySecondaryStatsFrom(lazuli);
        verify(nextLapis).copySecondaryStatsFrom(lapis);
        verify(nextLazuli).setChuc(DESTINY_STARS);
        verify(nextLapis).setChuc(DESTINY_STARS);
        verify(chr).unequip(lazuli);
        verify(chr).unequip(lapis);
        verify(chr.getEquipInventory()).removeItem(lazuli, true);
        verify(chr.getEquipInventory()).removeItem(lapis, true);
        verify(chr).equip(nextLazuli, LAZULI_SLOT);
        verify(chr).equip(nextLapis, LAPIS_SLOT);
        verify(nextLazuli).updateToChar(chr);
        verify(nextLapis).updateToChar(chr);
    }

    @Test
    public void nothingChangesWithoutRoomOrWithAWrongPair() {
        Char full = zero(equip(GENESIS_LAZULI), equip(GENESIS_LAPIS), 1);
        Char swapped = zero(equip(GENESIS_LAZULI), equip(GENESIS_LAPIS), FREE_SLOTS);
        try (MockedStatic<ItemData> data = mockStatic(ItemData.class)) {
            data.when(() -> ItemData.getEquipDeepCopy(anyInt(), eq(false))).thenAnswer(a -> equip(a.getArgument(0)));
            Assert.assertFalse(ZeroWeaponModule.replacePair(full, DESTINY_LAZULI, DESTINY_LAPIS, DESTINY_STARS));
            Assert.assertFalse(ZeroWeaponModule.replacePair(swapped, DESTINY_LAPIS, DESTINY_LAZULI, DESTINY_STARS));
        }
        for (Char chr : new Char[]{full, swapped}) {
            verify(chr, never()).unequip(any());
            verify(chr, never()).equip(any(), anyInt());
        }
    }

    private static String runScript(Char chr) {
        try (var py = new PythonInterpreter()) {
            py.set("chr", chr);
            py.set("parentID", QUEST);
            py.exec("class Sm:\n"
                    + "    def __init__(self):\n"
                    + "        self.calls = []\n"
                    + "    def questEndDialogue(self, *args):\n"
                    + "        self.calls.append(('questEndDialogue',) + args)\n"
                    + "        return True\n"
                    + "    def hasQuest(self, q): return True\n"
                    + "    def hasQuestCompleted(self, q): return False\n"
                    + "    def __getattr__(self, name):\n"
                    + "        def call(*args):\n"
                    + "            self.calls.append((name,) + args)\n"
                    + "            return 0\n"
                    + "        return call\n"
                    + "sm = Sm()\n");
            py.execfile(SCRIPT);
            return py.eval("str(sm.calls)").toString();
        }
    }

    @Test
    public void zeroCompletesTheQuestWithoutTakingAnythingOff() {
        Char chr = zero(equip(GENESIS_LAZULI), equip(GENESIS_LAPIS), FREE_SLOTS);
        String calls;
        try (MockedStatic<ZeroWeaponModule> module = mockStatic(ZeroWeaponModule.class)) {
            module.when(() -> ZeroWeaponModule.replacePair(any(), anyInt(), anyInt(), anyShort())).thenReturn(true);
            calls = runScript(chr);
            module.verify(() -> ZeroWeaponModule.replacePair(chr, DESTINY_LAZULI, DESTINY_LAPIS, DESTINY_STARS));
        }
        Assert.assertFalse(calls, calls.contains("Take off"));
        Assert.assertTrue(calls, calls.contains("('completeQuestNoCheck', " + TRACKER + ")"));
        Assert.assertTrue(calls, calls.contains("#t" + DESTINY_LAZULI + "#") && calls.contains("#t" + DESTINY_LAPIS + "#"));
    }

    @Test
    public void otherClassesStillHandInTheGenesisWeaponFromTheInventory() {
        Equip sword = equip(GENESIS_SWORD);
        Char chr = mock(Char.class);
        Inventory equipped = mock(Inventory.class);
        when(chr.getJob()).thenReturn((short) JobEnum.HERO.getJobId());
        when(chr.getEquipInventory()).thenReturn(mock(Inventory.class));
        when(chr.getEquippedInventory()).thenReturn(equipped);
        when(equipped.getItemByItemID(GENESIS_SWORD)).thenReturn(sword);
        Assert.assertTrue(runScript(chr).contains("Take off your #bGenesis Weapon#k"));
    }
}
