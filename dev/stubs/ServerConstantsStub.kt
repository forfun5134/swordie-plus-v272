// Signature-only stand-in for net.swordie.ms.ServerConstants, which loads EnvOverrides and the server settings tree.
package net.swordie.ms

object ServerConstants {
    const val VERSION: Short = 272
    const val VERSION_FOR_WZ: Short = 777
    const val MINOR_VERSION: String = "3"

    /** Marks an op that has no verified value yet; packets with it are dropped before sending. */
    const val UNVERIFIED_OP: Short = -1
}
