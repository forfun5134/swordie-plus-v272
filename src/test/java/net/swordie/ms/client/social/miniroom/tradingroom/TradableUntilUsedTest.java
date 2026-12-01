package net.swordie.ms.client.social.miniroom.tradingroom;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.EquipAttribute;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.util.HashMap;
import java.util.Map;

/**
 * Style box rewards are Tradeable until Used: the flag survives a trade and binds on equip. Other equips lose their
 * one Scissors of Karma trade as before.
 */
public class TradableUntilUsedTest {

    private static final int HAIRCLIP = 1007238;
    private static final int SWORD = 1302000;

    private final Map<Integer, EquipItemInfo> previous = new HashMap<>();

    @Before
    public void templates() {
        for (int id : new int[]{HAIRCLIP, SWORD}) {
            EquipItemInfo template = new EquipItemInfo();
            template.setItemId(id);
            previous.put(id, ItemData.getEquips().put(id, template));
        }
    }

    @After
    public void restore() {
        previous.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Equip equip(int itemId, boolean cash) {
        Equip equip = new Equip();
        equip.setItemId(itemId);
        equip.setCash(cash);
        return equip;
    }

    @Test
    public void aStyleBoxRewardComesTradableUntilUsed() {
        Equip reward = equip(HAIRCLIP, true);
        reward.makeTradableUntilUsed();

        Assert.assertTrue(reward.hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertTrue(reward.isTradableUntilUsed());
        Assert.assertTrue(reward.isTradable());
    }

    @Test
    public void itStaysTradableUntilUsedThroughTrades() {
        Equip reward = equip(HAIRCLIP, true);
        reward.makeTradableUntilUsed();

        TradingRoom.spendTrade(reward);
        TradingRoom.spendTrade(reward);

        Assert.assertTrue(reward.hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertTrue(reward.isTradable());
    }

    @Test
    public void wearingItBindsIt() {
        Equip reward = equip(HAIRCLIP, true);
        reward.makeTradableUntilUsed();
        TradingRoom.spendTrade(reward);

        reward.bindOnEquip();

        Assert.assertFalse(reward.hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertTrue(reward.hasAttribute(EquipAttribute.Untradable));
        Assert.assertFalse(reward.isTradable());
        reward.makeTradableUntilUsed();
        Assert.assertFalse("a worn reward stays bound", reward.isTradable());
    }

    @Test
    public void aRewardThatBindsOnEquipIsBoundWhenWorn() {
        Equip reward = equip(HAIRCLIP, true);
        reward.setEquipTradeBlock(true);
        reward.makeTradableUntilUsed();

        reward.bindOnEquip();

        Assert.assertTrue(reward.isTradeBlock());
        Assert.assertFalse(reward.isEquipTradeBlock());
        Assert.assertFalse(reward.hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertFalse(reward.isTradable());
    }

    @Test
    public void anEquipThatBindsOnEquipIsBoundWhenWorn() {
        Equip sword = equip(SWORD, false);
        sword.setEquipTradeBlock(true);

        sword.bindOnEquip();

        Assert.assertTrue(sword.isTradeBlock());
        Assert.assertFalse(sword.isEquipTradeBlock());
        Assert.assertTrue(sword.hasAttribute(EquipAttribute.Untradable));
        Assert.assertNotNull(sword.getEquippedDate());
        Assert.assertFalse(sword.isTradable());
    }

    @Test
    public void aKarmaScissoredEquipLosesItsTradeAndKeepsItsOtherFlags() {
        Equip sword = equip(SWORD, false);
        sword.setTradeBlock(true);
        sword.addAttribute(EquipAttribute.UntradableAfterTransaction);
        sword.addAttribute(EquipAttribute.ProtectionScroll);
        sword.addAttribute(EquipAttribute.Crafted);
        short before = sword.getAttribute();

        TradingRoom.spendTrade(sword);

        Assert.assertEquals(before & ~EquipAttribute.UntradableAfterTransaction.getVal(), sword.getAttribute());
        Assert.assertFalse(sword.isTradable());
    }

    @Test
    public void aPlatinumScissoredCashEquipKeepsOneTradeOnly() {
        Equip blocked = equip(HAIRCLIP, true);
        blocked.setTradeBlock(true);
        blocked.addAttribute(EquipAttribute.UntradableAfterTransaction);
        Equip untradable = equip(HAIRCLIP, true);
        untradable.addAttribute(EquipAttribute.Untradable);
        untradable.addAttribute(EquipAttribute.UntradableAfterTransaction);

        TradingRoom.spendTrade(blocked);
        TradingRoom.spendTrade(untradable);

        Assert.assertFalse(blocked.isTradable());
        Assert.assertFalse(untradable.isTradable());
    }

    @Test
    public void onlyUnboundCashEquipsBecomeTradableUntilUsed() {
        Equip sword = equip(SWORD, false);
        sword.makeTradableUntilUsed();
        Equip blocked = equip(HAIRCLIP, true);
        blocked.setTradeBlock(true);
        blocked.makeTradableUntilUsed();

        Assert.assertFalse(sword.hasAttribute(EquipAttribute.UntradableAfterTransaction));
        Assert.assertFalse(blocked.hasAttribute(EquipAttribute.UntradableAfterTransaction));
    }
}
