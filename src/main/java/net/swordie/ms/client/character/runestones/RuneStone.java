package net.swordie.ms.client.character.runestones;

import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.QuestManagerHandler;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ServerFeatures;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.Summon;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ReactorData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.events.SunnySunday;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.modules.EliteFieldModule;


import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created by Asura on 6-6-2018.
 */
public class RuneStone {
    private static final int MAX_CURSE_LEVEL = 4;

    private RuneType runeType;
    private Position position;
    private volatile boolean flip;
    private volatile long creationTime;

    private EventType eventType;
    private ScheduledFuture randAreaAttackTimer;

    public static final int LIBERATED_RUNE_POWER = 80002280;
    public static final int SEALED_RUNE_POWER = 80002282;
    /** The Sealed Rune Power GMS shows for 3 s after a wrong arrow (the short cooldown, SealedRuneCooltime r=80002303 t=3000). */
    public static final int FAILED_RUNE_POWER = 80002303;
    public static final int FAILED_RUNE_COOLDOWN_MS = 3000;

    /** True when the arrow the client pressed at this index is not the one the rune's set has there. */
    public static boolean isWrongArrow(int[] expected, int idx, int pressed) {
        return expected != null && idx >= 0 && idx < expected.length && pressed != expected[idx];
    }
    public static final int LIBERATE_THE_SWIFT_RUNE = 80001427;
    public static final int LIBERATE_THE_RECOVERY_RUNE = 80001428;
    public static final int LIBERATE_THE_DESTRUCTIVE_RUNE = 80001431; // DoT
    public static final int LIBERATE_THE_DESTRUCTIVE_RUNE_BUFF = 80001432; // Buff
    public static final int LIBERATE_THE_RUNE_OF_THUNDER = 80001752;
    public static final int LIBERATE_THE_RUNE_OF_MIGHT = 80001753;
    public static final int LIBERATE_THE_RUNE_OF_DARKNESS = 80001754;
    public static final int LIBERATE_THE_RUNE_OF_RICHES = 80001755;
    public static final int LIBERATE_THE_RUNE_OF_GREED = 80002281;
    public static final int LIBERATE_THE_RUNE_OF_SKILL = 80001875;

    // new 214
    public static final int LIBERATE_THE_RUNE_OF_PURIFICATION = 80002888;
    public static final int LIBERATE_THE_RUNE_OF_CONTACT = 80002889;
    public static final int LIBERATE_THE_RUNE_OF_IGNITION = 80002890;

    public static final int LIBERATED_RUNE_BLESSING = 80003910; // EXP buff
    public static final int LIBERATE_THE_RUNE_OF_BLESSING = 80003912; // Ancient Rune summon

    public static final int LIBERATE_THE_RUNE_OF_MIGHT_2 = 80001757;
    public static final int LIBERATE_THE_RUNE_OF_THUNDER_2 = 80001762;

    public static final int GIANTS_POTION_REACTOR = 9999020;
    private static final String GIANTS_POTION_REACTOR_NAME = "earthQuakeReactor";
    private static final byte GIANTS_POTION_SPAWNED = 0;
    private static final byte GIANTS_POTION_READY = 1;
    private static final byte GIANTS_POTION_DRUNK = 2;
    private static final byte GIANTS_POTION_GONE = 3;
    private static final int GIANTS_POTION_READY_DELAY_MS = 1200;
    private static final int GIANTS_POTION_DRINK_MS = 960;
    private static final int GIANTS_POTION_FADE_DELAY_MS = 1000;
    private static final int GIANTS_POTION_LIFETIME_MS = 30000;

    public RuneStone() {
        creationTime = Util.getCurrentTimeLong();
    }

    public RuneType getRuneType() {
        return runeType;
    }

    public void setRuneType(RuneType runeType) {
        this.runeType = runeType;
    }

    public Position getPosition() {
        return position;
    }

    public void setPosition(Position position) {
        this.position = position;
    }

    public boolean isFlip() {
        return flip;
    }

    public void setFlip(boolean flip) {
        this.flip = flip;
    }

    public int getCurseLevel() {
        var minutesSince = Util.getMinutesSince(getCreationTime());
        return minutesSince < 5 ? 0
                : minutesSince < 10 ? 1
                : minutesSince < 15 ? 2
                : minutesSince < 20 ? 3
                : 4;
    }

    public long getCreationTime() {
        return creationTime;
    }

    public void setCreationTime(long creationTime) {
        this.creationTime = creationTime;
    }

    public static RuneStone getRandomRuneStone(Field field) {
        var runeStone = new RuneStone();
        runeStone.setRuneType(Util.getRandomFromCollection(RuneType.spawnable()));
        // event folders 1-5 number their runes differently from the basic one; the type above uses the basic numbering
        runeStone.setEventType(EventType.None);

        Position position = field.getRandomPosOnWalkableFoothold(50, false, false);

        runeStone.setPosition(position);
        runeStone.setFlip(false);

        return runeStone;
    }

    public void showRuneCurseMessageToChr(Char chr) {
        int reduction = 100 - GameConstants.RUNE_CURSE_RATES[Math.min(getCurseLevel(), GameConstants.RUNE_CURSE_RATES.length - 1)];
        chr.write(UserLocal.userWeatherEffect(
                String.format(GameConstants.RUNE_NOTICE_TEXT, getCurseLevel(), reduction),
                WeatherEffNoticeType.CursedRune, false, reduction, reduction));
    }

    public void showRuneLiftedToChr(Char chr) {
        String text = getCurseLevel() > 0 ? GameConstants.RUNE_LIFTED_TEXT : "";
        chr.write(UserLocal.userWeatherEffect(text, WeatherEffNoticeType.CursedRune, true, 0, 0));
    }

    public void activateRuneStoneEffect(Char chr) {
        if (chr.hasSkillOnCooldown(RuneStone.SEALED_RUNE_POWER)) {
            return;
        }

        switch (runeType) {
            case Swiftness:
                applyRuneSwiftness(chr);
                break;
            case Recovery:
                applyRuneRecovery(chr);
                break;
            case Destruction:
                applyRuneDestruction(chr);
                break;
            case Thunder:
                applyRuneThunder(chr);
                break;
            case Might:
                // The Giants' Potion (upstream's change) leaves the client locked out of portals, the Cash Shop, pet
                // potions, EXP orbs and the potion itself until relog: something GMS sends between the rune and the
                // drink is missing. Until that's known, make the character a giant at once as before; set
                // runes.giantsPotion=true in server.properties to get the potion instead.
                if (net.swordie.ms.ServerSettings.getBoolean("runes.giantsPotion", false)) {
                    spawnGiantsPotion(chr);
                    chr.write(FieldPacket.resetRuneStoneAction());
                } else {
                    applyGiantsPotion(chr);
                }
                break;
            case Darkness:
                applyRuneDarkness(chr);
                break;
            case Riches:

                //TODO  Drop stuff from the sky

                applyRuneRiches(chr);
                break;
            case Skill:
                // the cooldown cap is in Char.setSkillCooldown; it looks for this stat
                applyRuneSkill(chr);
                break;
            case Purification:
                applyRunePurification(chr);
                break;
            case Contact:
                applyRuneContact(chr);
                break;
            case Ignition:
                applyRuneIgnition(chr);
                break;
            case Blessing:
                applyRuneBlessing(chr);
                break;
        }

        // Common EXP buff (Blessing gives its own, larger one)
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int expSkill = runeType == RuneType.Blessing && SkillData.getSkillInfoById(LIBERATED_RUNE_BLESSING) != null
                ? LIBERATED_RUNE_BLESSING : LIBERATED_RUNE_POWER;
        Skill skill = SkillData.getSkillDeepCopyById(expSkill);
        int skillID = skill.getSkillId();
        skill.setCurrentLevel(1);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        Option o1 = new Option();
        o1.rOption = skillID;
        o1.nOption = SunnySunday.runeExpBuff(ServerFeatures.forCharacter(chr), si.getValue(indieExp, slv));
        o1.tOption = (int) (si.getValue(time, slv) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        tsm.putCharacterStatValue(IndieEXP, o1);
        tsm.sendSetStatPacket();

        // Special Node Activation
        chr.getSpecialNode().onRune(chr);

        // Surprise Mission Activation
        QuestManagerHandler.handleRuneAct(chr.getQuestManager());
    }

    private void applyRuneSwiftness(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = SkillData.getSkillDeepCopyById(LIBERATE_THE_SWIFT_RUNE);
        int skillID = skill.getSkillId();
        skill.setCurrentLevel(1);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        Option o1 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        int t = (int) (si.getValue(time, slv) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        o1.rOption = skillID;
        o1.nOption = si.getValue(indieBooster, slv);
        o1.tStart = Util.getCurrentTime();
        o1.tOption = t;
        tsm.putCharacterStatValue(IndieBooster, o1);
        o3.rOption = skillID;
        o3.nOption = si.getValue(indieJump, slv);
        o3.tStart = Util.getCurrentTime();
        o3.tOption = t;
        tsm.putCharacterStatValue(IndieJump, o3);
        o4.rOption = skillID;
        o4.nOption = si.getValue(indieSpeed, slv);
        o4.tStart = Util.getCurrentTime();
        o4.tOption = t;
        tsm.putCharacterStatValue(IndieSpeed, o4);
        tsm.sendSetStatPacket();
    }

    private void applyRuneRecovery(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = SkillData.getSkillDeepCopyById(LIBERATE_THE_RECOVERY_RUNE);
        int skillID = skill.getSkillId();
        skill.setCurrentLevel(1);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        int t = (int) (si.getValue(time, slv) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        // HP Regen handled in Job.java : handleAttack
        o2.nOption = si.getValue(dotHealHPPerSecondR, slv);
        o2.rOption = skillID;
        o2.tOption = t;
        tsm.putCharacterStatValue(IndieDrainHP, o2);
        o3.nOption = si.getValue(ignoreMobDamR, slv);
        o3.rOption = skillID;
        o3.tOption = t;
        tsm.putCharacterStatValue(IgnoreMobDamR, o3);
        o4.rOption = skillID;
        o4.nOption = si.getValue(indieAsrR, slv);
        o4.tStart = Util.getCurrentTime();
        o4.tOption = t;
        tsm.putCharacterStatValue(IndieAsrR, o4);
        tsm.putCharacterStatValue(IndieTerR, o4);
        tsm.sendSetStatPacket();
    }

    private void applyRuneDestruction(Char chr) {
        int slv = 1;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();

        // Attack of the Rune
        AffectedArea aa = AffectedArea.getPassiveAA(chr, LIBERATE_THE_DESTRUCTIVE_RUNE, slv);
        chr.getField().spawnAffectedArea(aa);

        // Buff of the Rune
        SkillInfo si = SkillData.getSkillInfoById(RuneStone.LIBERATE_THE_DESTRUCTIVE_RUNE_BUFF); // Buff Info
        o1.rOption = RuneStone.LIBERATE_THE_DESTRUCTIVE_RUNE_BUFF;
        o1.nOption = si.getValue(indieDamR, slv); // 50% DamR
        o1.tOption = (int) (si.getValue(time, slv) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        tsm.putCharacterStatValue(IndieDamR, o1);
        tsm.sendSetStatPacket();
    }

    private void applyRuneGreed(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = SkillData.getSkillDeepCopyById(LIBERATE_THE_RUNE_OF_GREED);
        int slv = 1;
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        Option o = new Option();

        o.nOption = si.getValue(mesoAmountUp, slv);
        o.rOption = skill.getSkillId();
        o.tOption = (int) (60 * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D)); // no time SkillStat
        tsm.putCharacterStatValue(MesoUpByItem, o);
    }

    private void applyRuneThunder(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Skill skill = SkillData.getSkillDeepCopyById(LIBERATE_THE_RUNE_OF_THUNDER_2);
        int skillID = skill.getSkillId();
        skill.setCurrentLevel(1);
        int slv = skill.getCurrentLevel();
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        Option o1 = new Option();

        // RandAreaAttack Buff
        int tOption = (int) (SkillData.getSkillInfoById(SkillConstants.LIBERATE_THE_RUNE_OF_THUNDER).getValue(time, slv) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));

        o1.nOption = 1;
        o1.rOption = skillID;
        o1.tOption = tOption;
        tsm.putCharacterStatValue(RandAreaAttack, o1);
        tsm.sendSetStatPacket();

        int delayMs = thunderAttackDelayMs(si.getValue(x, slv));
        int executes = tOption * MS_PER_SECOND / delayMs;

        int fieldID = chr.getFieldID();
        EventManager.stopTimer(randAreaAttackTimer);
        randAreaAttackTimer = EventManager.addFixedRateEvent(() -> randAreaAttack(fieldID, tsm, chr), delayMs, delayMs, executes);
    }

    private static final int THUNDER_ATTACK_DEFAULT_MS = 5000;
    private static final int MS_PER_SECOND = 1000;

    /** Rune of Thunder strikes every x ms of its skill data (5000), not a fixed constant. */
    static int thunderAttackDelayMs(int skillDataX) {
        return skillDataX > 0 ? skillDataX : THUNDER_ATTACK_DEFAULT_MS;
    }

    private void randAreaAttack(int fieldID, TemporaryStatManager tsm, Char chr) {
        if (chr == null || chr.getField() == null || tsm.getOptByCTSAndSkill(RandAreaAttack, LIBERATE_THE_RUNE_OF_THUNDER_2) == null || fieldID != chr.getFieldID()) {
            if (randAreaAttackTimer != null) {
                EventManager.stopTimer(randAreaAttackTimer);
            }
            return;
        }

        Mob randomMob = Util.getRandomFromCollection(chr.getField().getMobs());

        if (randomMob != null) {
            chr.write(UserLocal.userRandAreaAttackRequest(randomMob, LIBERATE_THE_RUNE_OF_THUNDER_2));
        }
    }

    private void spawnGiantsPotion(Char chr) {
        Field field = chr.getField();
        Reactor potion = ReactorData.getReactorByID(GIANTS_POTION_REACTOR);
        potion.setPosition(position.deepCopy());
        potion.setName(GIANTS_POTION_REACTOR_NAME);
        field.spawnLife(potion, null);
        EventManager.addEvent(() -> readyGiantsPotion(field, potion), GIANTS_POTION_READY_DELAY_MS, TimeUnit.MILLISECONDS);
        EventManager.addEvent(() -> expireGiantsPotion(field, potion),
                GIANTS_POTION_READY_DELAY_MS + GIANTS_POTION_LIFETIME_MS, TimeUnit.MILLISECONDS);
    }

    /** Takes the potion off the field and off the clients: Field.removeLife alone leaves it in every client's view. */
    private static void removeGiantsPotion(Field field, Reactor potion) {
        field.broadcastPacket(net.swordie.ms.connection.packet.ReactorPool.reactorLeaveField(potion));
        field.removeLife(potion.getObjectId());
    }

    private static void readyGiantsPotion(Field field, Reactor potion) {
        synchronized (potion) {
            if (potion.getState() != GIANTS_POTION_SPAWNED || field.getLifeByObjectID(potion.getObjectId()) != potion) {
                return;
            }
            potion.setState(GIANTS_POTION_READY);
        }
        potion.broadcastChangeState(null, (short) 0, GIANTS_POTION_READY_DELAY_MS);
    }

    private static void expireGiantsPotion(Field field, Reactor potion) {
        synchronized (potion) {
            if (potion.getState() == GIANTS_POTION_DRUNK || potion.getState() == GIANTS_POTION_GONE) {
                return;
            }
            potion.setState(GIANTS_POTION_GONE);
        }
        potion.broadcastChangeState(null, (short) 0, 0);
        EventManager.addEvent(() -> removeGiantsPotion(field, potion), GIANTS_POTION_FADE_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    /** The touch of the Giants' Potion the Rune of Giants leaves behind: the first character to reach it drinks it. */
    public static void drinkGiantsPotion(Char chr, Reactor potion) {
        Field field = chr.getField();
        synchronized (potion) {
            boolean onField = field.getLifeByObjectID(potion.getObjectId()) == potion;
            if (potion.getState() != GIANTS_POTION_READY || !onField) {
                return;
            }
            potion.setState(GIANTS_POTION_DRUNK);
            potion.setOwnerID(chr.getId());
        }
        applyGiantsPotion(chr);
        potion.broadcastChangeState(null, (short) 0, GIANTS_POTION_DRINK_MS);
        EventManager.addEvent(() -> {
            potion.setState(GIANTS_POTION_GONE);
            potion.broadcastChangeState(null, (short) 0, 0);
            EventManager.addEvent(() -> removeGiantsPotion(field, potion), GIANTS_POTION_FADE_DELAY_MS, TimeUnit.MILLISECONDS);
        }, GIANTS_POTION_FADE_DELAY_MS, TimeUnit.MILLISECONDS);
    }

    private static void applyGiantsPotion(Char chr) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillID = LIBERATE_THE_RUNE_OF_MIGHT_2;
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        int t = (int) (si.getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        Option inflation = new Option();
        inflation.nOption = si.getValue(x, 1);
        inflation.rOption = skillID;
        inflation.tOption = t;
        tsm.putCharacterStatValue(Inflation, inflation);
        Option speed = new Option();
        speed.nOption = si.getValue(indieSpeed, 1);
        speed.rOption = skillID;
        speed.tOption = t;
        tsm.putCharacterStatValue(IndieSpeed, speed);
        Option jump = new Option();
        jump.nOption = si.getValue(indieJump, 1);
        jump.rOption = skillID;
        jump.tOption = t;
        tsm.putCharacterStatValue(IndieJump, jump);
        Option untouchable = new Option();
        untouchable.nOption = 1;
        untouchable.rOption = skillID;
        untouchable.tOption = t;
        tsm.putCharacterStatValue(IndieNotDamaged, untouchable);
        tsm.sendSetStatPacket();
    }

    private void applyRuneDarkness(Char chr) {
        Field field = chr.getField();
        int numberOfEliteMobsSpawned = GameConstants.DARKNESS_RUNE_NUMBER_OF_ELITE_MOBS_SPAWNED;
        for (int i = 0; i < numberOfEliteMobsSpawned; i++) {
            Mob mob = Util.getRandomFromCollection(field.getMobs());
            EliteFieldModule.spawnEliteVersion(field, mob);
        }
    }

    private void applyRuneRiches(Char chr) {
        chr.chatMessage(ChatType.BlackOnWhite, "This rune's effect has not yet been implemented.");
    }

    private void applyRunePurification(Char chr) {
        int tOpt = (int) (SkillData.getSkillInfoById(LIBERATE_THE_RUNE_OF_PURIFICATION).getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        Field field = chr.getField();
        Summon purifcationSummon = Summon.getSummonByNoCTS(chr, LIBERATE_THE_RUNE_OF_PURIFICATION, 1);
        purifcationSummon.setMoveAbility(MoveAbility.Stop);
        purifcationSummon.setAssistType(AssistType.Attack);
        purifcationSummon.setSummonTerm(tOpt);
        purifcationSummon.setPosition(getPosition());
        field.spawnSummonAndRemoveOld(purifcationSummon);

        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = LIBERATE_THE_RUNE_OF_PURIFICATION;
        o.tOption = tOpt;
        o.xOption = 0; // shows progress bar on Summon
        tsm.putCharacterStatValue(RuneOfPurification, o);
        tsm.sendSetStatPacket();
    }

    private void applyRuneContact(Char chr) {
        // a buff, not a summon (Skill.wz has no summon node): the client attacks with it every updatableTime
        int tOpt = (int) (SkillData.getSkillInfoById(LIBERATE_THE_RUNE_OF_CONTACT).getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = LIBERATE_THE_RUNE_OF_CONTACT;
        o.tOption = tOpt;
        tsm.putCharacterStatValue(ShineRuneAttack, o);
        tsm.sendSetStatPacket();
    }

    private void applyRuneSkill(Char chr) {
        int t = (int) (SkillData.getSkillInfoById(LIBERATE_THE_RUNE_OF_SKILL).getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = LIBERATE_THE_RUNE_OF_SKILL;
        o.tOption = t;
        tsm.putCharacterStatValue(IndieBuffIcon, o);
        tsm.sendSetStatPacket();
    }

    private void applyRuneBlessing(Char chr) {
        SkillInfo si = SkillData.getSkillInfoById(LIBERATE_THE_RUNE_OF_BLESSING);
        if (si == null) {
            return;
        }
        int tOpt = (int) (si.getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        Summon ancientRune = Summon.getSummonBy(chr, LIBERATE_THE_RUNE_OF_BLESSING, 1);
        ancientRune.setMoveAbility(MoveAbility.Stop);
        ancientRune.setAssistType(AssistType.Attack);
        ancientRune.setSummonTerm(tOpt);
        ancientRune.setPosition(getPosition());
        chr.getField().spawnSummonAndRemoveOld(ancientRune);
    }

    private void applyRuneIgnition(Char chr) {
        int tOpt = (int) (SkillData.getSkillInfoById(LIBERATE_THE_RUNE_OF_IGNITION).getValue(time, 1) * (chr.getTotalStat(BaseStat.runeBuffTimerR) / 100D));
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = 1;
        o.rOption = LIBERATE_THE_RUNE_OF_IGNITION;
        o.tOption = tOpt;
        tsm.putCharacterStatValue(RuneOfPurification, o);
        tsm.sendSetStatPacket();
    }

    public EventType getEventType() {
        return eventType;
    }

    public void setEventType(EventType eventType) {
        this.eventType = eventType;
    }

    public enum EventType {
        None,
        Halloween,
        Anniverssary,
        NewYear,
        Honey,
        SummerWaterFight,
    }
}
