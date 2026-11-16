package net.swordie.ms.life.mob;

import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Mob.wz speech (resources/data/mob-speak.tsv): a mob whose attack or skill action has a speak node says one of its
 * lines when it uses it, by the node's chance; a move node speaks on a plain move, and an info entry with an HP value
 * speaks once when a hit takes the mob's HP down to it. The client holds the lines and checks their quest conditions;
 * MOB_SPEAKING names the entry and the line. GMS sends nothing for hit and die nodes.
 */
public final class MobSpeech {
    private MobSpeech() {
    }

    public static final String MOVE = "move";
    private static final String INFO = "info";

    public record Speech(int index, int prob, int lines, long hp) {
    }

    private record Table(Map<Integer, Map<String, Speech>> byAction, Map<Integer, List<Speech>> hpLines) {
    }

    /** resources/data/mob-speak.tsv: template, index, action, prob, lines, hp; keyed by template, then action. */
    private static final Supplier<Table> SPEECH = DataTable.cached("mob-speak", t -> {
        Map<Integer, Map<String, Speech>> m = new HashMap<>();
        Map<Integer, List<Speech>> hp = new HashMap<>();
        for (DataTable.Row r : t.rows()) {
            Speech s = new Speech(r.i("index"), r.i("prob"), r.i("lines"), r.l("hp"));
            m.computeIfAbsent(r.i("template"), k -> new HashMap<>()).put(r.str("action"), s);
            if (INFO.equals(r.str("action")) && s.hp() > 0) {
                hp.computeIfAbsent(r.i("template"), k -> new ArrayList<>()).add(s);
            }
        }
        return new Table(m, hp);
    });

    /** @return the speak entry of this template's action, or null */
    public static Speech get(int templateId, String action) {
        Map<String, Speech> byAction = SPEECH.get().byAction().get(templateId);
        return byAction == null ? null : byAction.get(action);
    }

    /** The mob's attack (attackN), skill (skillN) or plain move: says a line of its speak node, by the node's chance. */
    public static void onAction(Mob mob, String action) {
        Speech s = mob == null || mob.getField() == null ? null : get(mob.getTemplateId(), action);
        if (s == null || s.lines() <= 0 || !Util.succeedProp(s.prob())) {
            return;
        }
        say(mob, s);
    }

    /** A hit took a living mob from oldHp to newHp: each info entry whose HP value it passed speaks. */
    public static void onHpDrop(Mob mob, long oldHp, long newHp) {
        List<Speech> lines = mob == null || mob.getField() == null || newHp <= 0 ? null
                : SPEECH.get().hpLines().get(mob.getTemplateId());
        if (lines == null) {
            return;
        }
        for (Speech s : lines) {
            if (oldHp > s.hp() && newHp <= s.hp() && s.lines() > 0) {
                say(mob, s);
            }
        }
    }

    private static void say(Mob mob, Speech s) {
        mob.getField().broadcastPacket(MobPool.speaking(mob.getObjectId(), s.index(), Util.getRandom(s.lines() - 1)));
    }
}
