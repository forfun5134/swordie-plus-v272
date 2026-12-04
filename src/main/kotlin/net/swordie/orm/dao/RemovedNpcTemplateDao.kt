package net.swordie.orm.dao

import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.life.npc.RemovedNpcTemplate
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

class RemovedNpcTemplateDao : SworDao<RemovedNpcTemplate> {

    fun getByMapId(mapId: Int): List<RemovedNpcTemplate> {
        val objs = DatabaseManager.executeSelect(
            this,
            "SELECT * FROM removednpcs WHERE mapid = ?",
            "removednpcs",
            mapId
        )

        val npcs = ArrayList<RemovedNpcTemplate>()
        for (obj in objs) {
            if (obj != null) {
                npcs.add(obj as RemovedNpcTemplate)
            }
        }

        log.debug("Loaded {} removed NPC templates for map {}", npcs.size, mapId)
        return npcs
    }

    fun getAll(): List<RemovedNpcTemplate> {
        val objs = DatabaseManager.executeSelect(
            this,
            "SELECT * FROM removednpcs",
            "removednpcs"
        )

        val npcs = ArrayList<RemovedNpcTemplate>()
        for (obj in objs) {
            if (obj != null) {
                npcs.add(obj as RemovedNpcTemplate)
            }
        }

        log.debug("Loaded {} total removed NPC templates", npcs.size)
        return npcs
    }

    fun delete(template: RemovedNpcTemplate?) {
        if (template == null || template.getId() == 0) {
            log.debug("Trying to delete object {} that is null or has id 0", template)
            return
        }
        DatabaseManager.executeQuery("DELETE FROM removednpcs WHERE id = ?", template.getId())
        log.debug("Deleted removed NPC template with id {}", template.getId())
    }

    fun deleteByMapId(mapId: Int) {
        DatabaseManager.executeQuery("DELETE FROM removednpcs WHERE mapid = ?", mapId)
        log.debug("Deleted all removed NPC templates for map {}", mapId)
    }

    fun saveOrUpdate(template: RemovedNpcTemplate?) {
        if (template == null) {
            return
        }

        val isInsert = template.getId() == 0

        if (isInsert) {
            val query = "INSERT INTO removednpcs(" +
                "npcid, " +
                "mapid" +
                ") VALUES (?, ?)"

            val id = DatabaseManager.executeQuery(
                query,
                template.getNpcid(),
                template.getMapid()
            )

            template.setId(id.toInt())
            log.debug("Inserted removed NPC template: {}", template)
        } else {
            val query = "UPDATE removednpcs SET " +
                "npcid = ?, " +
                "mapid = ? " +
                "WHERE id = ?"

            DatabaseManager.executeQuery(
                query,
                template.getNpcid(),
                template.getMapid(),
                template.getId()
            )

            log.debug("Updated removed NPC template: {}", template)
        }
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): RemovedNpcTemplate? {
        val template = RemovedNpcTemplate()
        try {
            template.setId(resultSet.getInt("$alias.id"))
            template.setNpcid(resultSet.getInt("$alias.npcid"))
            template.setMapid(resultSet.getInt("$alias.mapid"))
        } catch (e: SQLException) {
            log.error("Error building RemovedNpcTemplate from ResultSet", e)
        }
        return template
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
