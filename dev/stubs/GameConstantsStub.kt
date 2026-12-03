// Signature-only stand-in for net.swordie.ms.constants.GameConstants.
//
// The real file reaches the client text, the item and stat enums, and the whole character tree; the drop table only
// asks it for the two divisors. The values are the real ones, so a check that runs still divides the same way.
package net.swordie.ms.constants

object GameConstants {
    const val PERCENT: Int = 100

    const val MAX_DROP_CHANCE: Int = 10000
}
