package net.swordie.ms.handlers.item;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import org.junit.Assert;
import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;

/** The Guardian Angel Ring Set Conversion Scroll turns the ring into the Dawn ring and keeps its potential. */
public class SetConversionScrollTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    @Test
    public void theScrollConvertsTheRingAndIsUsedUp() {
        for (String dat : new String[]{"items.dat", "equips.dat"}) {
            Assume.assumeTrue("no " + dat, Files.isRegularFile(
                    Path.of(ServerConstants.DAT_DIR, dat)));
        }
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        Item.setIdAssigner(mock(IdAssigner.class));
        Equip ring = ItemData.getEquipDeepCopy(1113313, false);
        ring.setOptions(new ArrayList<>(List.of(40041, 30041, 20041)));
        ring.setSpecialGrade(3);
        chr.addItemToInventory(ring);
        Item scroll = ItemData.getItemDeepCopy(2539000);
        chr.addItemToInventory(scroll);

        try {
            Assert.assertTrue(SetConversionScroll.use(chr, scroll));
        } finally {
            Item.setIdAssigner(null);
        }

        Assert.assertNull(chr.getEquipInventory().getItemByItemID(1113313));
        Equip dawn = (Equip) chr.getEquipInventory().getItemByItemID(1113316);
        Assert.assertNotNull(dawn);
        Assert.assertEquals(List.of(40041, 30041, 20041), dawn.getOptions().subList(0, 3));
        Assert.assertEquals(3, dawn.getSpecialGrade());
        Assert.assertNull(chr.getConsumeInventory().getItemByItemID(2539000));
    }
}
