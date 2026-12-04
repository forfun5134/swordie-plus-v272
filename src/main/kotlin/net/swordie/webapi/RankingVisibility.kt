package net.swordie.webapi

import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.webapi.site.SiteData

object RankingVisibility {

    @JvmField
    val VISIBLE_SQL: String = "AND " + shown("c") + " "

    @JvmStatic
    fun shown(characterAlias: String): String = "COALESCE(" + characterAlias + ".rankinghidden, 0) = 0"

    @JvmStatic
    fun owner(charId: Int): Int? {
        val rows = DatabaseManager.queryRows("SELECT userid AS userId FROM characters WHERE id = ?", charId)
        val value = if (rows.isEmpty()) null else rows[0]["userId"]
        return if (value is Number) value.toInt() else null
    }

    @JvmStatic
    fun set(charId: Int, hidden: Boolean) {
        DatabaseManager.executeUpdate(
            "UPDATE characters SET rankinghidden = ? WHERE id = ?",
            if (hidden) 1 else 0, charId
        )
        SiteData.clearCache()
    }
}
