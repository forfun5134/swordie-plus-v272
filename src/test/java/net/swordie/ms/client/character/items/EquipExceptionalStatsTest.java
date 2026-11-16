package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.PacketBytes;
import net.swordie.ms.enums.EquipBaseStat;
import org.junit.Assert;
import org.junit.Test;

/**
 * The equip packet's stat totals leave out the exceptional enhancement part: the client adds that block on top of
 * the totals, so sending it in both counted hammer stats twice (docs/equip-max-hp.md: Max HP too high in the stat
 * window). The server's own totals still include it.
 */
public class EquipExceptionalStatsTest {

    // a hammered Commanding Force Earring's Max HP (WZ info/incMHP 500) and one stage's +1000
    private static final int BASE_HP = 500;
    private static final int HAMMER_HP = 1000;

    private static Equip hammered() {
        Equip equip = new Equip() {
            @Override
            public int getExceptionalStat(EquipBaseStat stat) {
                return stat == EquipBaseStat.iMaxHP ? HAMMER_HP : 0;
            }
        };
        equip.setType(Item.Type.EQUIP);
        equip.setItemId(1032316);
        equip.setiMaxHp((short) BASE_HP);
        return equip;
    }

    @Test
    public void theServerCountsTheHammerOnce() {
        Equip equip = hammered();
        Assert.assertEquals(BASE_HP + HAMMER_HP, equip.getTotalStat(EquipBaseStat.iMaxHP));
        Assert.assertEquals(BASE_HP, equip.getTotalStatWithoutExceptional(EquipBaseStat.iMaxHP));
    }

    @Test
    public void thePacketTotalsLeaveTheHammerOut() {
        OutPacket out = new OutPacket();
        hammered().encode(out);
        // the stat totals carry 500 (F4 01), the exceptional block 1000 (E8 03); 1500 (DC 05) appears nowhere
        String hex = PacketBytes.hex(out);
        Assert.assertTrue(hex, hex.contains("F4 01"));
        Assert.assertTrue(hex, hex.contains("E8 03"));
        Assert.assertFalse(hex, hex.contains("DC 05"));
    }
}
