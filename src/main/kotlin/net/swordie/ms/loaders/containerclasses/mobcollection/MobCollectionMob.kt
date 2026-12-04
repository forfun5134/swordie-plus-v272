package net.swordie.ms.loaders.containerclasses.mobcollection

/** One monster in a Monster Collection group. */
class MobCollectionMob {

    var groupPosition: Int = 0

    var regionPosition: Int = 0

    var mobTemplateId: Int = 0

    var type: Int = 0

    constructor()

    constructor(groupPosition: Int, regionPosition: Int, mobTemplateId: Int, type: Int) {
        this.groupPosition = groupPosition
        this.regionPosition = regionPosition
        this.mobTemplateId = mobTemplateId
        this.type = type
    }

    /** the "Monster Collection" filler slot rather than a real monster */
    val isPlaceholder: Boolean
        get() = type == TYPE_PLACEHOLDER

    companion object {
        /** mobCollection.img mob "type": a normal monster, an elite one, and the "Monster Collection" filler slot. */
        const val TYPE_NORMAL: Int = 0
        const val TYPE_ELITE: Int = 2
        const val TYPE_PLACEHOLDER: Int = 8
    }
}
