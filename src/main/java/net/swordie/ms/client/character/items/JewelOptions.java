package net.swordie.ms.client.character.items;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * The v272 equip record's jewel block (272 0x1407dcfc0: 6 bytes, 6 shorts, 3 bytes): what the first nine hold is not
 * known (GMS sends small numbers in the first three bytes of Libae's Supercharged equips, the rest 0); the last three
 * are the equip's skill options (hologram-skills.tsv), the client's source of the Hologram skill levels.
 */
public class JewelOptions {

    public static final int SKILL_OPTIONS = 3;
    private static final int SLOTS = 6;
    private static final int JEWELS = 6;
    private static final int BYTES = SLOTS + JEWELS * Short.BYTES + SKILL_OPTIONS;
    private static final int OPTION_COUNT = 13;
    /** GMS v272: of 23 Libae's Supercharged armour drops, 8 had one skill option, 7 two, 8 three. */
    private static final int[] OPTION_COUNT_WEIGHTS = {8, 7, 8};

    private static final Supplier<Set<Integer>> ROLLED = DataTable.cached("hologram-equips",
            t -> t.rows().stream().map(r -> r.i("item")).collect(Collectors.toUnmodifiableSet()));

    private final byte[] slots = new byte[SLOTS];
    private final short[] jewels = new short[JEWELS];
    private final byte[] skillOptions = new byte[SKILL_OPTIONS];

    public static boolean rollsSkillOptions(int itemId) {
        return ROLLED.get().contains(itemId);
    }

    /** A new drop's skill options: 1-3 different options, as the logged drops have them (unconfirmed odds). */
    public void rollSkillOptions() {
        int total = Arrays.stream(OPTION_COUNT_WEIGHTS).sum();
        int pick = Util.getRandom(total - 1);
        int count = 1;
        for (int weight : OPTION_COUNT_WEIGHTS) {
            if (pick < weight) {
                break;
            }
            pick -= weight;
            count++;
        }
        List<Integer> options = new ArrayList<>();
        for (int i = 1; i <= OPTION_COUNT; i++) {
            options.add(i);
        }
        Collections.shuffle(options);
        setSkillOptions(options.subList(0, count));
    }

    public List<Integer> getSkillOptions() {
        List<Integer> out = new ArrayList<>();
        for (byte option : skillOptions) {
            if (option > 0) {
                out.add((int) option);
            }
        }
        return out;
    }

    public void setSkillOptions(List<Integer> options) {
        Arrays.fill(skillOptions, (byte) 0);
        for (int i = 0; i < Math.min(SKILL_OPTIONS, options.size()); i++) {
            skillOptions[i] = options.get(i).byteValue();
        }
    }

    public boolean isEmpty() {
        return Arrays.equals(toBytes(), new byte[BYTES]);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeArr(toBytes());
    }

    private byte[] toBytes() {
        byte[] out = new byte[BYTES];
        System.arraycopy(slots, 0, out, 0, SLOTS);
        for (int i = 0; i < JEWELS; i++) {
            out[SLOTS + i * 2] = (byte) jewels[i];
            out[SLOTS + i * 2 + 1] = (byte) (jewels[i] >> 8);
        }
        System.arraycopy(skillOptions, 0, out, BYTES - SKILL_OPTIONS, SKILL_OPTIONS);
        return out;
    }

    public String toDbColumn() {
        return isEmpty() ? "" : HexFormat.of().formatHex(toBytes());
    }

    public static JewelOptions fromDbColumn(String column) {
        JewelOptions ret = new JewelOptions();
        if (column == null || column.length() != BYTES * 2) {
            return ret;
        }
        byte[] b = HexFormat.of().parseHex(column);
        System.arraycopy(b, 0, ret.slots, 0, SLOTS);
        for (int i = 0; i < JEWELS; i++) {
            ret.jewels[i] = (short) ((b[SLOTS + i * 2] & 0xFF) | (b[SLOTS + i * 2 + 1] << 8));
        }
        System.arraycopy(b, BYTES - SKILL_OPTIONS, ret.skillOptions, 0, SKILL_OPTIONS);
        return ret;
    }

    public JewelOptions deepCopy() {
        return fromDbColumn(HexFormat.of().formatHex(toBytes()));
    }

    public void setSlots(byte... values) {
        System.arraycopy(values, 0, slots, 0, Math.min(SLOTS, values.length));
    }
}
