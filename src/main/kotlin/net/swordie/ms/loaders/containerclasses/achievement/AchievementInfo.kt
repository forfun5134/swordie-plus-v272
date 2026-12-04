package net.swordie.ms.loaders.containerclasses.achievement

/** One achievement from the data files: its name, score and description. */
class AchievementInfo(val id: Int) {

    @JvmField
    var name: String? = null

    @JvmField
    var score: Int = 0

    @JvmField
    var desc: String? = null
}
