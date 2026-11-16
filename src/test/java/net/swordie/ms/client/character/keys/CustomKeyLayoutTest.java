package net.swordie.ms.client.character.keys;

import net.swordie.ms.connection.packet.Login;
import org.junit.Assert;
import org.junit.Test;

import java.util.List;
import java.util.Map;

import static net.swordie.ms.connection.packet.PacketBytes.assertBytes;

/** The Custom key layout at character creation (docs/key-presets.md). */
public class CustomKeyLayoutTest {

    @Test
    public void valuesGetTheClientsTypes() {
        Assert.assertEquals(FuncKeyRules.TYPE_MENU, FuncKeyRules.customLayoutTypeOf(0));     // Equipment menu
        Assert.assertEquals(FuncKeyRules.TYPE_MENU, FuncKeyRules.customLayoutTypeOf(46));
        Assert.assertEquals(FuncKeyRules.TYPE_ACTION, FuncKeyRules.customLayoutTypeOf(52));    // an action
        Assert.assertEquals(FuncKeyRules.TYPE_EMOTION, FuncKeyRules.customLayoutTypeOf(100));   // an emotion
        Assert.assertEquals(FuncKeyRules.TYPE_NONE, FuncKeyRules.customLayoutTypeOf(24));
        Assert.assertEquals(FuncKeyRules.TYPE_NONE, FuncKeyRules.customLayoutTypeOf(200));
        Assert.assertEquals(FuncKeyRules.TYPE_NONE, FuncKeyRules.customLayoutTypeOf(1001));
    }

    @Test
    public void recordsBecomeAKeyMap() {
        FuncKeyMap fkm = CustomKeyRecords.toFuncKeyMap(Map.of(532, "1=46;2=52;", 533, "43=100;44=24;"));
        Assert.assertEquals(3, fkm.getKeymap().size());
        Assert.assertEquals(4, fkm.getMappingAt(1).getType());
        Assert.assertEquals(46, fkm.getMappingAt(1).getVal());
        Assert.assertEquals(5, fkm.getMappingAt(2).getType());
        Assert.assertEquals(6, fkm.getMappingAt(43).getType());
        Assert.assertNull(fkm.getMappingAt(44));
    }

    @Test
    public void quickslotRecordOverridesTheDefaults() {
        List<Integer> keys = CustomKeyRecords.quickslots(Map.of(CustomKeyRecords.QUICKSLOT_RECORD, "0=29;31=2;"),
                List.of(42, 82, 71));
        Assert.assertEquals(List.of(29, 82, 71), keys);
    }

    @Test
    public void loginPacketCarriesTheRecords() {
        // CUSTOM_KEY_SETTING (24): records 532-535, then 537, each a string
        assertBytes("1800 0500 313D34363B 0000 0000 0000 0500 303D32393B",
                Login.customKeySetting(Map.of(532, "1=46;", CustomKeyRecords.QUICKSLOT_RECORD, "0=29;")));
    }
}
