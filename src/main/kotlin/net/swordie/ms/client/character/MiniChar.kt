package net.swordie.ms.client.character

/** A character as the mini-room and other lists name it: its id, name and job. */
class MiniChar {

    var id: Int = 0

    var name: String? = null

    var job: Int = 0

    var subJob: Int = 0

    constructor()

    constructor(chr: Char) {
        val cs = chr.getAvatarData().getCharacterStat()
        val al = chr.getAvatarData().getAvatarLook()

        id = chr.getId()
        name = cs.getName()
        job = cs.getJob()
        subJob = cs.getSubJob()
    }
}
