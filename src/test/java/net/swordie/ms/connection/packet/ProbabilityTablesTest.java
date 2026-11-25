package net.swordie.ms.connection.packet;

import net.swordie.ms.client.character.items.Equip;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureOverrides;
import net.swordie.ms.constants.FeatureValues;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.containerclasses.EquipItemInfo;
import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PROBABILITY_TABLES (Out 298) as GMS sends it, read in the client's order (0x1460b7830, each table 0x14090c250), and
 * our Star Force odds against GMS's hyperEnchant tables: success % and destroyed % of a failure per star.
 */
public class ProbabilityTablesTest {
    private static final int NORMAL_ITEM = 1999990;
    private static final int SUPERIOR_ITEM = 1999991;
    private static final int PER_MILLE = 10;
    private static final List<String> NAMES = List.of("abilitySet_skillProp", "dropArmorOptionWeight",
            "dropWeaponOptionWeight", "hyperEnchant_additionOption", "hyperEnchant_normal", "hyperEnchant_normal_2",
            "hyperEnchant_normal_3", "hyperEnchant_normal_4", "hyperEnchant_superior", "hyperUpgradeUnitTest", "level",
            "optionVarProb", "skill_levelProp");
    private record Table(int columns, int rows, List<int[]> first, List<int[]> second, int[] totals) {
    }

    private final Map<Integer, EquipItemInfo> saved = new LinkedHashMap<>();

    @Before
    public void seedItems() {
        for (int id : new int[]{NORMAL_ITEM, SUPERIOR_ITEM}) {
            saved.put(id, ItemData.getEquips().get(id));
            EquipItemInfo info = new EquipItemInfo();
            info.setItemId(id);
            info.setSuperiorEqp(id == SUPERIOR_ITEM);
            ItemData.getEquips().put(id, info);
        }
    }

    @After
    public void restoreItems() {
        saved.forEach((id, info) -> {
            if (info == null) {
                ItemData.getEquips().remove(id);
            } else {
                ItemData.getEquips().put(id, info);
            }
        });
    }

    private static Map<String, Table> tables() {
        List<OutPacket> packets = GmsLoginTables.packets(LoginContextPackets.Slot.BEFORE_DAILY_GIFT_INIT);
        Assert.assertEquals(1, packets.size());
        ByteBuffer in = ByteBuffer.wrap(packets.get(0).getData()).order(ByteOrder.LITTLE_ENDIAN);
        Assert.assertEquals(298, in.getShort());
        Map<String, Table> tables = new LinkedHashMap<>();
        for (int n = in.getInt(); n > 0; n--) {
            byte[] name = new byte[in.getShort()];
            in.get(name);
            int columns = in.getInt();
            int rows = in.getInt();
            List<int[]> first = rows(in);
            List<int[]> second = rows(in);
            tables.put(new String(name, StandardCharsets.US_ASCII), new Table(columns, rows, first, second, ints(in)));
        }
        Assert.assertEquals("the client reads every byte", 0, in.remaining());
        return tables;
    }

    private static List<int[]> rows(ByteBuffer in) {
        List<int[]> rows = new ArrayList<>();
        for (int n = in.getInt(); n > 0; n--) {
            rows.add(ints(in));
        }
        return rows;
    }

    private static int[] ints(ByteBuffer in) {
        int[] values = new int[in.getInt()];
        for (int i = 0; i < values.length; i++) {
            values[i] = in.getInt();
        }
        return values;
    }

    private static int[] ours(int item, int star, int mode, FeatureValues settings) {
        Equip equip = new Equip();
        equip.setItemId(item);
        equip.setChuc((short) star, false);
        return GameConstants.starForceChances(equip, mode, false, false, settings);
    }

    @Test
    public void theClientReadsThirteenTables() {
        Map<String, Table> tables = tables();
        Assert.assertEquals(NAMES, List.copyOf(tables.keySet()));
        Table normal = tables.get("hyperEnchant_normal");
        Assert.assertEquals(3, normal.columns());
        Assert.assertEquals(30, normal.rows());
    }

    @Test
    public void theDecoderOfTheServerReadsTheSameTables() {
        Map<String, Table> tables = tables();
        for (var e : GmsLoginTables.probabilityTables().entrySet()) {
            Assert.assertEquals(e.getKey(), tables.get(e.getKey()).rows(), e.getValue().rows());
            Assert.assertEquals(e.getKey(), tables.get(e.getKey()).second().size(), e.getValue().second().size());
        }
        Assert.assertEquals(tables.keySet(), GmsLoginTables.probabilityTables().keySet());
    }

    @Test
    public void starForceOddsAreGmsOrDifferOnlyByRounding() {
        FeatureValues settings = new FeatureValues(FeatureOverrides.worldScope(ServerFeatures.defaults()));
        Map<String, Table> tables = tables();
        String[] modes = {"hyperEnchant_normal", "hyperEnchant_normal_2", "hyperEnchant_normal_3",
                "hyperEnchant_normal_4"};
        for (int mode = 0; mode < modes.length; mode++) {
            List<int[]> gms = tables.get(modes[mode]).first();
            for (int star = 0; star < gms.size(); star++) {
                if (mode > 0 && (star < 15 || star > 21)) {
                    continue;
                }
                compare("normal" + (mode == 0 ? "" : " mode " + mode), star, gms.get(star),
                        ours(NORMAL_ITEM, star, mode, settings));
            }
        }
        List<int[]> superior = tables.get("hyperEnchant_superior").first();
        for (int star = 0; star < superior.size(); star++) {
            compare("superior", star, superior.get(star), ours(SUPERIOR_ITEM, star, 0, settings));
        }
    }

    private static void compare(String table, int star, int[] gms, int[] ours) {
        Assert.assertEquals(table + " " + star + " success", gms[0] * PER_MILLE, ours[0]);
        Assert.assertEquals(table + " " + star + " destroy", gms[1] * PER_MILLE, ours[1]);
    }
}
