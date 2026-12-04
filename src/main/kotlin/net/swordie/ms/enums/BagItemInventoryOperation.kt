package net.swordie.ms.enums

/**
 * Created on 04/05/2020.
 *
 * @author Asura
 */
enum class BagItemInventoryOperation(private val v: Int) {

    AddToBag(0),
    RemoveFromBag(1),
    AddToBagFirstPos(2),
    RemoveFromBagFirstPos(3);

    fun getVal(): Int = v

    companion object {
        @JvmStatic
        fun getByVal(`val`: Int): BagItemInventoryOperation? = values().firstOrNull { it.getVal().toInt() == `val` }
    }

}
