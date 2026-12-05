// Signature-only stand-ins for the two constant objects the webapi routes read.
//
// `SSBConstants` imports ServerSettings, DropInfo, ResetClock and Util, and `SkillChangeConstants` reaches
// JobConstants and through it every job class, so compiling either one for this check would drag the whole game tree
// in. Both are already Kotlin and already compiled by the build; all the routes need is these two signatures.
//
// Keep this in step with src/main/kotlin/net/swordie/ms/constants/{SSBConstants,SkillChangeConstants}.kt: a signature
// that drifts shows up as an error at the call site, which is the point.
package net.swordie.ms.constants

object SSBConstants {
    @JvmField
    var CURRENT_SSB: Int = 1
}

object SkillChangeConstants {
    @JvmStatic
    fun getSkillChangeStringByJob(jobId: Int): String = ""
}
