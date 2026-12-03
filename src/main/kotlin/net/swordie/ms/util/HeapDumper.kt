package net.swordie.ms.util

import net.swordie.ms.ServerConfig
import java.io.File
import java.lang.management.ManagementFactory
import java.time.LocalDateTime

/**
 * Writes a heap dump from inside the server, through the HotSpot diagnostic MBean. See
 * https://stackoverflow.com/questions/12295824/create-heap-dump-from-within-application-without-hotspotdiagnosticmxbean
 *
 * The file is named `<dir>/<fileName><LocalDateTime>.hprof`, and a name that already exists gets the next timestamp a
 * moment later; the dump directory is created when it is missing.
 */
object HeapDumper {

    private const val HOTSPOT_BEAN_NAME = "com.sun.management:type=HotSpotDiagnostic"

    @Volatile
    private var hotspotMBean: Any? = null

    /**
     * Call this from the application whenever the heap should be dumped.
     *
     * @param fileName base of the file name, the timestamp and `.hprof` are added
     * @param live whether only the live objects should be dumped
     */
    @JvmStatic
    fun dumpHeap(fileNameIn: String, live: Boolean) {
        var fileName = fileNameIn
        var exists = true
        while (exists) {
            val ldt = LocalDateTime.now()
            fileName = String.format("%s/%s%s.hprof", ServerConfig.HEAP_DUMP_DIR, fileName, ldt)
            exists = File(fileName).exists()
        }
        Util.makeDirIfAbsent(ServerConfig.HEAP_DUMP_DIR)
        initHotspotMBean()
        try {
            val clazz = Class.forName("com.sun.management.HotSpotDiagnosticMXBean")
            val m = clazz.getMethod("dumpHeap", String::class.java, Boolean::class.javaPrimitiveType)
            m.invoke(hotspotMBean, fileName, live)
        } catch (re: RuntimeException) {
            throw re
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }

    private fun initHotspotMBean() {
        if (hotspotMBean == null) {
            synchronized(HeapDumper::class.java) {
                if (hotspotMBean == null) {
                    hotspotMBean = getHotspotMBean()
                }
            }
        }
    }

    private fun getHotspotMBean(): Any {
        try {
            val clazz = Class.forName("com.sun.management.HotSpotDiagnosticMXBean")
            val server = ManagementFactory.getPlatformMBeanServer()
            return ManagementFactory.newPlatformMXBeanProxy(server, HOTSPOT_BEAN_NAME, clazz)
        } catch (re: RuntimeException) {
            throw re
        } catch (e: Exception) {
            throw RuntimeException(e)
        }
    }
}
