package net.swordie.ms.life.npc

class PlacedNpcTemplate {
    private var id: Int = 0
    private var npcid: Int = 0
    private var mapid: Int = 0
    private var x: Int = 0
    private var y: Int = 0
    private var cy: Int = 0
    private var rx0: Int = 0
    private var rx1: Int = 0
    private var fh: Int = 0

    constructor()

    constructor(
        npcid: Int,
        mapid: Int,
        x: Int,
        y: Int,
        cy: Int,
        rx0: Int,
        rx1: Int,
        fh: Int,
    ) {
        this.npcid = npcid
        this.mapid = mapid
        this.x = x
        this.y = y
        this.cy = cy
        this.rx0 = rx0
        this.rx1 = rx1
        this.fh = fh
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

    fun getX(): Int = x

    fun setX(x: Int) {
        this.x = x
    }

    fun getY(): Int = y

    fun setY(y: Int) {
        this.y = y
    }

    fun getCy(): Int = cy

    fun setCy(cy: Int) {
        this.cy = cy
    }

    fun getRx0(): Int = rx0

    fun setRx0(rx0: Int) {
        this.rx0 = rx0
    }

    fun getRx1(): Int = rx1

    fun setRx1(rx1: Int) {
        this.rx1 = rx1
    }

    fun getFh(): Int = fh

    fun setFh(fh: Int) {
        this.fh = fh
    }

    override fun toString(): String {
        return "PlacedNpcTemplate{" +
                "id=" + id +
                ", npcid=" + npcid +
                ", mapid=" + mapid +
                ", x=" + x +
                ", y=" + y +
                ", cy=" + cy +
                ", rx0=" + rx0 +
                ", rx1=" + rx1 +
                ", fh=" + fh +
                '}'
    }
}
