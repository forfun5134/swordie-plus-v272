package net.swordie.ms.loaders;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.mockutil.GameDataAssume;
import org.junit.Test;

import java.util.List;

import static org.junit.Assert.*;

public class SetItemMembersTest {

    private static final int BRILLIANT_BOSS_SET = 1055;
    private static final int BRILLIANT_ARCHANGEL_SET = 1145;
    private static final int SANGUINARY_SPIRIT = 1022397;

    private static WzProperty<?> dir(String name, WzProperty<?>... children) {
        WzProperty<?> dir = new WzProperty<>(name, null, WzProperty.Type.SUB_PROPERTY, true);
        for (var child : children) {
            dir.addChild(child);
        }
        return dir;
    }

    private static WzProperty<?> id(String name, int value) {
        return new WzProperty<>(name, value, WzProperty.Type.COMPRESSED_INTEGER);
    }

    private static WzProperty<?> text(String name, String value) {
        return new WzProperty<>(name, value, WzProperty.Type.STRING);
    }

    @Test
    public void everyIdOfAPartCountsNotOnlyTheFirst() {
        var itemIds = dir("ItemID",
                dir("1", id("1", 1007172), text("typeName", "(Hat)")),
                dir("2", id("1", 1054729), id("2", 1054730), text("typeName", "(Outfit)"),
                        text("representName", "Brilliant Archangel Set Outfit")),
                id("3", 1074365));
        assertEquals(List.of(1007172, 1054729, 1054730, 1074365), EtcData.setMemberIds(itemIds));
    }

    @Test
    public void noItemIdNodeGivesNoMembers() {
        assertTrue(EtcData.setMemberIds(null).isEmpty());
    }

    @Test
    public void v272SetItemInfoReadsGroupedPartsAndTheBrilliantBossSet() {
        GameDataAssume.wz();
        WzObject<?, ?> sets = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild("SetItemInfo.img");
        var archangel = EtcData.setMemberIds(sets.getChild(String.valueOf(BRILLIANT_ARCHANGEL_SET)).getChild("ItemID"));
        assertEquals(List.of(1007172, 1054729, 1054730, 1074365, 1104050, 1703901), archangel);
        var brilliant = EtcData.setMemberIds(sets.getChild(String.valueOf(BRILLIANT_BOSS_SET)).getChild("ItemID"));
        assertEquals(List.of(1113341, 1122447, 1143471, 1113360, 1012911), brilliant);
        assertFalse(brilliant.contains(SANGUINARY_SPIRIT));
    }
}
