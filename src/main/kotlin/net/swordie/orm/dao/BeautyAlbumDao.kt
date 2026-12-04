package net.swordie.orm.dao

import net.swordie.ms.client.character.BeautyAlbum
import net.swordie.ms.connection.db.DatabaseManager

/** Beauty Album slots and the dress-up look of a character (beauty_albums). */
class BeautyAlbumDao {

    fun byChar(charId: Int): BeautyAlbum {
        val album = BeautyAlbum(charId)
        val rows = DatabaseManager.queryRows(
            "SELECT haircap, facecap, skincap, hairs, faces, skins, dressface, " +
                "dresshair, dressskin, dresson FROM beauty_albums WHERE charid = ?", charId
        )
        if (rows.isEmpty()) {
            return album
        }
        val row = rows[0]
        album.setSlots(
            BeautyAlbum.HAIR,
            parse(row["hairs"] as String?, num(row["haircap"]), album.slots(BeautyAlbum.HAIR)!!.size, album.maxSlots(BeautyAlbum.HAIR))
        )
        album.setSlots(
            BeautyAlbum.FACE,
            parse(row["faces"] as String?, num(row["facecap"]), album.slots(BeautyAlbum.FACE)!!.size, album.maxSlots(BeautyAlbum.FACE))
        )
        album.setSlots(
            BeautyAlbum.SKIN,
            parse(row["skins"] as String?, num(row["skincap"]), album.slots(BeautyAlbum.SKIN)!!.size, album.maxSlots(BeautyAlbum.SKIN))
        )
        album.setDressFace(num(row["dressface"]))
        album.setDressHair(num(row["dresshair"]))
        album.setDressSkin(num(row["dressskin"]))
        album.setDressOn(num(row["dresson"]) != 0)
        return album
    }

    fun save(album: BeautyAlbum) {
        DatabaseManager.executeQuery(
            "INSERT INTO beauty_albums (charid, haircap, facecap, skincap, hairs, faces, " +
                "skins, dressface, dresshair, dressskin, dresson) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE haircap = VALUES(haircap), facecap = VALUES(facecap), " +
                "skincap = VALUES(skincap), hairs = VALUES(hairs), faces = VALUES(faces), " +
                "skins = VALUES(skins), dressface = VALUES(dressface), dresshair = VALUES(dresshair), " +
                "dressskin = VALUES(dressskin), dresson = VALUES(dresson)",
            album.getCharId(), album.slots(BeautyAlbum.HAIR)!!.size, album.slots(BeautyAlbum.FACE)!!.size,
            album.slots(BeautyAlbum.SKIN)!!.size, join(album.slots(BeautyAlbum.HAIR)!!),
            join(album.slots(BeautyAlbum.FACE)!!), join(album.slots(BeautyAlbum.SKIN)!!), album.getDressFace(),
            album.getDressHair(), album.getDressSkin(), if (album.isDressOn()) 1 else 0
        )
    }

    private fun num(o: Any?): Int = if (o is Number) o.toInt() else 0

    private fun join(arr: IntArray): String = arr.joinToString(",")

    /**
     * Reads a slot list. The capacity clamps to the album's own bounds, every slot starts empty (-1), and a slot that
     * doesn't parse keeps the -1 rather than dropping the rest of the list.
     */
    private fun parse(s: String?, cap: Int, min: Int, max: Int): IntArray {
        val n = Math.max(min, Math.min(max, cap))
        val arr = IntArray(n) { -1 }
        if (s != null && s.isNotEmpty()) {
            val parts = s.split(",")
            for (i in parts.indices) {
                if (i >= n) {
                    break
                }
                arr[i] = try {
                    parts[i].trim().toInt()
                } catch (e: NumberFormatException) {
                    arr[i]
                }
            }
        }
        return arr
    }
}
