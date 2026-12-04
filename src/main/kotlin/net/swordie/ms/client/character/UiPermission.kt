package net.swordie.ms.client.character

import net.swordie.ms.connection.Encodable
import net.swordie.ms.connection.OutPacket
import net.swordie.ms.util.Util

class UiPermission(
    private val key: Int,
    private val `val`: Int,
    private val permissions: String?,
) : Encodable {

    fun getKey(): Int = key

    fun getVal(): Int = `val`

    fun getPermissions(): String? = permissions

    override fun encode(outPacket: OutPacket) {
        outPacket.encodeInt(getKey())
        outPacket.encodeInt(getVal())
        outPacket.encodeString(getPermissions())
    }

    companion object {
        /** The entries GMS sends, in the Java original's (hash) set order. */
        @JvmField
        var PERMISSIONS: Collection<UiPermission> = Util.makeSet(
            UiPermission(21, 1, "All"),
            UiPermission(25, 100, "All"),
            UiPermission(72, 1, "All"),
            UiPermission(1000, 1, "All"),
            UiPermission(1001, 1, "All"),

            UiPermission(1002, 0, "All"),
            UiPermission(1010, 0, "All"),
            UiPermission(1022, 0, "All"),
            UiPermission(1028, 0, "All"),
            UiPermission(1063, 0, "All"),

            UiPermission(1064, 0, "All"),
            UiPermission(1092, 0, "All"),
            UiPermission(10003, 1, "All"),
            UiPermission(10005, 1, "All"),
            UiPermission(10006, 1, "All"),

            UiPermission(10020, 0, "All"),
            UiPermission(10021, 1, "All"),
            UiPermission(10022, 1000, "All"),
            UiPermission(10023, 100, "All"),
            UiPermission(10016, 0, "All")
        )
    }
}
