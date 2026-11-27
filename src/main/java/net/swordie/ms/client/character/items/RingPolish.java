package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntPredicate;
import java.util.function.Supplier;

/**
 * Polish Special Skill Ring (Enhance window). The client offers only the rings and grindstones of the rows the server
 * sent at login: GMS v272's 90 rows, resources/data/ring-polish-272.tsv, then ours: the same rows again for each
 * untradable grindstone twin (the untradable-stones tsv next to it). A polish uses up the row's
 * grindstones and mesos and has the row's chance to raise the ring to the target level; a failed one leaves the ring as it was.
 */
public final class RingPolish {
    public static final int SUCCESS = 0;
    public static final int FAILED = 1;
    public static final int ERR_INVALID = 3;
    public static final int ERR_UNTRADABLE_ONLY = 5;
    public static final int ERR_LEVEL = 9;
    public static final int ERR_NOT_ELIGIBLE = 10;
    public static final int ERR_MESOS = 11;
    public static final int ERR_STONES = 12;
    private static final int TABLE = 15;
    private static final int TABLE_LOGIN = 1;

    private static final Supplier<List<Row>> GMS_ROWS = DataTable.cached("ring-polish-272", RingPolish::rows);
    private static final Supplier<List<Row>> ROWS = DataTable.cached("ring-polish-272-untradable-stones",
            RingPolish::withTwins);
    private static final Supplier<DataTable> TWINS = DataTable.cached("ring-polish-272-untradable-stones", t -> t);

    private RingPolish() {
    }

    /** A recipe as the client reads and sends it (0x140365e50 / 0x140365dd0). */
    public record Row(int stone, int count, int rate, long mesos, int altCost, int ring, int level, int target) {
        void encode(OutPacket out) {
            out.encodeInt(stone);
            out.encodeInt(count);
            out.encodeInt(rate);
            out.encodeLong(mesos);
            out.encodeInt(altCost);
            out.encodeInt(ring);
            out.encodeInt(level);
            out.encodeInt(target);
        }
    }

    private static List<Row> rows(DataTable t) {
        List<Row> list = new ArrayList<>();
        for (var r : t.rows()) {
            list.add(new Row(r.i("stone"), r.i("count"), r.i("rate"), r.l("mesos"), r.i("alt_cost"), r.i("ring"),
                    r.i("level"), r.i("target")));
        }
        return List.copyOf(list);
    }

    /** GMS's rows, then a copy of each twinned stone's rows with the untradable twin as the stone. */
    private static List<Row> withTwins(DataTable twins) {
        List<Row> list = new ArrayList<>(GMS_ROWS.get());
        for (var t : twins.rows()) {
            int stone = t.i("stone");
            int twin = t.i("twin");
            for (Row r : GMS_ROWS.get()) {
                if (r.stone() == stone) {
                    list.add(new Row(twin, r.count(), r.rate(), r.mesos(), r.altCost(), r.ring(), r.level(),
                            r.target()));
                }
            }
        }
        return List.copyOf(list);
    }

    /** The other grindstone of a tradable / untradable pair (Grindstone of Faith 2539003 / 2539004), or 0. */
    static int twinOf(int stone) {
        for (var t : TWINS.get().rows()) {
            if (t.i("stone") == stone) {
                return t.i("twin");
            }
            if (t.i("twin") == stone) {
                return t.i("stone");
            }
        }
        return 0;
    }

    private static int stoneCount(Char chr, int stone) {
        Inventory inv = chr.getInventoryByType(InvType.CONSUME);
        return inv == null ? 0 : inv.getItems().stream().filter(i -> i.getItemId() == stone)
                .mapToInt(Item::getQuantity).sum();
    }

    /** The rows the client gets: GMS's, then ours. */
    public static List<Row> table() {
        return ROWS.get();
    }

    /** Only the rows GMS sends. */
    public static List<Row> gmsTable() {
        return GMS_ROWS.get();
    }

    /** The rows GMS sends in the login burst, after ITEM_COLLECTION_LIST. */
    public static OutPacket tablePacket(List<Row> rows) {
        return result(TABLE, rows);
    }

    public static OutPacket result(int code) {
        return result(code, List.of());
    }

    private static OutPacket result(int code, List<Row> rows) {
        OutPacket outPacket = new OutPacket(OutHeader.EQUIP_POLISH_RESULT);
        outPacket.encodeInt(code);
        if (code == TABLE) {
            outPacket.encodeInt(TABLE_LOGIN);
            outPacket.encodeInt(rows.size());
            rows.forEach(r -> r.encode(outPacket));
        }
        return outPacket;
    }

    /** A polish of the ring in that slot (negative when worn) with the row the player chose. */
    public static void polish(Char chr, int slot, Row row) {
        polish(chr, slot, row, table(), rate -> Util.succeedProp(GameConstants.boosted(rate,
                ServerFeatures.forCharacter(chr))));
    }

    static int polish(Char chr, int slot, Row row, List<Row> table, IntPredicate roll) {
        var inv = slot < 0 ? chr.getEquippedInventory() : chr.getEquipInventory();
        Equip ring = inv.getItemBySlot(slot) instanceof Equip e ? e : null;
        int code = check(chr, ring, row, table);
        if (code != SUCCESS) {
            chr.write(result(code));
            return code;
        }
        if (chr.hasItemCount(row.stone(), row.count())) {
            chr.consumeItem(row.stone(), row.count());
        } else {
            // the client picks the row of one twin, the rest comes from the other (both are named alike)
            int own = Math.min(row.count(), stoneCount(chr, row.stone()));
            if (own > 0) {
                chr.consumeItem(row.stone(), own);
            }
            chr.consumeItem(twinOf(row.stone()), row.count() - own);
        }
        if (row.mesos() > 0) {
            chr.deductMoney(row.mesos(), ProgressionLog.Sink.OTHER);
        }
        boolean success = roll.test(row.rate());
        if (success) {
            ring.setLevel((short) row.target());
            ring.updateToChar(chr);
            if (ring.getInvType() == InvType.EQUIPPED) {
                chr.addItemSkills(ring);
            }
        }
        code = success ? SUCCESS : FAILED;
        chr.write(result(code));
        return code;
    }

    private static int check(Char chr, Equip ring, Row row, List<Row> table) {
        if (ring == null) {
            return ERR_INVALID;
        }
        if (!table.contains(row) || ring.getItemId() != row.ring()) {
            return ERR_NOT_ELIGIBLE;
        }
        if (ring.getItemLevel() != row.level()) {
            return ERR_LEVEL;
        }
        if (ring.isTradable() && !ring.isEquipTradeBlock()) {
            return ERR_UNTRADABLE_ONLY;
        }
        if (!chr.hasItemCount(row.stone(), row.count())) {
            int twin = twinOf(row.stone());
            if (twin == 0 || stoneCount(chr, row.stone()) + stoneCount(chr, twin) < row.count()) {
                return ERR_STONES;
            }
        }
        if (chr.getMoney() < row.mesos()) {
            return ERR_MESOS;
        }
        return SUCCESS;
    }
}
