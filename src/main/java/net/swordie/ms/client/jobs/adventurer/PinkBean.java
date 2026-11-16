package net.swordie.ms.client.jobs.adventurer;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.MobAttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.concurrent.ScheduledFuture;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class PinkBean extends Job {
    private static final int[] SHADOW_ACTION_DELAY_MS = {400, 800, 1200};
    private static final int[] SHADOW_MOVEMENT_DELAY_MS = {30, 60, 90};

    private static int shadowTier(int shadowId) {
        return shadowId == PINK_SHADOW ? 0 : shadowId == PINK_SHADOW_2 ? 1 : 2;
    }

    public static final int CHILL_OUT_ZZZ = 131001306; //Buff
    public static final int CHILL_OUT_TONGUE_OUT = 131001106; //Buff
    public static final int CHILL_OUT_MYSTERIOUS_COCKTAIL = 131001406; //Buff
    public static final int CHILL_OUT_NOM_NOM_MEAT = 131001206; //Buff
    public static final int CHILL_OUT_HEADSET = 131001506; //Buff

    public static final int INSTANT_GARDEN_POSIE = 131001107; //Area of Effect
    public static final int INSTANT_GARDEN_BREEZY = 131001207; //Area of Effect
    public static final int INSTANT_GARDEN_PRETTY = 131001307; //Summon

    public static final int GO_MINI_BEANS = 131001015; //   ON/OFF buff
    public static final int MINI_BEANS = 131002015; //Summon Info
    public static final int EVERYBODY_HAPPY = 131001009; //Buff
    public static final int LETS_ROLL = 131001004;
    public static final int BLAZING_YOYO = 131001010;
    public static final int BLAZING_YOYO_2 = 131001011;
    public static final int PINK_SHADOW = 131001017; // 1st / 2nd / 3rd shadow: one per cast, up to 3
    public static final int PINK_SHADOW_2 = 131002017;
    public static final int PINK_SHADOW_3 = 131003017;
    public static final int GO_PINK_BEANS = 131001019;
    public static final int PINK_SPLITTER = 131001025;
    public static final int PINK_WARRIOR = 131001018;
    public static final int MATRYOSHKA = 131001023;
    public static final int TWILIGHT_OF_GODS = 131001022; // + 131002022 / 131003022: the other sculptures
    public static final int TRIPLE_COLOR_SPOTLIGHT = 131001027;
    public static final int TRIPLE_COLOR_SPOTLIGHT_BUFF = 131004027; // the per-spotlight stats

    private int yoyo;
    private static final int MAX_YOYO_STACK = 8;
    public static final int TWILIGHT_OF_GODS_2 = 131002022;
    public static final int PINK_BEANS_DIGNITY_MINI_BEAN_ATTACK = 131003016;
    public static final int TWILIGHT_OF_GODS_3 = 131003022;
    private ScheduledFuture yoyoStackTimer;


    public PinkBean(Char chr) {
        super(chr);
        // TODO yoyo Stack timer
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isPinkBean(id);
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = chr.getSkill(attackInfo.skillId);
        int skillID = 0;
        SkillInfo si = null;
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        int slv = 0;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skill.getSkillId());
            slv = (byte) skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }
        if (hasHitMobs) {
            if (skillID != MINI_BEANS) {
                summonGoMiniBeans(attackInfo);
            }
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {
        }

        super.handleAttack(c, attackInfo);
    }

    private void yoyoIncrement() {
        incrementYoYoStack(1);
    }

    private void costYoYo() {
        Option o = new Option();
        o.nOption = (yoyo - 1);
        chr.getTemporaryStatManager().putCharacterStatValue(PinkbeanYoYoStack, o);
        chr.getTemporaryStatManager().sendSetStatPacket();
    }

    public void incrementYoYoStack(int amount) {
        yoyo += amount;
        yoyo = Math.min(MAX_YOYO_STACK, yoyo);
        //updateYoYo();
    }

    public void yoyoInterval() {
        if (yoyoStackTimer != null && !yoyoStackTimer.isDone()) {
            yoyoStackTimer.cancel(false);
        }
        yoyoStackTimer = EventManager.addFixedRateEvent(this::yoyoInterval, 0, 1000);
    }
/*
    private void updateYoYo() {
        Option o = new Option();
        o.nOption = yoyo;
        chr.getTemporaryStatManager().putCharacterStatValue(PinkbeanYoYoStack, o);
        chr.getTemporaryStatManager().sendSetStatPacket();
    }
*/

    private void summonGoMiniBeans(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        Field field;
        Summon summon;
       /* if (tsm.hasStat(PinkbeanMinibeenMove)) {
            SkillInfo miniBeanInfo = SkillData.getSkillInfoById(GO_MINI_BEANS);
            int slv = (byte) miniBeanInfo.getCurrentLevel();
            int minibeanproc = 100;//   miniBeanInfo.getValue(z, miniBeanInfo.getCurrentLevel());
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                if (mob == null) {
                    continue;
                }
                if (Util.succeedProp(minibeanproc)) {
                    summon = Summon.getSummonBy(chr, MINI_BEANS, slv);
                    field = chr.getField();
                    summon.setFlyMob(true);
                    summon.setPosition(mob.getPosition());
                    summon.setMoveAbility(MoveAbility.FlyRandom);
                    field.spawnSummon(summon);
                }
            }
        }*/
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    /**
     * Triple Color Spotlight: the client reports how many spotlights shine on you (0-3). Status Resistance, Critical
     * Rate and Final Damage from 131004027 once per spotlight, while you stand in them; the client reads the count
     * from TempSecondaryStat (r 131004027).
     */
    public void giveSpotlightBuff(boolean giveBuff, int stack) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option spot = tsm.getOptByCTSAndSkill(SpotLight, TRIPLE_COLOR_SPOTLIGHT);
        if (stack < 0 || stack > 3) {
            return;
        }
        if (spot == null || !giveBuff || stack == 0) {
            if (tsm.hasStatBySkillId(TRIPLE_COLOR_SPOTLIGHT_BUFF)) {
                tsm.removeStatsBySkill(TRIPLE_COLOR_SPOTLIGHT_BUFF);
                tsm.sendResetStatPacket();
            }
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(TRIPLE_COLOR_SPOTLIGHT_BUFF);
        int left = (int) spot.getRemainingTime();
        if (si == null || left <= 0) {
            return;
        }
        int slv = 1;
        var stats = new net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat[]{IndieAsrR, IndieCr, IndiePMdR};
        int[] values = {si.getValue(indieAsrR, slv), si.getValue(indieCr, slv), si.getValue(indiePMdR, slv)};
        for (int i = 0; i < stats.length; i++) {
            Option o = new Option(stack * values[i], TRIPLE_COLOR_SPOTLIGHT_BUFF, left);
            o.setInMillis(true);
            tsm.putCharacterStatValue(stats[i], o, true);
        }
        Option count = new Option(stack, TRIPLE_COLOR_SPOTLIGHT_BUFF, left);
        count.xOption = stack;
        count.setInMillis(true);
        tsm.putCharacterStatValue(TempSecondaryStat, count, true);
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleRemoveCTS(net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat cts, Option o) {
        if (cts == SpotLight && o != null && o.rOption == TRIPLE_COLOR_SPOTLIGHT) {
            chr.getTemporaryStatManager().removeStatsBySkill(TRIPLE_COLOR_SPOTLIGHT_BUFF);
        }
        super.handleRemoveCTS(cts, o);
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        // the client sends Chill Out's / Instant Garden's random form, which isn't a learned skill
        SkillInfo si = SkillData.getSkillInfoById(skillId);
        if (si == null) {
            return;
        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        Option o6 = new Option();
        switch (skillId) {
            case CHILL_OUT_TONGUE_OUT:
                castChillOutTongueOut(chr, tsm, skillId, slv, si, inPacket);
                break;
            case BLAZING_YOYO:
            case BLAZING_YOYO_2:
                costYoYo();
                break;

            case INSTANT_GARDEN_BREEZY:
                castInstantGardenBreezy(chr, tsm, skillId, slv);
                break;
            case INSTANT_GARDEN_POSIE:
                castInstantGardenPosie(chr, tsm, skillId, slv);
                break;
            case CHILL_OUT_ZZZ:
                castChillOutZzz(chr, tsm, skillId, slv, si);
                break;
            case CHILL_OUT_MYSTERIOUS_COCKTAIL:
                castChillOutMysteriousCocktail(chr, tsm, skillId, slv, si);
                break;
            case CHILL_OUT_NOM_NOM_MEAT:    //Regen 1%MaxHP per second
                castChillOutNomNomMeat(chr, tsm, skillId, slv, si);
                break;
            case CHILL_OUT_HEADSET:
                castChillOutHeadset(chr, tsm, skillId, slv, si);
                break;
            case PINK_SHADOW:
            case PINK_SHADOW_2:
            case PINK_SHADOW_3:
                castPinkShadow(chr, tsm, skillId, slv);
                break;
            case TRIPLE_COLOR_SPOTLIGHT:
                // the client places the 3 spotlights, attacks with them and reports how many shine on you
                tsm.putCharacterStatValue(SpotLight, new Option(1, skillId, si.getValue(time, slv)), true);
                break;
            case MATRYOSHKA:
                // invincible while it lasts (the doll attacks are the client's)
                tsm.putCharacterStatValue(NotDamaged, new Option(1, skillId, si.getValue(time, slv)));
                tsm.putCharacterStatValue(PinkbeanMatryoshka, new Option(1, skillId, si.getValue(time, slv)));
                break;
            case PINK_WARRIOR:
                // AP-assigned stats +1% per y levels
                o1.nOption = chr.getLevel() / Math.max(1, si.getValue(y, slv));
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(BasicStatUp, o1);
                break;
            case TWILIGHT_OF_GODS:
                // Ariel, Solomon and Rex, Hugin and Munin: three stationary sculptures
                for (int sculpture : new int[]{TWILIGHT_OF_GODS, TWILIGHT_OF_GODS_2, TWILIGHT_OF_GODS_3}) {
                    Summon statue = Summon.getSummonBy(chr, sculpture, sculpture == TWILIGHT_OF_GODS ? slv : Math.min(300, chr.getLevel())); // the others scale by level
                    statue.setFlyMob(false);
                    statue.setMoveAbility(MoveAbility.Stop);
                    chr.getField().spawnSummonAndRemoveOld(statue);
                }
                break;
            case GO_PINK_BEANS:
            case PINK_SPLITTER: {
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setFlyMob(false);
                summon.setMoveAbility(MoveAbility.Stop);
                chr.getField().spawnSummonAndRemoveOld(summon);
                break;
            }
            case INSTANT_GARDEN_PRETTY: //Summon
                Summon summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setFlyMob(false);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.None);
                summon.setAttackActive(false);
                chr.getField().spawnSummonAndRemoveOld(summon);
                break;

         /*   case GO_MINI_BEANS: //  ON/OFF Buff
                o1.nOption = 1;
                o1.rOption = skillId;
                tsm.putCharacterStatValue(PinkbeanMinibeenMove, o1);
                break;*/
            case EVERYBODY_HAPPY:
                castEverybodyHappy(chr, tsm, skillId, slv, si);
                break;
        }
        tsm.sendSetStatPacket();
    }

    private void castChillOutTongueOut(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si, InPacket inPacket) {
        Option o1 = new Option();
        Option o3 = new Option();
        o1.nOption = si.getValue(z, slv); // z is already negative (-50)
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        Rect rect = new Rect(inPacket.decodeShort(), inPacket.decodeShort()
                , inPacket.decodeShort(), inPacket.decodeShort());
        int tongueOutHit = 0;
        for (Life life : chr.getField().getLifesInRect(rect)) {
            if (tongueOutHit >= si.getValue(mobCount, slv)) {
                break;
            }
            if (life instanceof Mob && ((Mob) life).getHp() > 0) {
                Mob mob = (Mob) life;
                MobTemporaryStat mts = mob.getTemporaryStat();
                mts.addStatOptionsAndBroadcast(chr, MobStat.PDR, o1);
                mts.addStatOptionsAndBroadcast(chr, MobStat.MDR, o1);
                tongueOutHit++;
            }
        }
        o3.rOption = skillId;
        o3.nOption = si.getValue(indieExp, slv);
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o3);
    }

    private void castInstantGardenBreezy(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        SkillInfo isb = SkillData.getSkillInfoById(INSTANT_GARDEN_BREEZY);
        AffectedArea aa = AffectedArea.getPassiveAA(chr, INSTANT_GARDEN_BREEZY, slv);
        aa.setPosition(chr.getPosition());
        if (chr.isLeft()) {
            aa.setFlip(false);
        } else {
            aa.setFlip(true);
        }
        aa.setRect(aa.getPosition().getRectAround(isb.getRects().get(0)));
        aa.setDelay((short) 10);
        chr.getField().spawnAffectedArea(aa);
    }

    private void castInstantGardenPosie(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        SkillInfo isp = SkillData.getSkillInfoById(INSTANT_GARDEN_POSIE);
        AffectedArea aa2 = AffectedArea.getPassiveAA(chr, INSTANT_GARDEN_POSIE, slv);
        aa2.setPosition(chr.getPosition());
        if (chr.isLeft()) {
            aa2.setFlip(false);
        } else {
            aa2.setFlip(true);
        }
        aa2.setRect(aa2.getPosition().getRectAround(isp.getRects().get(0)));
        aa2.setDelay((short) 12);
        chr.getField().spawnAffectedArea(aa2);
    }

    private void castChillOutZzz(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.rOption = skillId;
        o1.nOption = si.getValue(indiePadR, slv);
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePADR, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieExp, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o2);
    }

    private void castChillOutMysteriousCocktail(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.rOption = skillId;
        o1.nOption = si.getValue(indieAsrR, slv);
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAsrR, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieExp, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o2);
    }

    private void castChillOutNomNomMeat(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        o1.nOption = si.getValue(dotHealHPPerSecondR, slv);
        o1.rOption = skillId;
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(DotHealHPPerSecond, o1);  //DoTHealHPPerSecond  Rate?
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieExp, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o2);
    }

    private void castChillOutHeadset(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        o1.rOption = skillId;
        o1.nOption = si.getValue(indieAsrR, slv);
        o1.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieAsrR, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieExp, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o2);
        o3.rOption = skillId;
        o3.nOption = si.getValue(indiePadR, slv);
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePADR, o3);
    }

    private void castPinkShadow(Char chr, TemporaryStatManager tsm, int skillId, int slv) {
        Field field = chr.getField();
        int shadowId = skillId;
        if (skillId == PINK_SHADOW) {
            // the first of the three shadows not out yet
            for (int id : new int[]{PINK_SHADOW, PINK_SHADOW_2, PINK_SHADOW_3}) {
                shadowId = id;
                if (field.getSummonByChrAndSkillId(chr, id) == null) {
                    break;
                }
            }
        }
        Summon shadow = Summon.getSummonBy(chr, shadowId, slv);
        shadow.setAvatarLook(chr.getAvatarData().getAvatarLook());
        shadow.setFlyMob(false);
        shadow.setMoveAbility(MoveAbility.WalkClone);
        shadow.setActionDelay(SHADOW_ACTION_DELAY_MS[shadowTier(shadowId)]);
        shadow.setMovementDelay(SHADOW_MOVEMENT_DELAY_MS[shadowTier(shadowId)]);
        field.spawnSummonAndRemoveOld(shadow);
    }

    private void castEverybodyHappy(Char chr, TemporaryStatManager tsm, int skillId, int slv, SkillInfo si) {
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        Option o5 = new Option();
        o1.nOption = 1;
        o1.rOption = skillId;
        o1.tOption = si.getValue(y, slv);
        tsm.putCharacterStatValue(NotDamaged, o1);
        o2.rOption = skillId;
        o2.nOption = si.getValue(indieExp, slv);
        o2.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieEXP, o2);
        o3.rOption = skillId;
        o3.nOption = si.getValue(indieSpeed, slv);
        o3.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieSpeed, o3);
        o4.rOption = skillId;
        o4.nOption = si.getValue(indiePadR, slv);
        o4.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndiePADR, o4);
        o5.rOption = skillId;
        o5.nOption = si.getValue(indieMadR, slv);
        o5.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(IndieMADR, o5);
    }


    @Override
    public void stopTimers() {
        if (yoyoStackTimer != null) {
            yoyoStackTimer.cancel(false);
        }
        super.stopTimers();
    }
}