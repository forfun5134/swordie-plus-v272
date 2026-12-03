package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import net.swordie.ms.handlers.header.InHeader
import net.swordie.ms.handlers.header.OutHeader
import java.io.File
import java.io.FileNotFoundException
import java.io.PrintWriter

/**
 * Writes `properties/LP_<version>-<minor>.properties` and `CP_<version>-<minor>.properties`: the header names with their
 * numbers, for Wireshark ("Shark") dissectors.
 */
object SharkPropertyMaker {

    private fun createOutPropertyFile(output: File, objects: Array<OutHeader>) {
        try {
            PrintWriter(output).use { pw ->
                for (obj in objects) {
                    pw.println(String.format("%s = %d", obj, obj.value))
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    private fun createInPropertyFile(output: File, objects: Array<InHeader>) {
        try {
            PrintWriter(output).use { pw ->
                for (obj in objects) {
                    pw.println(String.format("%s = %d", obj, obj.value))
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        Util.makeDirIfAbsent("properties")
        createOutPropertyFile(
            File(String.format("properties/LP_%d-%s.properties", ServerConstants.VERSION, ServerConstants.MINOR_VERSION)),
            OutHeader.values(),
        )
        createInPropertyFile(
            File(String.format("properties/CP_%d-%s.properties", ServerConstants.VERSION, ServerConstants.MINOR_VERSION)),
            InHeader.values(),
        )
    }
}
