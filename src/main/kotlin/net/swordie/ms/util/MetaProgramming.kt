package net.swordie.ms.util

import net.swordie.ms.ServerConstants
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat
import net.swordie.ms.connection.InPacket
import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.life.mob.MobStat
import net.swordie.ms.loaders.StringData
import org.apache.logging.log4j.LogManager
import java.io.File
import java.io.FileNotFoundException
import java.io.FileWriter
import java.util.Scanner

/**
 * Developer tools for turning decoded client strings (IDA listings, packet dumps) into server source: the remote/local
 * temporary-stat orders, the stat print-outs, the damage-skin scripts and the SSB suggestions.
 *
 * These are run by hand (`main` is [printMts]) and never from the server's start-up, which is why the file paths they
 * read point at the author's own scratch checkouts: they are the paths the decoded listings were saved under.
 *
 * The stat bits are still read out of the decoded text with the same string splits as before (", " then "[)]"), so the
 * listings these tools were written against keep working unchanged.
 */
object MetaProgramming {

    private val log = LogManager.getRootLogger()

    @JvmStatic
    fun makeRemoteOrder() {
        val file = File("D:\\Swordie\\Swordie\\resources\\tsm_decodes\\229_decodeForRemote.txt")
        val order = ArrayList<CharacterTemporaryStat>()
        val dups = ArrayList<CharacterTemporaryStat>()
        try {
            Scanner(file).use { scanner ->
                val num = 53
                var lastSeen = ""
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine()
                    if (line.contains("LOBYTE(v511) = CInPacket::Decode1(a3)")) {
                        break
                    }
                    if (line.contains("sub_98FCE0")) {
                        val bit = line.split(", ")[1].split("[)]")[0]
                        val cts = CharacterTemporaryStat.values().firstOrNull { it.bitPos == bit.toInt() }
                        if (cts == null) {
                            println("Could not find cts $bit") // hardcode-ok
                        } else {
                            if (order.contains(cts)) {
                                dups.add(cts)
                            }
                            order.add(cts)
                        }
                    }
                }
            }
            var i = 0
            for (cts in order) {
                print("$cts, ") // hardcode-ok
                if (i > 0 && i % 10 == 0) {
                    println() // hardcode-ok
                }
                if (i > 0 && i % 100 == 0) {
                    println() // hardcode-ok
                }
                i++
            }
            println("\r\n") // hardcode-ok
            println("DUPLICATES:") // hardcode-ok
            for (cts in dups) {
                println("$cts, ${cts.bitPos}") // hardcode-ok
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    /** Be sure to add `// END OF ORDER` where the extra encodes start. */
    @JvmStatic
    fun createSpecialEncodeCTSs() {
        val file = File("-Path-")
        val hasCTSString = "sub_909E20" // 209
        val extraEncodeStartString = "// END OF ORDER"

        val readCTSs = ArrayList<CharacterTemporaryStat>()
        val isEncode4 = ArrayList<CharacterTemporaryStat>()
        val isEncode1 = ArrayList<CharacterTemporaryStat>()
        val isNotEncodeReason = ArrayList<CharacterTemporaryStat>()
        val isNotEncodeAnything = ArrayList<CharacterTemporaryStat>()

        try {
            Scanner(file).use { scanner ->
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine()
                    if (line.contains(extraEncodeStartString)) {
                        break
                    }
                    if (line.contains(hasCTSString)) {
                        val bit = line.split(", ")[1].split("[)]")[0]
                        val cts = CharacterTemporaryStat.values().firstOrNull { it.bitPos == bit.toInt() }
                        if (cts == null) {
                            println("Could not find cts $bit") // hardcode-ok
                            continue
                        }
                        if (readCTSs.contains(cts) && cts != CharacterTemporaryStat.Poison) {
                            println("Found duplicate CTS: $cts") // hardcode-ok
                            continue
                        }
                        if (!readCTSs.contains(cts) && cts == CharacterTemporaryStat.Poison) {
                            // Poison's extra encode is done first
                            readCTSs.add(cts)
                            continue
                        }
                        readCTSs.add(cts)
                        val option = IntArray(2)
                        var counter = 0
                        if (scanner.nextLine().contains("{")) {
                            while (scanner.hasNextLine()) {
                                val nextLine = scanner.nextLine()
                                if (nextLine.contains("}")) {
                                    break
                                }
                                if (nextLine.contains("Decode")) {
                                    option[counter] = nextLine.split("Decode")[1].split("[(]")[0].toInt()
                                    counter++
                                }
                            }
                        }
                        when (option[0]) {
                            4 -> isEncode4.add(cts)
                            1 -> isEncode1.add(cts)
                        }
                        if (option[0] == 0 && option[1] == 0) {
                            isNotEncodeAnything.add(cts)
                        } else if (option[1] == 0) {
                            isNotEncodeReason.add(cts)
                        }
                    }
                }
            }
            println("[Remote]") // hardcode-ok
            println("\n\nIs Encode 4:") // hardcode-ok
            for (cts in isEncode4) {
                println("case $cts:") // hardcode-ok
            }
            println("\n\nIs Encode 1:") // hardcode-ok
            for (cts in isEncode1) {
                println("case $cts:") // hardcode-ok
            }
            println("\n\nIs Not Encode Reason:") // hardcode-ok
            for (cts in isNotEncodeReason) {
                println("case $cts:") // hardcode-ok
            }
            println("\n\nIs Not Encode Anything:") // hardcode-ok
            for (cts in isNotEncodeAnything) {
                println("case $cts:") // hardcode-ok
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    /** Be sure to add `// END OF ORDER` where the extra encodes start. */
    @JvmStatic
    fun makeLocalOrder() {
        val file = File("D:\\Swordie\\Swordie\\resources\\tsm_decodes\\decodeForLocal_221.txt")
        val order = ArrayList<CharacterTemporaryStat>()
        val hasCTSString = "sub_9533C0"
        val extraEncodeStartString = "// END OF ORDER"
        try {
            Scanner(file).use { scanner ->
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine()
                    if (line.contains(extraEncodeStartString)) {
                        break
                    }
                    if (line.contains(hasCTSString)) {
                        val bit = line.split(", ")[1].split("[)]")[0]
                        val cts = CharacterTemporaryStat.values().firstOrNull { it.bitPos == bit.toInt() }
                        if (cts == null) {
                            println("Could not find cts $bit") // hardcode-ok
                        } else {
                            order.add(cts)
                        }
                    }
                }
            }
            var i = 0
            for (cts in order) {
                print("$cts, ") // hardcode-ok
                i++
                if (i % 10 == 0) {
                    println() // hardcode-ok
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    @JvmStatic
    fun printCts() {
        val file2 = File("D:\\Swordie\\Swordie\\resources\\tsm_decodes\\232_decodeForLocal.txt")
        val arr1 = ArrayList<Int>()
        try {
            Scanner(file2).use { scanner ->
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine().replace("i64", "")
                    if (line.contains("sub_1406582C0")) {
                        val bitNum = line.split(", ")[1].split("[)]")[0]
                        print("$bitNum,") // hardcode-ok
                        arr1.add(bitNum.toInt())
                    }
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
        val ctss: List<CharacterTemporaryStat> = CharacterTemporaryStat.ORDER
        println() // hardcode-ok
        for (i in 1 until ctss.size) {
            val diff1 = ctss[i].bitPos - ctss[i - 1].bitPos
            val diff2 = arr1[i] - arr1[i - 1]
            if (diff1 != diff2) {
                System.out.printf( // hardcode-ok
                    "Different diff! %d -> %d (cts %s -> %s) (diff = %d), New = %d -> %d (diff = %d) | diffdiff = %d%n",
                    ctss[i - 1].bitPos, ctss[i].bitPos, ctss[i - 1], ctss[i], diff1,
                    arr1[i - 1], arr1[i], diff2, diff2 - diff1,
                )
            }
        }
    }

    @JvmStatic
    fun printMts() {
        val file2 = File("resources/mts_decodes/232_mts.txt")
        val arr1 = ArrayList(Util.makeSet(1, 2))
        try {
            Scanner(file2).use { scanner ->
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine()
                    if (line.contains("sub_1408DC030")) {
                        val bitNum = line.split(", ")[1].split("i64")[0]
                        if (!Util.isNumber(bitNum)) {
                            System.err.println("Could not determine bitNum by string: $bitNum") // hardcode-ok
                            continue
                        }
                        print("$bitNum,") // hardcode-ok
                        arr1.add(bitNum.toInt())
                    } else if (line.contains("end loop")) {
                        break
                    }
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
        val mtss: List<MobStat> = Util.makeList(*MobStat.values())
        println() // hardcode-ok
        for (i in 1 until mtss.size) {
            val diff1 = mtss[i].bitPos - mtss[i - 1].bitPos
            val diff2 = arr1[i] - arr1[i - 1]
            if (diff1 != diff2) {
                System.out.printf( // hardcode-ok
                    "Different diff! %d -> %d (mts %s -> %s) (diff = %d), New = %d -> %d (diff = %d)%n",
                    mtss[i - 1].bitPos, mtss[i].bitPos, mtss[i - 1], mtss[i], diff1,
                    arr1[i - 1], arr1[i], diff2,
                )
            }
        }
    }

    @JvmStatic
    fun checkSetField() {
        val file = File("D:\\MapleDev\\Docs\\Doodles\\setfield_v200.txt")
        try {
            Scanner(file).use { scanner ->
                while (scanner.hasNextLine()) {
                    val line = scanner.nextLine()
                    if (line.contains("if") && line.contains(" & ") && !line.contains("MEMORY")) {
                        println(line) // hardcode-ok
                    }
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    @JvmStatic
    fun checkCtsFromString() {
        val str = "00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 08 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 5E 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 01 16 00 00 00 00 02"
        val bArr = Util.getByteArrayByString(str)
        val inPacket = InPacket(bArr)
        inPacket.decodeInt()
        inPacket.decodeInt()
        for (i in 0 until CharacterTemporaryStat.length) {
            val mask = inPacket.decodeInt()
            for (cts in CharacterTemporaryStat.values()) {
                if (cts.pos == i && (cts.`val` and mask) != 0) {
                    ErrorLogger.logAsClientError(String.format("[Error] Contained stat %s", cts))
                }
            }
        }
    }

    @JvmStatic
    fun checkCtsFromUserEnterFieldString() {
        val str = "A0 74 00 00 ED 00 00 00 0A 00 49 64 6C 65 43 6F 66 66 65 65 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 0A 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 0A 20 00 00 10 00 80 41 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 30 00 00 00 00 00 80 22 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 14 06 00 80 86 62 02 1E 00 80 86 62 02 01 00 18 86 62 02 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 01 00 00 00 CB 26 73 02 14 00 00 00 35 BB C8 7E C0 B8 01 00 20 BF 02 00 00 00 00 00 00 00 00 00 01 00 00 00 CB 26 73 02 14 00 00 00 35 BB C8 7E C0 B8 01 00 20 BF 02 00 00 00 00 00 00 00 00 00 01 00 00 00 CD 26 73 02 FE FF FF FF 4D 0D 24 7F 81 E3 02 00 40 0D 03 00 00 00 00 00 00 00 00 00 01 00 00 00 ED 74 73 02 0F 00 00 00 AB 5F 39 DA 2F 3E 04 00 A0 BB 0D 00 00 00 00 00 00 00 00 00 01 00 00 00 00 00 00 00 3C 00 00 00 D9 37 77 00 C8 43 12 00 00 00 00 00 00 00 00 00 00 00 00 00 00 10 10 00 00 31 00 00 00 AE 01 00 00 01 03 C8 5E 00 00 A1 0F 00 00 00 EA 97 00 00 09 74 D1 10 00 05 7B 0D 10 00 07 A0 57 10 00 08 89 83 10 00 01 CA 4A 0F 00 31 DB 6E 11 00 32 08 47 11 00 0C 3D FC 10 00 35 9F 5C 19 00 40 81 1F 1A 00 40 83 1F 1A 00 40 82 1F 1A 00 40 84 1F 1A 00 40 85 1F 1A 00 0C BC FB 10 00 0C 61 FC 10 00 34 29 BB 11 00 33 AE 94 11 00 06 15 35 10 00 0B DC 87 17 00 0C F3 FB 10 00 04 31 C0 0F 00 0A 63 A4 14 00 3D BD 2C 12 00 38 6C 09 12 00 40 86 1F 1A 00 02 FE 72 0F 00 03 17 99 0F 00 11 D0 1E 11 00 11 1C 1F 11 00 FF 07 86 5F 10 00 01 86 53 0F 00 08 47 85 10 00 05 87 11 10 00 09 5C D4 10 00 FF FF FF 00 00 00 00 63 A4 14 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 25 05 00 00 FF FF FF FF 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 FF FF 00 00 00 00 E7 FD C4 FF 04 02 00 01 00 01 01 00 00 00 40 4B 4C 00 0B 00 42 72 6F 77 6E 20 4B 69 74 74 79 16 FC 6F 01 00 00 00 00 B1 02 75 FF 04 02 00 FF FF FF FF FF FF 00 00 00 00 01 02 00 00 00 40 4B 4C 00 0B 00 42 72 6F 77 6E 20 4B 69 74 74 79 17 FC 6F 01 00 00 00 00 7C 03 75 FF 05 02 00 FF FF FF FF FF FF 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 05 00 4B 61 70 70 61 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 FF FF FF FF FF 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00 00"
        val inPacket = InPacket(Util.getByteArrayByString(str))
        inPacket.decodeInt()
        inPacket.decodeInt()
        inPacket.decodeString()
        inPacket.decodeString()

        inPacket.decodeString()
        inPacket.decodeShort()
        inPacket.decodeByte()
        inPacket.decodeShort()
        inPacket.decodeByte()
        inPacket.decodeInt()
        inPacket.decodeInt()

        inPacket.decodeByte()
        inPacket.decodeInt()
        inPacket.decodeInt()
        inPacket.decodeInt()
        inPacket.decodeByte()
        inPacket.decodeInt()
        for (i in 0 until CharacterTemporaryStat.length) {
            val mask = inPacket.decodeInt()
            for (cts in CharacterTemporaryStat.values()) {
                if (cts.pos == i && (cts.`val` and mask) != 0) {
                    ErrorLogger.logAsClientError(String.format("[Error] Contained stat %s", cts.toString()))
                }
            }
        }
    }

    @JvmStatic
    fun checkMtsFromString() {
        val packet = "09 B1 D0 09 00 00 00 00 00 00 00 00 00 00 08 00 00 00 00 00 00 00 00 00 01 00 00 00 F1 00 02 00 3C 00 30 75 00 00 00 00 01"
        val bArr = Util.getByteArrayByString(packet)
        val inPacket = InPacket(bArr)
        inPacket.decodeInt()
        for (i in 0 until MobStat.LENGTH) {
            val mask = inPacket.decodeInt()
            for (mts in MobStat.values()) {
                if (mts.pos == i && (mts.`val` and mask) != 0) {
                    ErrorLogger.logAsClientError(String.format("[Error] Contained stat %s", mts.toString()))
                }
            }
        }
    }

    private fun checkItemIds() {
        DatabaseManager.init()
        StringData.loadItemStrings()

        val str = arrayOf(
            "Albedo Outfit",
            "Albedo Hairdo Hat",
            "Rem Outfit",
            "Rem Shoes",
            "Aqua Outfit",
            "Aqua Shoes",
            "Shalltear Outfit",
            "Shalltear Hairdo Hat",
            "Emilia Outfit",
            "Emilia Shoes",
            "Megumin Outfit",
            "Megumin Hairdo Hat",
            "Megumin Eye Patch",
            "Megumin Shoes",
            "Tanya Outfit",
            "Tanya Shoes",
            "Winter Aran",
            "Winter Aran Suit",
            "Winter Aran Cape",
            "Winter Aran Boots",
            "Maha the Polearm",
            "Evan Golden Wings",
            "Evan Golden Cape",
            "Evan Golden Suit",
            "Evan Golden Boots",
            "Dragon Master's Wand",
            "Split Luminous",
            "Chiaroscuro Luminous Cape",
            "Chiaroscuro Luminous Suit",
            "Chiaroscuro Luminous Shoes",
            "Shining Rod of Equilibrium",
            "Royal Mercedes Cape",
            "Royal Mercedes",
            "Royal Mercedes Suit",
            "Royal Mercedes Shoes",
            "Elven Monarch's Dual Bowguns",
            "Mystic Phantom Suit",
            "Mystic Phantom Shoes",
            "Mystic Phantom",
            "Mystic Phantom Cape",
            "Phantom's Cane",
            "Secret Shade Cape",
            "Secret Shade",
            "Secret Shade Suit",
            "Secret Shade Boots",
            "Forgotten Hero's Knuckle",
            "Chiken Hataroo",
            "Chiken Glovaroo",
            "Chiken Coataroo",
            "Cloud Prison",
            "Cat Hood",
            "Cherry Blossom Candy Cap",
            "Cherry Blossom Raincoat",
            "Cherry Blossom Boots",
            "Cherry Blossom Umbrella",
            "Rain of Blossoms",
            "Snowy Cherry Blossom Label Ring",
            "Frosty Cherry Blossom Chat Ring",
            "Crimson Fate Rosette",
            "Crimson Fate Topcoat",
            "Crimson Fate Shoes",
            "Crimson Fate Seal",
            "Crimson Fate Shoes",
            "Crimson Fate Mark",
            "Blood Oath Weapon",
            "Dinofrog Hat",
            "Dinofrog Outfit",
            "Dinofrog Shoes",
            "Purple Dinosaur Hat",
            "Purple Dinosaur Gloves",
            "Purple Dinosaur Onesie",
            "Purple Dinosaur Shoes",
            "Crispy Fried Hat",
            "Crispy Fried Outfit",
            "Red Cube Outfit",
            "Fishtail Rainbow Wig",
            "LEONARD Hood",
            "LEONARD Gloves",
            "LEONARD Onesie",
            "LEONARD's Leafy Greens",
            "LEONARD Label Ring",
            "LEONARD Chat Ring",
            "Seal Hat",
            "Seal Costume",
            "Harp Seal Doll Gloves",
            "Seal Pillow",
            "La Luna",
            "Gloomy Moonlight",
            "Moonlight Lamp",
            "Shining Moonwalkers",
            "Twinkling Startfield",
            "Le Luna",
            "Shining Moonlight",
            "Raindrop Raincoat",
            "Raindrop Boots",
            "Spring Rain Parasol",
            "Aerial Mystic Black Silk Ribbon",
            "Aerial Mystic Black Silk Hat",
            "Magic Star Dress",
            "Magic Star Cape",
            "Magic Star Suit",
            "Mellow Dino Head Wrap",
            "Mellow Dino Head Suit",
            "Sunny Dino Head Wrap",
            "Sunny Dino Head Suit",
            "Shimmering Starlight Attire",
            "Shimmering Starlight Pumps",
            "Misty Starlight",
            "Infinite Star Cluster",
            "Misty Fantasia",
            "Misty Nocturne",
            "Misty Moonlight",
            "Majestic Moonlight Attire",
            "Majestic Moonlight Oxfords",
            "Outsized Sailor Coat (Black & Ivory)",
            "Outsized Sailor Coat (White & Purple)",
            "Outsized Sailor Coat (Brown & Black)",
            "Outsized Sailor Coat (White & Red)",
            "Outsized Sailor Coat (Navy & White)",
            "Neckerchief Fascinator (Ivory)",
            "Neckerchief Fascinator (Purple)",
            "Neckerchief Fascinator (Black)",
            "Neckerchief Fascinator (Navy)",
            "Neckerchief Fascinator (Red)",
            "Red Rose Label Ring",
            "Red Rose Chat Ring",
            "White Cloud Label Ring",
            "White Cloud Quote Ring",
            "V Label Ring",
            "V Chat Ring",
            "Camellia's Sword Label Ring",
            "Camellia's Sword Chat Ring",
            "Camellia's Sword",
            "Wish Fulfiller Crossbody Tote",
            "Mu Young's Sword",
            "Frostblade Weapon",
            "Lotus's Lovey Doll",
            "Dinofrog",
            "Dew Parasol",
            "Nom Nom Oz",
            "Pouty Face",
            "Hangover Make-up",
            ">:3",
            "Black Eye Bandages",
            "Bandage Blindfold",
            "Politician Glasses",
            "Umbral Earrings",
            "Snow Bloom",
            "Whistling Wind",
            "Black Cat Beanie",
            "Black Ribbon Hairpin",
            "Golden Bell Dress",
            "Burning Ghost Wristband",
            "White Ghostly Cloth",
            "Plitz Skirt",
            "Oceanic Requiem Weapon",
            "Pasta",
            "Bacon",
            "Hamburger",
            "Rib Steak",
            "Parfait",
            "Squid",
            "Jailbreak Spoon",
            "Pixel Sword",
            "Casentino Rainbow Wig",
            "Windswept Rainbow Wig",
            "Rainbow Spore Wig",
            "Front Ponytail Rainbow Wig"
        )

        println(str.size) // hardcode-ok
        for (s in str) {
            val itemStr = StringData.getItemStringByName(s, true)
            for ((id, name) in itemStr) {
                println("$id // hardcode-ok; $name")
            }
        }
    }

    /** format: `<itemid> - <damageskinid>, <name>` */
    @JvmStatic
    fun makeDamageSkinScripts() {
        val str = "2431965 - 0, Basic Damage Skin\n" +
            "2433271 - 0, Basic Damage Skin\n" +
            "\t\n"

        Scanner(str).use { scanner ->
            while (scanner.hasNextLine()) {
                try {
                    val line = scanner.nextLine()
                    val split = line.split(" - ", limit = 2)
                    val itemId = split[0]
                    val split2 = split[1].split(", ")
                    val damageSkinId = split2[0]
                    val name = split2[1]
                    System.out.printf("{%s} {%s} {%s}%n", itemId, damageSkinId, name) // hardcode-ok
                    val prefix = if (itemId.startsWith("2")) "consume" else "cash"
                    val file = File(String.format("%s/item/%s_%s.py", ServerConstants.SCRIPT_DIR, prefix, itemId))
                    if (!file.exists() || file.length() == 0L) {
                        FileWriter(file).use { sw ->
                            sw.write(String.format("# %s\r\n", name))
                            sw.write(String.format("success = sm.addDamageSkin(%s)\r\n", itemId))
                            sw.write("if success:\r\n")
                            sw.write(
                                String.format(
                                    "\tsm.chat(\"The %s has been added to your account's damage skin collection.\")", name
                                )
                            )
                            sw.flush()
                        }
                    }
                } catch (e: Exception) {
                    System.err.println(e.message) // hardcode-ok
                    continue
                }
            }
        }
    }

    @JvmStatic
    fun convertSSBSuggestions() {
        // SSB suggestion convention/standard:
        //   <Set Name>
        //   <itemid> - <item name>
        val file = File("C:\\Users\\Bla\\Desktop\\new 2.txt")
        try {
            Scanner(file).use { scanner ->
                while (scanner.hasNextLine()) {
                    var line = scanner.nextLine()
                    val isItemLine = line.contains(" - ")
                    val isSetLine = line.contains(" Set") || line.contains(" set")
                    if (isItemLine) {
                        val split = line.split(" - ", limit = 2)
                        val itemId = split[0].toInt()
                        val itemName = split[1]
                        line = String.format("new DropInfo(%d, 1), // %s", itemId, itemName)
                    } else if (isSetLine) {
                        line = "\t\t\t// " + line
                    }
                    println(line) // hardcode-ok
                }
            }
        } catch (e: FileNotFoundException) {
            e.printStackTrace() // hardcode-ok
        }
    }

    @JvmStatic
    fun main(args: Array<String>) {
        printMts()
    }
}
