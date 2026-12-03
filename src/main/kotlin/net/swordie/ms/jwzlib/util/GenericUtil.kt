package net.swordie.ms.jwzlib.util

/**
 * Merges two maps into one [LinkedHashMap], the later entries winning.
 *
 * @author Brenterino
 */
object GenericUtil {

    // the Java took and returned raw Maps; the callers only ever pass and read String-keyed ones
    @JvmStatic
    fun <K, V> combineMaps(m1: Map<K, V>, m2: Map<K, V>): Map<K, V> {
        val ret = LinkedHashMap<K, V>()
        ret.putAll(m1)
        ret.putAll(m2)
        return ret
    }
}
