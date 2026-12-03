package net.swordie.ms.jwzlib.common

import net.swordie.ms.jwzlib.WzObject
import net.swordie.ms.jwzlib.WzProperty
import java.awt.Point

/**
 * Typed reads out of a .wz tree, each with a `(property, default)` and a `(node, path, default)` form.
 *
 * `getProperty` follows UOL links, so a node that only points at another reads as the node it points at. The server
 * itself reads the tree by hand (it needs defaults per field), so nothing calls this today; it is kept complete
 * because it is the natural way to read a .wz and the Java API named these methods.
 *
 * @author Brenterino
 */
object WzDataTool {

    /** The property at [o] (following UOLs), if it has type [type]; null otherwise. */
    private fun getProperty(o: WzObject<*, *>?, type: WzProperty.Type): WzProperty<*>? {
        if (o is WzProperty<*>) {
            if (o.getPropertyType() == type) {
                return o
            } else if (o.getPropertyType() == WzProperty.Type.UOL) {
                var link = o.resolveLink(o.getValue() as String)
                while (link != null && link.getPropertyType() == WzProperty.Type.UOL) {
                    @Suppress("UNCHECKED_CAST")
                    link = link.getValue() as WzProperty<*>?
                }
                if (link != null && link.getPropertyType() == type) {
                    return link
                }
            }
        }
        return null
    }

    @JvmStatic
    fun getShort(obj: WzProperty<*>?, def: Short): Short {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.UNSIGNED_SHORT) {
            return obj.getValue() as Short
        }
        return def
    }

    @JvmStatic
    fun getShort(src: WzObject<*, *>, path: String, def: Short): Short =
        getShort(getProperty(src.getChildByPath(path), WzProperty.Type.UNSIGNED_SHORT), def)

    @JvmStatic
    fun getFloat(obj: WzProperty<*>?, def: Float): Float {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.BYTE_FLOAT) {
            return obj.getValue() as Float
        }
        return def
    }

    @JvmStatic
    fun getFloat(src: WzObject<*, *>, path: String, def: Float): Float =
        getFloat(getProperty(src.getChildByPath(path), WzProperty.Type.BYTE_FLOAT), def)

    @JvmStatic
    fun getInteger(obj: WzProperty<*>?, def: Int): Int {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.COMPRESSED_INTEGER) {
            return obj.getValue() as Int
        }
        return def
    }

    @JvmStatic
    fun getInteger(src: WzObject<*, *>, path: String, def: Int): Int =
        getInteger(getProperty(src.getChildByPath(path), WzProperty.Type.COMPRESSED_INTEGER), def)

    @JvmStatic
    fun getDouble(obj: WzProperty<*>?, def: Double): Double {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.DOUBLE) {
            return obj.getValue() as Double
        }
        return def
    }

    @JvmStatic
    fun getDouble(src: WzObject<*, *>, path: String, def: Double): Double =
        getDouble(getProperty(src.getChildByPath(path), WzProperty.Type.DOUBLE), def)

    @JvmStatic
    fun getString(obj: WzProperty<*>?, def: String?): String? {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.STRING) {
            return obj.getValue() as String
        }
        return def
    }

    @JvmStatic
    fun getString(src: WzObject<*, *>, path: String, def: String?): String? =
        getString(getProperty(src.getChildByPath(path), WzProperty.Type.STRING), def)

    @JvmStatic
    fun getVector(obj: WzProperty<*>?, def: Point?): Point? {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.VECTOR) {
            return obj.getValue() as Point
        }
        return def
    }

    @JvmStatic
    fun getVector(src: WzObject<*, *>, path: String, def: Point?): Point? =
        getVector(getProperty(src.getChildByPath(path), WzProperty.Type.VECTOR), def)

    /** The value as an int, whether it is stored as one or as a string holding one. */
    @JvmStatic
    fun getIntegerConvert(obj: WzProperty<*>?, def: Int): Int {
        val s = getString(obj, null) ?: return getInteger(obj, def)
        return Integer.valueOf(s)
    }

    @JvmStatic
    fun getIntegerConvert(src: WzObject<*, *>, path: String, def: Int): Int {
        val obj = src.getChildByPath(path)
        if (obj is WzProperty<*>) {
            return getIntegerConvert(obj, def)
        }
        return def
    }

    @JvmStatic
    fun getBoolean(src: WzObject<*, *>, path: String, def: Boolean): Boolean {
        val intVal = getInteger(src, path, -1)
        if (intVal == -1) {
            val sVal = getShort(src, path, (-1).toShort())
            if (sVal != (-1).toShort()) {
                return sVal > 0
            }
        } else {
            return intVal > 0
        }
        return def
    }

    @JvmStatic
    fun getPNG(obj: WzProperty<*>?, def: PNG?): PNG? {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.CANVAS) {
            return obj.getValue() as PNG
        }
        return def
    }

    @JvmStatic
    fun getPNG(src: WzObject<*, *>, path: String, def: PNG?): PNG? =
        getPNG(getProperty(src.getChildByPath(path), WzProperty.Type.CANVAS), def)

    @JvmStatic
    fun getMP3(obj: WzProperty<*>?, def: MP3?): MP3? {
        if (obj != null && obj.getPropertyType() == WzProperty.Type.SOUND) {
            return obj.getValue() as MP3
        }
        return def
    }

    @JvmStatic
    fun getMP3(src: WzObject<*, *>, path: String, def: MP3?): MP3? =
        getMP3(getProperty(src.getChildByPath(path), WzProperty.Type.SOUND), def)
}
