package net.swordie.ms.client.character

import net.swordie.ms.loaders.DataTable
import java.util.function.Supplier

/** Existing solo-server bloom pools, shared by the atomic Heroic item route. */
internal object HeroicMonsterblooms {

    @JvmRecord
    data class Profile(
        val fixed: Boolean,
        val consumeDuplicate: Boolean,
        val boxChance: Int,
        val mobs: List<Int>
    )

    private val TABLE: Supplier<Map<Int, Profile>> = DataTable.cached("heroic-monsterblooms") { t: DataTable ->
        val result = HashMap<Int, Profile>()
        for (row in t.rows()) {
            val mobs = row.str("mobs").split(",").stream()
                .map { s: String -> Integer.parseInt(s) }
                .filter { m: Int -> HeroicMonsterCollectionCatalog.contains(m) }
                .distinct().toList()
            val profile = Profile(
                row.i("fixed") == 1,
                row.i("consume_duplicate") == 1,
                row.i("box_chance"),
                mobs
            )
            if (mobs.isEmpty() || profile.fixed && mobs.size != 1 || profile.boxChance < 0 ||
                profile.boxChance > 100 || row.str("source_ref").isBlank() ||
                result.put(row.i("item_id"), profile) != null
            ) {
                throw IllegalArgumentException("Invalid Monsterbloom profile")
            }
        }
        result.toMap()
    }

    @JvmStatic
    fun get(item: Int): Profile? = TABLE.get()[item]
}
