package moe.maple.miho

import moe.maple.miho.foothold.Foothold
import moe.maple.miho.line.ImmutableLine
import moe.maple.miho.line.Line
import moe.maple.miho.line.MutableLine
import moe.maple.miho.line.Line.Companion.max
import moe.maple.miho.line.Line.Companion.min
import moe.maple.miho.line.length
import moe.maple.miho.point.MutablePoint
import moe.maple.miho.point.PackedPoint
import moe.maple.miho.point.Point
import moe.maple.miho.rect.MutableRect
import moe.maple.miho.rect.PackedRect
import moe.maple.miho.rect.Rect
import moe.maple.miho.space.PhysicalSpace2D
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * The geometry the maps depend on: points, lines and rectangles, and the values the server reads out of them.
 *
 * These run against the Kotlin implementation; they describe the behaviour the rest of the server needs (a mob's
 * spawn point, a foothold's chain, a clip test), not the implementation.
 */
class GeometryTest {

    @Test
    fun `point of gives coordinates and copy is a distinct equal instance`() {
        val point = Point.of(3, -4)
        assertEquals(3, point.x)
        assertEquals(-4, point.y)
        assertEquals(Point.of(3, -4), point)
        val copy = point.copy()
        assertNotSame(point, copy)
        assertEquals(point, copy)
    }

    @Test
    fun `equality compares the coordinates`() {
        assertEquals(Point.of(1, 2), Point.of(1, 2))
        assertEquals(Point.of(1, 2), MutablePoint.of(1, 2))
        assertEquals(MutablePoint.of(1, 2), Point.of(1, 2), "equality is symmetric")
        assertNotEquals(Point.of(1, 2), Point.of(1, 3))
        assertNotEquals(Point.of(1, 2), null)
    }

    @Test
    fun `hash code is the cantor pairing of the coordinates`() {
        // (x + y) * (x + y + 1) / 2 + x, as the Java implementation had it
        assertEquals((3 + 5) * 9 / 2 + 3, Point.of(3, 5).hashCode())
    }

    @Test
    fun `distance rounds the same way as the java original`() {
        // 3-4-5: exact
        assertEquals(5, Point.distance(0, 0, 3, 4))
        // (1,1) -> sqrt(2) = 1.41: the integer root, plus one only when the real distance is longer than the root
        assertEquals(2, Point.distance(0, 0, 1, 1))
        // (2,2) -> sqrt(8) = 2.82: rounds up
        assertEquals(3, Point.distance(0, 0, 2, 2))
        assertEquals(Point.distance(0, 0, 3, 4), Point.of(0, 0).distance(Point.of(3, 4)))
    }

    @Test
    fun `mutable point moves in place while point copies`() {
        val mutable = MutablePoint.of(10, 10)
        mutable.plus(2, 3)
        assertEquals(12, mutable.x)
        assertEquals(13, mutable.y)
        mutable.minus(2, 3)
        assertEquals(MutablePoint.of(10, 10), mutable)

        val immutable = Point.of(10, 10)
        val moved = Point.of(immutable.x + 1, immutable.y)
        assertEquals(10, immutable.x)
        assertEquals(11, moved.x)
    }

    @Test
    fun `packed points survive a round trip including negatives`() {
        val packed = PackedPoint.of(-12, 300)
        assertEquals((-12).toShort(), PackedPoint.x(packed))
        assertEquals(300.toShort(), PackedPoint.y(packed))
        assertEquals(PackedPoint.of(-12, 300), packed)
    }

    @Test
    fun `line side tests use the map's downward y axis`() {
        val floor = Line.of(0, 100, 200, 100)
        // y grows downwards: a point at y = 50 is above the floor
        assertTrue(floor.above(100, 50), "a smaller y is above the line")
        assertTrue(floor.below(100, 150), "a greater y is below the line")
        assertFalse(floor.above(100, 150))
        assertTrue(floor.contains(50, 100))
        assertFalse(floor.contains(50, 101))
    }

    @Test
    fun `line of point and end keeps both coordinates`() {
        val line = ImmutableLine(Point.of(1, 2), Point.of(3, 4))
        assertEquals(1, line.x1)
        assertEquals(2, line.y1)
        assertEquals(3, line.x2)
        assertEquals(4, line.y2)
        assertEquals(Point.of(1, 2), line.start)
        assertEquals(Point.of(3, 4), line.end)
    }

    @Test
    fun `closest point on a segment is clamped to its ends`() {
        val line = Line.of(0, 0, 10, 0)
        assertEquals(Point.of(0, 0), line.closest(Point.of(-5, 5)))
        assertEquals(Point.of(10, 0), line.closest(Point.of(50, 5)))
        val middle = line.closest(Point.of(5, 10))
        assertEquals(5, middle.x)
        assertEquals(0, middle.y)
    }

    @Test
    fun `path visits both ends`() {
        val visited = mutableListOf<Point>()
        Line.of(0, 0, 3, 0).path { x, y -> visited.add(Point.of(x, y)) }
        assertEquals(Point.of(0, 0), visited.first())
        assertEquals(Point.of(3, 0), visited.last())
    }

    @Test
    fun `line bounds start from the origin as the java version did`() {
        // Every positive coordinate, so the (0, 0) seed does not matter.
        assertEquals(Point.of(10, 20), Line.max(Line.of(0, 0, 10, 5), Line.of(2, 20, 4, 3)))
        assertEquals(Point.of(0, 0), Line.min(Line.of(0, 0, 10, 5)))
    }

    @Test
    fun `rectangle containment follows the x y width height box`() {
        val rect = Rect.of(10, 20, 30, 40)
        assertTrue(rect.contains(10, 20))
        assertTrue(rect.contains(39, 59))
        assertFalse(rect.contains(40, 59), "the right edge is open")
        assertFalse(rect.contains(39, 60), "the bottom edge is open")
        assertEquals(25, rect.cx)
        assertEquals(40, rect.cy)
    }

    @Test
    fun `rectangle of two points covers both plus a border`() {
        val rect = Rect.of(Point.of(0, 0), Point.of(10, 10))
        assertEquals(-1, rect.x)
        assertEquals(-1, rect.y)
        assertEquals(12, rect.width)
        assertEquals(12, rect.height)
        assertTrue(rect.contains(0, 0))
        assertTrue(rect.contains(10, 10))
    }

    @Test
    fun `cohen sutherland clipping finds a crossing segment and rejects a far one`() {
        val rect = Rect.of(0, 0, 100, 100)
        assertTrue(rect.intersects(-10, 50, 110, 50), "a segment through the middle")
        assertTrue(rect.intersects(50, 50, 50, 50), "a point inside")
        assertFalse(rect.intersects(200, 200, 300, 300), "a segment outside")
        assertFalse(rect.intersects(-50, 50, -10, 50), "a segment to the left")
    }

    @Test
    fun `cohen sutherland clips on the left edge without looping forever`() {
        // The Java version assigned xmax when clipping to the left edge, which never shrank the segment; a segment
        // crossing the left edge used to hang. It has to return now.
        val rect = Rect.of(0, 0, 100, 100)
        assertTrue(rect.intersects(-20, 40, 20, 40))
        assertTrue(rect.intersects(-20, -20, 20, 20))
    }

    @Test
    fun `mutable rectangle unions and recentres`() {
        val rect = MutableRect.of(0, 0, 10, 10)
        rect.union(Rect.of(20, 20, 10, 10))
        assertEquals(0, rect.x)
        assertEquals(30, rect.width)
        assertEquals(30, rect.height)
        rect.center(15, 15)
        assertEquals(0, rect.x)
        assertEquals(0, rect.y)
    }

    @Test
    fun `packed rectangle round trips`() {
        val packed = PackedRect.of(5, 6, 7, 8)
        assertEquals(5.toShort(), PackedRect.x(packed))
        assertEquals(6.toShort(), PackedRect.y(packed))
        assertEquals(7.toShort(), PackedRect.w(packed))
        assertEquals(8.toShort(), PackedRect.h(packed))
        assertTrue(PackedRect.contains(packed, 5, 6))
        assertFalse(PackedRect.contains(packed, 12, 6))
    }

    @Test
    fun `packed rectangle of two points uses the y of the minimum point`() {
        // The Java version passed mnx - 1 as the y coordinate too; the fix has to show in the result.
        val packed = PackedRect.of(PackedPoint.of(0, 100), PackedPoint.of(10, 200))
        assertEquals((-1).toShort(), PackedRect.x(packed))
        assertEquals(99.toShort(), PackedRect.y(packed))
        assertEquals(12.toShort(), PackedRect.w(packed))
        assertEquals(102.toShort(), PackedRect.h(packed))
    }

    @Test
    fun `foothold slope and wall flags`() {
        assertTrue(Foothold.of(1, 0, 0, 0, 0, 0, 0, 10, 10).isSlope)
        assertFalse(Foothold.of(1, 0, 0, 0, 0, 0, 0, 10, 0).isSlope)
        assertTrue(Foothold.of(1, 0, 0, 0, 0, 0, 0, 0, 10).isWall)
        assertFalse(Foothold.of(1, 0, 0, 0, 0, 0, 0, 10, 0).isWall)
    }

    @Test
    fun `foothold identity ignores its position`() {
        val a = Foothold.of(7, 1, 2, 3, 4, 0, 0, 10, 0)
        val b = Foothold.of(7, 1, 2, 3, 4, 50, 50, 60, 50)
        assertEquals(a, b, "the same foothold moved is still the same foothold")
        assertEquals(a.hashCode(), b.hashCode())
        assertNotEquals(a, Foothold.of(8, 1, 2, 3, 4, 0, 0, 10, 0))
    }

    @Test
    fun `a sloped foothold is under a point standing on or above it`() {
        // The Java version negated the slope test, which flipped the answer for every sloped foothold.
        val slope = Foothold.of(1, 0, 0, 0, 0, 0, 0, 100, 100)
        assertTrue(slope.above(50, 50), "on the segment: the point stands on it")
        assertFalse(slope.below(50, 50), "on the segment is not under it")
        assertTrue(slope.above(50, 20), "the point above the segment can fall onto it")
        assertTrue(slope.below(50, 80), "the point under the segment")
        assertFalse(slope.above(50, 80), "the foothold is not under a point that is already below it")
        assertFalse(slope.above(500, 50), "outside the x span")
    }

    @Test
    fun `the side test does not depend on the segment's direction`() {
        val forward = Foothold.of(1, 0, 0, 0, 0, 0, 0, 100, 50)
        val backward = Foothold.of(2, 0, 0, 0, 0, 100, 50, 0, 0)
        for (point in listOf(Point.of(50, 10), Point.of(50, 25), Point.of(50, 40))) {
            assertEquals(forward.above(point), backward.above(point), "above at $point")
            assertEquals(forward.below(point), backward.below(point), "below at $point")
        }
    }

    @Test
    fun `the space finds the floor under a point`() {
        val floor = Foothold.of(1, 0, 0, 0, 0, 0, 100, 200, 100)
        val ledge = Foothold.of(2, 0, 0, 1, 0, 150, 0, 250, 0)
        val space = PhysicalSpace2D.ofBST(arrayOf(floor, ledge))

        // a point above the ledge (y = 0) stands on the ledge, not on the floor further down
        assertEquals(2, space.getFootholdUnderneath(160, -20)?.id)
        // past the ledge's right end: the floor below takes over
        assertEquals(1, space.getFootholdUnderneath(260, -20)?.id)
        // a point above both footholds has the floor under it
        assertEquals(1, space.getFootholdUnderneath(100, 40)?.id)
        // an exact hit on the segment counts
        assertEquals(1, space.getFootholdUnderneath(100, 100)?.id)
        // a point already under the floor has no floor under it
        assertNull(space.getFootholdUnderneath(100, 140))
    }

    @Test
    fun `the space ignores walls`() {
        val wall = Foothold.of(1, 0, 0, 0, 0, 100, 0, 100, 100)
        val floor = Foothold.of(2, 0, 0, 0, 0, 0, 100, 200, 100)
        val space = PhysicalSpace2D.ofBST(arrayOf(wall, floor))
        assertEquals(2, space.getFootholdUnderneath(100, 50)?.id)
    }

    @Test
    fun `the space bounds contain its footholds`() {
        val a = Foothold.of(1, 0, 0, 0, 0, -50, 100, 50, 100)
        val b = Foothold.of(2, 0, 0, 0, 0, 60, 0, 90, 0)
        val space = PhysicalSpace2D.ofBST(arrayOf(a, b))
        assertTrue(space.isInBounds(0, 50))
        assertTrue(space.isInBounds(-50, 100))
        assertFalse(space.isInBounds(-500, 100))
        assertFalse(space.isInBounds(0, 700))
    }

    @Test
    fun `the space streams every foothold once`() {
        val footholds = (0 until 40).map { i ->
            Foothold.of(i, 0, 0, 0, 0, i * 50, (i % 5) * 30, i * 50 + 40, (i % 5) * 30)
        }.toTypedArray()
        val space = PhysicalSpace2D.ofBST(footholds)
        val ids = space.map { it.id }.sorted().toTypedArray()
        assertContentEquals(footholds.map { it.id }.sorted().toTypedArray(), ids)
    }

    @Test
    fun `a fallback supplies a foothold when none is underneath`() {
        val floor = Foothold.of(1, 0, 0, 0, 0, 0, 100, 200, 100)
        val space = PhysicalSpace2D.ofBST(arrayOf(floor))
        assertSame(floor, space.getFootholdUnderneath(5000, 5000) { floor })
    }
}
