package net.swordie.ms.client.character.skills.atom.forceatom;

import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.loaders.DataTable;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Supplier;

/**
 * What CREATE_FORCE_ATOM carries for each client force atom type: how the targets are written before the force atom
 * infos and the extra fields after them (resources/data/force-atom-layouts.tsv). A type that is not listed reads a
 * single target and no extra fields.
 */
public final class ForceAtomLayout {
    private static final Logger log = LogManager.getLogger(ForceAtomLayout.class);
    private static final ForceAtomLayout DEFAULT = new ForceAtomLayout(Targets.SINGLE, Tail.NONE);
    private static final Supplier<Map<Integer, ForceAtomLayout>> LAYOUTS = DataTable.cached("force-atom-layouts", t -> {
        Map<Integer, ForceAtomLayout> map = new HashMap<>();
        for (var row : t.rows()) {
            try {
                Targets targets = row.has("targets") ? Targets.valueOf(row.str("targets").trim().toUpperCase(Locale.ROOT)) : Targets.SINGLE;
                Tail tail = row.has("tail") ? Tail.valueOf(row.str("tail").trim().toUpperCase(Locale.ROOT)) : Tail.NONE;
                map.put(row.i("type"), new ForceAtomLayout(targets, tail));
            } catch (IllegalArgumentException e) {
                log.error("force-atom-layouts.tsv line {}: {}", row.line(), e.getMessage());
            }
        }
        return map;
    });

    /** The 2000 ms the client adds to the duration for the grim harvest atom (types without a target list) */
    private static final int GRIM_HARVEST_DURATION_GAIN = 2000;
    private static final int TRAILING_MINUS_ONE = -1;

    private final Targets targets;
    private final Tail tail;

    private ForceAtomLayout(Targets targets, Tail tail) {
        this.targets = targets;
        this.tail = tail;
    }

    public static ForceAtomLayout of(int forceAtomType) {
        return LAYOUTS.get().getOrDefault(forceAtomType, DEFAULT);
    }

    /** The part before the force atom infos: the targets and the skill id */
    public void encodeHead(OutPacket outPacket, ForceAtom fa) {
        targets.encode.accept(outPacket, fa);
    }

    /** The part after the force atom infos */
    public void encodeTail(OutPacket outPacket, ForceAtom fa) {
        tail.encode.accept(outPacket, fa);
    }

    private static void encodeList(OutPacket outPacket, ForceAtom fa, boolean withRect) {
        outPacket.encodeByte(fa.isToMob());
        outPacket.encodeInt(fa.getTargetIdList().size());
        for (int id : fa.getTargetIdList()) {
            outPacket.encodeInt(id);
            if (withRect) {
                outPacket.encodeRectInt(fa.getRect());
            }
        }
        outPacket.encodeInt(fa.getSkillId());
    }

    private static void encodeRectZero(OutPacket o, ForceAtom fa) {
        o.encodeRectInt(fa.getRect());
        o.encodeInt(0); // unknown, GMS sends 0
    }

    private static void encodeArriveRect(OutPacket o, ForceAtom fa) {
        o.encodeInt(fa.getArriveDir());
        o.encodeInt(fa.getArriveRange());
        o.encodeInt(0); // unknown, GMS sends 0
        o.encodeRectInt(fa.getRect());
    }

    public enum Targets {
        /** only the skill id */
        SKILL_ONLY((o, fa) -> o.encodeInt(fa.getSkillId())),
        /** no targets and no skill id */
        NONE((o, fa) -> {
        }),
        /** no targets, then the skill id (and the duration gain of grim harvest) */
        NONE_SKILL((o, fa) -> {
            o.encodeInt(fa.getSkillId());
            if (fa.getSkillId() == BattleMage.GRIM_HARVEST) {
                o.encodeInt(GRIM_HARVEST_DURATION_GAIN);
            }
        }),
        /** to mob flag, a counted list of targets, the skill id */
        LIST((o, fa) -> encodeList(o, fa, false)),
        /** the same, with the force atom's rect after each target */
        LIST_RECT((o, fa) -> encodeList(o, fa, true)),
        /** to mob flag, the first target, the skill id */
        SINGLE((o, fa) -> {
            o.encodeByte(fa.isToMob());
            o.encodeInt(fa.getTargetIdList().get(0));
            o.encodeInt(fa.getSkillId());
        });

        private final BiConsumer<OutPacket, ForceAtom> encode;

        Targets(BiConsumer<OutPacket, ForceAtom> encode) {
            this.encode = encode;
        }
    }

    public enum Tail {
        NONE((o, fa) -> {
        }),
        RECT((o, fa) -> o.encodeRectInt(fa.getRect())),
        RECT_BULLET((o, fa) -> {
            o.encodeRectInt(fa.getRect());
            o.encodeInt(fa.getBulletId());
        }),
        RECT_SUMMON((o, fa) -> {
            o.encodeRectInt(fa.getRect());
            o.encodeByte(false); // unknown, GMS sends 0
            // 272 0x1438b2f50: the client starts the atom at this summon of the user's, 0 = at the rect
            o.encodeInt(fa.getSummonObjectId());
        }),
        RECT_FORCED((o, fa) -> {
            o.encodeRectInt(fa.getRect());
            o.encodePositionInt(fa.getForcedTargetPosition());
        }),
        POSITION((o, fa) -> o.encodePositionInt(fa.getPosition())),
        /** the forced target position when there is one, else the position */
        FORCED_OR_POSITION((o, fa) -> o.encodePositionInt(fa.getForcedTargetPosition() != null
                ? fa.getForcedTargetPosition() : fa.getPosition())),
        ARRIVE((o, fa) -> {
            o.encodeInt(fa.getArriveDir());
            o.encodeInt(fa.getArriveRange());
        }),
        FORCED_RECT_ZERO((o, fa) -> {
            o.encodePositionInt(fa.getForcedTargetPosition());
            encodeRectZero(o, fa);
        }),
        RECT_ZERO(ForceAtomLayout::encodeRectZero),
        RECT_TIME((o, fa) -> {
            o.encodeRectInt(fa.getRect());
            o.encodeInt(fa.getTime());
        }),
        RECT_MODE_POSITION((o, fa) -> {
            o.encodeRectInt(fa.getRect());
            o.encodeInt(2); // source-rules: ok unknown, GMS sends 2
            o.encodePositionInt(fa.getPosition());
        }),
        FORCED((o, fa) -> o.encodePositionInt(fa.getForcedTargetPosition())),
        /** enemies hit, distance travelled, an int, the rect */
        ARRIVE_RECT(ForceAtomLayout::encodeArriveRect),
        ARRIVE_RECT_BOTH((o, fa) -> {
            encodeArriveRect(o, fa);
            o.encodeRectInt(fa.getRect2());
            o.encodeInt(0); // unknown, GMS sends 0
        }),
        ZERO_RECT_FORCED((o, fa) -> {
            o.encodeInt(0); // unknown, GMS sends 0
            o.encodeRectInt(fa.getRect());
            o.encodePositionInt(fa.getForcedTargetPosition());
        }),
        /** bullet id, the summon's object id, the rect */
        BULLET_OWNER_RECT((o, fa) -> {
            o.encodeInt(fa.getBulletId());
            o.encodeInt(fa.getUserOwner());
            o.encodeRectInt(fa.getRect());
        }),
        /** the -1 GMS ends these types with; the client reads nothing after their infos (272 0x1438b2f50) */
        MINUS_ONE((o, fa) -> o.encodeInt(TRAILING_MINUS_ONE)),
        /** the forced target position and the enemy there */
        FORCED_MOB((o, fa) -> {
            o.encodePositionInt(fa.getForcedTargetPosition());
            o.encodeInt(fa.getForcedTargetMobId());
        });

        private final BiConsumer<OutPacket, ForceAtom> encode;

        Tail(BiConsumer<OutPacket, ForceAtom> encode) {
            this.encode = encode;
        }
    }
}
