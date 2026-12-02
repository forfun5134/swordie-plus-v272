package net.swordie.ms.util

import net.swordie.ms.client.character.Char
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.life.drop.Drop
import net.swordie.ms.world.field.Field
import java.awt.Point as AwtPoint

/**
 * An axis-aligned rectangle in map coordinates, given by its four edges: [left], [top], [right], [bottom]. The
 * bottom-right corner is inclusive, so a position on [right] or [bottom] counts as inside ([hasPositionInside]).
 *
 * Skill ranges, drop areas, portal areas and spawn boxes are all rectangles, which is why this class carries the
 * operations they need (moving, flipping, splitting into a grid, scaling) and encodes itself into packets.
 *
 * [moe.maple.miho.rect.Rect] is the equivalent geometry type on the Kotlin side; this one keeps the
 * `getLeft()`/`setLeft()` accessors that entities, packets and the ORM use.
 */
class Rect {

    var left: Int = 0
    var top: Int = 0
    var right: Int = 0
    var bottom: Int = 0

    constructor()

    constructor(left: Int, top: Int, right: Int, bottom: Int) {
        this.left = left
        this.top = top
        this.right = right
        this.bottom = bottom
    }

    constructor(lt: Position, rb: Position) : this(lt.x, lt.y, rb.x, rb.y)

    constructor(lt: AwtPoint, rb: AwtPoint) : this(lt.x, lt.y, rb.x, rb.y)

    /** The width of this rectangle, regardless of the corner order. */
    val width: Int get() = kotlin.math.abs(left - right)

    /** The height of this rectangle, regardless of the corner order. */
    val height: Int get() = kotlin.math.abs(top - bottom)

    /** Writes the four edges to [outPacket], in the order the client expects them. */
    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(left)
        outPacket.encodeInt(top)
        outPacket.encodeInt(right)
        outPacket.encodeInt(bottom)
    }

    /**
     * True when [position] is inside this rectangle. The edges themselves count as inside, which is what the drop and
     * portal checks rely on.
     *
     * A null position is not inside. (The position is declared nullable with a runtime check because the caller of the
     * original Java method passed null for an entity on a partial platform; Java keeps calling it with a plain
     * `Position`.)
     */
    @Suppress("SENSELESS_COMPARISON")
    fun hasPositionInside(position: Position?): Boolean {
        if (position == null) {
            return false
        }
        return position.x >= left && position.y >= top && position.x <= right && position.y <= bottom
    }

    /** This rectangle moved left by its width, i.e. mirrored around its left edge. */
    fun moveLeft(): Rect = Rect(left - width, top, left, bottom)

    /** This rectangle moved right by its width, i.e. mirrored around its right edge. */
    fun moveRight(): Rect = Rect(right, top, right + width, bottom)

    /** This rectangle moved up by its height, i.e. mirrored around its top edge. */
    fun moveUp(): Rect = Rect(left, top + height, right, top)

    /** This rectangle moved down by its height, i.e. mirrored around its bottom edge. */
    fun moveDown(): Rect = Rect(left, bottom, right, bottom - height)

    /** This rectangle mirrored horizontally around the x coordinate [x]. */
    fun horizontalFlipAround(x: Int): Rect =
        Rect(right - 2 * (right - x), top, left + 2 * (x - left), bottom)

    /** This rectangle moved by ([x], [y]). */
    fun move(x: Int, y: Int): Rect = Rect(left + x, top + y, right + x, bottom + y)

    fun deepCopy(): Rect = Rect(left, top, right, bottom)

    /** The four edges as one string, `[left, top, right, bottom]`. */
    override fun toString(): String = "[$left, $top, $right, $bottom]"

    /** A random position inside this rectangle, edges included. */
    fun getRandomPositionInside(): Position = Position(Util.getRandom(left, right), Util.getRandom(top, bottom))

    /**
     * Up to [count] rectangles of the size of [innerRect], laid out over this rectangle and then settled onto the
     * foothold under each of them.
     */
    fun getRandomRectsInside(field: Field, count: Int, innerRect: Rect): List<Rect> {
        val possibleRects = ArrayList(getPossibleRectsInside(innerRect))
        val randomRects = ArrayList<Rect>()

        var remaining = count
        while (remaining > 0 && possibleRects.isNotEmpty()) {
            val randomRect = Util.getRandomFromCollection(possibleRects)
            possibleRects.remove(randomRect)
            randomRects.add(randomRect)
            remaining--
        }

        // settle every rectangle on the foothold under it
        for (rect in randomRects) {
            val middle = rect.left + (rect.right - rect.left) / 2
            val bottom = rect.bottom
            val pos = Position(middle, bottom)
            var fh = field.findFootHoldBelow(pos)
            if (fh == null) {
                fh = field.findFootHoldBelow(pos.add(Position(0, -100)))
            }
            if (fh != null) {
                val fhY = fh.getYFromX(middle)
                rect.translateY(-(bottom - fhY))
            }
        }

        return randomRects
    }

    private fun translateY(diffY: Int) {
        top += diffY
        bottom += diffY
    }

    /** The grid of [innerRect]-sized rectangles that fits in this rectangle, row by row. */
    fun getPossibleRectsInside(innerRect: Rect): List<Rect> {
        val innerDeltaX = kotlin.math.abs(innerRect.left - innerRect.right)
        val innerDeltaY = kotlin.math.abs(innerRect.top - innerRect.bottom)

        val rects = ArrayList<Rect>()
        var cellLeft = left
        while (cellLeft + innerDeltaX <= right) {
            var cellTop = top
            while (cellTop + innerDeltaY <= bottom) {
                rects.add(Rect(cellLeft, cellTop, cellLeft + innerDeltaX, cellTop + innerDeltaY))
                cellTop += innerDeltaY
            }
            cellLeft += innerDeltaX
        }
        return rects
    }

    /** This rectangle scaled by [scalar] around its centre. */
    fun scaleLinear(scalar: Double): Rect {
        val deltaX = kotlin.math.abs(right - left) * (scalar - 1)
        val deltaY = kotlin.math.abs(bottom - top) * (scalar - 1)

        return Rect(
            (left - deltaX / 2).toInt(), (top - deltaY / 2).toInt(),
            (right + deltaX / 2).toInt(), (bottom + deltaY / 2).toInt(),
        )
    }

    /** Drops a marker on each corner of this rectangle in the character's field, and says where it is. */
    fun debugRect(chr: Char) {
        val field = chr.field

        val poses = ArrayList<Position>()
        poses.add(Position(left, top))
        poses.add(Position(left, bottom))
        poses.add(Position(right, top))
        poses.add(Position(right, bottom))

        for (pos in poses) {
            field.drop(Drop(0, 1000), pos, pos)
        }
        chr.chatMessage(toString())
    }
}
