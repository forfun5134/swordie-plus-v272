package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.instance.instancehelper.InstanceHelper;

import java.util.concurrent.TimeUnit;

/**
 * Balrog's altar. While the sealed left arm stands no part takes damage; three minutes after it spawns it falls and
 * revives as the left arm, as on GMS v272. From then on every hit on the
 * body or an arm also comes off the HP-tag mob, whose death clears the altar.
 */
public class BalrogInstanceHelper extends InstanceHelper {

    static final int SEAL_SECONDS = 180;

    public static boolean isField(int fieldId) {
        return fieldId == BossConstants.EASY_BALROG_FIELD || fieldId == BossConstants.NORMAL_BALROG_FIELD;
    }

    static boolean isSeal(int templateId) {
        return templateId == BossConstants.EASY_BALROG_SEAL || templateId == BossConstants.NORMAL_BALROG_SEAL;
    }

    static boolean isHpTag(int templateId) {
        return templateId == BossConstants.EASY_BALROG_HP_TAG || templateId == BossConstants.NORMAL_BALROG_HP_TAG;
    }

    static boolean isPart(int templateId) {
        return contains(BossConstants.EASY_BALROG_PARTS, templateId) || contains(BossConstants.NORMAL_BALROG_PARTS, templateId);
    }

    private static boolean contains(int[] ids, int templateId) {
        for (int id : ids) {
            if (id == templateId) {
                return true;
            }
        }
        return false;
    }

    static boolean sealed(Field field) {
        return field != null && field.getMobs().stream().anyMatch(m -> isSeal(m.getTemplateId()) && !m.isDead());
    }

    private static Mob hpTag(Field field) {
        return field.getMobs().stream().filter(m -> isHpTag(m.getTemplateId()) && !m.isDead()).findAny().orElse(null);
    }

    @Override
    public void onMobSpawn(Field field, Mob mob) {
        if (isSeal(mob.getTemplateId())) {
            addTimer(EventManager.addEvent(() -> breakSeal(field, mob), SEAL_SECONDS, TimeUnit.SECONDS));
        }
    }

    static void breakSeal(Field field, Mob seal) {
        if (!seal.isDead() && seal.getField() == field && field.getMobs().contains(seal)) {
            seal.die(false);
        }
    }

    @Override
    public long onMobHit(Mob mob, Char dealer, long damage) {
        int id = mob.getTemplateId();
        if ((isPart(id) || isSeal(id) || isHpTag(id)) && sealed(mob.getField())) {
            return 0;
        }
        return damage;
    }

    @Override
    public void onMobDamaged(Mob mob, Char dealer, long damage) {
        if (dealer == null || !isPart(mob.getTemplateId()) || mob.getField() == null) {
            return;
        }
        Mob tag = hpTag(mob.getField());
        if (tag != null) {
            tag.damage(dealer, damage);
        }
    }

    @Override
    public void onMobDeath(Field field, Mob mob) {
        if (!isPart(mob.getTemplateId()) || field.getMobs().stream().anyMatch(m -> isPart(m.getTemplateId()) && !m.isDead())) {
            return;
        }
        Mob tag = hpTag(field);
        if (tag == null) {
            return;
        }
        Char killer = mob.getMostDamageChar();
        if (killer != null) {
            tag.damage(killer, tag.getHp());
        } else {
            tag.die(true);
        }
    }
}
