package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import net.swordie.ms.loaders.StringData
import java.io.File
import java.io.FileNotFoundException
import java.util.Scanner

/**
 * Rewrites `sql/init/03_drops.sql` line by line with a `# <mob name> | <item name>` comment after each drop entry, so
 * the file can be read without looking the ids up.
 */
object MobDropEntryNamer {

    private fun start() {
        StringData.loadItemStrings()
        StringData.loadMobStrings()

        val file = File(ServerConstants.SQL_DIR + "/init/03_drops.sql")
        try {
            Scanner(file).use { s ->
                while (s.hasNextLine()) {
                    var line = s.nextLine()
                    val copyLine = line
                    if (line.contains("),") && !line.contains("#")) {
                        line = line.replace("(", "")
                        val split = line.split(",")
                        val mobId = split[0].strip()
                        val itemId = split[1].strip()
                        if (!Util.isNumber(mobId) || !Util.isNumber(itemId)) {
                            println(copyLine) // hardcode-ok
                            continue
                        }
                        val mobName = StringData.getMobStringById(mobId.toInt())
                        val itemName = StringData.getItemStringById(itemId.toInt())
                        val named = copyLine.stripTrailing().replace("%", "")
                        println(String.format("%s # %s | %s", named, mobName, itemName)) // hardcode-ok
                    } else {
                        println(copyLine) // hardcode-ok
                    }
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        start()
    }
}
