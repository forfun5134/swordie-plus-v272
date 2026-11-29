package net.swordie.ms.client.character.quest;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.reward.QuestItemReward;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.StringData;
import org.junit.Test;
import org.mockito.MockedStatic;

import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

/**
 * When a quest reward is blocked by the one-of-a-kind rule (such as Evan's Hero's Successor medal),
 * describeSpaceNeeded reports that instead of falsely claiming the inventory is full.
 */
public class QuestManagerOneOfAKindMessageTest {

    private static final int HERO_SUCCESSOR = 1142158;
    private static final int FREE_SLOTS = 20;

    private static QuestItemReward reward(int itemId, short quantity) {
        QuestItemReward reward = new QuestItemReward();
        reward.setId(itemId);
        reward.setQuantity(quantity);
        return reward;
    }

    @Test
    public void reportsOneOfAKindBlockInsteadOfFullInventory() {
        Char chr = mock(Char.class);
        Inventory equipInv = mock(Inventory.class);
        when(equipInv.getEmptySlots()).thenReturn(FREE_SLOTS);
        when(chr.getInventoryByType(InvType.EQUIP)).thenReturn(equipInv);
        when(chr.isOneOfAKindBlocked(HERO_SUCCESSOR, 1)).thenReturn(true);

        Item medal = mock(Item.class);
        when(medal.getItemId()).thenReturn(HERO_SUCCESSOR);
        when(medal.getInvType()).thenReturn(InvType.EQUIP);

        QuestItemReward reward = reward(HERO_SUCCESSOR, (short) 1);
        QuestManager qm = new QuestManager(chr);

        try (MockedStatic<ItemData> items = mockStatic(ItemData.class);
             MockedStatic<StringData> strings = mockStatic(StringData.class)) {
            items.when(() -> ItemData.getItemDeepCopy(HERO_SUCCESSOR)).thenReturn(medal);
            strings.when(() -> StringData.getItemStringById(HERO_SUCCESSOR)).thenReturn("Hero's Successor");

            assertEquals("You can't carry more than one Hero's Successor to complete this quest.",
                    qm.describeSpaceNeeded(List.of(reward), "complete this quest"));
        }
    }

    @Test
    public void stillReportsFullInventoryWhenSlotsAreMissing() {
        Char chr = mock(Char.class);
        Inventory equipInv = mock(Inventory.class);
        when(equipInv.getEmptySlots()).thenReturn(0);
        when(chr.getInventoryByType(InvType.EQUIP)).thenReturn(equipInv);
        when(chr.isOneOfAKindBlocked(HERO_SUCCESSOR, 1)).thenReturn(false);

        Item medal = mock(Item.class);
        when(medal.getItemId()).thenReturn(HERO_SUCCESSOR);
        when(medal.getInvType()).thenReturn(InvType.EQUIP);

        QuestItemReward reward = reward(HERO_SUCCESSOR, (short) 1);
        QuestManager qm = new QuestManager(chr);

        try (MockedStatic<ItemData> items = mockStatic(ItemData.class)) {
            items.when(() -> ItemData.getItemDeepCopy(HERO_SUCCESSOR)).thenReturn(medal);

            assertEquals("Your inventory is full: you need 1 free Equip slot(s) (you have 0) to complete this quest.",
                    qm.describeSpaceNeeded(List.of(reward), "complete this quest"));
        }
    }
}
