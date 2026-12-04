package net.swordie.orm.dao

import net.swordie.ms.client.character.cards.CharacterCard
import net.swordie.ms.connection.db.DatabaseManager
import org.apache.logging.log4j.LogManager
import java.sql.ResultSet
import java.sql.SQLException

/** A character's card in the card deck: the character it names, its job and level. */
class CharacterCardDao : SworDao<CharacterCard> {

    fun saveOrUpdate(charactercard: CharacterCard?) {
        if (charactercard == null) {
            return
        }
        val needsId = charactercard.getId() == 0L

        val query = if (needsId) {
            "INSERT INTO charactercards(" +
                "characterId, " +
                "job, " +
                "level, " +
                "id " +
                ") VALUES (?, ?, ?, ?)"
        } else {
            "UPDATE charactercards SET " +
                "characterId = ?," +
                "job = ?," +
                "level = ?" +
                " WHERE ID = ?"
        }
        val id = DatabaseManager.executeQuery(
            query,
            charactercard.getCharacterId(),
            charactercard.getJob(),
            charactercard.getLevel(),
            charactercard.getId()
        )
        if (needsId) {
            charactercard.setId(id)
        }
    }

    fun delete(charactercard: CharacterCard?) {
        if (charactercard == null || charactercard.getId() == 0L) {
            log.debug("Trying to delete object $charactercard that is null or has id 0")
            return
        }
        DatabaseManager.executeQuery("DELETE FROM charactercards WHERE ID = ?", charactercard.getId())
    }

    override fun fromResultSet(resultSet: ResultSet, alias: String): CharacterCard? {
        var cc: CharacterCard? = null

        try {
            cc = CharacterCard()
            cc.setId(resultSet.getInt("$alias.id").toLong())
            cc.setJob(resultSet.getInt("$alias.job"))
            cc.setLevel(resultSet.getByte("$alias.level"))
        } catch (e: SQLException) {
            log.error("CharacterCardDao.fromResultSet", e)
        }

        return cc
    }

    companion object {
        private val log = LogManager.getLogger()
    }
}
