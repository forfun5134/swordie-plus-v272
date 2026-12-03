package net.swordie.ms.connection.db

/** Something the database layer can store, identified by its row id. */
interface Saveable {

    fun getId(): Long

    fun setId(id: Long)
}
