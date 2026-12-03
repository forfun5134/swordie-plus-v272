package net.swordie.ms.connection.db.converters

import net.swordie.ms.connection.db.DatabaseException
import java.sql.Blob
import java.sql.SQLException
import javax.sql.rowset.serial.SerialBlob

/** A byte[] column as a SQL BLOB, and back. */
object BlobByteArrayConverter {

    @JvmStatic
    @Throws(SQLException::class)
    fun fromDbColumn(blob: Blob?): ByteArray? {
        if (blob == null) {
            return null
        }
        return blob.getBytes(1, blob.length().toInt())
    }

    @JvmStatic
    fun toDbColumn(arr: ByteArray?): Blob? {
        if (arr == null) {
            return null
        }
        return try {
            SerialBlob(arr)
        } catch (e: SQLException) {
            // writing NULL instead would wipe the column
            throw DatabaseException("Could not convert ${arr.size} bytes to a blob", e)
        }
    }
}
