package net.swordie.ms.handlers.user;

import net.swordie.ms.client.Account;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.QuestStatus;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.GameDataAssume;
import net.swordie.ms.mockutil.MockUtil;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.util.FileTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.spy;

/**
 * Damage Skin Storage (#bug-reports): the Basic skin can be stored; an MVP skin in the separate slot can't (the client
 * refuses Save then too), and putting a stored skin on takes it off, so the window shows the skin in use and doesn't
 * answer "already applied" for a skin that isn't showing.
 */
public class DamageSkinStorageTest {

    @Rule
    public final StandInDatabase database = new StandInDatabase();

    private static final byte REG = 0, REMOVE = 1, ACTIVE = 2;
    private static final int BASIC_ITEM = 2431965;
    private static final int MVP_SKIN_ITEM = 3130004; // MVP Basic Damage Skin (Unit), the separate slot's
    private static final int MVP_SKIN = 9001; // any id: the test gives the item its skin
    private static final int OTHER_SKIN = 5;
    private static final int OTHER_ITEM = 2431966;

    private ItemInfo previousBasic, previousUnit;
    private Char chr;

    private static ItemInfo skinItem(int itemId, int skinId) {
        ItemInfo ii = new ItemInfo();
        ii.setItemId(itemId);
        ii.setInvType(InvType.CONSUME);
        ii.setDamageSkinId(skinId);
        return ii;
    }

    @Before
    public void setUp() {
        GameDataAssume.wz(); // the skin record's quest data
        previousBasic = ItemData.getItems().put(BASIC_ITEM, skinItem(BASIC_ITEM, 0));
        previousUnit = ItemData.getItems().put(MVP_SKIN_ITEM, skinItem(MVP_SKIN_ITEM, MVP_SKIN));
        chr = spy(MockUtil.createChar());
        doNothing().when(chr).write(any(OutPacket.class));
        chr.setQuestManager(new QuestManager(chr));
        chr.setAccount(new Account(8403, 0));
        chr.getQuestManager().addQuest(new Quest(QuestConstants.DAMAGE_SKIN, QuestStatus.Started));
    }

    @After
    public void tearDown() {
        restore(BASIC_ITEM, previousBasic);
        restore(MVP_SKIN_ITEM, previousUnit);
    }

    private static void restore(int itemId, ItemInfo previous) {
        if (previous == null) {
            ItemData.getItems().remove(itemId);
        } else {
            ItemData.getItems().put(itemId, previous);
        }
    }

    private void request(byte type, int index, int skinId) {
        ByteBuffer b = ByteBuffer.allocate(type == REG ? 1 : 5).order(ByteOrder.LITTLE_ENDIAN);
        b.put(type);
        if (type != REG) {
            b.putShort((short) index);
            b.putShort((short) skinId);
        }
        SkillHandler.handleUserDamageSkinSaveRequest(chr, new InPacket(b.array()));
    }

    private List<Integer> storedSkins() {
        return CharEncoder.savedDamageSkins(chr).stream().map(DamageSkinSaveData::getDamageSkinID)
                .collect(Collectors.toList());
    }

    private int indexOf(int skinId) {
        return storedSkins().indexOf(skinId);
    }

    @Test
    public void theHiddenBasicSkinIsNotListedUntilStored() {
        assertTrue(chr.getSavedDamageSkins().stream().anyMatch(DamageSkinSaveData::isHiddenDefault));
        assertEquals(List.of(), storedSkins());
    }

    @Test
    public void theBasicSkinInUseCanBeStoredOnceAndRemovedAgain() {
        chr.setDamageSkin(new DamageSkinSaveData(0, BASIC_ITEM, false, "Basic Damage Skin"));
        request(REG, 0, 0);
        assertEquals(List.of(0), storedSkins());
        request(REG, 0, 0); // already stored
        assertEquals(List.of(0), storedSkins());

        request(REMOVE, indexOf(0), 0);
        assertEquals(List.of(), storedSkins());
        // it can still be put back on (the client sends skin 0 for it)
        assertTrue(chr.getSavedDamageSkins().stream().anyMatch(DamageSkinSaveData::isHiddenDefault));
    }

    @Test
    public void anMvpSkinInTheSeparateSlotIsNotStored() {
        chr.setDamageSkin(new DamageSkinSaveData(OTHER_SKIN, OTHER_ITEM, false, "other"));
        chr.setUnitDamageSkin(MVP_SKIN_ITEM, FileTime.currentTime());

        request(REG, 0, 0);

        assertEquals(List.of(), storedSkins());
    }

    @Test
    public void puttingAStoredSkinOnTakesTheMvpSkinOff() {
        chr.saveDamageSkin(new DamageSkinSaveData(OTHER_SKIN, OTHER_ITEM, false, "other"));
        chr.setDamageSkin(new DamageSkinSaveData(OTHER_SKIN, OTHER_ITEM, false, "other"));
        chr.setUnitDamageSkin(MVP_SKIN_ITEM, FileTime.currentTime());
        assertEquals(MVP_SKIN, chr.getActiveDamageSkin().getDamageSkinID());

        // the regular skin underneath is this one, but the MVP skin is what shows: not "already applied"
        request(ACTIVE, indexOf(OTHER_SKIN), OTHER_SKIN);

        assertNull(chr.getUnitDamageSkin());
        assertEquals(OTHER_SKIN, chr.getActiveDamageSkin().getDamageSkinID());
    }
}
