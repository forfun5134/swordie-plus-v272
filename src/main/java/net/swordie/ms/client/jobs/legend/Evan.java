package net.swordie.ms.client.jobs.legend;

import net.swordie.ms.client.jobs.common.PartyTargets;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.skills.BypassCooldownCheckType;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.SkillUseSource;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatBase;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.Effect;
import net.swordie.ms.connection.packet.Summoned;
import net.swordie.ms.connection.packet.UserPacket;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.life.*;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static net.swordie.ms.client.character.skills.BypassCooldownCheckType.BypassCheckAndCooldown;
import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class Evan extends Job {

    public static final int MAGIC_GUARD_PASSIVE = 22000003; // v271: on while MP > 0 (Job.handleHit)
    public static final int INHERITED_WILL = 20010194;
    public static final int BACK_TO_NATURE = 20011293;


    public static final int ELEMENTAL_DECREASE = 22141016; // Buff
    public static final int PARTNERS = 22110016;
    public static final int DRAGON_FLASH = 22111012;
    public static final int DRAGON_FLASH_2 = 22110022;
    public static final int DRAGON_FLASH_3 = 22110023;
    public static final int WIND_FLASH = 22110014;
    public static final int WIND_FLASH_2 = 22110024;
    public static final int WIND_FLASH_3 = 22110025;

    public static final int DRAGON_DIVE = 22141012;
    public static final int DRAGON_DIVE_2 = 22140022;
    public static final int THUNDER_DIVE = 22140015;
    public static final int THUNDER_DIVE_2 = 22140024;
    public static final int THUNDER_FLASH = 22140014;
    public static final int THUNDER_FLASH_2 = 22140023;

    public static final int BLESSING_OF_THE_ONYX = 22171073; // Buff
    public static final int MAPLE_WARRIOR_EVAN = 22171068; // Buff
    public static final int MAGIC_DEBRIS = 22141017;

    public static final int DRAGON_MASTER = 22171080; // Mount
    public static final int DRAGON_MASTER_2 = 22171083; // Add-on
    public static final int SUMMON_ONYX_DRAGON = 22171081; // Summon
    public static final int HEROIC_MEMORIES_EVAN = 22171082;
    public static final int ENHANCED_MAGIC_DEBRIS = 22170070;
    public static final int HEROS_WILL_EVAN = 22171069;
    public static final int HEXA_MAGIC_DEBRIS = 22201015;
    public static final int HEXA_DRAGON_SPARK = 22200016;
    public static final int DRAGON_FURY = 22170074;
    public static final int EARTH_BREATH = 22170094;
    public static final int DRAGON_BREATH = 22171063;
    public static final int WIND_BREATH = 22170066;
    public static final int EARTH_DIVE = 22170067;


    public static final int RETURN = 22111017;
    public static final int RETURN_FLASH = 22110013; // Return after Wind Skills (Mob Debuff)
    public static final int RETURN_DIVE = 22140013; // Return Dive (Buff)
    public static final int RETURN_FLAME = 22170064; // Return Flame (Flame  AoE)
    public static final int RETURN_FLAME_TILE = 22170093; // Return Flames Tile


    //Evan Attacks
    public static final int MANA_BURST_I = 22001010;
    public static final int MANA_BURST_II = 22110010;
    public static final int MANA_BURST_III = 22140010;
    public static final int MANA_BURST_IV_1 = 22170060;
    public static final int MANA_BURST_IV_2 = 22170061;
    public static final int WIND_CIRCLE = 22111011;
    public static final int THUNDER_CIRCLE = 22141011;
    public static final int EARTH_CIRCLE = 22171062;
    public static final int DARK_FOG = 22171095;

    //Final Attack
    public static final int DRAGON_SPARK = 22000015;
    public static final int ADV_DRAGON_SPARK = 22110021;

    public static final int SPEEDY_DRAGON_FLASH = 22170084;
    public static final int SPEEDY_DRAGON_DIVE = 22170087;
    public static final int SPEEDY_DRAGON_BREATH = 22170090;

    // V skills
    public static final int ELEMENTAL_BARRAGE = 400021012;
    public static final int ELEMENTAL_BARRAGE_2 = 400021013;
    public static final int ELEMENTAL_BARRAGE_3 = 400021014;
    public static final int ELEMENTAL_BARRAGE_4 = 400021015;
    public static final int HEXA_ELEMENTAL_BARRAGE = 500061041;
    public static final int DRAGON_SLAM = 400021046;
    public static final int WYRMKINGS_BREATH = 400020046;
    public static final int LUDICROUS_SPEED = 400020051;
    public static final int ELEMENTAL_RADIANCE = 400021073;
    public static final int SPIRAL_OF_MANA = 400021095;
    public static final int HEXA_MANA_BURST = 22201000;
    public static final int HEXA_THUNDER_CIRCLE = 22201002;
    public static final int HEXA_EARTH_CIRCLE = 22201006;
    public static final int HEXA_WIND_CIRCLE = 22201010;
    public static final int HEXA_DRAGON_FLASH = 22201003;
    public static final int HEXA_DRAGON_DIVE = 22201007;
    public static final int HEXA_DRAGON_BREATH = 22201011;
    public static final int DREAM_FOREST_ENTRANCE_FIELD = 900010000;

    private static final List<Integer> ELEMENTAL_BARRAGE_STAGES =
            List.of(ELEMENTAL_BARRAGE, ELEMENTAL_BARRAGE_2, ELEMENTAL_BARRAGE_3, ELEMENTAL_BARRAGE_4);
    private static final Set<Integer> MIR_SKILLS = Set.of(DRAGON_FLASH, DRAGON_FLASH_2, DRAGON_FLASH_3,
            HEXA_DRAGON_FLASH, DRAGON_DIVE, DRAGON_DIVE_2, HEXA_DRAGON_DIVE, DRAGON_BREATH, HEXA_DRAGON_BREATH, DRAGON_SLAM);
    private static final int MS_PER_SECOND = 1000;
    private static final Map<Integer, Short> AREA_DELAYS = Map.of(
            RETURN_FLAME_TILE, (short) 3, LUDICROUS_SPEED, (short) 3, WYRMKINGS_BREATH, (short) 8);

    /** Skill.wz 400021073 skillList2: elemental skills, a y charge the first time each lands while the circle is out */
    private static final int RADIANCE_ELEMENTAL_SKILL_LIST = 2;
    /** Skill.wz 400021073 skillList3: skills whose hits send the circle orbs without charging it */
    private static final int RADIANCE_UNCHARGED_SKILL_LIST = 3;
    private static final int RADIANCE_CHARGE_PER_ATTACK = 1;
    private static final int DEBRIS_TYPE = 0;
    static final int RADIANCE_NO_ORBS = -1;

    private Dragon dragon;
    private final Set<Integer> radianceElementalSkillsLanded = new HashSet<>();
    private long nextDebrisAt;

    private static final int[] addedSkills = new int[]{
            INHERITED_WILL,
            BACK_TO_NATURE,
    };

    private static final int[] cooltimeRHypers = new int[]{
            SPEEDY_DRAGON_FLASH,
            SPEEDY_DRAGON_DIVE,
            SPEEDY_DRAGON_BREATH
    };


    public Evan(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
        }
    }

    public void spawnMir() {
        Dragon dragon = getDragon();
        dragon.resetToPlayer();
        chr.getField().spawnLife(dragon, null);
    }

    /**
     * The dragon's spawn packet carries the owner's job, which the client draws Mir's form from (and the new job's
     * dragon skills act on). Advancing within Evan keeps this handler, so Mir kept the old form until a relog or warp,
     * and the new skills could crash the client. Spawn him again with the new job.
     */
    @Override
    public void onJobChanged() {
        super.onJobChanged();
        if (chr.getField() == null || chr.getJob() == JobConstants.JobEnum.EVAN_NOOB.getJobId()) {
            return;
        }
        Dragon dragon = getDragon();
        if (dragon != null && dragon.getField() != null) {
            // only a Mir that's already out: his first appearance belongs to the Evan story
            dragon.getField().removeLife(dragon);
            spawnMir();
        }
    }

    public int getEvanSkill(int skillID) {
        switch (skillID) {
            case MANA_BURST_I:
            case MANA_BURST_II:
            case MANA_BURST_III:
            case MANA_BURST_IV_1:
            case MANA_BURST_IV_2:
            case WIND_CIRCLE:
            case THUNDER_CIRCLE:
            case EARTH_CIRCLE:
            case DARK_FOG:
            case HEXA_MANA_BURST: // HEXA Mana Burst
            case HEXA_WIND_CIRCLE: // HEXA Wind Circle
            case HEXA_THUNDER_CIRCLE: // HEXA Thunder Circle
            case HEXA_EARTH_CIRCLE: // HEXA Earth Circle
                return 1;
        }
        return skillID;
    }


    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isEvan(id);
    }


    // Attack related methods ------------------------------------------------------------------------------------------

    @Override
    public void handleAttack(Client c, AttackInfo attackInfo) {
        Char chr = c.getChr();
        boolean hasHitMobs = attackInfo.mobAttackInfo.size() > 0;
        if (isMirSkillStart(attackInfo)) {
            givePartnersBuff();
        }
        if (hasHitMobs) {
            if (getDebrisSkill() != 0) {
                createWreckage(attackInfo);
            }
            if (chr.hasSkill(ELEMENTAL_RADIANCE) && hasElementalRadianceInField() && attackInfo.skillId != ELEMENTAL_RADIANCE) {
                chargeElementalRadiance(attackInfo);
            }
        }
        if (SkillConstants.getHexaBoostBaseSkill(attackInfo.skillId) == ELEMENTAL_BARRAGE) {
            chr.write(FieldPacket.registerExtraSkill(chr, ELEMENTAL_BARRAGE,
                    List.of(ELEMENTAL_BARRAGE_4, ELEMENTAL_BARRAGE_3, ELEMENTAL_BARRAGE_2)));
            giveElementalBarrageStage(ELEMENTAL_BARRAGE);
        }

        super.handleAttack(c, attackInfo);
    }

    @Override
    public boolean registersExtraSkills(int skillId) {
        return skillId == ELEMENTAL_BARRAGE;
    }

    @Override
    public BypassCooldownCheckType canBypassCooldownCheck(int skillId, AttackInfo attackInfo, SkillUseInfo sui, SkillUseSource source) {
        switch (skillId) {
            case ELEMENTAL_BARRAGE_2:
            case ELEMENTAL_BARRAGE_3:
            case ELEMENTAL_BARRAGE_4:
                // the stages have no Skill.wz node, so the attack handler never reaches handleAttack for them
                if (chr.hasSkill(ELEMENTAL_BARRAGE) && !chr.hasSkillOnCooldown(skillId)) {
                    giveElementalBarrageStage(skillId);
                }
                return BypassCheckAndCooldown;
            case LUDICROUS_SPEED:
                startReturnDelay();
                return BypassCheckAndCooldown;
            case Evan.DRAGON_FLASH_3:
            case Evan.DRAGON_DIVE_2:
            case Evan.DRAGON_BREATH:
            case Evan.DRAGON_SLAM:
                // Unconventionally applying the cooldown here. As Skills are being used that the user does not technically have.
                if (attackInfo.dragonAttackStart == 1) {
                    var slv = attackInfo.slv;
                    if (slv == 0) {
                        slv = sui.slv;
                    }
                    chr.setSkillCooldown(skillId, slv, attackInfo, sui, source); // hardcode-ok
                }
                return BypassCheckAndCooldown;
        }

        return super.canBypassCooldownCheck(skillId, attackInfo, sui, source);
    }

    private void startReturnDelay() {
        SkillInfo si = SkillData.getSkillInfoOrLog(LUDICROUS_SPEED, "Return! delay");
        if (si != null) {
            chr.addSkillCoolTime(RETURN, si.getValue(cooltime, Math.max(1, chr.getSkillLevel(LUDICROUS_SPEED))) * MS_PER_SECOND);
        }
    }

    private void spawnArea(AffectedArea aa, int skillId, int slv) {
        aa.setDelay(AREA_DELAYS.getOrDefault(skillId, (short) 0));
        aa.setDuration(SkillData.getSkillInfoById(skillId).getValue(time, slv) * MS_PER_SECOND);
        aa.setFlip(!chr.isLeft());
        chr.getField().spawnAffectedArea(aa);
    }

    private void giveElementalBarrageStage(int stageSkillId) {
        SkillInfo si = SkillData.getSkillInfoOrLog(ELEMENTAL_BARRAGE, "Elemental Barrage stage");
        if (si == null) {
            return;
        }
        int slv = Math.max(1, chr.getSkillLevel(ELEMENTAL_BARRAGE));
        Skill boosted = HexaModule.getBoostedSkill(chr, HEXA_ELEMENTAL_BARRAGE);
        if (boosted != null) {
            si = SkillData.getSkillInfoById(HEXA_ELEMENTAL_BARRAGE);
            slv = boosted.getCurrentLevel();
        }
        int stage = ELEMENTAL_BARRAGE_STAGES.indexOf(stageSkillId);
        int step = si.getValue(x, slv);
        if (stage > 0) {
            chr.addSkillCoolTime(stageSkillId, (si.getValue(cooltime, slv) - step * stage) * MS_PER_SECOND);
        }
        Option o = new Option();
        o.rOption = ELEMENTAL_BARRAGE;
        o.nOption = si.getValue(y, slv) * (stage + 1);
        o.tOption = step;
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        tsm.putCharacterStatValue(IndiePMdR, o);
        tsm.sendSetStatPacket();
    }

    private boolean isMirSkillStart(AttackInfo attackInfo) {
        return MIR_SKILLS.contains(attackInfo.skillId) && (!attackInfo.dragon || attackInfo.dragonAttackStart == 1);
    }

    public void givePartnersBuff() {
        if (!chr.hasSkill(PARTNERS)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoOrLog(PARTNERS, "Partners");
        if (si == null) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.rOption = PARTNERS;
        o.nOption = si.getValue(indieDamR, 1);
        o.tOption = si.getValue(time, 1);
        tsm.putCharacterStatValue(IndieDamR, o);
        tsm.sendSetStatPacket();
    }

    private boolean hasElementalRadianceInField() {
        return getElementalRadiance() != null;
    }

    private Summon getElementalRadiance() {
        return chr.getField().getSummonByChrAndSkillId(chr, ELEMENTAL_RADIANCE);
    }

    private void chargeElementalRadiance(AttackInfo attackInfo) {
        Summon eleRadiance = getElementalRadiance();
        SkillInfo si = SkillData.getSkillInfoOrLog(ELEMENTAL_RADIANCE, "Elemental Radiance charge");
        if (si == null || eleRadiance.getCount() >= chr.getSkillStatValue(x, ELEMENTAL_RADIANCE)) {
            return;
        }
        int charge = radianceCharge(si, attackInfo.skillId, chr.getSkillStatValue(y, ELEMENTAL_RADIANCE),
                radianceElementalSkillsLanded);
        if (charge == RADIANCE_NO_ORBS) {
            return;
        }
        createElementalRadianceForceAtoms(eleRadiance, attackInfo);
        if (charge > 0) {
            incElementalRadianceCount(eleRadiance, charge);
        }
    }

    /** What an attack that landed adds to the Elemental Radiance charge; RADIANCE_NO_ORBS when it sends no orbs either. */
    static int radianceCharge(SkillInfo radiance, int skillId, int elementalCharge, Set<Integer> elementalSkillsLanded) {
        if (radiance.getSkillList(RADIANCE_ELEMENTAL_SKILL_LIST).contains(skillId)) {
            return elementalSkillsLanded.add(skillId) ? elementalCharge : RADIANCE_NO_ORBS;
        }
        if (radiance.getSkillList(RADIANCE_UNCHARGED_SKILL_LIST).contains(skillId)) {
            return 0;
        }
        return RADIANCE_CHARGE_PER_ATTACK;
    }

    /** GMS sends each orb in a packet of its own with key 1 */
    private static final int RADIANCE_ORB_KEY = 1;

    private void createElementalRadianceForceAtoms(Summon eleRadiance, AttackInfo attackInfo) {
        ForceAtomEnum fae = ForceAtomEnum.ELEMENTAL_RADIANCE;
        Rect rect = new Rect(-250, -250, 250, 250);
        Position elePos = eleRadiance.getPosition();
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            Mob mob = mai.mob;
            if (mob == null) {
                continue;
            }
            ForceAtomInfo fai = new ForceAtomInfo(RADIANCE_ORB_KEY, 1, 45, 6,
                    0, 0, Util.getCurrentTime(), 0, 4,
                    new Position());
            ForceAtom fa = new ForceAtom(true, chr.getId(), mob.getObjectId(), fae,
                    false, mob.getObjectId(), ELEMENTAL_RADIANCE, fai, mob.getPosition().getRectAround(rect), 0, 0,
                    elePos, 0, elePos, 0);
            chr.createForceAtom(fa, false);
        }
    }

    private void incElementalRadianceCount(Summon eleRadiance, int add) {
        var max = chr.getSkillStatValue(x, ELEMENTAL_RADIANCE);
        if (eleRadiance.getCount() >= max) {
            return;
        }
        eleRadiance.setCount(Math.min(eleRadiance.getCount() + add, max));
        Field field = chr.getField();

        field.broadcastPacket(Summoned.summonUpgradeStage(eleRadiance, 2, 0, 0));
        field.broadcastPacket(Summoned.effect(eleRadiance, 2, 0));

        if (eleRadiance.getCount() >= max) {
            field.broadcastPacket(Summoned.assistSpecialAttackRequest(eleRadiance, 10));
            startElementalRadianceRelease(eleRadiance);
        }
    }

    private void startElementalRadianceRelease(Summon eleRadiance) {
        SkillInfo si = SkillData.getSkillInfoOrLog(ELEMENTAL_RADIANCE, "Elemental Radiance release");
        if (si == null) {
            return;
        }
        eleRadiance.setSummonTerm(si.getValue(time, eleRadiance.getSlv()));
        eleRadiance.setSpawnTime(Util.getCurrentTimeLong());
        chr.getField().rescheduleSummonRemoval(eleRadiance);
        SkillBuffs.giveSummonBuffIcon(chr, ELEMENTAL_RADIANCE, eleRadiance.getSlv());
    }

    private void createWreckageForceAtom() {
        Field field = chr.getField();
        int debrisSkill = getDebrisSkill();
        SkillInfo si = SkillData.getSkillInfoById(debrisSkill);
        Rect rect = chr.getPosition().getRectAround(si.getFirstRect());
        if (!chr.isLeft()) {
            rect = rect.horizontalFlipAround(chr.getPosition().getX());
        }
        List<Integer> targets = field.getMobsInRect(rect).stream()
                .limit(si.getValue(mobCount, chr.getSkillLevel(debrisSkill)))
                .map(Mob::getObjectId)
                .toList();
        List<Wreckage> wreckages = field.getWreckageByChrId(chr.getId());
        if (targets.isEmpty() || wreckages.isEmpty()) {
            return;
        }
        ForceAtomEnum fae = ForceAtomEnum.WRECKAGE;
        if (chr.hasSkill(ENHANCED_MAGIC_DEBRIS) || chr.hasSkill(HEXA_MAGIC_DEBRIS)) {
            fae = ForceAtomEnum.ADV_WRECKAGE;
        }
        int createTime = Util.getCurrentTime();
        List<ForceAtomInfo> infos = new ArrayList<>();
        for (Wreckage wreckage : wreckages) {
            infos.add(ForceAtomInfo.scattered(chr.getNewForceAtomKey(), fae, createTime, wreckage.getType(),
                    wreckage.getPosition()));
        }
        field.removeWreckage(chr, wreckages);
        chr.createForceAtom(new ForceAtom(chr.getId(), fae, targets, debrisSkill, infos));
    }

    /** Magic Debris: a fusion skill hit forms v pieces at the enemies it hit, once every u ms, up to x on the map; each
     * lasts the skill's time */
    private void createWreckage(AttackInfo attackInfo) {
        if (!SkillConstants.isEvanFusionSkill(attackInfo.skillId) || attackInfo.skillId == MAGIC_DEBRIS
                || attackInfo.skillId == ENHANCED_MAGIC_DEBRIS || attackInfo.skillId == HEXA_MAGIC_DEBRIS) {
            return;
        }
        int debrisSkill = getDebrisSkill();
        SkillInfo si = SkillData.getSkillInfoById(debrisSkill);
        int slv = chr.getSkillLevel(debrisSkill);
        long now = System.currentTimeMillis();
        if (si == null || slv <= 0 || now < nextDebrisAt) {
            return;
        }
        Field field = chr.getField();
        int room = getMaxDebris() - field.getWreckageByChrId(chr.getId()).size();
        int formed = 0;
        for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
            if (formed >= Math.min(room, si.getValue(v, slv))) {
                break;
            }
            if (field.getLifeByObjectID(mai.mobId) instanceof Mob mob) {
                field.spawnWreckage(chr, Wreckage.getWreckageBy(chr, debrisSkill, mob.getPosition(),
                        si.getValue(time, slv), DEBRIS_TYPE));
                formed++;
            }
        }
        if (formed > 0) {
            nextDebrisAt = now + si.getValue(u, slv);
        }
    }

    private int getMaxDebris() {
        Skill skill = null;
        if (chr.hasSkill(MAGIC_DEBRIS)) {
            skill = chr.getSkill(MAGIC_DEBRIS);
        }
        if (chr.hasSkill(ENHANCED_MAGIC_DEBRIS)) {
            skill = chr.getSkill(ENHANCED_MAGIC_DEBRIS);
        }
        if (chr.hasSkill(HEXA_MAGIC_DEBRIS)) {
            skill = chr.getSkill(HEXA_MAGIC_DEBRIS);
        }
        if (skill == null) {
            return 0;
        }
        SkillInfo si = SkillData.getSkillInfoById(skill.getSkillId());
        int slv = skill.getCurrentLevel();
        return si.getValue(x, slv);
    }

    private int getDebrisSkill() {
        int skill = 0;
        if (chr.hasSkill(MAGIC_DEBRIS)) {
            skill = MAGIC_DEBRIS;
        }
        if (chr.hasSkill(ENHANCED_MAGIC_DEBRIS)) {
            skill = ENHANCED_MAGIC_DEBRIS;
        }
        if (chr.hasSkill(HEXA_MAGIC_DEBRIS)) {
            skill = HEXA_MAGIC_DEBRIS;
        }
        return skill;
    }

    @Override
    public int getFinalAttackSkill() {
        int fa = rollFinalAttack(getFinalAtkSkill(), 0);
        return fa != 0 ? fa : super.getFinalAttackSkill();
    }

    private Skill getFinalAtkSkill() {
        Skill skill = null;
        if (chr.hasSkill(DRAGON_SPARK)) {
            skill = chr.getSkill(DRAGON_SPARK);
        }
        if (chr.hasSkill(ADV_DRAGON_SPARK)) {
            skill = chr.getSkill(ADV_DRAGON_SPARK);
        }
        if (chr.hasSkill(HEXA_DRAGON_SPARK)) {
            skill = chr.getSkill(HEXA_DRAGON_SPARK);
        }
        return skill;
    }

    public Dragon getDragon() {
        if (dragon == null && chr.getJob() != JobConstants.JobEnum.EVAN_NOOB.getJobId()) {
            dragon = new Dragon(0);
            dragon.setOwner(chr);
        }
        return dragon;
    }


    // Skill related methods -------------------------------------------------------------------------------------------

    @Override
    public void handleSkill(Char chr, TemporaryStatManager tsm, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        super.handleSkill(chr, tsm, skillId, slv, inPacket, skillUseInfo);
        Skill skill = chr.getSkill(skillId);
        SkillInfo si = null;
        if (skill != null) {
            si = SkillData.getSkillInfoById(skillId);
        }
        Summon summon;
        Field field = chr.getField();
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (skillId) {
            case RETURN_FLAME:
                SkillInfo rft = SkillData.getSkillInfoById(RETURN_FLAME_TILE);
                AffectedArea aa = AffectedArea.getPassiveAA(chr, RETURN_FLAME_TILE, slv);
                aa.setPosition(chr.getPosition());
                aa.setRect(aa.getPosition().getRectAround(rft.getRects().get(0)));
                spawnArea(aa, RETURN_FLAME_TILE, slv);
                break;
            case RETURN_FLASH:
                SkillInfo rflash = SkillData.getSkillInfoById(RETURN_FLASH);
                Rect rect = new Rect(       //Skill itself doesn't give a Rect
                        new Position(
                                chr.getPosition().deepCopy().getX() - 300,
                                chr.getPosition().deepCopy().getY() - 300),
                        new Position(
                                chr.getPosition().deepCopy().getX() + 300,
                                chr.getPosition().deepCopy().getY() + 300)
                );
                o1.nOption = rflash.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = rflash.getValue(time, slv);
                for (Life life : chr.getField().getLifesInRect(rect)) {
                    if (life instanceof Mob && ((Mob) life).getHp() > 0) {
                        Mob mob = (Mob) life;
                        MobTemporaryStat mts = mob.getTemporaryStat();
                        mts.addStatOptionsAndBroadcast(chr, MobStat.AddDamParty, o1);

                    }
                }
                break;
            case MAGIC_DEBRIS:
            case ENHANCED_MAGIC_DEBRIS:
            case HEXA_MAGIC_DEBRIS:
                createWreckageForceAtom();
                break;
            case RETURN_DIVE:
                List<Char> chrList = PartyTargets.inField(chr);
                o1.nOption = si.getValue(indieBooster, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                Effect effect = Effect.skillAffectedSelect(skillId, slv, 0, false);
                for (Char pChr : chrList) {
                    if (!chr.getRectAround(si.getFirstRect()).hasPositionInside(pChr.getPosition())) {
                        continue;
                    }
                    TemporaryStatManager pTSM = pChr.getTemporaryStatManager();
                    pTSM.putCharacterStatValue(IndieBooster, o1);
                    pTSM.sendSetStatPacket();
                    pChr.write(UserPacket.effect(effect));
                    field.broadcastPacket(UserRemote.effect(pChr.getId(), effect), pChr);
                }
                break;
            case ELEMENTAL_DECREASE:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(ElementalReset, o1);
                break;
            case BLESSING_OF_THE_ONYX:
                o1.nOption = si.getValue(emad, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(EMAD, o1);
                o3.nOption = si.getValue(epdd, slv);
                o3.rOption = skillId;
                o3.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(EPDD, o3);
                break;
            case HEROIC_MEMORIES_EVAN:
                o1.rOption = skillId;
                o1.nOption = si.getValue(indieDamR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieDamR, o1);
                break;
            case SUMMON_ONYX_DRAGON:
                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setFlyMob(false);
                summon.setMoveAbility(MoveAbility.Stop);
                field.spawnSummonAndRemoveOld(summon);
                break;
            case DRAGON_MASTER:
                TemporaryStatBase tsb = tsm.getTSBByTSIndex(TSIndex.RideVehicleExpire);
                var tOption = si.getValue(time, slv);

                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = tOption;
                tsm.putCharacterStatValue(IndieNotDamaged, o1, true);

                o2.nOption = 1;
                o2.rOption = skillId;
                o2.tOption = tOption;
                tsm.putCharacterStatValue(NewFlying, o2);

                tsb.setNOption(1939007); // hardcode-ok
                tsb.setROption(skillId);
                tsb.setDynamicTermSet(false);
                tsb.setExpireTerm(tOption);
                tsm.putCharacterStatValue(RideVehicleExpire, tsb.getOption());
                // DragonMaster_2 => KeyDownMoving
                break;
            case ELEMENTAL_RADIANCE:
                summon = Summon.getSummonByNoCTS(chr, skillId, slv);
                summon.setSummonTerm(si.getValue(z, slv));
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setAssistType(AssistType.ExplosionAttack);
                summon.setFlip(!chr.isLeft());
                radianceElementalSkillsLanded.clear();
                field.spawnSummonAndRemoveOld(summon);
                break;
            case LUDICROUS_SPEED:
                si = SkillData.getSkillInfoById(skillId);
                Position position = inPacket.decodePosition();
                aa = AffectedArea.getPassiveAA(chr, skillId, slv);
                aa.setPosition(position);
                aa.setRect(aa.getPosition().getRectAround(si.getFirstRect()));
                spawnArea(aa, skillId, slv);
                break;
            case WYRMKINGS_BREATH:
                si = SkillData.getSkillInfoById(skillId);
                if (si == null || si.getFirstRect() == null) {
                    break;
                }
                aa = AffectedArea.getPassiveAA(chr, skillId, slv);
                Rect breathRect = si.getFirstRect();
                aa.setRect(aa.getPosition().getRectAround(chr.isLeft()
                        ? new Rect(-breathRect.getRight(), breathRect.getTop(), -breathRect.getLeft(), breathRect.getBottom())
                        : breathRect));
                spawnArea(aa, skillId, slv);
                break;
            case SPIRAL_OF_MANA:
                var pos = inPacket.decodePosition();
                var isLeft = inPacket.decodeByte() != 0;

                summon = Summon.getSummonBy(chr, skillId, slv);
                summon.setMoveAbility(MoveAbility.Stop);
                summon.setPosition(pos);
                summon.setFlip(!isLeft);

                field.spawnSummonAndRemoveOld(summon);
                break;
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleRemoveCTS(CharacterTemporaryStat cts, Option option) {
        if (cts.equals(NewFlying) && option.rOption == DRAGON_MASTER) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.removeStat(IndieNotDamaged);
            tsm.removeStat(RideVehicleExpire);
        }
        super.handleRemoveCTS(cts, option);
    }

    @Override
    public void handleCancelKeyDownSkill(Char chr, int skillID) {
        if (skillID == DRAGON_MASTER_2) {
            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            tsm.removeStatsBySkill(skillID);

        } else {
            super.handleCancelKeyDownSkill(chr, skillID);
        }
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setPosMap(DREAM_FOREST_ENTRANCE_FIELD);
    }

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        if (chr.getJob() != JobConstants.JobEnum.EVAN_NOOB.getJobId()) {
            spawnMir();
        }
    }
}
