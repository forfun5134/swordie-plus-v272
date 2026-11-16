package net.swordie.ms.world.field.instance.instancehelper.quanah;

import net.swordie.ms.ServerConstants;
import net.swordie.ms.jwzlib.WzFile;
import net.swordie.ms.jwzlib.WzObject;
import net.swordie.ms.jwzlib.WzProperty;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

/**
 * The Battlesim's Programs (Etc.wz GL_QuanahDungeon.img code: a code, its skill, tier and Byte price) and the
 * encounters of the Simulation Console's room (resources/data/battlesim-encounters.tsv, battlesim-choices.tsv).
 */
public final class BattlesimPrograms {

    private static final Logger log = LogManager.getLogger();
    private static final String IMG = "GL_QuanahDungeon.img";

    public record Program(int code, int skill, int tier, int price) {
    }

    /** An encounter of the console's room: the Bytes it takes on entry and the two choices it offers. */
    public record Encounter(int id, int steal, int first, int second) {
    }

    /** A choice of an encounter: the Bytes it gives, the share of max HP it costs, the notice's title. */
    public record Choice(int selector, int bytes, int hpPercent, String title) {
    }

    private static volatile List<Program> programs;

    private static final Supplier<List<Encounter>> ENCOUNTERS = DataTable.cached("battlesim-encounters", t -> {
        List<Encounter> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new Encounter(r.i("encounter"), r.i("steal"), r.i("first"), r.i("second")));
        }
        return List.copyOf(rows);
    });

    private static final Supplier<List<Choice>> CHOICES = DataTable.cached("battlesim-choices", t -> {
        List<Choice> rows = new ArrayList<>();
        for (DataTable.Row r : t.rows()) {
            rows.add(new Choice(r.i("selector"), r.i("bytes"), r.i("hp"), r.str("title").trim()));
        }
        return List.copyOf(rows);
    });

    private BattlesimPrograms() {
    }

    public static List<Program> programs() {
        List<Program> list = programs;
        if (list == null) {
            list = load();
            programs = list;
        }
        return list;
    }

    static Program program(int code) {
        for (Program p : programs()) {
            if (p.code() == code) {
                return p;
            }
        }
        return null;
    }

    static Program programBySkill(int skill) {
        for (Program p : programs()) {
            if (p.skill() == skill) {
                return p;
            }
        }
        return null;
    }

    /** {@code count} different Programs at random, none of the codes left out. */
    static List<Program> offer(int count, Set<Integer> leftOut) {
        List<Program> pool = new ArrayList<>(programs());
        pool.removeIf(p -> leftOut.contains(p.code()));
        Collections.shuffle(pool);
        return List.copyOf(pool.subList(0, Math.min(count, pool.size())));
    }

    static List<Encounter> encounters() {
        return ENCOUNTERS.get();
    }

    static Choice choice(int selector) {
        for (Choice c : CHOICES.get()) {
            if (c.selector() == selector) {
                return c;
            }
        }
        return null;
    }

    private static List<Program> load() {
        WzObject<?, ?> root = new WzFile(ServerConstants.WZ_DIR + "/Etc.wz").getChild(IMG);
        WzObject<?, ?> codes = root == null ? null : root.getChild("code");
        if (codes == null) {
            log.warn("Etc.wz has no {} code: the Battlesim consoles offer no Programs", IMG);
            return List.of();
        }
        List<Program> list = new ArrayList<>();
        for (WzObject<?, ?> row : codes) {
            int code;
            try {
                code = Integer.parseInt(row.getName());
            } catch (NumberFormatException e) {
                log.warn("{} code {}: not a number; skipped", IMG, row.getName());
                continue;
            }
            int skill = intOf(row.getChild("skill"));
            if (skill <= 0) {
                log.warn("{} code {}: no skill; skipped", IMG, code);
                continue;
            }
            list.add(new Program(code, skill, intOf(row.getChild("tier")), intOf(row.getChild("price"))));
        }
        return List.copyOf(list);
    }

    private static int intOf(WzObject<?, ?> node) {
        return node instanceof WzProperty<?> prop ? prop.getIntValue() : 0;
    }
}
