package net.swordie.ms.util

import net.swordie.ms.client.character.Char
import net.swordie.ms.life.drop.Drop
import java.awt.Point as AwtPoint

/**
 * A point on a map, as the game sends it in packets: plain integer screen coordinates.
 *
 * The game's y axis points down. The Kotlin side of the rewrite uses [moe.maple.miho.point.Point] for geometry that
 * needs arithmetic ([toMoe]); this class is the mutable value holders that entities, packets and the ORM carry, so it
 * keeps the `getX()`/`setX()` accessors those call sites already use (the ORM looks its getters and setters up by
 * name).
 */
class Position {

    var x: Int = 0
    var y: Int = 0

    constructor(x: Int, y: Int) {
        this.x = x
        this.y = y
    }

    constructor() : this(0, 0)

    /** A position at the coordinates of an AWT point (what `java.awt.Rectangle` and the image code hand out). */
    constructor(value: AwtPoint) : this(value.x, value.y)

    constructor(other: Position) : this(other.x, other.y)

    fun deepCopy(): Position = Position(x, y)

    /** This position as the geometry type, [moe.maple.miho.point.Point]. */
    fun toMoe(): moe.maple.miho.point.Point = moe.maple.miho.point.Point.of(x, y)

    /** The same position moved by another one. */
    fun add(other: Position): Position = Position(x + other.x, y + other.y)

    /** The Manhattan distance to [other]: the sum of the differences of the coordinates. */
    fun manhattanDistanceTo(other: Position): Int = kotlin.math.abs(x - other.x) + kotlin.math.abs(y - other.y)

    /** The Euclidean distance to [other]. */
    fun distanceTo(other: Position): Double {
        val deltaX = if (x > other.x) x - other.x else other.x - x
        val deltaY = if (y > other.y) y - other.y else other.y - y
        return kotlin.math.sqrt((deltaX * deltaX + deltaY * deltaY).toDouble())
    }

    /**
     * This rectangle moved so that this position is where its bottom-left corner was: the rectangle a skill, a drop
     * or a portal covers around the entity that casts it.
     */
    fun getRectAround(rect: Rect): Rect =
        Rect(x + rect.left, y + rect.top, x + rect.right, y + rect.bottom)

    /** Drops a marker of value 100 at this position in the character's field. */
    fun show(chr: Char) {
        val position = Position(x, y)
        chr.field.drop(Drop(0, 100), position, position)
    }

    /** [show] with a single-unit marker, and the position itself in the chat. */
    fun debugPos(chr: Char) {
        val position = Position(x, y)
        chr.field.drop(Drop(0, 1), position, position)
        chr.chatMessage(toString())
    }

    /**
     * The position mirrored around the x coordinate [x]: on the other side of the reference point, the same distance
     * from it. [fromRightToLeft] says on which side this position is.
     */
    fun flipAround(x: Int, fromRightToLeft: Boolean): Position {
        val deltaX = kotlin.math.abs(this.x - x)
        return Position(if (fromRightToLeft) this.x - deltaX * 2 else this.x + deltaX * 2, y)
    }

    /** [x] and [y] as one string, `[x, y]`. */
    override fun toString(): String = "[$x, $y]"

    override fun equals(other: Any?): Boolean =
        other is Position && other.x == x && other.y == y

    override fun hashCode(): Int = java.util.Objects.hash(x, y)

    companion object {
        /** The position written as a data cell `x,y` (spaces allowed), or null for a blank cell. */
        @JvmStatic
        fun parse(cell: String): Position? {
            if (cell.isBlank()) {
                return null
            }
            val xy = cell.trim().split(",")
            return Position(xy[0].trim().toInt(), xy[1].trim().toInt())
        }

        /** The position mirrored over the y axis. */
        @JvmStatic
        fun flipY(position: Position): Position = Position(-position.x, position.y)

        /** The position mirrored over the x axis. */
        @JvmStatic
        fun flipX(position: Position): Position = Position(position.x, -position.y)

        /** The position turned 90 degrees clockwise: (x, y) becomes (y, -x). */
        @JvmStatic
        fun rotate90Clockwise(position: Position): Position = Position(position.y, -position.x)
    }
}
