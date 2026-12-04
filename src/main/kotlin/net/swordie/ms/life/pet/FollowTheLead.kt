package net.swordie.ms.life.pet

import net.swordie.ms.client.character.Char
import net.swordie.ms.client.character.skills.Skill
import net.swordie.ms.constants.JobConstants
import net.swordie.ms.loaders.SkillData
import net.swordie.ms.loaders.StringData

/** Follow the Lead, the beginner skill that lets a character have three pets out: one per class branch in Skill.wz. */
object FollowTheLead {

    internal const val NAME = "Follow the Lead"

    /** @return the Follow the Lead skill of the character's beginner job, 0 when that job has none */
    @JvmStatic
    fun skillOf(chr: Char): Int {
        val job = JobConstants.JobEnum.getJobById(chr.job)
        return if (job == null) 0 else skillOfBeginnerJob(job.getBeginnerJobId())
    }

    @JvmStatic
    internal fun skillOfBeginnerJob(beginnerJob: Short): Int {
        for (skill in SkillData.getSkillsByJob(beginnerJob)) {
            val name = StringData.getSkillStringById(skill.skillId)
            if (name != null && NAME == name.getName()) {
                return skill.skillId
            }
        }
        return 0
    }
}
