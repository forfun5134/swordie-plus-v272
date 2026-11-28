package net.swordie.ms.client.character;

import net.swordie.ms.client.Account;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.enums.QuestStatus;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/**
 * The Basic Damage Skin item puts the Basic skin on and stores it the first time (#bug-reports: it couldn't be stored);
 * using it again just puts it back on, never "already stored", and storage keeps one Basic.
 */
public class BasicDamageSkinItemTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    // Item.wz Consume/0243.img/02431965: Basic Damage Skin, damageSkinID 0
    private static final int BASIC_DAMAGE_SKIN_ITEM = 2431965;

    private ItemInfo previous;

    @Before
    public void setUp() {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(BASIC_DAMAGE_SKIN_ITEM);
        ii.setInvType(InvType.CONSUME);
        ii.setDamageSkinId(0);
        previous = ItemData.getItems().put(BASIC_DAMAGE_SKIN_ITEM, ii);
    }

    @After
    public void tearDown() {
        if (previous == null) {
            ItemData.getItems().remove(BASIC_DAMAGE_SKIN_ITEM);
        } else {
            ItemData.getItems().put(BASIC_DAMAGE_SKIN_ITEM, previous);
        }
    }

    @Test
    public void theBasicSkinItemAlwaysApplies() {
        GameDataAssume.wz(); // the skin record's quest data
        Char chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.getInventories().forEach(inv -> inv.setChr(chr));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8401, 0));
        chr.getQuestManager().addQuest(new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started));
        int listed = CharEncoder.savedDamageSkins(chr).size();

        Assert.assertTrue(chr.addDamageSkin(BASIC_DAMAGE_SKIN_ITEM));
        Assert.assertTrue(chr.addDamageSkin(BASIC_DAMAGE_SKIN_ITEM));

        Assert.assertEquals(0, chr.getDamageSkin().getDamageSkinID());
        Assert.assertEquals(listed + 1, CharEncoder.savedDamageSkins(chr).size());
        Assert.assertEquals(1, CharEncoder.savedDamageSkins(chr).stream().filter(d -> d.getDamageSkinID() == 0).count());
    }
}
