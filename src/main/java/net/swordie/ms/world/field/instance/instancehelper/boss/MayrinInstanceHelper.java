package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Set;

/**
 * Mayrin (v272 season boss; Normal, Hard; solo): one fight map where Mayrin (phase 1) is replaced by Mayrin, the Guide
 * of Fate at 50% HP with the HP left (BossFieldSetInfo.img/bossMaerin), then the Forbidden Relic in the Forbidden
 * Chapel, the clear monster. The clear pays BossParty.img seasonBossReward. The data has no HP, death count or spawn
 * points, so the fight does not start until boss-mayrin.tsv has them. Not run: the Destiny card round, the Order
 * skills, the Altar of Fate, Moments of Destiny and every pattern.
 */
public class MayrinInstanceHelper extends StagedBossHelper {
    private volatile MayrinData.Mode mode;
    private Stage[] stages;
    private volatile boolean secondPhase;
    private volatile boolean rewarded;

    private MayrinData.Mode mode() {
        if (mode == null) {
            Object prop = getInstance() == null ? null : getInstance().getProperty(MayrinData.MODE_KEY);
            MayrinData.Mode m = prop instanceof Number n ? MayrinData.modes().get(n.intValue()) : null;
            if (m == null && getInstance() != null) {
                m = MayrinData.modeOf(getInstance().getEnterFieldId());
            }
            mode = m != null ? m : MayrinData.modes().values().iterator().next();
        }
        return mode;
    }

    private Stage stageOf(int holder) {
        MayrinData.Mode m = mode();
        Position p = m.pos() == null ? new Position() : m.pos();
        return new Stage(m.fight(), holder, m.hp(), new int[0], 0, p.getX(), p.getY());
    }

    @Override
    protected synchronized Stage[] stages() {
        if (stages == null) {
            stages = new Stage[]{stageOf(mode().boss())};
        }
        return stages;
    }

    @Override
    protected Set<Integer> getBossIds() {
        return Set.of(mode().boss(), mode().boss2());
    }

    @Override
    protected void startMechanics() {
        if (!mode().open()) {
            log.warn("[Mayrin] " + mode().name() + ": boss-mayrin.tsv has no HP or spawn points for this "
                    + "difficulty (not in the game data), the fight is not started");
            return;
        }
        super.startMechanics();
        every(1000, this::watchPhase);
    }

    private void watchPhase() {
        Mob boss = getBoss();
        if (!secondPhase && boss != null && boss.getTemplateId() == mode().boss()
                && holderHpPermille() <= mode().phase2Permille()) {
            changePhase(boss);
        }
    }

    private void changePhase(Mob boss) {
        Field field = getField();
        if (field == null) {
            return;
        }
        secondPhase = true;
        long hp = boss.getHp();
        Position pos = boss.getPosition() == null ? mode().pos2().deepCopy() : boss.getPosition().deepCopy();
        synchronized (this) {
            stages[0] = stageOf(mode().boss2());
        }
        despawn(boss);
        Mob next = field.spawnMob(mode().boss2(), pos.getX(), pos.getY(), false, mode().hp());
        if (next != null) {
            next.setHp(Math.max(1, hp));
        }
    }

    @Override
    protected int rewardFieldId() {
        return mode().reward();
    }

    @Override
    public boolean usesField(int fieldId) {
        return mode().uses(fieldId) || fieldId == mode().lobby();
    }

    @Override
    protected int chestId() {
        return mode().relic();
    }

    @Override
    protected Position chestPos() {
        return mode().relicPos() == null ? new Position() : mode().relicPos();
    }

    @Override
    protected String bossName() {
        return "Mayrin";
    }

    @Override
    public void onMobDeath(Field field, Mob mob) {
        super.onMobDeath(field, mob);
        if (mob.getTemplateId() != chestId() || rewarded) {
            return;
        }
        rewarded = true;
        MayrinData.Mode m = mode();
        for (Char chr : new ArrayList<>(field.getChars())) {
            chr.addMoney(m.rewardMeso());
            if (chr.canHold(m.rewardItem(), m.rewardCount())) {
                chr.addItemToInventory(m.rewardItem(), m.rewardCount());
            } else {
                chr.chatMessage("Your Use inventory is full: the Golden Meso Pouches could not be given.");
            }
        }
    }
}
