package net.swordie.ms.world.field

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket

/**
 * @author Sjonnie
 * Created on 11/27/2018.
 */
class MapTaggedObject : Encodable {
    private var tag: String? = null
    private var visible: Boolean = false
    private var manual: Int = 0
    private var delay: Int = 0

    constructor(tag: String?, visible: Boolean) {
        this.tag = tag
        this.visible = visible
    }

    constructor(tag: String?, visible: Boolean, manual: Int, delay: Int) {
        this.tag = tag
        this.visible = visible
        this.manual = manual
        this.delay = delay
    }

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeString(getTag())
        outPacket.encodeByte(isVisible())
        outPacket.encodeInt(getManual())
        outPacket.encodeInt(getDelay())
    }

    fun getTag(): String? = tag

    fun setTag(tag: String?) {
        this.tag = tag
    }

    fun isVisible(): Boolean = visible

    fun setVisible(visible: Boolean) {
        this.visible = visible
    }

    fun getManual(): Int = manual

    fun setManual(manual: Int) {
        this.manual = manual
    }

    fun getDelay(): Int = delay

    fun setDelay(delay: Int) {
        this.delay = delay
    }
}
