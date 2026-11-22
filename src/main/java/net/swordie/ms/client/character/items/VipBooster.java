package net.swordie.ms.client.character.items;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

/**
 * VIP Booster (2637168, 2639826): summons Flame Monsters that give EXP for 100 seconds.
 *
 * <p>The client data has the event monsters (Mob.wz 9834331 Booster Flame and its siblings, all level 200 changeable
 * event monsters with a small base EXP). The server spawns them at the character's level and gives each one a share of
 * a level's EXP, because the item promises a massive amount and the base 112,662 EXP is not it.</p>
 */
public final class VipBooster {

    private static final int MIN_LEVEL = 101;
    private static final int[] FLAME_MONSTERS = {9834331, 9834037, 9834280, 9834571};
    private static final int MOB_COUNT = 10;
    private static final int DURATION_MS = 100_000;
    /** one monster's EXP is 1/500 of the character's level; ten monsters are 2% of a level */
    private static final int EXP_DIVISOR = 500;

    private VipBooster() {
    }

    public static boolean handles(int itemId) {
        return itemId == 2637168 || itemId == 2639826;
    }

    /** @return null if the monsters were summoned, else why not */
    public static String use(Char chr) {
        if (chr.getLevel() < MIN_LEVEL) {
            return "Only characters at Lv. " + MIN_LEVEL + " or higher can use this.";
        }
        Field field = chr.getField();
        if (field == null || !field.isChannelField() || field.getMobGens().isEmpty() || field.getInfo().isTown()) {
            return "This can only be used in a field where monsters appear.";
        }
        for (Mob mob : field.getMobs()) {
            if (isFlameMonster(mob.getTemplateId())) {
                return "The Flame Monsters are already summoned here.";
            }
        }
        int level = Math.max(1, Math.min(chr.getLevel(), GameConstants.charExp.length - 1));
        long exp = Math.max(1, GameConstants.charExp[level] / EXP_DIVISOR);
        Position position = chr.getPosition();
        int spawned = 0;
        for (int i = 0; i < MOB_COUNT; i++) {
            int x = position.getX() + ((i % 5) - 2) * 80;
            Mob mob = field.spawnMob(FLAME_MONSTERS[i % FLAME_MONSTERS.length], x, position.getY(), false, 0);
            if (mob == null) {
                continue;
            }
            mob.getForcedMobStat().setLevel(level);
            mob.getForcedMobStat().setExp(exp);
            field.addLifeForTime(mob, DURATION_MS);
            spawned++;
        }
        return spawned == 0 ? "The Flame Monsters could not be summoned here." : null;
    }

    private static boolean isFlameMonster(int templateId) {
        for (int mob : FLAME_MONSTERS) {
            if (mob == templateId) {
                return true;
            }
        }
        return false;
    }
}
