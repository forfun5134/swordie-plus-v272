package net.swordie.ms.client.guild;

import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.SkillData;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Noblesse (guild battle) skill points. GMS v272 guilds buy the four Noblesse skills with them (GUILD_REQUEST 39) and
 * earn them from last week's guild contents (client 0x365d: "You can get SP through guild ranking in the Flag Race,
 * Sharenian Culvert, or weekly mission"); here only the weekly mission runs (resources/data/guild-noblesse-sp.tsv).
 */
public final class GuildNoblesse {

    private record Step(int score, int sp) {
    }

    private static final Supplier<List<Step>> STEPS = DataTable.cached("guild-noblesse-sp", t -> {
        List<Step> steps = new ArrayList<>();
        for (var r : t.rows()) {
            steps.add(new Step(r.i("score"), r.i("sp")));
        }
        return List.copyOf(steps);
    });

    private GuildNoblesse() {
    }

    /** SP for a settled week's weekly mission total. */
    public static int spForMissionPoints(int points) {
        int sp = 0;
        for (Step step : STEPS.get()) {
            if (points >= step.score()) {
                sp = Math.max(sp, step.sp());
            }
        }
        return sp;
    }

    /** The weekly mission's {score, SP} steps. */
    public static List<int[]> missionSteps() {
        List<int[]> steps = new ArrayList<>();
        for (Step step : STEPS.get()) {
            steps.add(new int[]{step.score(), step.sp()});
        }
        return steps;
    }

    /** All four skills at their Skill.wz maxLevel: SP beyond this buys nothing (0 when the skill data is missing). */
    public static int maxUsefulSp() {
        int total = 0;
        for (int id = SkillConstants.GUILD_NOBLESSE_BASE; id <= SkillConstants.GUILD_NOBLESSE_END; id++) {
            SkillInfo si = SkillData.getSkillInfoById(id);
            total += si == null ? 0 : si.getMaxLevel();
        }
        return total;
    }

    /** Adds earned SP to the guild's pool, no further than the SP all four skills can take. */
    public static void credit(Guild guild, int sp) {
        if (sp <= 0) {
            return;
        }
        int cap = maxUsefulSp();
        synchronized (guild) {
            int total = guild.getNoblesseSp() + sp;
            guild.setNoblesseSp(cap > 0 ? Math.min(total, Math.max(cap, guild.getNoblesseSp())) : total);
        }
    }
}
