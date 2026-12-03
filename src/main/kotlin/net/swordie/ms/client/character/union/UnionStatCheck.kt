package net.swordie.ms.client.character.union

/**
 * Why a Legion stat preset can't be used, with the code the client's own check (0x1410ce2c0) gives it.
 */
enum class UnionStatCheck(val code: Int) {
    Ok(0),
    OverPoints(0x81),
    BasicOverMax(0x82),
    ExpandedOverCap(0x83),

    ;

    fun getCode(): Int = code
}
