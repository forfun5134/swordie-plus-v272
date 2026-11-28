package net.swordie.ms.client.character;

import net.swordie.ms.mockutil.SkillOffsets;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.connection.db.IdAssigner;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.ItemInfo;
import net.swordie.ms.mockutil.StandInDatabase;
import net.swordie.ms.mockutil.WorldTestUtil;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.world.WorldType;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.lang.reflect.Field;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.mockito.Mockito.mock;

public class TitleStatsTest {
    private static final int STRONG_TITLE = 3700376;
    private static final int WEAK_TITLE = 3700514;
    private static final int STRONG_SKILL = 80009001;
    private static final int WEAK_SKILL = 80009002;

    @Rule public StandInDatabase db = new StandInDatabase();
    private Field offsets;
    private Object savedOffsets;

    @Before
    public void assignIds() {
        Item.setIdAssigner(mock(IdAssigner.class));
    }

    @Before
    @SuppressWarnings("unchecked")
    public void fixture() throws Exception {
        offsets = SkillData.class.getDeclaredField("skillOffsets");
        offsets.setAccessible(true);
        savedOffsets = SkillOffsets.real();
        Map<Integer, Integer> testOffsets = new HashMap<>();
        if (savedOffsets != null) {
            testOffsets.putAll((Map<Integer, Integer>) savedOffsets);
        }
        defineSkill(STRONG_SKILL, "20", testOffsets);
        defineSkill(WEAK_SKILL, "5", testOffsets);
        offsets.set(null, testOffsets);
        defineTitle(STRONG_TITLE, STRONG_SKILL);
        defineTitle(WEAK_TITLE, WEAK_SKILL);
    }

    private static void defineSkill(int id, String pad, Map<Integer, Integer> testOffsets) {
        SkillInfo si = new SkillInfo();
        si.setSkillId(id);
        si.setRootId(id / 10000);
        si.setMaxLevel(1);
        si.setPsd(true);
        si.getSkillStatInfo().put(SkillStat.padX, pad);
        SkillData.getSkillInfos().put(id, si);
        testOffsets.put(id, 0);
    }

    private static void defineTitle(int id, int skill) {
        ItemInfo info = new ItemInfo();
        info.setItemId(id);
        info.setInvType(InvType.INSTALL);
        info.setNickSkill(skill);
        ItemData.getItems().put(id, info);
    }

    @After
    public void clearIds() {
        Item.setIdAssigner(null);
    }

    @After
    public void restore() throws Exception {
        offsets.set(null, savedOffsets);
        SkillData.getSkillInfos().remove(STRONG_SKILL);
        SkillData.getSkillInfos().remove(WEAK_SKILL);
        ItemData.getItems().remove(STRONG_TITLE);
        ItemData.getItems().remove(WEAK_TITLE);
    }

    private static Char player() {
        Char chr = WorldTestUtil.player(WorldType.Normal);
        chr.setSkills(Set.of());
        chr.setInstallInventory(new Inventory(InvType.INSTALL, 128));
        for (int title : new int[]{STRONG_TITLE, WEAK_TITLE}) {
            Item item = new Item(title, 1, -1, new FileTime(0x62A4060001DDB5A9L, true), InvType.INSTALL, false, Item.Type.ITEM);
            item.setQuantity(1);
            chr.getInstallInventory().addItem(item);
        }
        return chr;
    }

    private static long attack(Char chr) {
        return chr.getBaseStats().getOrDefault(BaseStat.pad, 0L);
    }

    @Test
    public void wornTitleAddsItsStatsAndSwitchingOrRemovingTakesThemOff() {
        Char chr = player();
        chr.initBaseStats();
        assertEquals(0, attack(chr));
        chr.wearTitle(STRONG_TITLE);
        assertEquals(20, attack(chr));
        chr.wearTitle(WEAK_TITLE);
        assertEquals(5, attack(chr));
        chr.wearTitle(0);
        assertEquals(0, attack(chr));
    }

    @Test
    public void titleStillCountsAfterAFreshRebuild() {
        Char chr = player();
        chr.setNickItem(STRONG_TITLE);
        chr.initBaseStats();
        assertEquals(20, attack(chr));
    }
}
