package net.swordie.ms.constants

/**
 * Signature stand-ins for the two constant objects the web API's SSB and skill-change routes read. The real ones pull
 * the whole constants tree (ServerSettings, JobConstants, JobEnum, the SSB pools) into every check of those routes.
 * Nothing here is shipped, and the real constants win in the build.
 */
object SSBConstants {
    @JvmField
    var CURRENT_SSB: Int = 1
}

object SkillChangeConstants {
    @JvmStatic
    fun getSkillChangeStringByJob(jobId: Int): String = ""
}
