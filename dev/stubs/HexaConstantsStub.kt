// Signature-only stand-in for net.swordie.ms.constants.HexaConstants.
//
// The real file loads the HEXA core data table through DataTable/StringData, which drags in the loader tree; the hexa
// package only reads the conversion table, so only that is declared. Keeping the two entries of the real table means a
// behaviour run of HexaErdaConversion.encode() still writes what the server would.
package net.swordie.ms.constants

object HexaConstants {
    val ERDA_CONVERSIONS: Array<IntArray> = arrayOf(
        intArrayOf(2638879, 30), // Faint Sol Erda Energy
        intArrayOf(2638603, 1), // HEXA Booster
    )
}
