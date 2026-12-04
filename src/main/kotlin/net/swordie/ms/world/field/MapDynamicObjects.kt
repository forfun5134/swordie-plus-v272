package net.swordie.ms.world.field

import net.swordie.ms.ServerConstants
import net.swordie.ms.jwzlib.WzFile
import net.swordie.ms.jwzlib.WzObject
import net.swordie.ms.jwzlib.WzProperty
import org.apache.logging.log4j.LogManager
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap

/**
 * A map's named dynamic objects (Map.wz &lt;layer&gt;/obj/n with dynamic 1 and a name): the platforms and parts the
 * client shows, hides or moves by name (FOOT_HOLD_APPEAR, FIELD_DYNAMIC_OBJ_VISIBLE), layer by layer in Map.wz order;
 * read once per map.
 */
object MapDynamicObjects {
    private val log = LogManager.getLogger(MapDynamicObjects::class.java)
    private const val LAYERS = 8
    private val CACHE = ConcurrentHashMap<Int, List<DynamicObject>>()
    private val PLATFORMS = ConcurrentHashMap<Int, List<Platform>>()

    /** start = the object's state when the map loads; piece = the foothold piece it carries. */
    @JvmRecord
    data class DynamicObject(
        val name: String,
        val layer: Int,
        val x: Int,
        val y: Int,
        val start: Int,
        val piece: Int,
    )

    /** A dynamic object with the foothold of its piece on its layer (x1 <= x2, at y). */
    @JvmRecord
    data class Platform(val `object`: DynamicObject, val x1: Int, val x2: Int, val y: Int) {
        fun centerX(): Int = Math.floorDiv(x1 + x2, 2)
    }

    @JvmStatic
    fun of(fieldId: Int): List<DynamicObject> =
        CACHE.computeIfAbsent(fieldId) { read(it) }!!

    /** The dynamic objects that carry a foothold piece of their own layer, with that foothold; read once per map. */
    @JvmStatic
    fun platforms(fieldId: Int): List<Platform> =
        PLATFORMS.computeIfAbsent(fieldId) { readPlatforms(it) }!!

    private fun readPlatforms(fieldId: Int): List<Platform> {
        val res = ArrayList<Platform>()
        try {
            val map = mapImage(fieldId)
            val byLayer = HashMap<Int, Map<Int, IntArray>>()
            for (o in of(fieldId)) {
                val fh = byLayer.computeIfAbsent(o.layer) { footholdsByPiece(map, it) }!![o.piece]
                if (fh != null) {
                    res.add(Platform(o, Math.min(fh[0], fh[1]), Math.max(fh[0], fh[1]), fh[2]))
                }
            }
        } catch (e: Exception) {
            log.error("Could not read the platforms of map $fieldId", e)
        }
        return Collections.unmodifiableList(res)
    }

    private fun footholdsByPiece(map: WzObject<*, *>?, layer: Int): Map<Int, IntArray> {
        val byPiece = HashMap<Int, IntArray>()
        val fhs = map?.getChildByPath("foothold/$layer")
        if (fhs == null) {
            return byPiece
        }
        for (group in kids(fhs)) {
            for (fh in kids(group)) {
                byPiece[num(fh.getChild("piece"))] = intArrayOf(
                    num(fh.getChild("x1")), num(fh.getChild("x2")),
                    num(fh.getChild("y1"))
                )
            }
        }
        return byPiece
    }

    /** The map's own Map.wz image, read without the rest of Map.wz; null if there is none. */
    fun mapImage(fieldId: Int): WzObject<*, *>? =
        WzFile.image(
            ServerConstants.WZ_DIR + "/Map.wz",
            String.format("Map/Map%d/%09d.img", fieldId / 100_000_000, fieldId)
        )

    private fun read(fieldId: Int): List<DynamicObject> {
        return try {
            objectsOf(mapImage(fieldId))
        } catch (e: Exception) {
            log.error("Could not read the dynamic objects of map $fieldId", e)
            listOf()
        }
    }

    fun objectsOf(map: WzObject<*, *>?): List<DynamicObject> {
        val res = ArrayList<DynamicObject>()
        var layer = 0
        while (map != null && layer < LAYERS) {
            val objs = map.getChildByPath("$layer/obj")
            if (objs != null) {
                for (o in kids(objs)) {
                    val n = o.getChild("name")
                    if (num(o.getChild("dynamic")) != 0 && n is WzProperty<*>) {
                        res.add(
                            DynamicObject("" + n.getValue(), layer, num(o.getChild("x")),
                                num(o.getChild("y")), num(o.getChild("start")), num(o.getChild("piece")))
                        )
                    }
                }
            }
            layer++
        }
        return Collections.unmodifiableList(res)
    }

    /**
     * The children of a node. A `WzObject<*, *>`'s second type parameter is star-projected, so iterating it directly
     * yields `Any?` just as the Java's `WzObject<?, ?>` loop did; this does the cast once, where the Java loop's
     * `WzObject<?, ?>` variable was implicitly typed.
     */
    private fun kids(o: WzObject<*, *>): List<WzObject<*, *>> {
        val res = ArrayList<WzObject<*, *>>()
        for (child in o) {
            if (child is WzObject<*, *>) {
                res.add(child)
            }
        }
        return res
    }

    private fun num(node: Any?): Int = if (node is WzProperty<*>) node.getIntValue() else 0
}
