package net.swordie.orm.dao

import net.swordie.ms.connection.db.DatabaseManager
import net.swordie.ms.life.npc.PlacedNpcTemplate
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

class PlacedNpcTemplateDao : SworDao<PlacedNpcTemplate> {

    fun getByMapId(mapId: Int): List<PlacedNpcTemplate> {
        val objs = DatabaseManager.executeSelect(
            this,
            "SELECT * FROM npc WHERE mapid = ?",
            "npc",
            mapId
        )

        val npcs = ArrayList<PlacedNpcTemplate>()
        for (obj in objs) {
            if (obj != null) {
                npcs.add(obj as PlacedNpcTemplate)
            }
        }

        log.debug("Loaded {} placed NPC templates for map {}", npcs.size, mapId)
        return npcs
    }

    fun getAll(): List<PlacedNpcTemplate> {
        val objs = DatabaseManager.executeSelect(
            this,
            "SELECT * FROM npc",
            "npc"
        )

        val npcs = ArrayList<PlacedNpcTemplate>()
        for (obj in objs) {
            if (obj != null) {
                npcs.add(obj as PlacedNpcTemplate)
            }
        }

        log.debug("Loaded {} total placed NPC templates", npcs.size)
        return npcs
    }

    fun delete(template: PlacedNpcTemplate?) {
        if (template == null || template.getId() == 0) {
            log.debug("Trying to delete object {} that is null or has id 0", template)
            return
        }
        DatabaseManager.executeQuery("DELETE FROM npc WHERE id = ?", template.getId())
        log.debug("Deleted placed NPC template with id {}", template.getId())
    }


    fun deleteByMapId(mapId: Int) {
        DatabaseManager.executeQuery("DELETE FROM npc WHERE mapid = ?", mapId)
        log.debug("Deleted all placed NPC templates for map {}", mapId)
    }

    fun saveOrUpdate(template: PlacedNpcTemplate?) {
        if (template == null) {
            return
        }

        val isInsert = template.getId() == 0

        if (isInsert) {
            val query = "INSERT INTO npc(" +
                "npcid, " +
                "mapid, " +
                "x, " +
                "y, " +
                "cy, " +
                "rx0, " +
                "rx1, " +
                "fh" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?)"

            val id = DatabaseManager.executeQuery(
                query,
                template.getNpcid(),
                template.getMapid(),
                template.getX(),
                template.getY(),
                template.getCy(),
                template.getRx0(),
                template.getRx1(),
                template.getFh()
            )

            template.setId(id.toInt())
            log.debug("Inserted new placed NPC template with id {}", id)
        } else {
            val query = "UPDATE npc SET " +
                "npcid = ?, " +
                "mapid = ?, " +
                "x = ?, " +
                "y = ?, " +
                "cy = ?, " +
                "rx0 = ?, " +
                "rx1 = ?, " +
                "fh = ? " +
                "WHERE id = ?"

            DatabaseManager.executeQuery(
                query,
                template.getNpcid(),
                template.getMapid(),
                template.getX(),
                template.getY(),
                template.getCy(),
                template.getRx0(),
                template.getRx1(),
                template.getFh(),
                template.getId()
            )

            log.debug("Updated placed NPC template with id {}", template.getId())
        }
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): PlacedNpcTemplate? {
        var template: PlacedNpcTemplate? = null

        try {
            template = PlacedNpcTemplate()
            template.setId(resultSet.getInt("$alias.id"))
            template.setNpcid(resultSet.getInt("$alias.npcid"))
            template.setMapid(resultSet.getInt("$alias.mapid"))
            template.setX(resultSet.getInt("$alias.x"))
            template.setY(resultSet.getInt("$alias.y"))
            template.setCy(resultSet.getInt("$alias.cy"))
            template.setRx0(resultSet.getInt("$alias.rx0"))
            template.setRx1(resultSet.getInt("$alias.rx1"))
            template.setFh(resultSet.getInt("$alias.fh"))
        } catch (e: SQLException) {
            log.error("Error creating PlacedNpcTemplate from ResultSet", e)
        }

        return template
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
