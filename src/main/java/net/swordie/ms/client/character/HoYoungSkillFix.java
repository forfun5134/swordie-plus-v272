package net.swordie.ms.client.character;

import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.Stat;

import java.util.HashMap;
import java.util.Map;

/**
 * modernms local fix. Ho Young is created at level 10 already in its 1st job (HoYoung#setCharCreationStats sets the
 * job on the stats, not through Char#setJob), so it never gets its 1st job skills. With no skill to take SP,
 * Char#trimUnusableSp then removes the 5 starting SP and every level's SP until the 2nd job at 30, when
 * Char#giveMissingJobSkills finally runs. This gives the skills on login and restores the 1st job SP that was trimmed.
 */
public final class HoYoungSkillFix {

    /** SP a Ho Young has in its 1st job at creation (HoYoung#setCharCreationStats). */
    private static final int CREATION_SP = 5;

    private HoYoungSkillFix() {
    }

    public static void onLogin(Char chr) {
        int job = chr.getJob();
        if (!JobConstants.isHoYoung(job) || job != JobConstants.JobEnum.HO_YOUNG_1.getJobId()) {
            return; // later jobs went through setJob, which gives the missing skills
        }
        if (!chr.giveMissingJobSkills()) {
            return; // already had its skills, so nothing was trimmed
        }
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        ExtendSP extendSP = cs.getExtendSP();
        if (extendSP == null) {
            return;
        }
        // No skill could take SP until now, so none was spent: 5 at creation plus each level's SP since level 10.
        int jobLevel = JobConstants.getJobLevel(job);
        int expected = CREATION_SP;
        for (short level = 11; level <= chr.getLevel(); level++) {
            expected += SkillConstants.getBaseSpByLevel(level);
        }
        if (extendSP.getSpByJobLevel((byte) jobLevel) < expected) {
            extendSP.setSpToJobLevel(jobLevel, expected);
        }
        chr.trimUnusableSp(); // never more than the skills can take
        Map<Stat, Object> stats = new HashMap<>();
        stats.put(Stat.sp, extendSP);
        chr.write(WvsContext.statChanged(chr, stats));
    }
}
