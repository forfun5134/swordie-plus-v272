package net.swordie.ms.life.pet;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.containerclasses.SkillStringInfo;

/** Follow the Lead, the beginner skill that lets a character have three pets out: one per class branch in Skill.wz. */
public final class FollowTheLead {

    static final String NAME = "Follow the Lead";

    private FollowTheLead() {
    }

    /** @return the Follow the Lead skill of the character's beginner job, 0 when that job has none */
    public static int skillOf(Char chr) {
        JobConstants.JobEnum job = JobConstants.JobEnum.getJobById(chr.getJob());
        return job == null ? 0 : skillOfBeginnerJob(job.getBeginnerJobId());
    }

    static int skillOfBeginnerJob(short beginnerJob) {
        for (Skill skill : SkillData.getSkillsByJob(beginnerJob)) {
            SkillStringInfo name = StringData.getSkillStringById(skill.getSkillId());
            if (name != null && NAME.equals(name.getName())) {
                return skill.getSkillId();
            }
        }
        return 0;
    }
}
