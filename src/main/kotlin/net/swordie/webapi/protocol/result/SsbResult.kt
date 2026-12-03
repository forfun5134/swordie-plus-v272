package net.swordie.webapi.protocol.result

class SsbResult {

    @JvmField
    var ssb: Int = 0

    constructor()

    constructor(ssb: Int) {
        this.ssb = ssb
    }
}
