package net.swordie.ms.connection.packet.model

import net.swordie.ms.client.character.info.ExpIncreaseInfo
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.quest.Quest
import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.enums.ChatType
import net.swordie.ms.enums.DropPickupMessageType
import net.swordie.ms.enums.MessageType
import net.swordie.ms.enums.QuestStatus
import net.swordie.ms.enums.Stat
import net.swordie.ms.enums.StylishKillType
import net.swordie.ms.util.FileTime
import java.util.Comparator
import java.util.TreeMap

class MessagePacket(private val messageType: MessageType) : Encodable {

    private var ints: Collection<Int>? = null
    private var strings: Collection<String>? = null

    /** a pickup message: the pickup request's tick, and whether a pet picked it up */
    private var requestTick: Int = 0
    private var byPet: Boolean = false
    private var dropType: DropPickupMessageType? = null
    private var quantity: Int = 0
    private var moneyOrItemId: Int = 0
    private var smallChangeExtra: Int = 0
    private var quest: Quest? = null
    private var expIncreaseInfo: ExpIncreaseInfo? = null
    private var job: Short = 0
    private var amount: Long = 0
    private var traitAmounts: MutableMap<Stat, Int>? = null
    private var traitDayLimit: Boolean = false
    private var stylishKillType: StylishKillType? = null
    private var comboCount: Int = 0
    private var mobId: Int = 0
    private var skinType: Int = 0
    private var collectionIndex: Int = 0
    private var strValue: String? = null
    private var intValue: Int = 0
    private var fileTime: FileTime? = null
    private var removedCompleted: Boolean = false

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeByte(messageType.getVal())

        when (messageType) {
            MessageType.DROP_PICKUP_MESSAGE -> {
                outPacket.encodeInt(requestTick)
                outPacket.encodeByte(byPet)
                outPacket.encodeByte(dropType!!.getVal())
                // also error (?) codes -2, ,-3, -4, -5, <default>
                when (dropType) {
                    DropPickupMessageType.PotionPot -> outPacket.encodeInt(quantity)
                    DropPickupMessageType.Item -> { // item
                        outPacket.encodeInt(moneyOrItemId)
                        outPacket.encodeInt(quantity) // ?
                        outPacket.encodeByte(0) // 0 = normal, 1 = bag, 2 = normal and bag
                    }
                    DropPickupMessageType.Mesos -> {
                        outPacket.encodeByte(false) // boolean: portion was lost after falling to the ground
                        outPacket.encodeInt(moneyOrItemId) // Mesos
                        outPacket.encodeShort(smallChangeExtra) // Spotting small change
                        outPacket.encodeInt(0)
                    }
                    DropPickupMessageType.UsedOnPickup -> {
                        outPacket.encodeInt(moneyOrItemId)
                        outPacket.encodeLong(0)
                    }
                    DropPickupMessageType.CommerciVoyage -> {
                        outPacket.encodeInt(moneyOrItemId) // money
                        outPacket.encodeShort(smallChangeExtra) // Internet cafe bonus
                    }
                    else -> {}
                }
            }
            MessageType.QUEST_RECORD_MESSAGE -> {
                val q = quest!!
                outPacket.encodeInt(q.getQRKey())
                val state = q.getStatus()
                outPacket.encodeByte(state.getVal())

                when (state) {
                    QuestStatus.NotStarted -> outPacket.encodeByte(removedCompleted)
                    QuestStatus.Started -> outPacket.encodeString(q.getQRValue())
                    QuestStatus.Completed -> outPacket.encodeFT(q.getCompletedTime())
                }
            }
            MessageType.NX_RECORD_MESSAGE,
            MessageType.KEYED_RECORD_MESSAGE,
            MessageType.COLOR_CHAT_MESSAGE -> {
                outPacket.encodeInt(intValue)
                outPacket.encodeString(strValue)
            }
            MessageType.CASH_ITEM_EXPIRE_MESSAGE,
            MessageType.INC_POP_MESSAGE,
            MessageType.INC_GP_MESSAGE,
            MessageType.GIVE_BUFF_MESSAGE -> outPacket.encodeInt(intValue)
            MessageType.INC_EXP_MESSAGE -> expIncreaseInfo!!.encode(outPacket)
            MessageType.INC_SP_MESSAGE -> {
                outPacket.encodeShort(job)
                outPacket.encodeByte(amount.toByte())
            }
            MessageType.INC_MONEY_MESSAGE -> {
                outPacket.encodeLong(amount)
                outPacket.encodeInt(MONEY_REASON_PLAIN)
            }
            MessageType.INC_COMMITMENT_MESSAGE -> {
                // GMS sends the amount three times; a different second number shows the weekly limit line instead
                outPacket.encodeInt(intValue)
                outPacket.encodeInt(intValue)
                outPacket.encodeInt(intValue)
            }
            MessageType.SYSTEM_MESSAGE -> outPacket.encodeString(strValue)
            MessageType.QUEST_RECORD_EX_MESSAGE,
            MessageType.WORLD_SHARE_RECORD_MESSAGE,
            MessageType.COLLECTION_RECORD_MESSAGE -> {
                val q = quest!!
                outPacket.encodeInt(q.getQRKey())
                outPacket.encodeString(q.exMessageValue())
            }
            MessageType.ITEM_EXPIRE_REPLACE_MESSAGE -> {
                val s = strings!!
                outPacket.encodeByte(s.size)
                s.forEach { outPacket.encodeString(it) }
            }
            MessageType.GENERAL_ITEM_EXPIRE_MESSAGE,
            MessageType.ITEM_PROTECT_EXPIRE_MESSAGE,
            MessageType.ITEM_ABILITY_TIME_LIMITED_EXPIRE_MESSAGE,
            MessageType.SKILL_EXPIRE_MESSAGE,
            MessageType.NEW_SKILL_MESSAGE -> {
                val i = ints!!
                outPacket.encodeByte(i.size)
                i.forEach { outPacket.encodeInt(it) }
            }
            MessageType.INC_NON_COMBAT_STAT_EXP_MESSAGE -> {
                val amounts = traitAmounts!!
                var traitMask = if (traitDayLimit) Stat.dayLimit.getVal() else 0L
                for (trait in amounts.keys) {
                    traitMask = traitMask or trait.getVal()
                }
                outPacket.encodeLong(traitMask)
                amounts.values.forEach { outPacket.encodeInt(it) }
            }
            MessageType.INC_HARDCORE_EXP_MESSAGE -> {
                outPacket.encodeInt(intValue) //You have gained x EXP
                outPacket.encodeInt(intValue) //Field Bonus Exp
            }
            MessageType.STYLISH_KILL_MESSAGE -> {
                outPacket.encodeByte(stylishKillType!!.getVal()) //1 for Combo   |  0 for MultiKill

                when (stylishKillType) {
                    StylishKillType.COMBO -> { //Combo Kill Message
                        outPacket.encodeInt(comboCount) // nCount
                        outPacket.encodeInt(mobId) // nMobID
                        outPacket.encodeInt(skinType) // nType (0~4)
                        outPacket.encodeInt(0) // some arg for a response packet
                    }
                    StylishKillType.MULTI_KILL -> { //MultiKill Pop-up
                        outPacket.encodeLong(comboCount.toLong()) // nBonus
                        outPacket.encodeInt(0) // some arg for a response packet
                        outPacket.encodeInt(mobId) // mCount
                        outPacket.encodeInt(skinType) // nType (0~4)
                    }
                    else -> {}
                }
            }
            MessageType.BARRIER_EFFECT_IGNORE_MESSAGE ->
                outPacket.encodeByte(intValue.toByte()) //protection/shield scroll pop-up Message
            MessageType.QUEST_EXPIRE_MESSAGE -> {
                outPacket.encodeInt(intValue)
                outPacket.encodeString("") // stored with the quest id; meaning unverified
            }
            MessageType.ACHIEVEMENT_INIT -> {
                // No clue about the packet structure or the values,
                // so these are what GMS sends as they are.
                val size = 1
                outPacket.encodeInt(size)
                for (i in 0 until size) {
                    outPacket.encodeInt(1)
                    outPacket.encodeByte(-1)
                    outPacket.encodeByte(2)
                    outPacket.encodeLong(-71937691) // hardcode-ok
                    outPacket.encodeInt(42) // v271: kind 42 = string follows, otherwise a long
                    outPacket.encodeString("")
                }
            }
            MessageType.ACHIEVEMENT_COMPLETE -> {
                val i = ints!!
                outPacket.encodeInt(i.size)
                i.forEach { outPacket.encodeInt(it) }
            }
            MessageType.SET_CURRENT_TIME -> {
                // 272 0x145fdc6a0 case 0x32: a kind byte first (0 and 2: one string, 1: two), then the string
                outPacket.encodeByte(0)
                outPacket.encodeString("")
            }
            else -> {}
        }
    }

    companion object {
        private const val MONEY_REASON_PLAIN = -1

        @JvmStatic
        fun dropPickupMessage(money: Int, smallChangeExtra: Short): MessagePacket =
            dropPickupMessage(money, 0, DropPickupMessageType.Mesos, smallChangeExtra, 0)

        @JvmStatic
        fun dropPickupMessage(item: Item, quantity: Int): MessagePacket =
            dropPickupMessage(item.getItemId(), 0, DropPickupMessageType.Item, 0, quantity)

        /** A pickup answering a pickup request: GMS v272 sends the request's tick and whether a pet picked it up. */
        @JvmStatic
        fun pickupAnswer(message: MessagePacket, requestTick: Int, byPet: Boolean): MessagePacket {
            message.requestTick = requestTick
            message.byPet = byPet
            return message
        }

        /** An item used as it is picked up. */
        @JvmStatic
        fun usedOnPickupMessage(itemId: Int): MessagePacket =
            dropPickupMessage(itemId, 0, DropPickupMessageType.UsedOnPickup, 0, 0)

        @JvmStatic
        fun dropPickupMessage(
            moneyOrItemId: Int,
            requestTick: Int,
            type: DropPickupMessageType,
            smallChangeExtra: Short,
            quantity: Int
        ): MessagePacket {
            val packet = MessagePacket(MessageType.DROP_PICKUP_MESSAGE)
            packet.moneyOrItemId = moneyOrItemId
            packet.requestTick = requestTick
            packet.dropType = type
            packet.smallChangeExtra = smallChangeExtra.toInt()
            packet.quantity = quantity
            return packet
        }

        @JvmStatic
        fun questRecordMessage(quest: Quest): MessagePacket {
            val packet = MessagePacket(MessageType.QUEST_RECORD_MESSAGE)
            packet.quest = quest
            return packet
        }

        /** A quest taken off the record: GMS sends 1 after the state when the quest was completed, 0 when it was started. */
        @JvmStatic
        fun questRemovedMessage(quest: Quest, wasCompleted: Boolean): MessagePacket {
            val packet = MessagePacket(MessageType.QUEST_RECORD_MESSAGE)
            packet.quest = quest
            packet.removedCompleted = wasCompleted
            return packet
        }

        @JvmStatic
        fun questRecordExMessage(quest: Quest): MessagePacket {
            val packet = MessagePacket(MessageType.QUEST_RECORD_EX_MESSAGE)
            packet.quest = quest
            return packet
        }

        @JvmStatic
        fun questRecordExMessage(qrKey: Int, qrValue: String): MessagePacket {
            val packet = MessagePacket(MessageType.QUEST_RECORD_EX_MESSAGE)
            val quest = Quest()
            quest.setQRKey(qrKey)
            quest.setQrValue(qrValue)
            packet.quest = quest
            return packet
        }

        /** the client's NX record: int key, str key=value;... */
        @JvmStatic
        fun nxRecordMessage(key: Int, value: String): MessagePacket {
            val packet = MessagePacket(MessageType.NX_RECORD_MESSAGE)
            packet.intValue = key
            packet.strValue = value
            return packet
        }

        /** a record the client keeps by key: int key, str key=value;... */
        @JvmStatic
        fun keyedRecordMessage(key: Int, value: String): MessagePacket {
            val packet = MessagePacket(MessageType.KEYED_RECORD_MESSAGE)
            packet.intValue = key
            packet.strValue = value
            return packet
        }

        /** a chat line in the colour of the chat type */
        @JvmStatic
        fun colorChatMessage(type: ChatType, text: String): MessagePacket {
            val packet = MessagePacket(MessageType.COLOR_CHAT_MESSAGE)
            packet.intValue = type.getVal().toInt()
            packet.strValue = text
            return packet
        }

        @JvmStatic
        fun cashItemExpireMessage(value: Int): MessagePacket {
            val packet = MessagePacket(MessageType.CASH_ITEM_EXPIRE_MESSAGE)
            packet.intValue = value
            return packet
        }

        @JvmStatic
        fun incExpMessage(eii: ExpIncreaseInfo): MessagePacket {
            val packet = MessagePacket(MessageType.INC_EXP_MESSAGE)
            packet.expIncreaseInfo = eii
            return packet
        }

        /** Skills just learned (level 0 to 1 or more), in the order they were learned. */
        @JvmStatic
        fun newSkillMessage(skillIds: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.NEW_SKILL_MESSAGE)
            packet.ints = skillIds
            return packet
        }

        @JvmStatic
        fun incSpMessage(job: Short, amount: Byte): MessagePacket {
            val packet = MessagePacket(MessageType.INC_SP_MESSAGE)
            packet.job = job
            packet.amount = amount.toLong()
            return packet
        }

        @JvmStatic
        fun incPopMessage(value: Int): MessagePacket {
            val packet = MessagePacket(MessageType.INC_POP_MESSAGE)
            packet.intValue = value
            return packet
        }

        @JvmStatic
        fun incMoneyMessage(amount: Long): MessagePacket {
            val packet = MessagePacket(MessageType.INC_MONEY_MESSAGE)
            packet.amount = amount
            return packet
        }

        @JvmStatic
        fun incGpMessage(value: Int): MessagePacket {
            val packet = MessagePacket(MessageType.INC_GP_MESSAGE)
            packet.intValue = value
            return packet
        }

        @JvmStatic
        fun giveBuffMessage(value: Int): MessagePacket {
            val packet = MessagePacket(MessageType.GIVE_BUFF_MESSAGE)
            packet.intValue = value
            return packet
        }

        @JvmStatic
        fun incCommitmentMessage(value: Int): MessagePacket {
            val packet = MessagePacket(MessageType.INC_COMMITMENT_MESSAGE)
            packet.intValue = value
            return packet
        }

        @JvmStatic
        fun generalItemExpireMessage(expiredItems: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.GENERAL_ITEM_EXPIRE_MESSAGE)
            packet.ints = expiredItems
            return packet
        }

        @JvmStatic
        fun systemMessage(value: String): MessagePacket {
            val packet = MessagePacket(MessageType.SYSTEM_MESSAGE)
            packet.strValue = value
            return packet
        }

        @JvmStatic
        fun worldShareRecordMessage(intValue: Int, strValue: String): MessagePacket {
            val packet = MessagePacket(MessageType.WORLD_SHARE_RECORD_MESSAGE)
            val quest = Quest()
            quest.setQRKey(intValue)
            quest.setQrValue(strValue)
            packet.quest = quest
            return packet
        }

        @JvmStatic
        fun collectionRecordMessage(intValue: Int, strValue: String): MessagePacket {
            val packet = MessagePacket(MessageType.COLLECTION_RECORD_MESSAGE)
            val quest = Quest()
            quest.setQRKey(intValue)
            quest.setQrValue(strValue)
            packet.quest = quest
            return packet
        }

        @JvmStatic
        fun worldShareRecordMessage(quest: Quest): MessagePacket {
            val packet = MessagePacket(MessageType.WORLD_SHARE_RECORD_MESSAGE)
            packet.quest = quest
            return packet
        }

        @JvmStatic
        fun itemProtectExpireMessage(expiredItems: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.ITEM_PROTECT_EXPIRE_MESSAGE)
            packet.ints = expiredItems
            return packet
        }

        @JvmStatic
        fun itemExpireReplaceMessage(expiredItemsReplaceMessages: Collection<String>): MessagePacket {
            val packet = MessagePacket(MessageType.ITEM_EXPIRE_REPLACE_MESSAGE)
            packet.strings = expiredItemsReplaceMessages
            return packet
        }

        @JvmStatic
        fun itemAbilityTimeLimitedExpireMessage(expiredItems: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.ITEM_ABILITY_TIME_LIMITED_EXPIRE_MESSAGE)
            packet.ints = expiredItems
            return packet
        }

        @JvmStatic
        fun skillExpireMessage(expiredSkills: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.SKILL_EXPIRE_MESSAGE)
            packet.ints = expiredSkills
            return packet
        }

        @JvmStatic
        fun incNonCombatStatEXPMessage(trait: Stat, amount: Int): MessagePacket =
            incNonCombatStatEXPMessage(mapOf(trait to amount))

        @JvmStatic
        fun incNonCombatStatEXPMessage(amounts: Map<Stat, Int>): MessagePacket =
            incNonCombatStatEXPMessage(amounts, true)

        /**
         * One line for every trait that gained, in stat bit order. A gain outside the daily limit (a Trait Boost Potion)
         * leaves the day limit bit out of the mask, as GMS v272 sends it.
         */
        @JvmStatic
        fun incNonCombatStatEXPMessage(amounts: Map<Stat, Int>, countsToDayLimit: Boolean): MessagePacket {
            val packet = MessagePacket(MessageType.INC_NON_COMBAT_STAT_EXP_MESSAGE)
            packet.traitDayLimit = countsToDayLimit
            val sorted = TreeMap<Stat, Int>(Comparator.comparingLong { s: Stat -> s.getVal() })
            sorted.putAll(amounts)
            packet.traitAmounts = sorted
            return packet
        }

        @JvmStatic
        fun incHardcoreExpMessage(amount: Int): MessagePacket {
            val packet = MessagePacket(MessageType.INC_HARDCORE_EXP_MESSAGE)
            packet.intValue = amount
            return packet
        }

        @JvmStatic
        fun barrierEffectIgnoreMessage(amount: Int): MessagePacket {
            val packet = MessagePacket(MessageType.BARRIER_EFFECT_IGNORE_MESSAGE)
            packet.intValue = amount
            return packet
        }

        @JvmStatic
        fun stylishKillMessage(type: StylishKillType, comboCount: Int, mobId: Int, skinType: Int): MessagePacket {
            val packet = MessagePacket(MessageType.STYLISH_KILL_MESSAGE)
            packet.stylishKillType = type
            packet.comboCount = comboCount
            packet.mobId = mobId
            packet.skinType = skinType
            return packet
        }

        @JvmStatic
        fun questExpireMessage(quest: Int): MessagePacket {
            val packet = MessagePacket(MessageType.QUEST_EXPIRE_MESSAGE)
            packet.intValue = quest
            return packet
        }

        @JvmStatic
        fun initMapleAchievement(): MessagePacket = MessagePacket(MessageType.ACHIEVEMENT_INIT)

        @JvmStatic
        fun achievementsComplete(completedAchievements: Collection<Int>): MessagePacket {
            val packet = MessagePacket(MessageType.ACHIEVEMENT_COMPLETE)
            packet.ints = completedAchievements
            return packet
        }

        @JvmStatic
        fun setCurrentTime(fileTime: FileTime): MessagePacket {
            val packet = MessagePacket(MessageType.SET_CURRENT_TIME)
            packet.fileTime = fileTime
            return packet
        }
    }
}
