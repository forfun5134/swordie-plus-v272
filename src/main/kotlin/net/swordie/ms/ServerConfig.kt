package net.swordie.ms

import net.swordie.ms.enums.WorldId

/** Created on 2/18/2017. */
object ServerConfig {

    @JvmField
    val USER_LIMIT: Int = 500

    @JvmField
    val WORLD_ID: WorldId = WorldId.Bera

    @JvmField
    val SERVER_NAME: String = "Bera"

    @JvmField
    val EVENT_MSG: String =
        String.format(
            "#bSwordie Plus#k v%d.%s\r\nPlayers online: #b",
            ServerConstants.VERSION, ServerConstants.MINOR_VERSION
        )

    @JvmField
    val RECOMMEND_MSG: String = "I recommend this world to you."
    @JvmField
    val MAX_CHARACTERS: Int = 30
    @JvmField
    val HEAP_DUMP_DIR: String = "../heapdumps"
}
