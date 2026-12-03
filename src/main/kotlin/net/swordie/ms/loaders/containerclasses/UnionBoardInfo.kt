package net.swordie.ms.loaders.containerclasses

import net.swordie.ms.util.Position

/**
 * Created on 27-1-2020.
 *
 * @author Asura
 */
class UnionBoardInfo(private var gridSlotId: Int) {
    /** is a root position */
    private var startingPoint: Boolean = false

    /** is able to switch stat corresponding to that syn grid */
    private var changeable: Boolean = false

    /** Synergy Grid Type */
    private var groupIndex: Int = 0

    /** Level at which this grid slot is unlocked */
    private var openLevel: Int = 0

    /** position with respect to center of the grid */
    private var position: Position? = null

    fun getGridSlotId(): Int = gridSlotId

    fun setGridSlotId(gridSlotId: Int) {
        this.gridSlotId = gridSlotId
    }

    fun isStartingPoint(): Boolean = startingPoint

    fun setStartingPoint(startingPoint: Boolean) {
        this.startingPoint = startingPoint
    }

    fun isChangeable(): Boolean = changeable

    fun setChangeable(changeable: Boolean) {
        this.changeable = changeable
    }

    fun getGroupIndex(): Int = groupIndex

    fun setGroupIndex(groupIndex: Int) {
        this.groupIndex = groupIndex
    }

    fun getOpenLevel(): Int = openLevel

    fun setOpenLevel(openLevel: Int) {
        this.openLevel = openLevel
    }

    fun getPosition(): Position? = position

    fun setPosition(position: Position?) {
        this.position = position
    }
}
