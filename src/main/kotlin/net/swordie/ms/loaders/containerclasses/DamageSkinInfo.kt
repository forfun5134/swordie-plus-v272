package net.swordie.ms.loaders.containerclasses

/**
 * Created on 06/04/2021.
 *
 * @author Asura
 */
class DamageSkinInfo(itemId: Int, dmgSkinId: Int, isUnit: Boolean) {
    private var itemId: Int = itemId
    private var dmgSkinId: Int = dmgSkinId
    private var unit: Boolean = isUnit

    fun getItemId(): Int = itemId

    fun setItemId(itemId: Int) {
        this.itemId = itemId
    }

    fun getDmgSkinId(): Int = dmgSkinId

    fun setDmgSkinId(dmgSkinId: Int) {
        this.dmgSkinId = dmgSkinId
    }

    fun isUnit(): Boolean = unit

    fun setUnit(unit: Boolean) {
        this.unit = unit
    }

    /** One line of the generated `put(...)` table the damage-skin dump prints. */
    fun toString(itemName: String): String = String.format(
        "put(%s, %d);  // %s%s%s",
        if (getItemId() == 0) "ITEM_ID" else getItemId().toString(),
        getDmgSkinId(),
        itemName,
        if (isUnit()) " [U]" else "",
        if (getItemId() == 0) " // TODO" else ""
    )
}
