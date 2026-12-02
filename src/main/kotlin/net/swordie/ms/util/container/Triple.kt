package net.swordie.ms.util.container

/**
 * Three values, [left], [middle] and [right].
 *
 * Used where a packet needs three related numbers (a quest id and its two timestamps).
 */
class Triple<L, M, R> {

    var left: L? = null
    var middle: M? = null
    var right: R? = null

    constructor()

    constructor(left: L, middle: M, right: R) {
        this.left = left
        this.middle = middle
        this.right = right
    }

    override fun toString(): String = "($left, $middle, $right)"
}
