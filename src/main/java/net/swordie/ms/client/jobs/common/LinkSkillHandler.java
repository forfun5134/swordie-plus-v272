package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.flora.Ark;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.nova.Kain;
import net.swordie.ms.client.jobs.sengoku.Hayato;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.BaseStat;
import net.swordie.ms.loaders.SkillData;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieCrDmg;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieNBDR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.LPBattleMode;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.MukhyunLinkSkill;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.NatureFriend;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.IndieDamR;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.PriorPreparation;

/**
 * Created on 28/12/2021.
 *
 * @author Asura
 */
public class LinkSkillHandler implements ICommonSkillHandler {


    private Char chr;

    public LinkSkillHandler(Char chr) {
        this.chr = chr;
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {

    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        //
        // Lara : Nature's Friend
        // Upon mob death, increment count. Upon defeating {x} monsters. give {w} NBDR buff for {time} and place skill on cooldown for {cooltime}
        //
        if (chr.hasSkill(Lara.NATURE_FRIEND_ORIGIN) || chr.hasSkill(Lara.NATURE_FRIEND_LINKED)) {
            natureFriend(attackInfo);
        }
        //
        // Kain : Time to Prepare
        // Upon defeating 8 enemies or hitting boss 5 times, increment count. Upon reaching 5 counts, give {w} Damage buff for {time} and place skill on cooldown for {cooltime}
        //
        if (chr.hasSkill(Kain.PRIOR_PREPARATION_ORIGIN) || chr.hasSkill(Kain.PRIOR_PREPARATION_LINKED)) {
            priorPreparation(attackInfo);
        }
        if (!attackInfo.mobAttackInfo.isEmpty()) {
            innateGift();
            qiCultivation(attackInfo);
        }
    }

    // Khali's Innate Gift: on attack, prop% to recover x% of max HP/MP every second for time (cooldown)
    private static final int INNATE_GIFT_ORIGIN = 150030241;
    private static final int INNATE_GIFT_LINKED = 80003224;
    // Mo Xuan's Qi Cultivation: each boss hit (once per cooldown) adds a stack of +y% boss damage, up to x, for time.
    // The client reads the stack count from MukhyunLinkSkill and adds the boss damage itself.
    private static final int QI_CULTIVATION_ORIGIN = 170000241;
    private static final int QI_CULTIVATION_LINKED = 80011964;

    private int linkLevel(int origin, int linked) {
        return Math.max(chr.getSkillLevel(origin), chr.getSkillLevel(linked));
    }

    /** The id the buff is shown under: the link when the character has it, else the class's own skill. */
    private int heldSkillId(int origin, int linked) {
        return chr.getSkillLevel(linked) > 0 ? linked : origin;
    }

    private void innateGift() {
        int slv = linkLevel(INNATE_GIFT_ORIGIN, INNATE_GIFT_LINKED);
        var si = SkillData.getSkillInfoById(INNATE_GIFT_ORIGIN);
        if (slv <= 0 || si == null || chr.hasSkillOnCooldown(INNATE_GIFT_ORIGIN)
                || !net.swordie.ms.util.Util.succeedProp(si.getValue(prop, slv))) {
            return;
        }
        int pct = si.getValue(x, slv);
        int seconds = Math.max(1, si.getValue(time, slv));
        chr.setSkillCooldown(INNATE_GIFT_ORIGIN, slv); // hardcode-ok
        net.swordie.ms.handlers.executors.EventManager.addFixedRateEvent(() -> {
            if (chr.getField() != null && chr.getHP() > 0) {
                chr.heal(chr.getHPPerc(pct));
                chr.healMP(chr.getMaxMP() * pct / 100);
            }
        }, 1000, 1000, seconds);
    }

    private void qiCultivation(AttackInfo attackInfo) {
        int slv = linkLevel(QI_CULTIVATION_ORIGIN, QI_CULTIVATION_LINKED);
        var si = SkillData.getSkillInfoById(QI_CULTIVATION_ORIGIN);
        if (slv <= 0 || si == null || chr.hasSkillOnCooldown(QI_CULTIVATION_ORIGIN)
                || attackInfo.mobAttackInfo.stream().noneMatch(mai -> mai.isBoss)) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        int held = tsm.hasStat(MukhyunLinkSkill) ? tsm.getOption(MukhyunLinkSkill).nOption : 0;
        int stacks = nextStack(held, si.getValue(x, slv));
        int skillId = heldSkillId(QI_CULTIVATION_ORIGIN, QI_CULTIVATION_LINKED);
        tsm.putCharacterStatValue(MukhyunLinkSkill, new Option(stacks, skillId, si.getValue(time, slv)), true);
        tsm.sendSetStatPacket();
        chr.setSkillCooldown(QI_CULTIVATION_ORIGIN, slv); // hardcode-ok
    }

    /** One more stack, never past the most the skill holds. */
    static int nextStack(int held, int maxStacks) {
        return Math.min(held + 1, maxStacks);
    }

    // GMS's Solus requests reach the server 4.9 to 5 s apart for a 5 s w (Bosses 20261023.txt 17:13:03-17:13:23)
    private static final int SOLUS_STACK_LEEWAY_MS = 500;

    /**
     * Ark's Solus: the client asks for one more stack each w sec it stays in combat (and for the same count again at
     * the most), sending the count it wants. Each stack lasts time sec and gives q% damage plus y% per stack.
     */
    public static void solusStackRequest(Char chr, int requested) {
        int slv = Math.max(chr.getSkillLevel(Ark.SOLUS), chr.getSkillLevel(Job.SOLUS_ARK_LINK));
        var si = slv <= 0 ? null : SkillData.getSkillInfoById(Job.SOLUS_ARK_LINK);
        if (si == null) {
            return;
        }
        var tsm = chr.getTemporaryStatManager();
        var heldOption = tsm.hasStat(LPBattleMode) ? tsm.getOption(LPBattleMode) : null;
        int held = heldOption == null ? 0 : heldOption.nOption;
        long sinceHeld = heldOption == null ? Long.MAX_VALUE : System.currentTimeMillis() - heldOption.tStartLong;
        long interval = si.getValue(w, slv) * 1000L - SOLUS_STACK_LEEWAY_MS;
        if (!isSolusStackAllowed(requested, held, si.getValue(x, slv), sinceHeld, interval)) {
            return;
        }
        int skillId = chr.getSkillLevel(Job.SOLUS_ARK_LINK) > 0 ? Job.SOLUS_ARK_LINK : Ark.SOLUS;
        int duration = si.getValue(time, slv);
        tsm.putCharacterStatValue(LPBattleMode, new Option(requested, skillId, duration), true);
        tsm.putCharacterStatValue(IndieDamR, new Option(solusDamage(si.getValue(q, slv), si.getValue(y, slv),
                requested), skillId, duration), true);
        tsm.sendSetStatPacket();
    }

    /**
     * A request may keep the count, follow one lost to expiry, or add one stack once the combat interval has passed
     * since the held stack was given; never past the most.
     */
    static boolean isSolusStackAllowed(int requested, int held, int maxStacks, long msSinceHeld, long intervalMs) {
        if (requested < 0 || requested > maxStacks || Math.abs(requested - held) > 1) {
            return false;
        }
        return requested <= held || msSinceHeld >= intervalMs;
    }

    static int solusDamage(int baseDamage, int damagePerStack, int stacks) {
        return baseDamage + damagePerStack * stacks;
    }

    /**
     * Hayato's Moonlit Blade Learnings: +indieCD% Critical Damage while Critical Rate is at least x% and Critical
     * Damage at least y% (its own bonus left out). The client shows it as an IndieCrDmg buff with no end time, and the
     * server counts the same buff in the character's stats. Kept in step with the stats on every character update.
     */
    public static void syncMoonlitBladeLearnings(Char chr) {
        var tsm = chr.getTemporaryStatManager();
        var heldOrigin = tsm.getOptByCTSAndSkill(IndieCrDmg, Hayato.MOONLIT_BLADE_LEARNINGS);
        var heldLink = tsm.getOptByCTSAndSkill(IndieCrDmg, Hayato.MOONLIT_BLADE_LEARNINGS_LINK);
        int linkLevel = chr.getSkillLevel(Hayato.MOONLIT_BLADE_LEARNINGS_LINK);
        int slv = Math.max(chr.getSkillLevel(Hayato.MOONLIT_BLADE_LEARNINGS), linkLevel);
        if (slv <= 0 && heldOrigin == null && heldLink == null) {
            return;
        }
        var si = slv <= 0 ? null : SkillData.getSkillInfoById(Hayato.MOONLIT_BLADE_LEARNINGS);
        int ownBonus = (heldOrigin == null ? 0 : heldOrigin.nOption) + (heldLink == null ? 0 : heldLink.nOption);
        boolean active = si != null && isMoonlitBladeActive(chr.getTotalStat(BaseStat.cr),
                chr.getTotalStat(BaseStat.crDmg) - ownBonus, si.getValue(x, slv), si.getValue(y, slv));
        int skillId = linkLevel > 0 ? Hayato.MOONLIT_BLADE_LEARNINGS_LINK : Hayato.MOONLIT_BLADE_LEARNINGS;
        var keep = !active ? null : skillId == Hayato.MOONLIT_BLADE_LEARNINGS_LINK ? heldLink : heldOrigin;
        if (heldOrigin != null && heldOrigin != keep) {
            tsm.removeIndieStat(IndieCrDmg, heldOrigin);
        }
        if (heldLink != null && heldLink != keep) {
            tsm.removeIndieStat(IndieCrDmg, heldLink);
        }
        if (!active) {
            return;
        }
        int bonus = si.getValue(indieCD, slv);
        if (keep == null || keep.nOption != bonus) {
            tsm.putCharacterStatValue(IndieCrDmg, new Option(bonus, skillId, 0), true);
            tsm.sendSetStatPacket();
        }
    }

    static boolean isMoonlitBladeActive(int critRate, int critDamage, int minCritRate, int minCritDamage) {
        return critRate >= minCritRate && critDamage >= minCritDamage;
    }

    private void natureFriend(AttackInfo attackInfo) {
        if (chr.hasSkillOnCooldown(Lara.NATURE_FRIEND_ORIGIN)) {
            return;
        }

        var si = SkillData.getSkillInfoById(Lara.NATURE_FRIEND_ORIGIN);
        var slv = chr.getSkillLevel(Lara.NATURE_FRIEND_LINKED);
        if (slv <= 0) {
            slv = chr.getSkillLevel(Lara.NATURE_FRIEND_ORIGIN);
        }

        var tsm = chr.getTemporaryStatManager();

        var deadMobCount = (int) (attackInfo.mobAttackInfo.stream().filter(mai -> mai.mobDies && !mai.isBoss).count());

        if (deadMobCount <= 0) {
            return;
        }

        var currentStack = tsm.getOption(NatureFriend).nOption;
        var newStack = currentStack + deadMobCount;

        var threshold = si.getValue(x, slv);
        var buffNBDRValue = si.getValue(w, slv);
        var tOpt = si.getValue(time, slv);

        var giveBuff = newStack >= threshold;

        if (giveBuff) {
            tsm.removeStatsBySkill(Lara.NATURE_FRIEND_LINKED_BUFF);
            tsm.putCharacterStatValue(IndieNBDR, new Option(buffNBDRValue, Lara.NATURE_FRIEND_ORIGIN, tOpt), true);
            tsm.sendSetStatPacket();
            chr.setSkillCooldown(Lara.NATURE_FRIEND_ORIGIN, slv); // hardcode-ok
        } else {
            tsm.putCharacterStatValue(NatureFriend, new Option(Math.max(0, Math.min(newStack, threshold)), Lara.NATURE_FRIEND_LINKED_BUFF, 0), true);
            tsm.sendSetStatPacket();
        }
    }

    private void priorPreparation(AttackInfo attackInfo) {
        if (chr.hasSkillOnCooldown(Kain.PRIOR_PREPARATION_ORIGIN)) {
            return;
        }

        int slv = Math.max(
                chr.getSkillLevel(Kain.PRIOR_PREPARATION_LINKED),
                chr.getSkillLevel(Kain.PRIOR_PREPARATION_ORIGIN)
        );
        if (slv <= 0) {
            return;
        }

        var si = SkillData.getSkillInfoById(Kain.PRIOR_PREPARATION_ORIGIN);
        if (si == null) {
            return;
        }

        var tsm = chr.getTemporaryStatManager();

        int prepStacks = 0;
        int mobKills = 0;
        int bossHits = 0;

        if (tsm.hasStat(PriorPreparation)) {
            var o = tsm.getOption(PriorPreparation);
            prepStacks = o.nOption;
            mobKills = o.xOption;
            bossHits = o.yOption;
        }

        int mobThreshold = si.getValue(x, slv);
        int bossThreshold = si.getValue(w, slv);
        int maxPrep = si.getValue(u, slv);

        boolean changed = false;

        for (var mai : attackInfo.mobAttackInfo) {
            if (mai.isBoss) {
                bossHits++;
                changed = true;

                if (bossHits >= bossThreshold) {
                    prepStacks++;
                    bossHits = 0;
                    mobKills = 0;
                    break;
                }
            } else if (mai.mobDies) {
                mobKills++;
                changed = true;

                if (mobKills >= mobThreshold) {
                    prepStacks++;
                    bossHits = 0;
                    mobKills = 0;
                    break;
                }
            }
        }

        if (!changed) {
            return;
        }

        prepStacks = Math.min(prepStacks, maxPrep);

        if (prepStacks >= maxPrep) {
            tsm.removeStatsBySkill(Kain.PRIOR_PREPARATION_LINKED_BUFF);

            int dmgInc = si.getValue(y, slv);
            int dur = si.getValue(time, slv);

            tsm.putCharacterStatValue(
                    IndieDamR,
                    new Option(dmgInc, Kain.PRIOR_PREPARATION_ORIGIN, dur),
                    true
            );
            tsm.sendSetStatPacket();

            chr.setSkillCooldown(Kain.PRIOR_PREPARATION_ORIGIN, slv); // hardcode-ok
        } else {
            var o = new Option(prepStacks, Kain.PRIOR_PREPARATION_LINKED_BUFF, 0);
            o.xOption = mobKills;
            o.yOption = bossHits;

            tsm.putCharacterStatValue(PriorPreparation, o, true);
            tsm.sendSetStatPacket();
        }
    }

    @Override
    public void handleHit(Client c, HitInfo hitInfo) {

    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {

    }

    @Override
    public void handleChangeHP(int curHP, int newHP) {

    }

    @Override
    public void handleChangeMP(int curMP, int newMP) {

    }
}
