package net.swordie.ms.client.character.skills.temp;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.atom.forceatom.StopForceAtom;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.enums.TSIndex;
import net.swordie.ms.util.Util;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;

/**
 * Another player's buffs for the v271 client: the block inside USER_ENTER_FIELD and REMOTE_SET_TEMPORARY_STAT, and the
 * REMOTE_RESET_TEMPORARY_STAT mask.
 * Set block: 160-byte mask (as the local one), per-stat values, 1 1 1 4, the stop-force-atom record, a counted list of
 * grouped stats, the counted Indie section, more per-stat values, the speed byte, more per-stat values. Only the
 * stats marked sendable in resources/v271-cts-remote.tsv go into the mask: every value they have comes before the
 * fixed 1 1 1 4, so the later per-stat parts read nothing. Grouped stats (mounts, dash, ...) go in the mask at 200 +
 * group id and in the counted group list, as in the local packet. Of the Indie stats only the fourteen the client shows
 * on another player are sent, with all their options as in the local packet: a set lists the ones it changes, the
 * enter packet always lists all fourteen (no options when the player has none). The enter packet also has what GMS
 * always puts there: all nine groups and a few stats at their defaults.
 * Reset: the mask (with every removed Indie stat), the Indie section with the options left when the mask has a shown
 * Indie stat, and a trailing 1 (GMS sends it with every mask); 567 and 816 are never sent.
 */
public final class V271RemoteStats {

    private static final Logger log = LogManager.getLogger(V271RemoteStats.class);
    private static final String FILE = ServerConstants.RESOURCES_DIR + "/v271-cts-remote.tsv";
    /** The client's floor for a character's speed (%), also its value before any gear. */
    private static final int BASE_SPEED = 100;
    private static final int MAX_SPEED_BYTE = 0xff;
    /** The byte GMS ends every reset mask with. */
    private static final int RESET_TRAILER = 1;

    /** The Indie stats the client shows on another player: every GMS enter packet lists them, the sets send no others. */
    private static final int[] SHOWN_INDIE = {46, 48, 50, 51, 53, 57, 58, 69, 70, 71, 72, 74, 83, 84};
    private static final BitSet SHOWN_INDIE_BITS = new BitSet();

    static {
        for (int index : SHOWN_INDIE) {
            SHOWN_INDIE_BITS.set(index);
        }
    }
    /** Stats every GMS enter packet has before the fixed bytes, with their value when the player has none. */
    private static final Map<Integer, Integer> ENTER_EARLY = Map.of(402, 0, 470, -1, 666, 0, 692, 0, 698, 0, 705, 0);
    /** Stats every GMS enter packet has between the fixed bytes and the stop-force-atom record: index, zero ints. */
    private static final int[][] ENTER_LATE = {{658, 3}, {659, 3}, {661, 2}, {758, 3}, {808, 3}, {812, 3}};
    /** The stat every GMS enter packet has after the speed byte (one zero int). */
    private static final int ENTER_AFTER_SPEED = 834;
    /** Stats whose x and y the client reads after the speed byte, in its order (before the enter packet's 834). */
    private static final List<CharacterTemporaryStat> AFTER_SPEED_XY = List.of(CharacterTemporaryStat.DivineForce);
    private static final int[] ENTER_BITS = enterBits();

    private static int[] enterBits() {
        List<Integer> bits = new ArrayList<>(ENTER_EARLY.keySet());
        for (int[] late : ENTER_LATE) {
            bits.add(late[0]);
        }
        bits.add(ENTER_AFTER_SPEED);
        for (int id = 0; id < V271LocalStats.GROUP_IDS; id++) {
            bits.add(V271LocalStats.GROUP_BASE + id);
        }
        for (int index : SHOWN_INDIE) {
            bits.add(index);
        }
        return bits.stream().mapToInt(Integer::intValue).toArray();
    }

    /** One per-stat value block in client order: its stat and value source (an entry of RemoteSecondaryStat, or -1). */
    private record Block(int index, int[] widths, CharacterTemporaryStat cts, int entry) {
    }

    private static final List<Block> BLOCKS = new ArrayList<>();
    private static final Map<CharacterTemporaryStat, Integer> INDEX = new EnumMap<>(CharacterTemporaryStat.class);

    static {
        load();
    }

    private V271RemoteStats() {
    }

    private static void load() {
        try {
            for (String line : Files.readAllLines(Path.of(FILE), StandardCharsets.UTF_8)) {
                if (line.isBlank() || line.startsWith("#")) {
                    continue;
                }
                String[] p = line.split("\t", -1);
                if ("S".equals(p[0])) {
                    CharacterTemporaryStat cts = stat(p[2]);
                    if (cts != null && !cts.isIndie() && !TSIndex.isTwoState(cts)) {
                        INDEX.put(cts, Integer.parseInt(p[1]));
                    }
                } else if ("B".equals(p[0])) {
                    int[] w = Arrays.stream(p[2].split(" ")).mapToInt(Integer::parseInt).toArray();
                    CharacterTemporaryStat cts = "-".equals(p[3]) ? null : stat(p[3]);
                    int entry = p[4].startsWith("E") ? Integer.parseInt(p[4].substring(1)) : -1;
                    if (cts != null && "-".equals(p[4])) {
                        cts = null; // never sent
                    }
                    BLOCKS.add(new Block(Integer.parseInt(p[1]), w, cts, entry));
                }
            }
        } catch (Exception e) {
            log.error("v271 remote buffs: cannot read " + FILE + "; other players' buffs are not sent", e);
            INDEX.clear();
            BLOCKS.clear();
        }
        for (Block b : BLOCKS) {
            if (b.cts != null && b.entry >= 0 && (b.entry >= RemoteSecondaryStat.ENTRIES.length
                    || RemoteSecondaryStat.ENTRIES[b.entry].cts() != b.cts)) {
                log.error("v271 remote buffs: " + FILE + " does not match RemoteSecondaryStat (" + b.cts
                        + "); other players' buffs are not sent");
                INDEX.clear();
                return;
            }
        }
    }

    private static CharacterTemporaryStat stat(String name) {
        try {
            return CharacterTemporaryStat.valueOf(name);
        } catch (IllegalArgumentException e) {
            log.warn("v271 remote buffs: unknown stat " + name);
            return null;
        }
    }

    public static boolean isSent(CharacterTemporaryStat cts) {
        return INDEX.containsKey(cts);
    }

    static boolean isShownIndie(CharacterTemporaryStat cts) {
        int i = V271LocalStats.getIndex(cts);
        return i >= 0 && SHOWN_INDIE_BITS.get(i);
    }

    private static boolean isIndie(CharacterTemporaryStat cts) {
        return V271LocalStats.isIndieIndex(V271LocalStats.getIndex(cts));
    }

    private static boolean hasOptions(List<Option> options) {
        return options != null && options.stream().anyMatch(Objects::nonNull);
    }

    private static int[] mask(Collection<CharacterTemporaryStat> stats) {
        int[] mask = new int[V271LocalStats.MASK_INTS];
        for (CharacterTemporaryStat cts : stats) {
            Integer i = V271LocalStats.isGroup(cts) ? Integer.valueOf(V271LocalStats.groupIndex(cts))
                    : isIndie(cts) ? Integer.valueOf(V271LocalStats.getIndex(cts)) : INDEX.get(cts);
            if (i != null) {
                mask[i / 32] |= 1 << (i % 32);
            }
        }
        return mask;
    }

    /** The set block of REMOTE_SET_TEMPORARY_STAT: the new stats only. */
    public static void encode(OutPacket out, TemporaryStatManager tsm, Map<CharacterTemporaryStat, List<Option>> stats) {
        encode(out, tsm, stats, false);
    }

    /** The set block of USER_ENTER_FIELD: all current stats, and the stats GMS always sends there with their defaults. */
    public static void encodeEnter(OutPacket out, TemporaryStatManager tsm,
                                   Map<CharacterTemporaryStat, List<Option>> stats) {
        encode(out, tsm, stats, true);
    }

    private static int sinceFieldChange(Char chr) {
        if (chr == null || chr.getLastFieldSwitchTime() <= 0) {
            return 0;
        }
        return (int) Math.min(Integer.MAX_VALUE, Math.max(0, System.currentTimeMillis() - chr.getLastFieldSwitchTime()));
    }

    private static void encodeWidths(OutPacket out, int[] widths, int first, int rest) {
        for (int k = 0; k < widths.length; k++) {
            int v = k == 0 ? first : rest;
            switch (widths[k]) {
                case 1 -> out.encodeByte(v);
                case 2 -> out.encodeShort(v);
                default -> out.encodeInt(v);
            }
        }
    }

    private static void encode(OutPacket out, TemporaryStatManager tsm, Map<CharacterTemporaryStat, List<Option>> stats,
                               boolean enter) {
        Map<CharacterTemporaryStat, Option> send = new EnumMap<>(CharacterTemporaryStat.class);
        for (Map.Entry<CharacterTemporaryStat, List<Option>> e : stats.entrySet()) {
            List<Option> options = e.getValue();
            if (isSent(e.getKey()) && options != null && !options.isEmpty() && options.get(0) != null) {
                send.put(e.getKey(), options.get(0));
            }
        }
        Map<CharacterTemporaryStat, List<Option>> groups = new EnumMap<>(CharacterTemporaryStat.class);
        for (Map.Entry<CharacterTemporaryStat, List<Option>> e : stats.entrySet()) {
            if (V271LocalStats.isGroup(e.getKey()) && e.getValue() != null && !e.getValue().isEmpty()) {
                groups.put(e.getKey(), e.getValue());
            }
        }
        List<CharacterTemporaryStat> indies = stats.entrySet().stream()
                .filter(e -> isShownIndie(e.getKey()) && hasOptions(e.getValue())).map(Map.Entry::getKey).toList();
        Set<CharacterTemporaryStat> inMask = new HashSet<>(send.keySet());
        inMask.addAll(groups.keySet());
        inMask.addAll(indies);
        int[] mask = mask(inMask);
        if (enter) {
            for (int i : ENTER_BITS) {
                mask[i / 32] |= 1 << (i % 32);
            }
        }
        for (int m : mask) {
            out.encodeInt(m);
        }
        for (Block b : BLOCKS) {
            Option o = b.cts == null ? null : send.get(b.cts);
            if (o == null) {
                Integer value = enter ? ENTER_EARLY.get(b.index) : null;
                if (value != null) {
                    encodeWidths(out, b.widths, value, value);
                }
                continue;
            }
            if (b.entry >= 0) {
                RemoteSecondaryStat.ENTRIES[b.entry].enc().encode(out, o);
            } else {
                encodeWidths(out, b.widths, o.nOption, o.rOption);
            }
        }
        out.encodeByte(tsm.getDefenseAtt());
        out.encodeByte(tsm.getDefenseState());
        out.encodeByte(tsm.getPvpDamage());
        Option ethereal = stats.get(CharacterTemporaryStat.EtherealForm) == null
                || stats.get(CharacterTemporaryStat.EtherealForm).isEmpty() ? null
                : stats.get(CharacterTemporaryStat.EtherealForm).get(0);
        out.encodeInt(ethereal == null ? 0 : ethereal.xOption);
        if (enter) {
            for (int[] late : ENTER_LATE) {
                for (int k = 0; k < late[1]; k++) {
                    out.encodeInt(0);
                }
            }
        }
        StopForceAtom sfa = tsm.getStopForceAtom();
        (sfa != null ? sfa : new StopForceAtom()).encode(out);
        if (enter) {
            V271LocalStats.encodeAllGroups(out, groups, sinceFieldChange(tsm.getChr()));
            int curTime = Util.getCurrentTime();
            out.encodeInt(SHOWN_INDIE.length);
            for (int index : SHOWN_INDIE) {
                CharacterTemporaryStat cts = indies.stream()
                        .filter(c -> V271LocalStats.getIndex(c) == index).findFirst().orElse(null);
                V271LocalStats.encodeIndieEntry(out, index, cts == null ? null : stats.get(cts), curTime);
            }
        } else {
            V271LocalStats.encodeGroups(out, groups); // grouped stats: 4 n {4 group, payload}
            V271LocalStats.encodeIndie(out, indies, stats::get);
        }
        out.encodeByte(speed(tsm.getChr()));
        for (CharacterTemporaryStat cts : AFTER_SPEED_XY) {
            Option o = send.get(cts);
            if (o != null) {
                out.encodeInt(o.xOption);
                out.encodeInt(o.yOption);
            }
        }
        if (enter) {
            out.encodeInt(0);
        }
    }

    /** The movement speed (%) the client keeps for another player (it replaces the client's own 100). */
    private static int speed(Char chr) {
        return speedByte(chr == null ? 0 : chr.getTotalStat(BaseStat.speed));
    }

    static int speedByte(int speedBonus) {
        return Math.max(BASE_SPEED, Math.min(MAX_SPEED_BYTE, BASE_SPEED + speedBonus));
    }

    /**
     * The reset: the mask of the removed stats the client could have got and of every removed Indie stat, then the
     * options those Indie stats still have when one of them is shown.
     */
    public static void encodeReset(OutPacket out, TemporaryStatManager tsm) {
        Set<CharacterTemporaryStat> removed = tsm.getRemovedStats().keySet();
        for (int m : mask(removed)) {
            out.encodeInt(m);
        }
        List<CharacterTemporaryStat> indies = removed.stream().filter(V271RemoteStats::isIndie).toList();
        if (indies.stream().anyMatch(V271RemoteStats::isShownIndie)) {
            V271LocalStats.encodeIndie(out, indies, tsm::getOptions);
        }
        out.encodeByte(RESET_TRAILER);
    }

    /**
     * Whether a reset would carry anything the client shows: a removal of stats it never got is not sent, the other
     * removed Indie stats only go along with a stat it shows.
     */
    public static boolean hasRemoved(TemporaryStatManager tsm) {
        return tsm.getRemovedStats().keySet().stream().anyMatch(c -> isSent(c) || V271LocalStats.isGroup(c) || isShownIndie(c));
    }
}
