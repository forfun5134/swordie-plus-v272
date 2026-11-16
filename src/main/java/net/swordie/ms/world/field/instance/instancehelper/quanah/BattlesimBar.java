package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.connection.packet.BattlesimPacket;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The bar's skills a run shows besides the lobby's (Programs taken, the floor's effects), updated as GMS v272 does:
 * each change lists every shown skill in id order with its state, the changed one included, a hidden one a last time
 * with 0.
 */
final class BattlesimBar {

    private static final int HIDDEN = 0;

    private final Map<Integer, Integer> shown = new TreeMap<>();

    List<BattlesimPacket.BarSkill> set(int skill, int state) {
        Map<Integer, Integer> listed = new TreeMap<>(shown);
        listed.put(skill, Math.max(HIDDEN, state));
        if (state > HIDDEN) {
            shown.put(skill, state);
        } else {
            shown.remove(skill);
        }
        List<BattlesimPacket.BarSkill> out = new ArrayList<>();
        listed.forEach((s, st) -> out.add(new BattlesimPacket.BarSkill(s, st, 0, 0, false)));
        return out;
    }

    int state(int skill) {
        return shown.getOrDefault(skill, HIDDEN);
    }

    void clear() {
        shown.clear();
    }
}
