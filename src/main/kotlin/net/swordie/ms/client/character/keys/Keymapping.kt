package net.swordie.ms.client.character.keys

import net.swordie.ms.connection.db.TrackedObject
import java.util.Objects
import javax.persistence.Entity
import javax.persistence.Table

/** One key binding: the key index, what it does (type) and the value that goes with it. */
@Entity
@Table(name = "keymaps")
class Keymapping() : TrackedObject() {

    /** keeps the int the row stores; Saveable hands it out as a long */
    private var rowId: Int = 0

    var index: Int = 0

    var type: Byte = 0

    /** the value bound to the key (a skill id, an item id, ...) */
    var `val`: Int = 0

    constructor(type: Byte, `val`: Int) : this() {
        this.type = type
        this.`val` = `val`
    }

    override fun getId(): Long = rowId.toLong()

    override fun setId(id: Long) {
        rowId = id.toInt()
    }

    override fun getTransactionalHash(): Int = Objects.hash(index, type, `val`)
}
