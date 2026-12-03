package net.swordie.ms.enums

/**
 * Created on 2/28/2018.
 */
enum class InventoryOperation(private val v: Byte) {

    Add(0),
    UpdateQuantity(1),
    Move(2),
    Remove(3),
    ItemExp(4),
    Refresh(5), // 272 0x145fec360 case 5: the item replaces the one in its slot, or fills the slot
    PresetChange(6),
    UpdateBagPos(7),
    UpdateBagQuantity(8),
    BagRemove(9),
    BagToBag(10),
    BagNewItem(11),
    BagRemoveSlot(12);

    fun getVal(): Byte = v
}
