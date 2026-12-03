package net.swordie.ms.world.shop.cashshop

import net.swordie.ms.connection.OutPacket
import java.util.Objects
import javax.persistence.Column
import javax.persistence.Entity
import javax.persistence.EnumType
import javax.persistence.Enumerated
import javax.persistence.GeneratedValue
import javax.persistence.GenerationType
import javax.persistence.Id
import javax.persistence.Table

/**
 * @author Sjonnie
 * Created on 7/7/2018.
 */
@Entity
@Table(name = "cs_categories")
class CashShopCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private var id: Int = 0

    //idx: base = 1000000; favorite = +1000000; category = +10000; subcategory = +100 subsubcategory = +1 (odin)
    private var idx: Int = 0
    private var name: String? = null
    private var parentIdx: Int = 0

    @Column(name = "flag")
    @Enumerated(EnumType.ORDINAL)
    private var flag: Flag? = Flag.None
    private var stock: Int = 0

    fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getIdx())
        outPacket.encodeString(getName())
        outPacket.encodeInt(getParentIdx())
        outPacket.encodeInt(getFlag()?.ordinal ?: 0)
        outPacket.encodeInt(getStock())
    }

    fun getId(): Int = id

    fun setId(id: Int) {
        this.id = id
    }

    fun getIdx(): Int = idx

    fun setIdx(idx: Int) {
        this.idx = idx
    }

    fun getName(): String? = name

    fun setName(name: String?) {
        this.name = name
    }

    fun getParentIdx(): Int = parentIdx

    fun setParentIdx(parentIdx: Int) {
        this.parentIdx = parentIdx
    }

    fun getFlag(): Flag? = flag

    fun setFlag(flag: Flag?) {
        this.flag = flag
    }

    fun getStock(): Int = stock

    fun setStock(stock: Int) {
        this.stock = stock
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || javaClass != other.javaClass) return false
        val that = other as CashShopCategory
        return idx == that.idx && parentIdx == that.parentIdx
    }

    override fun hashCode(): Int = Objects.hash(idx, parentIdx)

    override fun toString(): String {
        return "CashShopCategory{" +
                "idx=" + idx +
                ", name='" + name + '\'' +
                ", parentIdx=" + parentIdx +
                '}'
    }

    enum class Flag {
        None,
        New,
        Hot,
    }
}
