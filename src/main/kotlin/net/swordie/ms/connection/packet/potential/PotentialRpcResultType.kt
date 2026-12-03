package net.swordie.ms.connection.packet.potential

/** The Enhance window cube calls a POTENTIAL_RPC_RESULT answers; each has its own client reader. */
enum class PotentialRpcResultType {
    /** Glowing, Bright and the other cubes of the family table (fields Result, Value = rank up). */
    CubeUse,

    /** Unicube and Bonus Unicube roll (client 0x141a58f30, fields Result, Value = the line; a failed roll Result only). */
    UniCubeUse,

    /** The Unicube window's keep / revert (field Result). */
    UniCubeConfirm,

    /** Violet Cube roll (client 0x142c89650, fields Result, Value = how many to pick, Lines). */
    VioletCubeUse,

    /** The Violet Cube's pick (field Result). */
    VioletCubePick,
}
