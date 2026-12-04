package net.swordie.ms.client.soulcollection

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.loaders.SoulCollectionData

/**
 * Created on 02/07/2021.
 *
 * @author Asura
 */
class SoulCollectionEntry : Encodable {
    private var id: Int = 0
    private var boss: Int = 0
    private var flag: Int = 0

    constructor()

    /** @param boss the book's page (SoulCollectionData) */
    constructor(boss: Int, flag: Int) {
        this.boss = boss
        this.flag = flag
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getBoss(): Int = boss

    fun setBoss(boss: Int) {
        this.boss = boss
    }

    fun getFlag(): Int = flag

    fun setFlag(flag: Int) {
        this.flag = flag
    }

    /** @return true once every soul of the page is in */
    fun isComplete(): Boolean {
        val slots = SoulCollectionData.getSlotCount(getBoss())
        val all = (1 shl slots) - 1
        return slots > 0 && (getFlag() and all) == all
    }

    override fun hashCode(): Int = getBoss().hashCode()

    override fun equals(obj: Any?): Boolean = obj is SoulCollectionEntry && obj.getBoss() == getBoss()

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getBoss())
        outPacket.encodeInt(getFlag())
    }
}
