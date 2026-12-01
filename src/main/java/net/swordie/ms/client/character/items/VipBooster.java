package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.QuestConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

/**
 * VIP Booster (2637168, 2639826) and Express Booster (2831482): summon Flame Monsters or Searing Flame Monsters
 * that give EXP for 100 seconds.
 *
 * <p>The client data has the event monsters (Mob.wz 9834331 Booster Flame and its siblings for VIP Booster, and
 * 9834700 Intensifying Flame for Express Booster, all level 200 changeable event monsters with a small base EXP).
 * The server spawns them at the character's level and gives each one a share of a level's EXP, because the item
 * promises a massive amount and the base 112,662 EXP is not it.</p>
 */
public final class VipBooster {

    public static final int VIP_BOOSTER = 2637168;
    public static final int VIP_BOOSTER_UNTRADABLE = 2639826;
    public static final int EXPRESS_BOOSTER = 2831482;
    public static final int SEARING_FLAME = 9834700;

    private static final int VIP_MIN_LEVEL = 101;
    private static final int EXPRESS_MIN_LEVEL = 260;
    private static final int[] FLAME_MONSTERS = {9834331, 9834037, 9834280, 9834571};
    private static final int[] SEARING_FLAME_MONSTERS = {SEARING_FLAME};
    private static final int MOB_COUNT = 10;
    private static final int DURATION_MS = 100_000;
    /** one monster's EXP is 1/500 of the character's level; ten monsters are 2% of a level */
    private static final int EXP_DIVISOR = 500;

    private VipBooster() {
    }

    public static boolean isVipBooster(int itemId) {
        return itemId == VIP_BOOSTER || itemId == VIP_BOOSTER_UNTRADABLE;
    }

    public static boolean isExpressBooster(int itemId) {
        return itemId == EXPRESS_BOOSTER;
    }

    public static boolean isBooster(int itemId) {
        return isVipBooster(itemId) || isExpressBooster(itemId);
    }

    /** Express Booster's Searing Flame Monster (Mob.wz 9834700 ignoreExpBuff=1) takes no bonus EXP effects. */
    public static boolean ignoresExpBuff(int mobTemplateId) {
        return mobTemplateId == SEARING_FLAME;
    }

    /** @return null if the VIP Booster monsters were summoned, else why not */
    public static String use(Char chr) {
        return use(chr, VIP_BOOSTER);
    }

    /** @return null if the Express Booster monsters were summoned, else why not */
    public static String useExpress(Char chr) {
        return use(chr, EXPRESS_BOOSTER);
    }

    /** @return null if the booster monsters were summoned, else why not */
    public static String use(Char chr, int itemId) {
        if (!isBooster(itemId)) {
            return "This item cannot be used.";
        }
        boolean express = isExpressBooster(itemId);
        int minLevel = express ? EXPRESS_MIN_LEVEL : VIP_MIN_LEVEL;
        if (chr.getLevel() < minLevel) {
            return "Only characters at Lv. " + minLevel + " or higher can use this.";
        }
        if (JobConstants.isZero(chr.getJob())
                && (chr.getQuestManager() == null || !chr.getQuestManager().hasQuestCompleted(QuestConstants.ZERO_LAST_QUEST))) {
            return "Zero characters can only use this after completing Story Quest Act 2.";
        }
        Field field = chr.getField();
        if (field == null || !field.isChannelField() || field.getMobGens().isEmpty() || field.getInfo().isTown()) {
            return "This can only be used in a field where monsters appear.";
        }
        int avgMobLevel = field.getInfo().getAverageMobLevel();
        if (avgMobLevel > 0 && Math.abs(avgMobLevel - chr.getLevel()) > GameConstants.MOBS_NEAR_YOUR_LEVEL_RANGE) {
            return "This can only be used in a field with monsters near your level.";
        }
        String mobLabel = express ? "Searing Flame" : "Flame";
        for (Mob mob : field.getMobs()) {
            if (isAnyBoosterMonster(mob.getTemplateId())) {
                return "The " + mobLabel + " Monsters are already summoned here.";
            }
        }
        int[] templates = express ? SEARING_FLAME_MONSTERS : FLAME_MONSTERS;
        int level = Math.max(1, Math.min(chr.getLevel(), GameConstants.charExp.length - 1));
        long exp = Math.max(1, GameConstants.charExp[level] / EXP_DIVISOR);
        Position position = chr.getPosition();
        int spawned = 0;
        for (int i = 0; i < MOB_COUNT; i++) {
            int x = position.getX() + ((i % 5) - 2) * 80;
            Mob mob = field.spawnMob(templates[i % templates.length], x, position.getY(), false, 0);
            if (mob == null) {
                continue;
            }
            mob.getForcedMobStat().setLevel(level);
            mob.getForcedMobStat().setExp(exp);
            field.addLifeForTime(mob, DURATION_MS);
            spawned++;
        }
        return spawned == 0 ? "The " + mobLabel + " Monsters could not be summoned here." : null;
    }

    private static boolean isAnyBoosterMonster(int templateId) {
        if (templateId == SEARING_FLAME) {
            return true;
        }
        for (int mob : FLAME_MONSTERS) {
            if (mob == templateId) {
                return true;
            }
        }
        return false;
    }
}
