package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.security.MessageDigest
import java.security.NoSuchAlgorithmException
import java.util.Arrays

/**
 * The MD5 checksum of the skill and mob WZ files, XORed together: a one-line check of whether a data set is the one the
 * server expects.
 */
object FileMd5 {

    private val WZ_TO_CHECK = arrayOf("Skill", "Mob")

    @JvmStatic
    @Throws(NoSuchAlgorithmException::class)
    fun createChecksum(fileBytes: ByteArray): ByteArray {
        val complete = MessageDigest.getInstance("MD5")
        complete.update(fileBytes, 0, fileBytes.size)
        return complete.digest()
    }

    @JvmStatic
    @Throws(IOException::class, NoSuchAlgorithmException::class)
    fun main(args: Array<String>) {
        val wzDir = File(ServerConstants.WZ_DIR)
        if (!wzDir.exists()) {
            return
        }
        val arr = ByteArray(16)
        val files = wzDir.listFiles() ?: return
        for (file in files.sortedBy { it.name }) {
            for (str in WZ_TO_CHECK) {
                if (file.name.contains(str) && !file.name.contains("Taming")) {
                    val bytes = Files.readAllBytes(file.toPath())
                    val checkSum = createChecksum(bytes)
                    Util.xor(arr, checkSum)
                }
            }
        }
        println("Md5 = " + Arrays.toString(arr)) // hardcode-ok
    }
}
