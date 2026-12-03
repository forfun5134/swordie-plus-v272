package net.swordie.ms.logging

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.connection.db.Saveable
import net.swordie.ms.connection.db.TrackedObject
import net.swordie.ms.loaders.StringData
import net.swordie.ms.util.FileTime
import java.util.Objects
import java.util.UUID

/**
 * One line of the trade log: an item or a sum of mesos moved from one character to another, by trade or by a drop that
 * someone else picked up. Written through `TrackedObject`, so a transaction that was already saved is skipped.
 *
 * The bean accessors are spelled out because `TradeTransactionDao` builds its query from them.
 */
class TradeTransaction : TrackedObject, Saveable {

    private var id: Long = 0

    var uuid: UUID? = null
    var fileTime: FileTime? = null
    var characterIdFrom: Int = 0
    var characterIdTo: Int = 0
    var characterNameFrom: String? = null
    var characterNameTo: String? = null
    var userIdFrom: Int = 0
    var userIdTo: Int = 0
    var itemId: Long = 0
    var templateItemId: Int = 0
    var description: String? = null
    var money: Long = 0
    var mapId: Int = 0
    var tradeTransactionType: TradeTransactionType? = null

    constructor()

    constructor(
        uuid: UUID?,
        fileTime: FileTime?,
        characterIdFrom: Int,
        characterIdTo: Int,
        characterNameFrom: String?,
        characterNameTo: String?,
        userIdFrom: Int,
        userIdTo: Int,
        itemId: Long,
        templateItemId: Int,
        description: String?,
        tradeTransactionType: TradeTransactionType?,
        mapId: Int,
    ) {
        this.uuid = uuid
        this.fileTime = fileTime
        this.characterIdFrom = characterIdFrom
        this.characterIdTo = characterIdTo
        this.characterNameFrom = characterNameFrom
        this.characterNameTo = characterNameTo
        this.userIdFrom = userIdFrom
        this.userIdTo = userIdTo
        this.itemId = itemId
        this.templateItemId = templateItemId
        this.description = description
        this.tradeTransactionType = tradeTransactionType
        this.mapId = mapId
    }

    constructor(
        uuid: UUID?,
        fileTime: FileTime?,
        characterIdFrom: Int,
        characterIdTo: Int,
        characterNameFrom: String?,
        characterNameTo: String?,
        userIdFrom: Int,
        userIdTo: Int,
        money: Long,
        tradeTransactionType: TradeTransactionType?,
        mapId: Int,
    ) : this(
        uuid, fileTime, characterIdFrom, characterIdTo, characterNameFrom, characterNameTo, userIdFrom, userIdTo,
        // the item columns keep their zero defaults, as they did in the Java
        0L, 0, null, tradeTransactionType, mapId,
    ) {
        this.money = money
    }

    override fun getId(): Long = id

    override fun setId(id: Long) {
        this.id = id
    }

    override fun getTransactionalHash(): Int = Objects.hash(
        uuid, fileTime, characterIdFrom, characterIdTo, characterNameFrom, characterNameTo, userIdFrom, userIdTo,
        itemId, templateItemId, description, tradeTransactionType, mapId,
    )

    override fun toString(): String =
        "TradeTransaction{id=$id, uuid=$uuid, fileTime=$fileTime, characterIdFrom=$characterIdFrom, " +
            "characterIdTo=$characterIdTo, characterNameFrom='$characterNameFrom', characterNameTo='$characterNameTo', " +
            "userIdFrom=$userIdFrom, userIdTo=$userIdTo, itemId=$itemId, templateItemId=$templateItemId, " +
            "description='$description', tradeTransactionType=$tradeTransactionType, mapId=$mapId}"

    /** The persistence field name: the original held exactly this, so adding `@JvmField` changes nothing on the JVM. */
    @JvmField
    val TradeTransactionType = TradeTransactionType::class.java

    enum class TradeTransactionType {
        Trade,
        Drop,
    }

    companion object {

        @JvmStatic
        fun fromTrade(tradeUuid: UUID, item: Item, from: Char, to: Char): TradeTransaction {
            val description = String.format("%s (%d)", StringData.getItemStringById(item.itemId), item.quantity)
            return TradeTransaction(
                tradeUuid, FileTime.currentTime(), from.id, to.id, from.name, to.name, from.userId, to.userId,
                item.id, item.itemId, description, TradeTransactionType.Trade, to.fieldID,
            )
        }

        @JvmStatic
        fun fromTrade(tradeUuid: UUID, money: Long, from: Char, to: Char): TradeTransaction = TradeTransaction(
            tradeUuid, FileTime.currentTime(), from.id, to.id, from.name, to.name, from.userId, to.userId,
            money, TradeTransactionType.Trade, to.fieldID,
        )

        @JvmStatic
        fun fromDrop(item: Item, from: Char, to: Char): TradeTransaction {
            val description = String.format("%s (%d)", StringData.getItemStringById(item.itemId), item.quantity)
            return TradeTransaction(
                UUID.randomUUID(), FileTime.currentTime(), from.id, to.id, from.name, to.name, from.userId,
                to.userId, item.id, item.itemId, description, TradeTransactionType.Drop, to.fieldID,
            )
        }

        @JvmStatic
        fun fromDrop(money: Long, from: Char, to: Char): TradeTransaction = TradeTransaction(
            UUID.randomUUID(), FileTime.currentTime(), from.id, to.id, from.name, to.name, from.userId, to.userId,
            money, TradeTransactionType.Drop, to.fieldID,
        )
    }
}
