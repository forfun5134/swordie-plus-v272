package net.swordie.ms.client.character.items

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.CharacterMutation
import net.swordie.ms.client.trunk.Trunk
import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.connection.db.IdAssigner
import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.connection.packet.WvsContext
import net.swordie.ms.constants.ItemConstants
import net.swordie.ms.enums.InvType
import net.swordie.ms.handlers.header.OutHeader
import net.swordie.ms.loaders.ItemData
import net.swordie.ms.loaders.containerclasses.ItemInfo
import net.swordie.ms.util.FileTime
import net.swordie.ms.world.HeroicRules
import java.io.Serializable
import java.util.EnumSet
import java.util.Objects

/**
 * GW_ItemSlotBase
 * Created on 11/23/2017.
 */
open class Item : TrackedObject, Serializable, Encodable {
    private var id: Long = 0

    private var inventory: Inventory? = null
    private var trunk: Trunk? = null

    @JvmField protected var itemId: Int = 0
    @JvmField protected var bagIndex: Int = 0
    @JvmField protected var cashItemSerialNumber: Long = 0
    @JvmField protected var dateExpire: FileTime? = FileTime.fromType(FileTime.Type.MAX_TIME)
    @JvmField protected var invType: InvType? = null
    @JvmField protected var type: Type? = null
    @JvmField protected var isCash: Boolean = false
    @JvmField protected var quantity: Int = 0
    private var lastSavedQuantity: Int? = null
    private var owner: String = ""
    private var init: Boolean = false

    /** Link item to BagItem */
    private var bagItemIndex: Int = -1
    private var forceSaveNextFlush: Boolean = false
    private var powerCrystalInfo: PowerCrystal? = null
    private var positionLocked: Boolean = false
    private var expCouponBoxState: Long = 0

    fun isTradable(): Boolean {
        if (ItemConstants.isBagItem(getItemId())) {
            return getBagItemIndex() == -1
        }
        val itemInfo = ItemData.getItemInfoByID(getItemId())
        // quest items (Item.wz quest=1) can't be traded either
        return itemInfo != null && !itemInfo.isTradeBlock() && !itemInfo.isAccountSharable() && !itemInfo.isQuest()
    }

    override fun getId(): Long = id

    /** @return whether a character, storage or the database can see this item; a new copy no one holds yet can't */
    private fun isShared(): Boolean = id != 0L || inventory != null || trunk != null

    override fun setId(id: Long) {
        this.id = id
    }

    fun getOwner(): String = owner

    fun setOwner(owner: String?) {
        this.owner = owner ?: ""
    }

    fun drop() {
        setBagIndex(0)
    }

    fun addQuantity(amount: Int) {
        if (amount > 0 && amount + getQuantity() > 0) {
            setQuantity(getQuantity() + amount)
        }
    }

    fun removeQuantity(amount: Int) {
        if (amount > 0) {
            setQuantity(Math.max(0, getQuantity() - amount))
        }
    }

    constructor()

    constructor(
        itemId: Int,
        bagIndex: Int,
        cashItemSerialNumber: Long,
        dateExpire: FileTime?,
        invType: InvType?,
        isCash: Boolean,
        type: Type?,
    ) {
        this.itemId = itemId
        this.bagIndex = bagIndex
        this.cashItemSerialNumber = cashItemSerialNumber
        this.dateExpire = dateExpire
        this.invType = invType
        this.isCash = isCash
        this.type = type
    }

    open fun deepCopy(): Item {
        val item = Item()

        item.setItemId(getItemId())
        item.setBagIndex(getBagIndex())
        item.setCashItemSerialNumber(getCashItemSerialNumber())
        item.setDateExpire(getDateExpire().deepCopy())
        item.setInvType(getInvType())
        item.setCash(isCash())
        item.setType(getType())
        item.setOwner(getOwner())
        item.setQuantity(getQuantity())
        item.setPowerCrystalInfo(getPowerCrystalInfo())
        item.setExpCouponBoxState(getExpCouponBoxState())

        return item
    }

    open fun getItemId(): Int = itemId

    open fun getBagIndex(): Int = bagIndex

    fun getBagIndexWithEquipped(): Int = if (getInvType() == InvType.EQUIPPED) -bagIndex else bagIndex

    open fun setBagIndex(bagIndex: Int) {
        val mutationLocked = CharacterMutation.lock(isShared() && CharacterMutation.guards(this))
        try {
            this.bagIndex = Math.abs(bagIndex)
        } finally {
            CharacterMutation.unlock(mutationLocked)
        }
    }

    open fun getCashItemSerialNumber(): Long = getId()

    open fun getDateExpire(): FileTime = dateExpire!!

    fun hasExpireDate(): Boolean = getDateExpire() != FileTime.fromType(FileTime.Type.MAX_TIME)

    open fun getInvType(): InvType? = invType

    open fun getType(): Type? = type

    open fun isCash(): Boolean = isCash || getInvType() == InvType.CASH

    /** Encodes the item with 0 in the byte after the bag, whatever the packet (the gachapon winner message). */
    fun encodeUnmarked(outPacket: OutPacket) {
        UNMARKED_ENCODE.set(true)
        try {
            encode(outPacket)
        } finally {
            UNMARKED_ENCODE.set(false)
        }
    }

    override fun encode(outPacket: OutPacket) {
        val itemId = getItemId()
        outPacket.encodeByte(getType()!!.getVal())
        // GW_ItemSlotBase
        outPacket.encodeInt(itemId)
        outPacket.encodeByte(isCash())
        if (isCash()) {
            outPacket.encodeLong(getId())
        }
        outPacket.encodeFT(getDateExpire())
        // a bag owner sends its bag; every other item -1 and 1, as GMS sends for equips, use, etc, cash items and pets
        outPacket.encodeInt(if (isBagItemOwner() && getBagItemIndex() >= 0) getBagItemIndex() else NO_BAG)
        outPacket.encodeByte(
            !UNMARKED_ENCODE.get()
                    && !UNMARKED_ITEM_PACKETS.contains(OutHeader.getOutHeaderByOp(outPacket.getHeader()))
        )
        if (getType() == Type.ITEM) { // bundle
            outPacket.encodeInt(getQuantity()) // nQuantity (v271: 4 bytes)
            outPacket.encodeString(getOwner(), 13) // sOwner (fixed length in v265)
            outPacket.encodeShort(
                ((if (isBagItemOwner()) OPENED_BAG_FLAG else NO_ATTRIBUTE_FLAGS).toInt() or
                        (if (isPositionLocked()) POSITION_LOCKED_FLAG else NO_ATTRIBUTE_FLAGS).toInt()).toShort()
            )
            outPacket.encodeByte(isWornTitle())
            if (ItemConstants.isThrowingStar(itemId) || ItemConstants.isBullet(itemId) ||
                ItemConstants.isFamiliar(itemId) || ItemConstants.isIntensePowerCrystal(itemId) ||
                itemId / 10000 == 288
            ) { // idk what the last one for is, there's no items that begin with this
                outPacket.encodeLong(getId()) // not id, basically an option
            }
            outPacket.encodeInt(0) // new 196
        }
    }

    private fun isWornTitle(): Boolean {
        val inventory = getInventory()
        val chr = inventory?.getChr()
        return chr != null && chr.getQuestManager() != null && chr.getNickItem() == getItemId()
    }

    open fun setItemId(itemId: Int) {
        this.itemId = itemId
    }

    fun setCashItemSerialNumber(cashItemSerialNumber: Long) {
        this.cashItemSerialNumber = cashItemSerialNumber
    }

    fun setDateExpire(dateExpire: FileTime?) {
        this.dateExpire = dateExpire
    }

    fun setInvType(invType: InvType?) {
        this.invType = invType
    }

    fun setType(type: Type?) {
        this.type = type
    }

    fun setCash(cash: Boolean) {
        isCash = cash
    }

    open fun getQuantity(): Int = quantity

    /** Database baseline, separate from legitimate unsaved stack merges or pickups. */
    fun getLastSavedQuantity(): Int = lastSavedQuantity ?: quantity

    override fun setLastSavedHash() {
        super.setLastSavedHash()
        lastSavedQuantity = quantity
    }

    fun setLastSavedHash(hash: Int, savedQuantity: Int) {
        super.setLastSavedHash(hash)
        lastSavedQuantity = savedQuantity
    }

    open fun setQuantity(quantity: Int) {
        val mutationLocked = CharacterMutation.lock(isShared() && CharacterMutation.guards(this))
        try {
            this.quantity = quantity
        } finally {
            CharacterMutation.unlock(mutationLocked)
        }
    }

    fun getBagItemIndex(): Int = bagItemIndex

    fun setBagItemIndex(bagItemIndex: Int) {
        this.bagItemIndex = bagItemIndex
    }

    /** Pinned with the Inventory window's lock button: sorting and gathering leave the item where it is. */
    fun isPositionLocked(): Boolean = positionLocked

    fun setPositionLocked(positionLocked: Boolean) {
        this.positionLocked = positionLocked
    }

    fun getExpCouponBoxState(): Long = expCouponBoxState

    fun setExpCouponBoxState(expCouponBoxState: Long) {
        this.expCouponBoxState = expCouponBoxState
    }

    fun isBagItemOwner(): Boolean = getBagItemIndex() >= 0 && ItemConstants.isBagItem(getItemId())

    fun isInBag(): Boolean = getBagIndex() >= 10000

    fun isNotInBag(): Boolean = getBagIndex() < 10000

    fun getBagIndexInBagItem(): Int {
        if (!isInBag()) {
            return getBagIndex()
        }
        return getBagIndex() % 100 - 1 // 10101 -> first slot in a bag
    }

    fun openBagItemFirstTime(chr: Char) { // create BagItemIndex  &  make untradable
        setBagItemIndex(chr.getNewBagItemIndex(getInvType()))
    }

    override fun toString(): String =
        "Id: " + getId() + ", ItemId: " + getItemId() + ", Qty: " + getQuantity() + ", InvType: " + getInvType() +
                ", BagIndex: " + getBagIndex()

    /**
     * Sends a packet to the given Char to show that this Item has updated.
     * @param chr The Char to give the update to
     */
    fun updateToChar(chr: Char) {
        val bagIndex = (if (getInvType() == InvType.EQUIPPED) -getBagIndex() else getBagIndex()).toShort()
        chr.write(WvsContext.inventoryOperation(true, false, net.swordie.ms.enums.InventoryOperation.Add, bagIndex, 0.toShort(), 0, this))
    }

    fun replaceInChar(chr: Char) {
        val statChangePoint: Byte = if (getInvType() == InvType.EQUIPPED) chr.nextStatChangePoint() else 0
        chr.write(WvsContext.inventoryReplace(getBagIndexWithEquipped().toShort(), this, statChangePoint))
    }

    fun assignId() {
        if (getId() == 0L) {
            init = true
            idAssigner!!.assignId(this)
        }
    }

    fun applyPsok(chr: Char): Boolean {
        if (!HeroicRules.allowsOrdinaryStorage(HeroicRules.type(chr), this)) {
            chr.chatMessage("Equipment cannot be transferred in a Heroic world.")
            chr.dispose()
            return false
        }
        val ii: ItemInfo? = ItemData.getItemInfoByID(getItemId())
        if (ii == null) {
            chr.chatMessage("Unknown item")
            chr.dispose()
            return false
        }

        if (ii.isAccountSharable() || !ii.isTradeBlock()) {
            chr.chatMessage("Item is tradable or account tradable.")
            chr.dispose()
            return false
        }

        val trunk = chr.getAccount().getTrunk()
        if (trunk.isFullItems()) {
            chr.chatMessage("Your storage is full.")
            chr.dispose()
            return false
        }

        if (!trunk.addItem(this, getQuantity())) return false
        chr.consumeItemFull(this)
        chr.chatMessage("The item has been moved into your storage.")

        return true
    }

    override fun equals(o: Any?): Boolean {
        if (this === o) return true
        if (o == null || javaClass != o.javaClass) return false
        val item = o as Item
        return id != 0L && id == item.id && itemId == item.itemId
    }

    override fun hashCode(): Int = Objects.hash(id, itemId)

    override fun isClean(): Boolean = !isForceSaveNextFlush() && super.isClean()

    override fun getTransactionalHash(): Int = Objects.hash(
        itemId, bagIndex, cashItemSerialNumber, dateExpire, invType, type, isCash, quantity, owner, bagItemIndex,
        if (inventory == null) -1 else inventory!!.getId(),
        if (trunk == null) -1 else trunk!!.getId(),
        if (powerCrystalInfo == null) -1 else powerCrystalInfo!!.getBossId(),
        if (powerCrystalInfo == null) -1 else powerCrystalInfo!!.getPlayerCount(),
        if (powerCrystalInfo == null) -1 else powerCrystalInfo!!.getPrice(),
        if (powerCrystalInfo == null) -1 else powerCrystalInfo!!.getObtainedDate(),
        positionLocked, expCouponBoxState
    )

    fun isAccountSharable(): Boolean {
        val ii = ItemData.getItemInfoByID(getItemId())
        return ii != null && ii.isAccountSharable()
    }

    fun isInit(): Boolean = init

    fun setInit(init: Boolean) {
        this.init = init
    }

    fun isForceSaveNextFlush(): Boolean = forceSaveNextFlush

    fun setForceSaveNextFlush(forceSaveNextFlush: Boolean) {
        this.forceSaveNextFlush = forceSaveNextFlush
    }

    fun getInventory(): Inventory? = inventory

    fun setInventory(inventory: Inventory?) {
        val mutationLocked = CharacterMutation.lock(isShared() && CharacterMutation.guards(this))
        try {
            this.inventory = inventory
            this.trunk = null
        } finally {
            CharacterMutation.unlock(mutationLocked)
        }
    }

    fun getTrunk(): Trunk? = trunk

    fun setTrunk(trunk: Trunk?) {
        this.trunk = trunk
        this.inventory = null
    }

    fun getPowerCrystalInfo(): PowerCrystal? = powerCrystalInfo

    fun setPowerCrystalInfo(powerCrystalInfo: PowerCrystal?) {
        this.powerCrystalInfo = powerCrystalInfo
    }

    enum class Type {
        EQUIP(1),
        ITEM(2),
        PET(3);

        private var `val`: Byte = 0

        constructor(`val`: Byte) {
            this.`val` = `val`
        }

        constructor(`val`: Int) : this(`val`.toByte())

        fun getVal(): Byte = `val`

        companion object {
            @JvmStatic
            fun getTypeById(id: Int): Type? = values().firstOrNull { it.getVal().toInt() == id }
        }
    }

    companion object {
        private const val NO_BAG = -1

        /** The flag GMS gives a bag once it is opened (0x08 untradable, with 0x04), in every packet that carries the bag. */
        private const val OPENED_BAG_FLAG: Short = 0x0C

        /** A bundle's attribute flags: none are kept for other items, as GMS sends for gachapon rewards. */
        private const val NO_ATTRIBUTE_FLAGS: Short = 0

        /** A bundle's attribute bit the Inventory window reads as pinned (272 0x140817070). */
        private const val POSITION_LOCKED_FLAG: Short = 0x1000

        /**
         * Packets that show a character's items whole (character data, character info), the Cash Shop's or a gachapon
         * result: GMS sends 0 in the byte after the bag there and 1 where an item comes into the inventory or a shop lists
         * it. What clears the 1 on GMS is unknown.
         */
        private val UNMARKED_ITEM_PACKETS: Set<OutHeader> = EnumSet.of(
            OutHeader.SET_FIELD, OutHeader.SET_CASH_SHOP,
            OutHeader.CHARACTER_INFO, OutHeader.CASH_SHOP_CASH_ITEM_RESULT, OutHeader.CASH_SHOP_SURPRISE_ITEM_RESULT,
            OutHeader.GACH_RESULT
        )
        private val UNMARKED_ENCODE: ThreadLocal<Boolean> = ThreadLocal.withInitial { false }
        private var idAssigner: IdAssigner<Item>? = null

        @JvmStatic
        fun setIdAssigner(idAssigner: IdAssigner<Item>?) {
            Item.idAssigner = idAssigner
        }
    }
}
