package net.swordie.ms.client.character.quest

import net.swordie.ms.loaders.DataTable
import net.swordie.ms.world.field.Field
import net.swordie.ms.world.field.Portal
import java.util.function.Supplier

/**
 * The portal a quest's transferField puts the player at: Quest.wz Act names it next to the field
 * (resources/data/quest-transfer-portals.tsv, made by tools/gen_quest_transfer_portals.py). Without a name, or when the
 * map has no such portal, the player arrives at the map's start portal.
 */
object QuestTransferPortals {

    private const val START_PORTAL = "sp"

    private val NAMES: Supplier<Map<Long, String>> = DataTable.cached("quest-transfer-portals") { t ->
        val map = HashMap<Long, String>()
        for (r in t.rows()) {
            map[key(r.i("quest"), r.i("step"), r.i("field"))] = r.str("portal")
        }
        map.toMap()
    }

    const val START_STEP: Int = 0

    @JvmStatic
    internal fun key(questId: Int, step: Int, fieldId: Int): Long =
        (questId.toLong() * 2 + step) * 1_000_000_000L + fieldId

    @JvmStatic
    internal fun name(questId: Int, step: Int, fieldId: Int): String? = NAMES.get()[key(questId, step, fieldId)]

    /**
     * @param step 0 = the quest's start, 1 = its completion
     * @return the portal of the field the quest's transferField names, else the field's start portal
     */
    @JvmStatic
    fun portal(field: Field, questId: Int, step: Int): Portal? {
        val portalName = name(questId, step, field.getId())
        val portal = if (portalName == null) null else field.getInfo().getPortalByName(portalName)
        return portal ?: field.getInfo().getPortalByName(START_PORTAL)
    }
}
