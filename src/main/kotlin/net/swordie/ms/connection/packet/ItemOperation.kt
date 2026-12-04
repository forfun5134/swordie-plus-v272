package net.swordie.ms.connection.packet

import net.swordie.ms.client.character.items.Item
import net.swordie.ms.enums.InventoryOperation

/**
 * One move/add/remove of an inventory slot, held back until the change is done (see
 * [net.swordie.ms.client.character.Char.changeInventoryInOneUpdate]).
 *
 * The fields are `@JvmField`s under their Java names because the packet code and the held-operation list read them
 * directly (`op.type`, `op.newPos`), not through accessors.
 */
class ItemOperation(
    @JvmField var type: InventoryOperation?,
    @JvmField var item: Item?,
    @JvmField var pos: Short,
    @JvmField var newPos: Short
) {
    constructor() : this(null, null, 0, 0)
}
