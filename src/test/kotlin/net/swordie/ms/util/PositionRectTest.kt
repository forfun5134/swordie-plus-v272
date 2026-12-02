package net.swordie.ms.util

import net.swordie.ms.util.container.Triple
import net.swordie.ms.util.container.Tuple
import java.awt.Point as AwtPoint
import java.beans.Introspector
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * The value types the packets, the entities and the ORM carry: [Position], [Rect], [Tuple], [Triple] and
 * [MethodResult].
 *
 * These are reached reflectively (the ORM finds `getX`/`setX` by name, the web API serialises the getters), so the
 * bean shape is part of the behaviour and is tested as such.
 */
class PositionRectTest {

    /** The four edges, for comparing rectangles (Rect keeps identity equality, as it always had). */
    private fun Rect.edges(): List<Int> = listOf(left, top, right, bottom)

    @Test
    fun `position keeps the coordinates and parses data cells`() {
        val position = Position(30, -12)
        assertEquals(30, position.x)
        assertEquals(-12, position.y)
        assertEquals("[30, -12]", position.toString())

        val parsed = Position.parse(" 30 , -12 ")
        assertEquals(position, parsed)
        assertNull(Position.parse("   "), "a blank cell has no position")
    }

    @Test
    fun `position equality uses the coordinates and a stable hash`() {
        assertEquals(Position(1, 2), Position(1, 2))
        assertEquals(Position(1, 2).hashCode(), Position(1, 2).hashCode())
        assertNotEquals(Position(1, 2), Position(1, 3))
        assertNotEquals(Position(1, 2), null)
        // used as a map key by MonsterCollection and friends
        val seen = HashMap<Position, String>()
        seen[Position(1, 2)] = "a"
        assertEquals("a", seen[Position(1, 2)])
    }

    @Test
    fun `position distance and arithmetic`() {
        val a = Position(10, 10)
        val b = Position(13, 14)
        assertEquals(5.0, a.distanceTo(b))
        assertEquals(7, a.manhattanDistanceTo(b))
        assertEquals(Position(23, 24), a.add(b))
        assertEquals(Position(7, 6), a.flipAround(13, true))
        assertEquals(Position(19, 6), a.flipAround(13, false))
    }

    @Test
    fun `position conversions and mirrors`() {
        val position = Position(4, 9)
        assertEquals(Position(4, 9), Position(AwtPoint(4, 9)))
        assertEquals(Position(4, 9), position.deepCopy())

        assertEquals(Position(-4, 9), Position.flipY(position))
        assertEquals(Position(4, -9), Position.flipX(position))
        assertEquals(Position(9, -4), Position.rotate90Clockwise(position))

        val moe = position.toMoe()
        assertEquals(4, moe.x)
        assertEquals(9, moe.y)
        assertEquals(moe.maple.miho.point.Point.of(4, 9), moe)
    }

    @Test
    fun `rect keeps the edges and measures across them`() {
        val rect = Rect(-10, -5, 20, 15)
        assertEquals(-10, rect.left)
        assertEquals(-5, rect.top)
        assertEquals(20, rect.right)
        assertEquals(15, rect.bottom)
        assertEquals(30, rect.width)
        assertEquals(20, rect.height)
        assertEquals("[-10, -5, 20, 15]", rect.toString())
        assertEquals(rect.edges(), rect.deepCopy().edges())
        assertTrue(rect !== rect.deepCopy(), "the copy is a new rectangle")
    }

    @Test
    fun `rect edges are inside`() {
        val rect = Rect(0, 0, 100, 50)
        assertTrue(rect.hasPositionInside(Position(0, 0)))
        assertTrue(rect.hasPositionInside(Position(100, 50)), "the bottom-right corner counts")
        assertTrue(rect.hasPositionInside(Position(50, 25)))
        assertFalse(rect.hasPositionInside(Position(-1, 25)))
        assertFalse(rect.hasPositionInside(Position(101, 25)))
        assertFalse(rect.hasPositionInside(null))
    }

    @Test
    fun `rect moves and mirrorings keep their sizes`() {
        val rect = Rect(0, 0, 10, 20) // width 10, height 20

        assertEquals(listOf(-10, 0, 0, 20), rect.moveLeft().edges())
        assertEquals(listOf(10, 0, 20, 20), rect.moveRight().edges())
        assertEquals(listOf(0, 20, 10, 0), rect.moveUp().edges())
        assertEquals(listOf(0, 20, 10, 0), rect.moveDown().edges())
        assertEquals(listOf(5, 5, 15, 25), rect.move(5, 5).edges())

        // mirrored around x = 5: left 0 -> 10, right 10 -> 0
        assertEquals(listOf(10, 0, 0, 20), rect.horizontalFlipAround(5).edges())
        for (moved in listOf(rect.moveLeft(), rect.moveRight(), rect.moveUp(), rect.moveDown())) {
            assertEquals(rect.width, moved.width, "width of $moved")
            assertEquals(rect.height, moved.height, "height of $moved")
        }
    }

    @Test
    fun `rect scales around its centre`() {
        val rect = Rect(0, 0, 10, 10)
        val scaled = rect.scaleLinear(2.0)
        // width 10 * (2 - 1) = 10, half of that on each side
        assertEquals(listOf(-5, -5, 15, 15), scaled.edges())
        assertEquals(20, scaled.width)
    }

    @Test
    fun `rect grid is the rows that fit`() {
        val outer = Rect(0, 0, 30, 20)
        val cells = outer.getPossibleRectsInside(Rect(0, 0, 10, 10))
        assertEquals(6, cells.size, "3 columns by 2 rows")
        assertEquals(listOf(0, 0, 10, 10), cells.first().edges())
        assertEquals(listOf(20, 10, 30, 20), cells.last().edges())
    }

    @Test
    fun `rect random position stays inside`() {
        val rect = Rect(-5, -5, 5, 5)
        repeat(50) {
            assertTrue(rect.hasPositionInside(rect.getRandomPositionInside()))
        }
    }

    @Test
    fun `rect encodes its four edges in order`() {
        // OutPacket.encodeInt is final, so read the bytes it writes: four little-endian ints.
        val rect = Rect(1, 2, 3, 4)
        val out = OutPacket(0.toShort())
        rect.encode(out)
        val bytes = out.data
        assertEquals(16, bytes.size)
        val written = (0 until 4).map { i ->
            (bytes[i * 4].toInt() and 0xFF) or ((bytes[i * 4 + 1].toInt() and 0xFF) shl 8) or
                ((bytes[i * 4 + 2].toInt() and 0xFF) shl 16) or ((bytes[i * 4 + 3].toInt() and 0xFF) shl 24)
        }
        assertEquals(listOf(1, 2, 3, 4), written)
    }

    @Test
    fun `the orm and the web api can still read the bean properties`() {
        // The ORM builds its statements from `getX`/`setX` found by name on the class.
        val positionProperties = Introspector.getBeanInfo(Position::class.java).propertyDescriptors.map { it.name }
        assertTrue("x" in positionProperties, "Position.x: $positionProperties")
        assertTrue("y" in positionProperties, "Position.y: $positionProperties")

        val rectProperties = Introspector.getBeanInfo(Rect::class.java).propertyDescriptors.map { it.name }
        for (name in listOf("left", "top", "right", "bottom", "width", "height")) {
            assertTrue(name in rectProperties, "Rect.$name: $rectProperties")
        }

        // and the setters really write through
        val rect = Rect()
        val left = Rect::class.java.getMethod("setLeft", Int::class.javaPrimitiveType!!)
        val right = Rect::class.java.getMethod("setRight", Int::class.javaPrimitiveType!!)
        left.invoke(rect, 4)
        right.invoke(rect, 9)
        assertEquals(4, rect.left)
        assertEquals(9, rect.right)
        assertEquals(5, rect.width)
    }

    @Test
    fun `tuple compares its values`() {
        assertEquals(Tuple(1, "a"), Tuple(1, "a"))
        assertEquals(Tuple(1, "a").hashCode(), Tuple(1, "a").hashCode())
        assertNotEquals(Tuple(1, "a"), Tuple(2, "a"))
        assertEquals(Tuple(null, null), Tuple<Int, String>(null, null))

        val tuple = Tuple(7, "x")
        assertEquals(7, tuple.left)
        assertEquals("x", tuple.right)

        val growing = Tuple(1, 2)
        growing.right = 3
        assertEquals(Tuple(1, 3), growing)
    }

    @Test
    fun `triple holds three values and starts empty`() {
        val empty = Triple<Int, Int, Int>()
        assertNull(empty.left)
        assertNull(empty.middle)
        assertNull(empty.right)

        val triple = Triple(1, "two", 3.0)
        assertEquals(1, triple.left)
        assertEquals("two", triple.middle)
        assertEquals(3.0, triple.right)
        assertEquals("(1, two, 3.0)", triple.toString())
    }

    @Test
    fun `method result carries either a value or a message`() {
        val ok = MethodResult("value")
        assertTrue(ok.isSuccess)
        assertEquals("value", ok.result)
        assertNull(ok.errorMessage)

        val failed = MethodResult<String>("nope")
        assertFalse(failed.isSuccess)
        assertNull(failed.result)
        assertEquals("nope", failed.errorMessage)

        val built = MethodResult.success("value")
        assertTrue(built.isSuccess)
        assertEquals("value", built.result)

        val wrapped = MethodResult.of<String>(null, "why")
        assertFalse(wrapped.isSuccess)
        assertEquals("why", wrapped.errorMessage)
    }
}
