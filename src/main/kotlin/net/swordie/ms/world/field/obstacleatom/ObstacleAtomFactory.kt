package net.swordie.ms.world.field.obstacleatom

import net.swordie.ms.enums.ObstacleAtomEnum
import net.swordie.ms.util.Util
import net.swordie.ms.world.field.Foothold
import java.util.HashSet

/**
 * Created on 08/07/2021.
 *
 * @author Asura
 */
object ObstacleAtomFactory {

    @JvmStatic
    fun createObstacleAtoms(
        e: ObstacleAtomEnum,
        allowedFootholds: List<Foothold>,
        fieldTop: Int,
        damage: Int,
        velocity: Int,
        angle: Int,
        chance: Int,
        amount: Int,
    ): Set<ObstacleAtomInfo> {
        val atomInfos: MutableSet<ObstacleAtomInfo> = HashSet()

        if (allowedFootholds.size <= 0) {
            return atomInfos
        }

        for (i in 0 until amount) {
            if (Util.succeedProp(chance)) {
                val fh = Util.getRandomFromCollection(allowedFootholds as Collection<Foothold>)
                if (fh == null) {
                    continue
                }
                atomInfos.add(createObstacleAtom(e, fh, fieldTop, damage, velocity, angle))
            }
        }

        return atomInfos
    }

    @JvmStatic
    fun createObstacleAtom(
        e: ObstacleAtomEnum,
        fh: Foothold,
        fieldTop: Int,
        damage: Int,
        velocity: Int,
        angle: Int,
    ): ObstacleAtomInfo {
        val randPosOnFh = fh.getRandomPosition()
        val adj = Math.abs(randPosOnFh.y - fieldTop)
        var length: Double = adj.toDouble() // hypothenuse = adjacent if angle = 0
        if (angle > 0) {
            length = Util.getHypothenuseViaCAH(angle, adj)
        }
        val startingPos = Util.getPositionTranslation(randPosOnFh, angle, length)

        return ObstacleAtomInfo(
            e.getType(), 1, startingPos, randPosOnFh, e.getHitBox(),
            damage, 0, 0, 0, 0, velocity + Util.getRandom(0, 3), length.toInt(),
            Util.convertDegreeToDumbFuckingNexonsWayOfDoingDegreesForObstacleAtoms(angle)
        )
    }
}
