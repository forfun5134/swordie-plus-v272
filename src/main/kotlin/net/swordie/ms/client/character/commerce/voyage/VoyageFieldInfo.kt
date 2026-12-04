package net.swordie.ms.client.character.commerce.voyage

import net.swordie.ms.client.character.commerce.voyage.voyagefield.VoyageFieldType

/** What one commerce voyage field reports: its numbers, the route and how far the voyage got. */
class VoyageFieldInfo(@JvmField var type: VoyageFieldType?) {

    @JvmField
    var cost: Int = 0

    @JvmField
    var basicIncome: Int = 0

    @JvmField
    var bonusIncome: Int = 0

    @JvmField
    var duration: Int = 0

    @JvmField
    var shortenedDuration: Int = 0

    @JvmField
    var voyageId: Int = 0

    @JvmField
    var voyageCompletedAmount: Int = 0

    @JvmField
    var mobKills: Int = 0

    @JvmField
    var hordeTimerSec: Int = 0

    @JvmField
    var hideHordeTimer: Boolean = false
}
