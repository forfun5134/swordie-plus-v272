package net.swordie.ms.client.character.familiar

/** The badges a character has collected: which familiar ids, and one bit per slot in each of four badge words. */
class FamiliarBadgeInfo {

    private var familiars: MutableSet<Int>

    private var collectedMask: IntArray

    constructor() {
        familiars = HashSet()
        collectedMask = IntArray(4)
    }

    fun getCollectedMask(): IntArray = collectedMask

    fun setCollectedMask(collectedMask: IntArray) {
        this.collectedMask = collectedMask
    }

    /** Marks the familiar collected and its slot in the badge's word (the badge id picks the word). */
    fun addFamiliar(familiarId: Int, badgeId: Int, positionOfFamiliarId: Int) {
        familiars.add(familiarId)
        collectedMask[badgeId % 4] = collectedMask[badgeId % 4] or (1 shl positionOfFamiliarId)
    }
}
