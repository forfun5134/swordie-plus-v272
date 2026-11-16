package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;

/**
 * Erda Spectrum fields (220 Land of Oblivion, 222 Land of Tranquility): ERDA_SPECTRUM_VALUES, ERDA_SPECTRUM_STATE and
 * ERDA_SPECTRUM_GAUGE. Layouts as the v271 client decodes them (dispatchers 0x143193130 / 0x143195a40).
 */
public class ErdaSpectrumFieldPacket {

    /** The field state the client keeps at +0x840; it starts at 0 on field entry (0x143192fb0). */
    public enum ErdaSpectrumState {
        /** the harvest key (220) / condenser laser key (222) works only in this state */
        Running(2),
        /** 220: the collector is on: gates and collector colour shown, the key casts 80002683, cluster reports sent */
        CollectorOn(3),
        /** 222: the fifth Arma Jr. is back in its cave (GMS sends 3 there, not 4) */
        Cleared(3),
        PhaseEnd(4),
        ;

        private final int val;

        ErdaSpectrumState(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /** Phase 1 collector colour (gauge +0x20, 0x143194900): Effect/MobEff.img/extractor/{red,blue,purple}. */
    public enum CollectorColour {
        Red(0),
        Blue(1),
        Purple(2),
        ;

        private final int val;

        CollectorColour(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /**
     * Field gimmick types made by the v271 factory 0x14310c6f0 (switch on type - 1). 31 and 33 are the two adjacent
     * classes (vtables 0x1476b7e28 / 0x1476b7e70) whose init loads Effect/FieldGimmickEff.img/erdaLoss / erdaGain and
     * whose update plays extinctMO/loss / gain.
     */
    public static final int GIMMICK_ERDA_LOSS = 31, GIMMICK_ERDA_GAIN = 33;
    /** the key's first int: 1 in all 33 FIELD_GIMMICK_CREATE of the GMS log, and in the client's FIELD_GIMMICK_HIT */
    private static final int GIMMICK_KEY_HEAD = 1;

    private static void gimmickKey(OutPacket out, int type, int id, int charId) {
        out.encodeInt(GIMMICK_KEY_HEAD);
        out.encodeInt(type);
        out.encodeInt(id);
        out.encodeInt(charId); // 0: every user in the field makes it
    }

    /**
     * erdaLoss / erdaGain (0x143129060 / 0x143129ec0): the effect plays at (x, y) for durationMs; the rect is relative
     * to (x, y). A user inside an erdaLoss when it ends sends {@code FIELD_GIMMICK_HIT}; for erdaGain GMS sends no hit
     * and no remove, the server checks the rect itself.
     */
    public static OutPacket erdaGimmick(int type, int id, int durationMs, int left, int top, int right, int bottom,
                                        int x, int y) {
        OutPacket out = new OutPacket(OutHeader.FIELD_GIMMICK_CREATE);
        gimmickKey(out, type, id, 0);
        out.encodeInt(durationMs);
        out.encodeInt(left);
        out.encodeInt(top);
        out.encodeInt(right);
        out.encodeInt(bottom);
        out.encodeInt(x);
        out.encodeInt(y);
        return out;
    }

    public static OutPacket state(ErdaSpectrumState state) {
        OutPacket out = new OutPacket(OutHeader.ERDA_SPECTRUM_STATE);
        out.encodeInt(state.getVal());
        return out;
    }

    /** goal < 0: field 222, which reads the time only */
    public static OutPacket values(int timeMs, int goal) {
        OutPacket out = new OutPacket(OutHeader.ERDA_SPECTRUM_VALUES);
        out.encodeInt(timeMs);
        if (goal >= 0) {
            out.encodeInt(goal);
        }
        return out;
    }

    /** GMS sends -1 for both gates while the collector is off */
    public static final int NO_GATE = -1;

    /** An absolute gauge snapshot; field 220 and field 222 each read their own (0x1407fa3b0 / 0x1407fa6b0). */
    public interface Gauge {
        void encode(OutPacket out);
    }

    /**
     * Field 220: 5 ints.
     *
     * @param charge    collector charge (gauge +0x08 = field +0x850): the harvest key needs at least 1; drawn at pointPos
     * @param leftGate  gauge +0x10: the left gate's colour (0x143194560 draws from it), null while the collector is off
     * @param rightGate gauge +0x14: the right gate's colour, always the other one
     * @param points    gauge +0x18: score drawn at ongoingPos
     * @param colour    gauge +0x20: collector colour shown while the collector is on
     */
    public record Phase1Gauge(int charge, CollectorColour leftGate, CollectorColour rightGate, int points,
                              CollectorColour colour) implements Gauge {
        @Override
        public void encode(OutPacket out) {
            out.encodeInt(charge);
            out.encodeInt(leftGate == null ? NO_GATE : leftGate.getVal());
            out.encodeInt(rightGate == null ? NO_GATE : rightGate.getVal());
            out.encodeInt(points);
            out.encodeInt(colour.getVal());
        }
    }

    /** Field 222: 3 ints. A charge below 1 makes the client cancel its held condenser laser (0x143196120). */
    public record Phase2Gauge(int charge, int defeatCount, int maxDefeatCount) implements Gauge {
        @Override
        public void encode(OutPacket out) {
            out.encodeInt(charge);
            out.encodeInt(defeatCount);
            out.encodeInt(maxDefeatCount);
        }
    }

    public static OutPacket gauge(Gauge gauge) {
        OutPacket out = new OutPacket(OutHeader.ERDA_SPECTRUM_GAUGE);
        gauge.encode(out);
        return out;
    }
}
