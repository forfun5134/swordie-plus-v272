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
 * Sharenian Culvert, or weekly mission"); here only the weekly mission runs (its score steps, the list 3
 * row of resources/data/guild-contents-table.tsv).
 */
public final class GuildNoblesse {

    private record Step(int score, int sp) {
    }

    private static final Supplier<List<Step>> STEPS = DataTable.cached("guild-contents-table", t -> {
        List<Step> steps = new ArrayList<>();
        for (var r : t.rows()) {
            if (r.str("kind").trim().equals("content") && r.i("list", -1) == GuildContents.WEEKLY_MISSION) {
                int[] scores = r.ints("scores");
                for (int i = 0; i + 1 < scores.length; i += 2) {
                    steps.add(new Step(scores[i], scores[i + 1]));
                }
            }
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
