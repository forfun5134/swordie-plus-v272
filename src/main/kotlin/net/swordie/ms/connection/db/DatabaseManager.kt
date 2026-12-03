package net.swordie.ms.connection.db

import net.swordie.ms.client.Account
import net.swordie.ms.client.AccountBossCooldown
import net.swordie.ms.client.LinkSkill
import net.swordie.ms.client.User
import net.swordie.ms.client.alliance.Alliance
import net.swordie.ms.client.anticheat.Offense
import net.swordie.ms.client.anticheat.OffenseManager
import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.CharacterStat
import net.swordie.ms.client.character.ExtendSP
import net.swordie.ms.client.character.Macro
import net.swordie.ms.client.character.NonCombatStatDayLimit
import net.swordie.ms.client.character.SPSet
import net.swordie.ms.client.character.avatar.AvatarData
import net.swordie.ms.client.character.avatar.AvatarLook
import net.swordie.ms.client.character.cards.CharacterCard
import net.swordie.ms.client.character.cards.MonsterBookInfo
import net.swordie.ms.client.character.damage.DamageSkinSaveData
import net.swordie.ms.client.character.emoticons.Emoticon
import net.swordie.ms.client.character.emoticons.EmoticonShortcut
import net.swordie.ms.client.character.info.ZeroInfo
import net.swordie.ms.client.character.items.Equip
import net.swordie.ms.client.character.items.Inventory
import net.swordie.ms.client.character.items.Item
import net.swordie.ms.client.character.items.PetItem
import net.swordie.ms.client.character.keys.FuncKeyMap
import net.swordie.ms.client.character.keys.Keymapping
import net.swordie.ms.client.character.potential.CharacterPotential
import net.swordie.ms.client.character.quest.Quest
import net.swordie.ms.client.character.quest.QuestManager
import net.swordie.ms.client.character.quest.progress.QuestProgressItemRequirement
import net.swordie.ms.client.character.quest.progress.QuestProgressLevelRequirement
import net.swordie.ms.client.character.quest.progress.QuestProgressMobRequirement
import net.swordie.ms.client.character.quest.progress.QuestProgressMoneyRequirement
import net.swordie.ms.client.character.quest.progress.QuestProgressRequirement
import net.swordie.ms.client.character.skills.ChosenSkill
import net.swordie.ms.client.character.skills.Skill
import net.swordie.ms.client.character.skills.SkillCooltime
import net.swordie.ms.client.character.skills.StolenSkill
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot
import net.swordie.ms.client.character.union.Union
import net.swordie.ms.client.character.union.UnionBoard
import net.swordie.ms.client.character.union.UnionMember
import net.swordie.ms.client.character.union.UnionRaid
import net.swordie.ms.client.friend.Friend
import net.swordie.ms.client.guild.Guild
import net.swordie.ms.client.guild.GuildMember
import net.swordie.ms.client.guild.GuildRequestor
import net.swordie.ms.client.guild.GuildSkill
import net.swordie.ms.client.guild.bbs.BBSRecord
import net.swordie.ms.client.guild.bbs.BBSReply
import net.swordie.ms.client.trunk.Trunk
import net.swordie.ms.connection.db.managers.IDatabaseManager
import net.swordie.ms.connection.db.managers.SwordieSqlDatabaseManager
import net.swordie.ms.life.Familiar
import net.swordie.ms.life.drop.DropInfo
import net.swordie.ms.loaders.containerclasses.MonsterCollectionGroupRewardInfo
import net.swordie.ms.loaders.containerclasses.MonsterCollectionMobInfo
import net.swordie.ms.loaders.containerclasses.MonsterCollectionSessionRewardInfo
import net.swordie.ms.orm.dao.SworDao
import net.swordie.ms.util.FileTime
import net.swordie.ms.util.SystemTime
import net.swordie.ms.world.auction.AuctionItem
import net.swordie.ms.world.shop.NpcShopItem
import net.swordie.ms.world.shop.cashshop.CashItemInfo
import net.swordie.ms.world.shop.cashshop.CashShopCategory
import net.swordie.ms.world.shop.cashshop.CashShopItem
import org.apache.logging.log4j.LogManager
import java.io.File
import java.util.Collections
import java.util.LinkedHashMap
import java.util.Map

/**
 * The server's one way into the database: the statements the daos run, the queues the saves go through, and the list
 * of entity classes the ORM knows.
 *
 * `dbClasses` and the methods are statics for the ~2000 Java call sites (`DatabaseManager.executeQuery(...)`), hence
 * the `object` with `@JvmStatic` members and the `@JvmField` array.
 */
object DatabaseManager {

    private val log = LogManager.getLogger()

    private val databaseManager: IDatabaseManager = SwordieSqlDatabaseManager()

    @JvmField
    val dbClasses: Array<Class<*>> = arrayOf(
        User::class.java,
        FileTime::class.java,
        SystemTime::class.java,
        NonCombatStatDayLimit::class.java,
        CharacterCard::class.java,
        Item::class.java,
        Equip::class.java,
        Inventory::class.java,
        Skill::class.java,
        SkillCooltime::class.java,
        FuncKeyMap::class.java,
        Keymapping::class.java,
        SPSet::class.java,
        ExtendSP::class.java,
        CharacterStat::class.java,
        AvatarLook::class.java,
        AvatarData::class.java,
        ZeroInfo::class.java,
        Char::class.java,
        Account::class.java,
        QuestManager::class.java,
        Quest::class.java,
        QuestProgressRequirement::class.java,
        QuestProgressLevelRequirement::class.java,
        QuestProgressItemRequirement::class.java,
        QuestProgressMobRequirement::class.java,
        QuestProgressMoneyRequirement::class.java,
        Guild::class.java,
        GuildMember::class.java,
        GuildRequestor::class.java,
        GuildSkill::class.java,
        BBSRecord::class.java,
        BBSReply::class.java,
        Friend::class.java,
        Macro::class.java,
        DamageSkinSaveData::class.java,
        Trunk::class.java,
        PetItem::class.java,
        MonsterBookInfo::class.java,
        CharacterPotential::class.java,
        LinkSkill::class.java,
        Familiar::class.java,
        StolenSkill::class.java,
        ChosenSkill::class.java,
        CashItemInfo::class.java,
        CashShopItem::class.java,
        CashShopCategory::class.java,
        MonsterCollectionSessionRewardInfo::class.java,
        MonsterCollectionGroupRewardInfo::class.java,
        MonsterCollectionMobInfo::class.java,
        MonsterCollection::class.java,
        MonsterCollectionReward::class.java,
        MonsterCollectionExploration::class.java,
        Alliance::class.java,
        DropInfo::class.java,
        MatrixRecord::class.java,
        MatrixSlot::class.java,
        Offense::class.java,
        OffenseManager::class.java,
        NpcShopItem::class.java,
        AuctionItem::class.java,
        Union::class.java,
        UnionBoard::class.java,
        UnionMember::class.java,
        UnionRaid::class.java,
        AccountBossCooldown::class.java,
        Emoticon::class.java,
        EmoticonShortcut::class.java,
    )

    @JvmStatic
    fun init() {
        databaseManager.init(dbClasses)
    }

    /** Sends a simple query to the DB to ensure that the connection stays alive. */
    @JvmStatic
    fun sendHeartBeat() {
        databaseManager.sendHeartBeat()
    }

    @JvmStatic
    fun saveToDB(obj: Any) {
        databaseManager.saveToDB(obj)
    }

    @JvmStatic
    fun deleteFromDB(obj: Any) {
        databaseManager.deleteFromDB(obj)
    }

    @JvmStatic
    fun getObjFromDB(clazz: Class<*>, id: Int): Any? = databaseManager.getObjFromDB(clazz, id)

    @JvmStatic
    fun getObjFromDB(clazz: Class<*>, name: String): Any? = databaseManager.getObjFromDB(clazz, name)

    @JvmStatic
    fun getObjFromDB(clazz: Class<*>, columnName: String, value: Any?): Any? =
        databaseManager.getObjFromDB(clazz, columnName, value)

    @JvmStatic
    fun getObjListFromDB(clazz: Class<*>): Any? = databaseManager.getObjListFromDB(clazz)

    @JvmStatic
    fun getObjListFromDB(clazz: Class<*>, columnName: String, value: Any?): Any? =
        databaseManager.getObjListFromDB(clazz, columnName, value)

    @JvmStatic
    fun executeSelect(dao: SworDao<*>, query: String, alias: String, vararg args: Any?): List<Any> =
        databaseManager.executeSelect(dao, query, alias, *args)

    /**
     * Rows as maps by column label (use AS in the query); empty on an error, which is logged.
     *
     * The generic argument is spelled out as `Map<String, Any?>`, which is the `List<Map<String, Object>>` Java saw: a
     * wildcard here would turn every `List<Map<String, Object>> rows = DatabaseManager.queryRows(...)` into a compile
     * error at the 21 call sites.
     */
    @JvmStatic
    fun queryRows(query: String, vararg args: Any?): List<Map<String, Any?>> {
        val rows = ArrayList<Map<String, Any?>>()
        try {
            for (o in executeSelect(ROW_DAO, query, "", *args)) {
                @Suppress("UNCHECKED_CAST")
                rows.add(o as Map<String, Any?>)
            }
        } catch (e: DatabaseException) {
            rows.clear() // logged where it failed
        } catch (e: Exception) {
            log.error("Query failed: $query", e)
        }
        return rows
    }

    /** The first column of a one-row query such as `SELECT COUNT(*)`; 0 when it returns nothing or fails (logged). */
    @JvmStatic
    fun count(query: String, vararg args: Any?): Int {
        val rows = queryRows(query, *args)
        if (rows.isEmpty() || rows[0].isEmpty()) {
            return 0
        }
        val value = rows[0].values.iterator().next()
        return if (value is Number) value.toInt() else 0
    }

    /** The rows of a table whose column is NULL or none of the values (every row when there are none). */
    @JvmStatic
    fun countNullOrNotIn(table: String, column: String, values: Collection<*>): Int {
        if (values.isEmpty()) {
            return count("SELECT COUNT(*) FROM $table")
        }
        val marks = Collections.nCopies(values.size, "?").joinToString(", ")
        return count(
            "SELECT COUNT(*) FROM $table WHERE $column IS NULL OR $column NOT IN ($marks)",
            *values.toTypedArray(),
        )
    }

    private val ROW_DAO: SworDao<Map<String, Any?>> = SworDao { resultSet, _ ->
        val row = LinkedHashMap<String, Any?>()
        try {
            val meta = resultSet.metaData
            for (i in 1..meta.columnCount) {
                row[meta.getColumnLabel(i)] = resultSet.getObject(i)
            }
        } catch (e: java.sql.SQLException) {
            log.error("Could not read a row", e)
        }
        row
    }

    @JvmStatic
    fun executeInsert(query: String, vararg args: Any?): Long = databaseManager.executeInsert(query, *args)

    @JvmStatic
    fun executeQuery(queryHolder: QueryHolder<*>): Long = executeQuery(queryHolder.getQuery(), *queryHolder.getArgs())

    @JvmStatic
    fun executeQuery(query: String?, vararg args: Any?): Long {
        if (query == null) {
            return 0
        }
        return databaseManager.executeQuery(query, *args)
    }

    /** UPDATE/DELETE: the number of rows changed (0 = nothing matched); a failure throws [DatabaseException]. */
    @JvmStatic
    fun executeUpdate(query: String, vararg args: Any?): Int = databaseManager.executeUpdate(query, *args)

    @JvmStatic
    fun executeFile(file: File?): Boolean {
        if (file == null) {
            return false
        }
        return databaseManager.executeFile(file)
    }

    @JvmStatic
    fun executeBatchQuery(batchQueryHolder: BatchQueryHolder<*>) {
        databaseManager.executeBatchQuery(batchQueryHolder)
    }
}
