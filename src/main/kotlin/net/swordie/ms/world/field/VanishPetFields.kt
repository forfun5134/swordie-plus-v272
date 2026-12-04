package net.swordie.ms.world.field

import net.swordie.ms.loaders.DataTable

/**
 * Maps whose Map.wz info has vanishPet = 1 (resources/data/vanish-pet-fields.tsv): active pets aren't summoned into
 * them and return on the next map. The client keeps a pet it was sent there running (auto-buffs into a map that blocks
 * skills, holding its request lock), so the server doesn't send it.
 */
object VanishPetFields {

    @Volatile
    private var fields: Set<Int>? = null

    @JvmStatic
    fun vanishesPets(fieldId: Int): Boolean {
        var f = fields
        if (f == null) {
            f = HashSet()
            for (r in DataTable.read("vanish-pet-fields").rows()) {
                f.add(r.i("field"))
            }
            fields = f
        }
        return f.contains(fieldId)
    }

    @JvmStatic
    fun vanishesPets(field: Field?): Boolean = field != null && vanishesPets(field.id)
}
