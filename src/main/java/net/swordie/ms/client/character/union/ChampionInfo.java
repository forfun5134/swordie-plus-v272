package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.Macro;
import net.swordie.ms.client.character.keys.FuncKeyMap;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.FeatureValues;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * One UNION_CHAMPION_INFO part (client 0x1421e8e40 -> 0x1421fe6b0): int part, int (ignored), int slot (< 6), then the
 * part's body. Without a champion the parts carry their empty bodies.
 */
public class ChampionInfo {

    public enum Part {
        /** The champion's CharacterData (0x140680fe0: the window's avatar and stats). */
        CharacterData(0),
        /** Its key maps (four FuncKeyMaps in v271; byte 1 = the default map). */
        KeyMaps(1),
        /** Its quick slots (0x1421feb30: byte has, then 32 ints). */
        QuickSlots(2),
        /** Its macros (0x14065f550: byte n <= 5, n x macro). */
        Macros(3),
        /** 3 bytes and an int count (meaning not mapped). */
        Part4(4),
        /** A byte count and 3 bytes (meaning not mapped). */
        Part5(5),
        /** 2 bytes and an int count (meaning not mapped). */
        Part6(6),
        ;

        private final int val;

        Part(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    private static final int KEY_MAPS = 4;
    private static final int QUICK_SLOTS = 32;
    private static final int MAX_MACROS = 5;

    private final Part part;
    private final int slot;
    private final Char champion;
    private final FeatureValues settings;

    private ChampionInfo(Part part, int slot, Char champion, FeatureValues settings) {
        this.part = part;
        this.slot = slot;
        this.champion = champion;
        this.settings = settings;
    }

    /**
     * The champion's own part; CharacterData can throw when the character can't be encoded.
     *
     * @param settings the raid owner's world's settings (the champions are its account's characters)
     */
    public static ChampionInfo of(Part part, int slot, Char champion, FeatureValues settings) {
        return new ChampionInfo(part, slot, champion, settings);
    }

    /** The part's empty body. */
    public static ChampionInfo empty(Part part, int slot) {
        return new ChampionInfo(part, slot, null, null);
    }

    public void encode(OutPacket outPacket) {
        outPacket.encodeInt(part.getVal());
        outPacket.encodeInt(0); // ignored by the client
        outPacket.encodeInt(slot);
        switch (part) {
            case CharacterData -> {
                if (champion != null) {
                    // the same v271 CharacterData as SET_FIELD (0x1427867f0 -> 0x1407c9950)
                    CharEncoder.encodeV271Minimal(champion, outPacket, settings);
                }
            }
            case KeyMaps -> encodeKeyMaps(outPacket);
            case QuickSlots -> encodeQuickSlots(outPacket);
            case Macros -> encodeMacros(outPacket);
            case Part4 -> {
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeInt(0); // count
            }
            case Part5 -> {
                outPacket.encodeByte(0); // count
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeByte(0); // meaning not mapped
            }
            case Part6 -> {
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeByte(0); // meaning not mapped
                outPacket.encodeInt(0); // count
            }
        }
    }

    private void encodeKeyMaps(OutPacket outPacket) {
        List<FuncKeyMap> maps = champion == null ? null : champion.getFuncKeyMap();
        FuncKeyMap map = maps == null || maps.isEmpty() ? null : maps.get(0);
        for (int i = 0; i < KEY_MAPS; i++) {
            if (map == null) {
                outPacket.encodeByte(true); // the default map
            } else {
                map.encode(outPacket);
            }
        }
    }

    private void encodeQuickSlots(OutPacket outPacket) {
        List<Integer> slots = champion == null ? null : champion.getQuickslotKeys();
        boolean has = slots != null && !slots.isEmpty();
        outPacket.encodeByte(has);
        if (has) {
            for (int i = 0; i < QUICK_SLOTS; i++) {
                outPacket.encodeInt(i < slots.size() ? slots.get(i) : 0);
            }
        }
    }

    private void encodeMacros(OutPacket outPacket) {
        List<Macro> macros = champion == null || champion.getMacros() == null ? new ArrayList<>()
                : new ArrayList<>(champion.getMacros());
        macros.sort(Comparator.comparingInt(Macro::getMacroPos));
        int n = Math.min(MAX_MACROS, macros.size());
        outPacket.encodeByte(n);
        for (int i = 0; i < n; i++) {
            macros.get(i).encode(outPacket);
        }
    }
}
