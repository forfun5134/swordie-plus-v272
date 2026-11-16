package net.swordie.ms.client.jobs.common;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.info.HitInfo;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.enums.AssistType;
import net.swordie.ms.enums.MoveAbility;
import net.swordie.ms.life.Summon;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.util.Rect;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Created on 09/07/2021.
 *
 * @author Asura
 */
public class ItemSkillHandler implements ICommonSkillHandler {


    // Item Skill
    public static final int MONOLITH = 80011261;
    public static final int RING_OF_TORMENT = 80011513;
    public static final int FIRESTARTER_RING = 80011492;
    public static final int LUCIDS_NIGHTMARE = 80011540;
    public static final int ELEMENTAL_SYLPH = 80001518;
    public static final int FLAME_SYLPH = 80001519;
    public static final int THUNDER_SYLPH = 80001520;
    public static final int ICE_SYLPH = 80001521;
    public static final int EARTH_SYLPH = 80001522;
    public static final int DARK_SYLPH = 80001523;
    public static final int HOLY_SYLPH = 80001524;
    public static final int SALAMANDER_SYLPH = 80001525;
    public static final int ELECTRON_SYLPH = 80001526;
    public static final int UNDINE_SYLPH = 80001527;
    public static final int GNOME_SYLPH = 80001528;
    public static final int DEVIL_SYLPH = 80001529;
    public static final int ANGEL_SYLPH = 80001530;
    public static final int ELEMENTAL_SYLPH_2 = 80001715;
    public static final int FLAME_SYLPH_2 = 80001716;
    public static final int THUNDER_SYLPH_2 = 80001717;
    public static final int ICE_SYLPH_2 = 80001718;
    public static final int EARTH_SYLPH_2 = 80001719;
    public static final int DARK_SYLPH_2 = 80001720;
    public static final int HOLY_SYLPH_2 = 80001721;
    public static final int SALAMANDER_SYLPH_2 = 80001722;
    public static final int ELECTRON_SYLPH_2 = 80001723;
    public static final int UNDINE_SYLPH_2 = 80001724;
    public static final int GNOME_SYLPH_2 = 80001725;
    public static final int DEVIL_SYLPH_2 = 80001726;
    public static final int ANGEL_SYLPH_2 = 80001727;
    public static final int WHITE_ANGELIC_BLESSING = 80000155;
    public static final int WHITE_ANGELIC_BLESSING_2 = 80001154;
    public static final int LIGHTNING_GOD_RING = 80001262;
    public static final int LIGHTNING_GOD_RING_2 = 80011178;
    public static final int GUARD_RING = 80011149;
    public static final int SUN_RING = 80010067;
    public static final int RAIN_RING = 80010068;
    public static final int RAINBOW_RING = 80010069;
    public static final int SNOW_RING = 80010070;
    public static final int LIGHTNING_RING = 80010071;
    public static final int WIND_RING = 80010072;
    // Breath of Divinity ring. 80011247 is the cast; the client itself then sends 80011248 (the buff) and an attack
    // (80011250 Divine Shield if hit within 0.5 s, else 80011251 Divine Brilliance), and 80011249 when the shield is
    // gone (client state machine 0x145524440).
    public static final int DAWN_SHIELD = 80011247;
    public static final int DAWN_SHIELD_BUFF = 80011248;
    public static final int DIVINE_GUARDIAN = 80011249;
    /** The shield's size (% of max HP). The data has none; 100 fills the HP bar's shield overlay. */
    private static final int DAWN_SHIELD_HP_PERCENT = 100;
    private static final Map<SkillStat, CharacterTemporaryStat> DAWN_SHIELD_STATS = Map.of(
            SkillStat.indiePdd, CharacterTemporaryStat.IndieDEF,
            SkillStat.indieMdd, CharacterTemporaryStat.IndieMDF,
            SkillStat.indieStance, CharacterTemporaryStat.IndieStance);

    private static final Logger log = LogManager.getLogger();

    private Char chr;

    public ItemSkillHandler(Char chr) {
        this.chr = chr;
    }

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        Skill skill = SkillData.getSkillDeepCopyById(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();

        switch (skillId) {
            case MONOLITH:
                summon = Summon.getSummonByNoCTS(chr, skillId, slv);
                field = chr.getField();
                summon.setMoveAbility(MoveAbility.Stop);
                field.spawnSummonAndRemoveOld(summon);
                break;
            case RING_OF_TORMENT:
                if (hasData(si, skillId)) {
                    applyRingOfTorment(tsm, si, skillId, slv);
                }
                break;
            case FIRESTARTER_RING:
                if (hasData(si, skillId)) {
                    applyFirestarter(field, si, slv);
                }
                break;
            case LUCIDS_NIGHTMARE:
                if (hasData(si, skillId)) {
                    applyLucidsNightmare(skillUseInfo, si, skillId, slv);
                }
                break;
            case DAWN_SHIELD_BUFF:
                if (hasData(si, skillId)) {
                    applyDawnShield(tsm, si, skillId, slv);
                }
                break;
            case DIVINE_GUARDIAN:
                if (hasData(si, skillId)) {
                    tsm.removeStatsBySkill(DAWN_SHIELD_BUFF);
                    tsm.putCharacterStatValue(CharacterTemporaryStat.DawnShieldWillCare,
                            new Option(1, skillId, si.getValue(SkillStat.time, slv)));
                }
                break;
            case WHITE_ANGELIC_BLESSING:
            case WHITE_ANGELIC_BLESSING_2:
            case LIGHTNING_GOD_RING:
            case LIGHTNING_GOD_RING_2:
            case GUARD_RING:
            case SUN_RING:
            case RAIN_RING:
            case RAINBOW_RING:
            case SNOW_RING:
            case LIGHTNING_RING:
            case WIND_RING:
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAction((byte) 4);
                summon.setAssistType(AssistType.Heal);
                field.spawnSummonAndRemoveOld(summon);
                break;
            case ELEMENTAL_SYLPH:
            case FLAME_SYLPH:
            case THUNDER_SYLPH:
            case ICE_SYLPH:
            case EARTH_SYLPH:
            case DARK_SYLPH:
            case HOLY_SYLPH:
            case SALAMANDER_SYLPH:
            case ELECTRON_SYLPH:
            case UNDINE_SYLPH:
            case GNOME_SYLPH:
            case DEVIL_SYLPH:
            case ANGEL_SYLPH:
            case ELEMENTAL_SYLPH_2:
            case FLAME_SYLPH_2:
            case THUNDER_SYLPH_2:
            case ICE_SYLPH_2:
            case EARTH_SYLPH_2:
            case DARK_SYLPH_2:
            case HOLY_SYLPH_2:
            case SALAMANDER_SYLPH_2:
            case ELECTRON_SYLPH_2:
            case UNDINE_SYLPH_2:
            case GNOME_SYLPH_2:
            case DEVIL_SYLPH_2:
            case ANGEL_SYLPH_2:
                summon = Summon.getSummonBy(chr, skillId, slv);
                field.spawnSummonAndRemoveOld(summon);
                break;
        }

        tsm.sendSetStatPacket();
    }

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {

    }

    /** The Dawn Shield takes the hit first (the client doesn't): it shrinks, and at 0 the client casts Divine Guardian. */
    // Contributed by irohn (from GitLab).
    @Override
    public void handleHit(Client c, HitInfo hitInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (hitInfo.hpDamage <= 0 || !tsm.hasStat(CharacterTemporaryStat.DawnShieldExHP)) {
            return;
        }
        Option o = tsm.getOption(CharacterTemporaryStat.DawnShieldExHP);
        if (o == null || o.nOption <= 0) {
            return;
        }
        int absorbed = Math.min(o.nOption, hitInfo.hpDamage);
        hitInfo.hpDamage -= absorbed;
        o.nOption -= absorbed;
        tsm.updateBuff(CharacterTemporaryStat.DawnShieldExHP, o);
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

    private boolean hasData(SkillInfo si, int skillId) {
        if (si == null) {
            log.warn(String.format("Character %d used item skill %d without skill data", chr.getId(), skillId));
        }
        return si != null;
    }

    /** x% less damage dealt, y% more Bonus EXP. The ring skills here are contributed by irohn (from GitLab). */
    private void applyRingOfTorment(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int duration = si.getValue(SkillStat.time, slv);
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieEXP,
                new Option(si.getValue(SkillStat.y, slv), skillId, duration));
        tsm.putCharacterStatValue(CharacterTemporaryStat.IndieDamR,
                new Option(-si.getValue(SkillStat.x, slv), skillId, duration));
    }

    /** Raises the map's Burning stage to x, on maps that can burn. */
    private void applyFirestarter(Field field, SkillInfo si, int slv) {
        if (!field.canBeBurningField()) {
            chr.chatMessage("This map can't become a Burning Field.");
            return;
        }
        int stage = si.getValue(SkillStat.x, slv);
        if (field.getBurningFieldLevel() >= stage) {
            field.showBurningLevel(chr);
        } else {
            field.setBurningFieldLevel(stage);
        }
    }

    /**
     * Binds up to mobCount monsters in range for its time, the client's targets first, else the nearest. Its own
     * resistance (v ms), separate from the stun resistance other skills share.
     */
    private void applyLucidsNightmare(SkillUseInfo skillUseInfo, SkillInfo si, int skillId, int slv) {
        Field field = chr.getField();
        Set<Mob> targets = new LinkedHashSet<>();
        if (skillUseInfo != null) {
            for (int objectId : skillUseInfo.mobIds) {
                if (field.getLifeByObjectID(objectId) instanceof Mob mob) {
                    targets.add(mob);
                }
            }
        }
        if (targets.isEmpty() && si.getRects() != null && !si.getRects().isEmpty()) {
            Rect area = chr.getRectAround(si.getFirstRect());
            List<Mob> inRange = new ArrayList<>();
            for (Mob mob : field.getMobs()) {
                if (area.hasPositionInside(mob.getPosition())) {
                    inRange.add(mob);
                }
            }
            inRange.sort(Comparator.comparingDouble(m -> m.getPosition().distanceTo(chr.getPosition())));
            targets.addAll(inRange);
        }
        int mobCount = si.getValue(SkillStat.mobCount, slv);
        int bound = 0;
        for (Mob mob : targets) {
            if (bound++ >= mobCount) {
                break;
            }
            Option o = new Option(1, skillId, si.getValue(SkillStat.time, slv));
            o.mobStunSkillCooldown = si.getValue(SkillStat.v, slv);
            mob.getTemporaryStat().addStatOptionsAndBroadcast(chr, MobStat.Freeze, o);
        }
    }

    /** Weapon/magic DEF and knockback immunity from the data, and the shield (index 1054) for the same time. */
    private void applyDawnShield(TemporaryStatManager tsm, SkillInfo si, int skillId, int slv) {
        int duration = si.getValue(SkillStat.time, slv);
        for (var e : DAWN_SHIELD_STATS.entrySet()) {
            int value = si.getValue(e.getKey(), slv);
            if (value > 0) {
                tsm.putCharacterStatValue(e.getValue(), new Option(value, skillId, duration));
            }
        }
        int shield = (int) Math.max(1, (long) chr.getMaxHP() * DAWN_SHIELD_HP_PERCENT / 100);
        tsm.putCharacterStatValue(CharacterTemporaryStat.DawnShieldExHP, new Option(shield, skillId, duration));
    }
}
