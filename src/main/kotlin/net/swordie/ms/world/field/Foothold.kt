package net.swordie.ms.world.field

import net.swordie.ms.util.Position
import net.swordie.ms.util.Util

/** One foothold of a map: the segment between (x1, y1) and (x2, y2), plus where it links. */
class Foothold(
    private var id: Int,
    private var layerId: Int,
    private var groupId: Int,
    private var x1: Int,
    private var y1: Int,
    private var x2: Int,
    private var y2: Int,
    private var next: Int,
    private var prev: Int,
    private var force: Int,
) {

    constructor(id: Int, layerId: Int, groupId: Int) : this(id, layerId, groupId, 0, 0, 0, 0, 0, 0, 0)

    private var forbidFallDown: Boolean = false
    private var cantGo: Boolean = false

    fun getLayerId(): Int = layerId

    fun setLayerId(layerId: Int) {
        this.layerId = layerId
    }

    fun getGroupId(): Int = groupId

    fun setGroupId(groupId: Int) {
        this.groupId = groupId
    }

    fun getX1(): Int = x1

    fun setX1(x1: Int) {
        this.x1 = x1
    }

    fun getY1(): Int = y1

    fun setY1(y1: Int) {
        this.y1 = y1
    }

    fun getX2(): Int = x2

    fun setX2(x2: Int) {
        this.x2 = x2
    }

    fun getY2(): Int = y2

    fun setY2(y2: Int) {
        this.y2 = y2
    }

    fun getNext(): Int = next

    fun setNext(next: Int) {
        this.next = next
    }

    fun getPrev(): Int = prev

    fun setPrev(prev: Int) {
        this.prev = prev
    }

    fun getForce(): Int = force

    fun setForce(force: Int) {
        this.force = force
    }

    fun isForbidFallDown(): Boolean = forbidFallDown

    fun setForbidFallDown(forbidFallDown: Boolean) {
        this.forbidFallDown = forbidFallDown
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun deepCopy(): Foothold {
        val copy = Foothold(id, layerId, groupId, x1, y1, x2, y2, next, prev, force)
        copy.setForbidFallDown(isForbidFallDown())
        copy.setCantGo(cantGo())
        return copy
    }

    override fun toString(): String =
        "Id: " + getId() + ", Start = " + Position(x1, y1) + ", End = " + Position(x2, y2)

    /**
     * Gets the y value of this Foothold according to a given x value.
     * @param x the x where the y should correspond to
     * @return the y such that (x,y) lies on this Foothold
     */
    fun getYFromX(x: Int): Int {
        // interpolate between the two foothold ends for the y value below pos.x
        val startX = getX1()
        val spanX = getX2() - startX
        val relX = x - startX
        val perc = relX.toDouble() / spanX.toDouble()
        return Math.ceil(getY1() + perc * (getY2() - getY1())).toInt()
    }

    /**
     * Gets the x value of this Foothold according to a given y value.
     * @param y the y where the x should correspond to
     * @return the x such that (x,y) lies on this Foothold
     */
    fun getXFromY(y: Int): Int {
        val startY = getY1()
        val spanY = getY2() - startY
        val relY = y - startY
        val perc = relY.toDouble() / spanY.toDouble()
        return Math.ceil(getX1() + perc * (getX2() - getX1())).toInt()
    }

    /**
     * Gets a random Position that is part of this Foothold.
     * @return the randomly generated Position.
     */
    fun getRandomPosition(): Position {
        val randX = Util.getRandom(getX1(), getX2())
        return Position(randX, getYFromX(randX))
    }

    /**
     * Gets a random Position that is part of the foothold with minimum distance between edges and the position
     * @param edgeDistance the distance the position at least has to be from foothold edges
     * @return the randomly generated Position.
     */
    fun getRandomPositionFromEdges(edgeDistance: Int): Position {
        val position: Position
        if (getX1() + edgeDistance < getX2() - edgeDistance) {
            val randX = Util.getRandom(getX1() + edgeDistance, getX2() - edgeDistance)
            position = if (xIsInFoothold(randX)) {
                Position(randX, getYFromX(randX))
            } else {
                getRandomPosition()
            }
        } else {
            position = getRandomPosition()
        }

        return position
    }

    /**
     * Checks whether or not this Foothold is a wall (i.e., vertical)
     * @return whether or not this Foothold is a wall
     */
    fun isWall(): Boolean = getX1() == getX2()

    fun xIsInFoothold(x: Int): Boolean = getX1() < x && x < getX2()

    /**
     * This foothold as the Kotlin geometry type (moe.maple.miho.foothold.Foothold) the space index holds.
     *
     * Kotlin reaches the companion factory directly; the generated `FootholdKt.of(...)` static the Java code called is
     * what that companion compiles to, so Java callers see the same thing.
     */
    fun toMoe(): moe.maple.miho.foothold.Foothold =
        moe.maple.miho.foothold.Foothold.of(getId(), getLayerId(), getGroupId(), getPrev(), getNext(), getX1(), getY1(), getX2(), getY2())

    fun cantGo(): Boolean = cantGo

    fun setCantGo(cantGo: Boolean) {
        this.cantGo = cantGo
    }
}
