package net.swordie.ms.life.npc

class RemovedNpcTemplate {
    private var id: Int = 0
    private var npcid: Int = 0
    private var mapid: Int = 0

    constructor()

    constructor(npcid: Int, mapid: Int) {
        this.npcid = npcid
        this.mapid = mapid
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getNpcid(): Int = npcid

    fun setNpcid(npcid: Int) {
        this.npcid = npcid
    }

    fun getMapid(): Int = mapid

    fun setMapid(mapid: Int) {
        this.mapid = mapid
    }

    override fun toString(): String {
        return "RemovedNpcTemplate{" +
                "id=" + id +
                ", npcid=" + npcid +
                ", mapid=" + mapid +
                '}'
    }
}
