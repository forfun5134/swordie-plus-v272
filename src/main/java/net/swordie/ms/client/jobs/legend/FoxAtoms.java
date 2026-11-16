package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.character.skills.atom.secondatom.SecondAtom;
import net.swordie.ms.client.character.skills.info.SecondAtomInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;
import java.util.function.IntUnaryOperator;

/** The second atoms of Shade's Fox Spirits and Fox Marble Fusion, built from the skill's SecondAtom data. */
final class FoxAtoms {

    private static final int NO_TARGET = 0;

    private FoxAtoms() {
    }

    /** One Fox Spirit: the first extra position around the caster, hitting {@code attacks} times. */
    static SecondAtom spirit(IntSupplier objectIds, int chrId, int skillId, SecondAtomInfo sai, int attacks,
                             Position chrPos) {
        Position at = chrPos.deepCopy();
        if (!sai.getExtraPosList().isEmpty()) {
            at = at.add(Util.getRandomFromCollection(sai.getExtraPosList()));
        }
        return atom(objectIds.getAsInt(), chrId, skillId, sai, sai.getDataIndex(), 0, 0, attacks, at, List.of());
    }

    /**
     * The Fox Marble Fusion burst: one atom per spot, each a different shape of the SecondAtom's custom list and
     * each starting {@code indexDelay} ms after the one before, at distinct extra positions around the caster.
     */
    static List<SecondAtom> marble(IntSupplier objectIds, int chrId, int skillId, SecondAtomInfo sai, int count,
                                   int indexDelay, int attacks, Position chrPos) {
        return marble(objectIds, chrId, skillId, sai, count, indexDelay, attacks, chrPos, Util::getRandom);
    }

    /** {@code pick} gives an index from 0 to the number it is given, inclusive. */
    static List<SecondAtom> marble(IntSupplier objectIds, int chrId, int skillId, SecondAtomInfo sai, int count,
                                   int indexDelay, int attacks, Position chrPos, IntUnaryOperator pick) {
        List<Integer> shapes = new ArrayList<>(sai.getCustomList());
        List<Position> spots = new ArrayList<>(sai.getExtraPosList());
        List<SecondAtom> atoms = new ArrayList<>();
        for (int key = 0; key < count && !shapes.isEmpty() && !spots.isEmpty(); key++) {
            int shape = shapes.remove(pick.applyAsInt(shapes.size() - 1));
            Position at = chrPos.add(spots.remove(pick.applyAsInt(spots.size() - 1)));
            atoms.add(atom(objectIds.getAsInt(), chrId, skillId, sai, shape, key, key * indexDelay, attacks, at,
                    sai.getCustomList()));
        }
        return atoms;
    }

    private static SecondAtom atom(int objectId, int chrId, int skillId, SecondAtomInfo sai, int dataIndex, int key,
                                   int delay, int attacks, Position at, List<Integer> custom) {
        return new SecondAtom(objectId, dataIndex, key, chrId, NO_TARGET, skillId, sai.getCreateDelay() + delay,
                sai.getEnableDelay() + delay, sai.getRotate(), sai.getExpire(), sai.getRotate(), attacks, at, custom)
                .inOwnGroup();
    }
}
