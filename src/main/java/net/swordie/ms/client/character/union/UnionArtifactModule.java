package net.swordie.ms.client.character.union;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ArtifactData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.ResetClock;

import java.util.*;

/** Union (Legion) Artifact hooks; the Artifact itself is one per world account (AccountArtifactService). */
public final class UnionArtifactModule {

    private static final int MOB_LEVEL_RANGE = 10;

    private UnionArtifactModule() {
    }

    /** The Legion is founded on the character, or on the account it shares its Legion with. */
    public static boolean isOpen(Char chr) {
        if (chr == null || chr.getAccount() == null || chr.getQuestManager() == null) {
            return false;
        }
        var accountQuests = chr.getAccount().getCompletedAccountQuests();
        return chr.getQuestManager().hasQuestCompleted(QuestConstants.UNION_START_QUEST)
                || accountQuests != null && accountQuests.contains(QuestConstants.UNION_START_QUEST);
    }

    public static int getLevel(Char chr) {
        return AccountArtifactService.snapshot(chr).level();
    }

    /** @return the artifact AP not spent on crystal levels */
    public static int getFreeAp(Char chr) {
        return AccountArtifactService.snapshot(chr).freeAp();
    }

    public static void onLogin(Char chr) {
        AccountArtifactService.onLogin(chr);
    }

    /** Each stat skill's level is the sum of the levels of the unexpired crystals that carry it */
    public static void applyStatSkills(Char chr) {
        Map<Integer, Integer> levels = new HashMap<>();
        for (int skillId : ArtifactData.getStatSkills()) {
            levels.put(skillId, 0);
        }
        for (UnionArtifact ua : chr.getAccount().getUnionArtifacts().values()) {
            if (ua.getExpiration() == null || ua.getExpiration().toMillis() <= ResetClock.millis()) {
                continue;
            }
            for (int i = 0; i < 3; i++) {
                levels.computeIfPresent(ua.getSkill(i), (k, v) -> v + ua.getLevel());
            }
        }
        List<Skill> changed = new ArrayList<>();
        for (var entry : levels.entrySet()) {
            int skillId = entry.getKey();
            Skill current = chr.getSkill(skillId);
            if (entry.getValue() <= 0) {
                if (current != null) {
                    chr.removeSkillAndSendPacket(skillId);
                }
                continue;
            }
            Skill skill = SkillData.getSkillDeepCopyById(skillId);
            if (skill == null) {
                continue;
            }
            int max = Math.max(1, skill.getMaxLevel());
            if (AccountArtifactService.heroic(chr)) max = Math.min(10, max);
            int level = Math.min(max, entry.getValue());
            if (current != null && current.getCurrentLevel() == level) {
                continue;
            }
            skill.setCurrentLevel(level);
            skill.setMasterLevel(max);
            changed.add(skill);
        }
        if (!changed.isEmpty()) {
            chr.addSkills(changed);
        }
    }

    /** Heroic worlds record boss clears before the rewards (Field.recordHeroicBossClear), other worlds here. */
    public static void onMobKilled(Mob mob) {
        Char winner = mob.getMostDamageChar();
        if (winner == null) {
            return;
        }
        if (!AccountArtifactService.heroic(winner) && winner.getWorld() != null) {
            AccountArtifactService.recordBossDefeat(mob, winner.getWorld(),
                    mob.getField() == null ? null : mob.getField().getInstance());
        }
        if (isOpen(winner) && !winner.isBossPractice() && Math.abs(mob.getLevel() - winner.getLevel()) <= MOB_LEVEL_RANGE) {
            AccountArtifactService.recordProgress(winner, "mobKill", UUID.randomUUID().toString(), 1);
        }
    }

    /** Artifact EXP and points from outside the missions; Heroic worlds take them only with a source receipt. */
    public static void gain(Char chr, int exp, int point) {
        if (AccountArtifactService.heroic(chr)) throw new IllegalStateException("Heroic Artifact rewards require a durable source receipt");
        AccountArtifactService.grant(chr, exp, point);
    }

    public static void handleUpdateRequest(Char chr, InPacket inPacket) {
        AccountArtifactService.handleRequest(chr, inPacket);
    }

    /** count, then (index, index, level, 3 skills, expiry) per crystal */
    public static void encode(Char chr, OutPacket outPacket) {
        if (!AccountArtifactService.available(chr)) {
            outPacket.encodeInt(0);
            return;
        }
        var state = AccountArtifactService.snapshot(chr);
        outPacket.encodeInt(state.crystals().size());
        for (var crystal : state.crystals().values()) {
            outPacket.encodeInt(crystal.id());
            outPacket.encodeInt(crystal.id());
            outPacket.encodeInt(crystal.level());
            for (int skill : crystal.skillIds()) {
                outPacket.encodeInt(skill);
            }
            outPacket.encodeFT(FileTime.fromEpochMillis(crystal.expiresAt()));
        }
    }
}
