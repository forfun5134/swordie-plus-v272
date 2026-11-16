package net.swordie.ms.client.jobs.sengoku;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.handlers.executors.EventManager;

import java.util.Set;
import java.util.concurrent.ScheduledFuture;
import java.util.function.LongSupplier;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieCalcDamageStat;

/**
 * Oni's Berserk stacks: the client takes them from the IndieCalcDamageStat entry of skill 42110007 (n = stacks, t = the
 * Oni's time left). Skill 42141003's text gives them: ten on the summon, one lost every five seconds on standby, one
 * gained by each attack of Oni's, ten at most. SkillInfo does not read dummyStr, so the numbers are kept here.
 */
final class KannaBerserk {

    static final int BERSERK = 42110007;
    private static final int MAX_STACKS = 10;
    private static final long STANDBY_MS = 5000;
    private static final Set<Integer> ONI_ATTACKS = Set.of(
            Kanna.CELESTIAL_STRIKE, Kanna.HEXA_CELESTIAL_STRIKE, Kanna.LEAPING_STRIKE, Kanna.HEXA_LEAPING_STRIKE,
            Kanna.EXPLOSIVE_SOUL, Kanna.HEXA_EXPLOSIVE_SOUL, Kanna.ORDER_SPINNING_STRIKE_ATTACK,
            Kanna.HEXA_ORDER_SPINNING_STRIKE_ATTACK);

    private final Char chr;
    private final LongSupplier oniUntil;
    private int stacks;
    private ScheduledFuture<?> standby;

    KannaBerserk(Char chr, LongSupplier oniUntil) {
        this.chr = chr;
        this.oniUntil = oniUntil;
    }

    static boolean isOniAttack(int skillId) {
        return ONI_ATTACKS.contains(skillId);
    }

    /** The calc entry of a summoned Shikigami or of the stacks: n for ms. */
    static void putCalc(TemporaryStatManager tsm, int skillId, int n, long ms) {
        Option o = new Option(n, skillId, (int) ms);
        o.setInMillis(true);
        tsm.putCharacterStatValue(IndieCalcDamageStat, o, true);
    }

    void start() {
        stacks = MAX_STACKS;
        send();
        schedule();
    }

    void onOniAttack() {
        if (stacks == 0 && !isUp()) {
            return;
        }
        stacks = Math.min(MAX_STACKS, stacks + 1);
        send();
        schedule();
    }

    void stop() {
        if (standby != null) {
            standby.cancel(false);
            standby = null;
        }
        stacks = 0;
    }

    private boolean isUp() {
        return oniUntil.getAsLong() > System.currentTimeMillis()
                && chr.getTemporaryStatManager().hasAOptByCTSAndSkill(IndieCalcDamageStat, BERSERK);
    }

    private void schedule() {
        if (standby != null) {
            standby.cancel(false);
        }
        standby = EventManager.addEvent(this::lose, STANDBY_MS);
    }

    private void lose() {
        if (!isUp()) {
            stop();
            return;
        }
        stacks--;
        send();
        if (stacks > 0) {
            schedule();
        } else {
            stop();
        }
    }

    private void send() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (stacks <= 0) {
            tsm.removeStatsBySkill(BERSERK);
            tsm.sendResetStatPacket();
            return;
        }
        long left = oniUntil.getAsLong() - System.currentTimeMillis();
        if (left <= 0) {
            return;
        }
        putCalc(tsm, BERSERK, stacks, left);
        tsm.sendSetStatPacket();
    }
}
