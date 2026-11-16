package net.swordie.ms.world.field.instance.instancehelper.boss;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.util.Position;
import net.swordie.ms.world.field.Field;

/**
 * Bellona (v272; Easy, Normal, Hard): phase 1 in the Temple of Thenia, phase 2 as Berserk Bellona in the Cursed
 * Temple, then the Ark of Solatum in Solatum's Legacy. Maps from boss-bellona.tsv; monsters, death count (8 / 8 / 5)
 * and contexts from Mob.wz BossFieldSetInfo.img/bossBellona, sent like Jupiter's (same image, DeathCountKey role).
 * The data has no HP, clock or spawn points, so the fight does not start until the table has them. Not run: the
 * Madness gauge and Insane Mode, marks, recoverable HP, the Spirit Columns, the phase intros and every pattern
 * (their numbers are not in the client either).
 */
public class BellonaInstanceHelper extends StagedBossHelper {

    private static final int DEATH_COST = 1;
    private static final int SECOND_PHASE = 2;
    private static final long CONTEXT_DELAY_MS = 1000;

    private volatile BellonaData.Mode mode;
    private Stage[] stages;
    private FieldSetContext ctx;

    private BellonaData.Mode mode() {
        if (mode == null) {
            Object prop = getInstance() == null ? null : getInstance().getProperty(BellonaData.MODE_KEY);
            BellonaData.Mode m = prop instanceof Number n ? BellonaData.modes().get(n.intValue()) : null;
            if (m == null && getInstance() != null) {
                m = BellonaData.modeOf(getInstance().getEnterFieldId());
            }
            mode = m != null ? m : BellonaData.modes().values().iterator().next();
        }
        return mode;
    }

    private int mob(int index) {
        return BellonaData.fieldSet().mob(index, mode().difficulty());
    }

    private synchronized FieldSetContext ctx() {
        if (ctx == null) {
            FieldSetContext c = new FieldSetContext();
            BellonaData.FieldSet set = BellonaData.fieldSet();
            for (BellonaData.Context f : set.fieldContexts()) {
                c.field(f.key(), f.def(), f.min(), f.max());
            }
            for (BellonaData.Context u : set.userContexts(mode().difficulty())) {
                c.user(u.key(), u.def(), u.min(), u.max());
                if (u.role() != null) {
                    c.userAlias(u.role(), u.key());
                }
            }
            ctx = c;
        }
        return ctx;
    }

    @Override
    protected synchronized Stage[] stages() {
        if (stages == null) {
            BellonaData.Mode m = mode();
            Position p1 = m.pos1() == null ? new Position() : m.pos1();
            Position p2 = m.pos2() == null ? new Position() : m.pos2();
            stages = new Stage[]{
                    new Stage(m.fight1(), mob(BellonaData.MOB_PHASE1), m.hp1(), new int[0], 0, p1.getX(), p1.getY()),
                    new Stage(m.fight2(), mob(BellonaData.MOB_PHASE2), m.hp2(), new int[0], 0, p2.getX(), p2.getY())};
        }
        return stages;
    }

    @Override
    protected void startMechanics() {
        if (!mode().open()) {
            log.warn("[Bellona] " + mode().name() + ": boss-bellona.tsv has no HP, clock or spawn points for this "
                    + "difficulty (not in the game data), the fight is not started");
            return;
        }
        super.startMechanics();
    }

    @Override
    protected void onStageStarted(int index) {
        if (index > 0) {
            ctx().set(BellonaData.PHASE, SECOND_PHASE);
            ctx().flush(getField(), false);
        }
    }

    @Override
    public void onWarp(Char chr, Field oldField, Field newField) {
        super.onWarp(chr, oldField, newField);
        if (newField != null && (newField.getId() == mode().fight1() || newField.getId() == mode().fight2())) {
            ctx().join(chr);
            EventManager.addEvent(() -> {
                if (chr.getField() == newField) {
                    ctx().send(chr);
                }
            }, CONTEXT_DELAY_MS);
        }
    }

    @Override
    protected Gauge gauge() {
        return Gauge.PER_PLAYER;
    }

    @Override
    protected int gaugeMax() {
        return BellonaData.fieldSet().deathCount(mode().difficulty());
    }

    @Override
    protected int[] gaugeCost() {
        return new int[]{DEATH_COST};
    }

    @Override
    protected String gaugeName() {
        return "Death Count";
    }

    @Override
    protected boolean gaugeChat() {
        return false;
    }

    @Override
    protected void sendGauge(Char chr, int value) {
        ctx().set(chr, BellonaData.DEATH_COUNT, value);
        ctx().flush(chr.getField(), false);
    }

    @Override
    protected int rewardFieldId() {
        return mode().reward();
    }

    @Override
    public boolean usesField(int fieldId) {
        return mode().uses(fieldId);
    }

    @Override
    protected int chestId() {
        return mob(BellonaData.MOB_REWARD);
    }

    @Override
    protected Position chestPos() {
        return mode().chestPos() == null ? new Position() : mode().chestPos();
    }

    @Override
    protected String bossName() {
        return "Bellona";
    }
}
