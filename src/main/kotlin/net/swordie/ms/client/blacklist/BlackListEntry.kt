package net.swordie.ms.client.blacklist

import java.util.Objects

/** One line of a character's blacklist: an individual character, or a whole guild. */
class BlackListEntry {

    var id: Int = 0
    var tab: Int = 0
    var targetName: String? = null
    var nickName: String? = null
    var chrId: Int = 0
    var guildId: Int = 0

    constructor()

    constructor(tab: Int, targetName: String?, nickName: String?, chrId: Int, guildId: Int) {
        this.tab = tab
        this.targetName = targetName
        this.nickName = nickName
        this.chrId = chrId
        this.guildId = guildId
    }

    fun isIndividualBlackListEntry(): Boolean = tab == 0

    fun isGuildBlackListEntry(): Boolean = tab == 1

    override fun hashCode(): Int = Objects.hash(tab, if (tab == 0) chrId else guildId)

    override fun equals(obj: Any?): Boolean {
        if (obj !is BlackListEntry) {
            return false
        }
        // They have different tabs (Individual | Guild)
        if (tab != obj.tab) {
            return false
        }
        // Both individual -> check chrId; both guild -> check guildId
        if (tab == 0) {
            return chrId == obj.chrId
        }
        if (tab == 1) {
            return guildId == obj.guildId
        }
        return false
    }
}
