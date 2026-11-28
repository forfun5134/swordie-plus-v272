package net.swordie.ms.client.jobs.nova;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.items.BodyPart;
import net.swordie.ms.client.character.items.Inventory;
import net.swordie.ms.enums.InvType;
import net.swordie.ms.enums.InventoryOperation;
import net.swordie.ms.connection.packet.ItemOperation;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.client.character.items.Item;
import net.swordie.ms.client.character.skills.Option;
import net.swordie.ms.client.character.skills.Skill;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.debuff.DebuffInfo;
import net.swordie.ms.client.character.skills.debuff.DebuffUtil;
import net.swordie.ms.client.character.skills.info.*;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.SkillChangeConstants;
import net.swordie.ms.enums.ForceAtomEnum;
import net.swordie.ms.enums.Stat;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static net.swordie.ms.client.character.skills.SkillStat.*;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.*;

/**
 * Created on 12/14/2017.
 */
public class AngelicBuster extends Job {
    //AB Beginner Skills
    public static final int DRESS_UP = 60011222;
    public static final int SOUL_BUSTER = 60011216;
    public static final int HYPER_COORDINATE = 60011221; // removed from wz?
    public static final int GRAPPLING_HEART = 60011218;
    public static final int DAY_DREAMER = 60011220;
    public static final int TRUE_HEART_INHERITANCE = 60010217;

    //1st Job
    public static final int STAR_BUBBLE = 65001100;

    //2nd job
    public static final int LOVELY_STING = 65101100;
    public static final int LOVELY_STING_EXPLOSION = 65101006;
    public static final int PINK_PUMMEL = 65101001;
    public static final int POWER_TRANSFER = 65101002; //Buff

    //3rd Job
    public static final int SOUL_SEEKER = 65111100;
    public static final int SOUL_SEEKER_ATOM = 65111007;
    public static final int SHINING_STAR_BURST = 65111101;

    //4th Job
    public static final int CELESTIAL_ROAR = 65121100;
    public static final int TRINITY = 65121101;
    public static final int SOUL_RESONANCE = 65121003;
    public static final int FINALE_RIBBON = 65121002;
    public static final int STAR_GAZER = 65121004; //Buff
    public static final int NOVA_WARRIOR_AB = 65121009; //Buff
    public static final int SOUL_SEEKER_EXPERT = 65121011; //ON/OFF Buff
    public static final int SOUL_SEEKER_EXPERT_ATOM = 65120011; //ON/OFF Buff
    public static final int NOVA_TEMPERANCE_AB = 65121010;

    public static final int SOUL_SEEKER_MAKE_UP = 65120044;
    public static final int FINALE_RIBBON_ENHANCE = 65120047;

    //Hypers
    public static final int SUPREME_SUPERNOVA = 65121052;
    public static final int PRETTY_EXALTATION = 65121054;
    public static final int FINAL_CONTRACT = 65121053;


    //Affinity Heart Passives
    public static final int AFFINITY_HEART_I = 65000003;
    public static final int AFFINITY_HEART_II = 65100005;
    public static final int AFFINITY_HEART_III = 65110006;
    public static final int AFFINITY_HEART_IV = 65120006;

    // V skills
    public static final int SPARKLE_BURST = 400051011;
    public static final int SUPER_STAR_SPOTLIGHT = 400051018;
    public static final int SUPER_STAR_SPOTLIGHT_2 = 400051027; // number value
    public static final int MIGHTY_MASCOT = 400051046;
    public static final int TRINITY_FUSION = 400051072;
    public static final int HEXA_TRINITY = 65141000; // HEXA Trinity
    public static final int HEXA_CELESTIAL_ROAR = 65141006; // HEXA Celestial Roar
    public static final int HEXA_SUPREME_SUPERNOVA = 65141005; // HEXA Supreme Supernova
    public static final int HEXA_SOUL_SEEKER_EXPERT = 65141002; // HEXA Soul Seeker Expert
    public static final int HEXA_SOUL_SEEKER = 65141001;
    public static final int GRAND_FINALE = 65141500;
    public static final int CHEERING_BALLOONS = 65141502;
    public static final int CHEERING_BALLOONS_2 = 65141503;
    public static final int HEXA_SOUL_SEEKER_ATOM = 65141003;
    public static final int HEXA_SOUL_SEEKER_EXPERT_ATOM = 65141004;


    private static final int MIGHTY_MASCOT_GUARD_MS = 3000; // hardcode-ok
    private static final int SOUL_SEEKER_EXPERT_TARGETS = 2;
    private static final int EXPERT_FIRST_IMPACT_MIN = 15;
    private static final int EXPERT_FIRST_IMPACT_RANGE = 5;
    private static final int EXPERT_SECOND_IMPACT_MIN = 20;
    private static final int EXPERT_SECOND_IMPACT_RANGE = 15;
    private static final int EXPERT_ANGLE_MIN = 30;
    private static final int EXPERT_ANGLE_RANGE = 40;
    private static final int SOUL_SEEKER_START_DELAY = 242;
    private static final int SPARKLE_BURST_END_SKILL = 400051098;
    private static final int SOUL_RESONANCE_SEC = 15; // hardcode-ok
    private static final int SOUL_RESONANCE_GUARD = 65121012;
    private static final int SOUL_RESONANCE_GUARD_MS = 2000;
    public static final int INFILTRATE = 60011001;
    private static final int TUTORIAL_PINK_SOUL_RING = 1352600;
    public static final int PINK_SOUL_RING = 1352601;
    /** The Soul Ring of the 2nd, 3rd and 4th job (quests 25825, 25826 and 25827 hand them out). */
    private static final int[] TIER_SOUL_RINGS = {1352602, 1352603, 1352604};
    public static final int PANTHEON_FIELD = 940011000;


    private static final int[] addedSkills = new int[]{
            DRESS_UP,
            SOUL_BUSTER,
            GRAPPLING_HEART,
            DAY_DREAMER,
            TRUE_HEART_INHERITANCE,
    };

    public AngelicBuster(Char chr) {
        super(chr);
        if (isHandlerOfJob(chr.getJob())) {
            giveAddedSkills(addedSkills, false);
        }
    }

    @Override
    public boolean isHandlerOfJob(short id) {
        return JobConstants.isAngelicBuster(id);
    }

    @Override
    public void setCharCreationStats(Char chr) {
        super.setCharCreationStats(chr);
        chr.setStat(Stat.level, 10);
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        cs.setStr(5);
        cs.setDex(5);
        cs.setInt(5);
        cs.setLuk(5);
        cs.setAp(4 + cs.getLevel() * 5);
        chr.getAvatarData().getCharacterStat().setJob(JobConstants.JobEnum.ANGELIC_BUSTER_1.getJobId());
        Item secondary = ItemData.getItemDeepCopy(PINK_SOUL_RING);
        secondary.setBagIndex(10);
        chr.getAvatarData().getAvatarLook().getHairEquips().add(secondary.getItemId());
        chr.getEquippedInventory().addItem(secondary);
        chr.setSpToCurrentJob(5);
        chr.getAvatarData().getCharacterStat().setPosMap(PANTHEON_FIELD);
    }

    /** The advancement tier a Soul Ring belongs to (0 = tutorial Pink Soul Ring, 1 = Pink Soul Ring, 2-4 = tier rings), -1 for any other item. */
    public static int soulRingTier(int itemId) {
        if (itemId == TUTORIAL_PINK_SOUL_RING) {
            return 0;
        }
        if (itemId == PINK_SOUL_RING) {
            return 1;
        }
        for (int i = 0; i < TIER_SOUL_RINGS.length; i++) {
            if (TIER_SOUL_RINGS[i] == itemId) {
                return i + 2;
            }
        }
        return -1;
    }

    /**
     * The Soul Ring an Angelic Buster of this job should wear instead of the worn secondary, or 0 to leave it: the
     * worn one must be a Soul Ring of a lower tier than the job's, so another secondary or a higher ring stays.
     */
    public static int soulRingToWear(int jobId, int wornItemId) {
        int wornTier = soulRingTier(wornItemId);
        int jobTier = Math.min(JobConstants.getAdvancementTier(jobId), TIER_SOUL_RINGS.length + 1);
        if (!JobConstants.isAngelicBuster(jobId) || wornTier < 0 || jobTier <= wornTier) {
            return 0;
        }
        return jobTier == 1 ? PINK_SOUL_RING : TIER_SOUL_RINGS[jobTier - 2];
    }

    /**
     * Login repair for Angelic Busters who advanced before the job advancement gave the tier's Soul Ring: swaps the
     * worn lower tier Soul Ring for the job's, keeping its potentials. Runs once the character is in the field. Does nothing once the ring is right.
     */
    public static void repairSoulRing(Char chr) {
        Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        if (worn == null) {
            return;
        }
        int wanted = soulRingToWear(chr.getJob(), worn.getItemId());
        if (wanted != 0) {
            chr.giveNewSecondary(wanted);
        }
    }

    /** The 2nd to 4th job swap the worn Soul Ring for the tier's, as the job advancement quests do. */
    public static void giveTierSoulRing(Char chr, int tier) {
        if (tier >= 2 && tier - 2 < TIER_SOUL_RINGS.length) {
            chr.giveNewSecondary(TIER_SOUL_RINGS[tier - 2]);
        }
    }

    /**
     * GMS's 1st job puts the Pink Soul Ring on (slot -10), one she already carries
     * if she has it; the secondary worn before goes to its tab. Without room there the ring stays in the Equip tab.
     */
    public static void equipSoulRing(Char chr) {
        Item worn = chr.getEquippedItemByBodyPart(BodyPart.Shield);
        if (worn != null && worn.getItemId() == PINK_SOUL_RING) {
            return;
        }
        Inventory equipTab = chr.getEquipInventory();
        Item ring = equipTab.getItemByItemID(PINK_SOUL_RING);
        Inventory wornTab = worn == null ? null : chr.getInventoryByType(worn.isCash() ? InvType.DEC : InvType.EQUIP);
        if (worn == null || !wornTab.isFull() || ring != null && wornTab == equipTab) {
            Item wearing = ring != null ? ring : ItemData.getItemDeepCopy(PINK_SOUL_RING);
            if (wearing != null) {
                wear(chr, wearing, ring != null, worn, wornTab);
            }
            return;
        }
        if (ring == null && chr.canHold(PINK_SOUL_RING, 1)) {
            chr.addItemToInventory(PINK_SOUL_RING, 1);
            ring = equipTab.getItemByItemID(PINK_SOUL_RING);
        }
        chr.chatMessage(ring != null
                ? "Your Pink Soul Ring is in your Equip tab: equip it to use your skills (make room in your "
                + (worn.isCash() ? "Cash" : "Equip") + " tab for the secondary weapon you wear)."
                : "Your Equip tab is full, so you didn't get your Pink Soul Ring: make room in your Equip tab and it is "
                + "given at your next login or level up, then equip it to use your skills.");
    }

    /**
     * Wears the Pink Soul Ring she carries when she has no secondary weapon on (the login and level up check).
     *
     * @return whether it was put on
     */
    public static boolean wearCarriedSoulRing(Char chr) {
        if (!JobConstants.isAngelicBuster(chr.getJob()) || chr.getEquippedItemByBodyPart(BodyPart.Shield) != null) {
            return false;
        }
        Item ring = chr.getEquipInventory().getItemByItemID(PINK_SOUL_RING);
        if (ring == null) {
            return false;
        }
        wear(chr, ring, true, null, null);
        return true;
    }

    private static void wear(Char chr, Item ring, boolean carried, Item worn, Inventory wornTab) {
        int slot = BodyPart.Shield.getVal();
        short from = (short) ring.getBagIndex();
        Inventory equipTab = chr.getEquipInventory();
        List<ItemOperation> operations = new ArrayList<>();
        if (carried) {
            equipTab.removeItem(ring, false);
        }
        boolean swap = carried && wornTab == equipTab;
        if (worn != null) {
            short to = swap ? from : (short) wornTab.getFirstOpenSlot();
            chr.unequip(worn);
            worn.setBagIndex(to);
            if (!swap) {
                operations.add(new ItemOperation(InventoryOperation.Move, worn, (short) -slot, to));
            }
        }
        ring.setBagIndex(slot);
        chr.equip(ring, slot);
        // a move onto the worn secondary swaps it into the ring's slot on the client
        operations.add(carried ? new ItemOperation(InventoryOperation.Move, ring, from, (short) -slot)
                : new ItemOperation(InventoryOperation.Add, ring, (short) -slot, (short) 0));
        chr.write(WvsContext.scriptEquip(operations, worn != null ? chr.nextStatChangePoint() : null));
    }

    public void giveSpotlightBuff(boolean giveBuff, int stack) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (!chr.hasSkill(SUPER_STAR_SPOTLIGHT)
                || !tsm.hasStat(SpotLight)
                || stack > 3
                || stack < 0) {
            return;
        }
        if (giveBuff) {
            putSpotlightStats(stack, (int) tsm.getRemainingTime(SpotLight, SUPER_STAR_SPOTLIGHT));
        } else {
            tsm.removeStatsBySkill(SUPER_STAR_SPOTLIGHT_2);
            tsm.sendResetStatPacket();
        }
        tsm.sendSetStatPacket();
    }

    /** Standing in the spotlights: status resistance, critical rate and final damage (w, v, s) per spotlight */
    private void putSpotlightStats(int stack, int durationMs) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        SkillInfo si = SkillData.getSkillInfoById(SUPER_STAR_SPOTLIGHT);
        int slv = chr.getSkillLevel(SUPER_STAR_SPOTLIGHT);
        if (si == null || slv <= 0) {
            return;
        }
        tsm.putCharacterStatValue(IndieAsrR, spotlightOption(stack * si.getValue(w, slv), durationMs));
        tsm.putCharacterStatValue(IndieCr, spotlightOption(stack * si.getValue(v, slv), durationMs));
        tsm.putCharacterStatValue(IndiePMdR, spotlightOption(stack * si.getValue(s, slv), durationMs));
        Option spotlights = spotlightOption(stack, durationMs);
        spotlights.xOption = stack;
        // the client compares TempSecondaryStat's n with the spotlights it stands in
        tsm.putCharacterStatValue(TempSecondaryStat, spotlights);
    }

    private static Option spotlightOption(int value, int durationMs) {
        Option o = new Option(value, SUPER_STAR_SPOTLIGHT_2, durationMs);
        o.setInMillis(true);
        return o;
    }

    public void handleRemoveCTS(CharacterTemporaryStat cts, Option o) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (cts == SpotLight) {
            tsm.removeStatsBySkill(SUPER_STAR_SPOTLIGHT_2);
        }
        if (cts == SparkleBurstStage) {
            int seconds = SkillData.getSkillInfoById(SPARKLE_BURST_END_SKILL).getValue(time, chr.getSkillLevel(SPARKLE_BURST));
            Option end = new Option(1, SPARKLE_BURST_END_SKILL, seconds);
            tsm.putCharacterStatValue(IndieNotDamaged, end);
            tsm.sendSetStatPacket();
        }

        super.handleRemoveCTS(cts, o);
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
            slv = skill.getCurrentLevel();
            skillID = skill.getSkillId();
        }

        if (hasHitMobs) {
            affinityHeartIVStat(attackInfo);
            if (attackInfo.skillId == SOUL_RESONANCE && slv > 0) {
                soulResonanceStat(slv);
            }
            //Soul Seeker Expert
            if (swProcSoulSeekerExpert(attackInfo.skillId)) {
                soulSeekerExpert(attackInfo);
            }

        }
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        switch (attackInfo.skillId) {
            case GRAND_FINALE: // in case the cast comes only as attacks
                giveGrandFinale(attackInfo.slv);
                break;
            case TRINITY:
            case HEXA_TRINITY:
                trinityBuff();
                break;
            case LOVELY_STING:
                o1.nOption = 1;
                o1.rOption = skill.getSkillId();
                o1.wOption = chr.getId();

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Explosion, o1, attackInfo.getMobIds());
                break;
            case FINALE_RIBBON:
                o1.nOption = si.getValue(x, slv) + chr.getSkillStatValue(x, FINALE_RIBBON_ENHANCE); // Final Dmg%
                o1.pOption = si.getValue(y, slv); // Final Dmg% for PartyMembers
                o1.wOption = chr.getId();
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Fatality, o1, attackInfo.getMobIds());
                break;
            case CELESTIAL_ROAR:    //Stun Debuff
            case HEXA_CELESTIAL_ROAR:
                o1.nOption = 1;
                o1.rOption = skill.getSkillId();
                o1.tOption = si.getValue(time, slv);

                DebuffUtil.applyDebuffOnMobs(chr, MobStat.Stun, o1, attackInfo.getMobIds(), new DebuffInfo(true, si.getValue(prop, slv)));
                break;
            case LOVELY_STING_EXPLOSION:
                for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                    Mob mob = (Mob) chr.getField().getLifeByObjectID(mai.mobId);
                    if (mob == null) {
                        continue;
                    }
                    MobTemporaryStat mts = mob.getTemporaryStat();
                    mts.removeMobStat(MobStat.Explosion);
                }
                break;
        }

        super.handleAttack(c, attackInfo);
    }

    private boolean swProcSoulSeekerExpert(int skillId) {
        return (skillId == SOUL_BUSTER && SkillChangeConstants.SOUL_BUSTER_PROC_SOUL_SEEKER_EXPERT) // [Angelic Buster] Custom Skill Change
                || !(skillId == SOUL_SEEKER_ATOM
                        || skillId == SOUL_SEEKER_EXPERT_ATOM
                        || skillId == HEXA_SOUL_SEEKER_ATOM
                        || skillId == HEXA_SOUL_SEEKER_EXPERT_ATOM
                        || skillId == CHEERING_BALLOONS
                        || skillId == CHEERING_BALLOONS_2
                        || skillId == SOUL_BUSTER
                        || skillId == SUPER_STAR_SPOTLIGHT
                        || skillId == SUPER_STAR_SPOTLIGHT_2
                        || skillId == SPARKLE_BURST);
    }

    private void affinityHeartIVStat(AttackInfo attackInfo) {
        if (!chr.hasSkill(AFFINITY_HEART_IV) || attackInfo.skillId == SOUL_SEEKER_EXPERT_ATOM
                || attackInfo.skillId == HEXA_SOUL_SEEKER_EXPERT_ATOM
                || attackInfo.skillId == CHEERING_BALLOONS || attackInfo.skillId == CHEERING_BALLOONS_2) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(AFFINITY_HEART_IV);
        int slv = chr.getSkillLevel(AFFINITY_HEART_IV);
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = si.getValue(y, slv);
        o.rOption = AFFINITY_HEART_IV;
        o.tOption = si.getValue(time, slv);
        tsm.putCharacterStatValue(AffinitySlug, o);
        tsm.sendSetStatPacket();
    }

    private void soulSeekerExpert(AttackInfo attackInfo) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        // v271: Soul Seeker Expert is the passive 65120011 (HEXA 65141004), always on; v265 toggled 65121011
        if (tsm.hasStat(AngelicBursterSoulSeeker) || chr.hasSkill(SOUL_SEEKER_EXPERT_ATOM)) {
            // HEXA Soul Seeker Expert (once learned) has its own chance and essence (65141004)
            boolean hexaExpert = chr.getSkillLevel(HEXA_SOUL_SEEKER_EXPERT) > 0
                    || chr.getSkillLevel(HEXA_SOUL_SEEKER_EXPERT_ATOM) > 0;
            int expertAtom = hexaExpert ? HEXA_SOUL_SEEKER_EXPERT_ATOM : SOUL_SEEKER_EXPERT_ATOM;
            int dataId = hexaExpert ? HEXA_SOUL_SEEKER_EXPERT_ATOM
                    : SkillData.getSkillInfoById(SOUL_SEEKER_EXPERT) != null ? SOUL_SEEKER_EXPERT : SOUL_SEEKER_EXPERT_ATOM;
            SkillInfo si = SkillData.getSkillInfoById(dataId);
            int slv = Math.max(1, Math.max(chr.getSkillLevel(hexaExpert ? HEXA_SOUL_SEEKER_EXPERT : SOUL_SEEKER_EXPERT),
                    chr.getSkillLevel(expertAtom)));
            if (si == null) {
                return;
            }
            List<Mob> targets = new ArrayList<>();
            for (MobAttackInfo mai : attackInfo.mobAttackInfo) {
                if (mai.mob != null) {
                    targets.add(mai.mob);
                }
            }
            if (targets.isEmpty()) {
                return;
            }
            Collections.shuffle(targets);
            targets = targets.subList(0, Math.min(SOUL_SEEKER_EXPERT_TARGETS, targets.size()));
            int proc = si.getValue(prop, slv);
            if (attackInfo.skillId == CELESTIAL_ROAR) {
                proc += si.getValue(z, slv);
            }
            if (tsm.hasStatBySkillId(PRETTY_EXALTATION)) {
                proc += chr.getSkillStatValue(x, PRETTY_EXALTATION);
            }
            int recreationProc = chr.getSkillStatValue(s, SOUL_SEEKER) + chr.getSkillStatValue(prop, SOUL_SEEKER_MAKE_UP);
            if (Util.succeedProp(proc)) {
                ForceAtomEnum fae = ForceAtomEnum.TRANSPARENT_AB_ORB;
                Random rand = new Random();
                List<Integer> targetIds = new ArrayList<>();
                List<ForceAtomInfo> infos = new ArrayList<>();
                for (Mob mob : targets) {
                    targetIds.add(mob.getObjectId());
                    infos.add(new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(),
                            EXPERT_FIRST_IMPACT_MIN + rand.nextInt(EXPERT_FIRST_IMPACT_RANGE),
                            EXPERT_SECOND_IMPACT_MIN + rand.nextInt(EXPERT_SECOND_IMPACT_RANGE),
                            EXPERT_ANGLE_MIN + rand.nextInt(EXPERT_ANGLE_RANGE), 0, Util.getCurrentTime(), 0, 0,
                            new Position()));
                }
                Position mobPos = targets.get(0).getPosition();
                ForceAtom fa = new ForceAtom(false, 0, chr.getId(), fae,
                        true, targetIds, expertAtom, infos, new Rect(), 0, 300,
                        mobPos, expertAtom, mobPos, 0);
                fa.setMaxRecreationCount(chr.getSkillStatValue(z, SOUL_SEEKER));
                fa.setRecreationChance(recreationProc);
                chr.createForceAtom(fa);
            }
        }
    }

    private void createSoulSeekerForceAtom() {
        createSoulSeekerForceAtom(SOUL_SEEKER, SOUL_SEEKER_ATOM);
    }

    /** Grand Finale: for time sec afterwards the client turns Soul Seekers into Cheering Balloons */
    private void giveGrandFinale(int slv) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        if (tsm.hasStatBySkillId(GRAND_FINALE)) {
            return;
        }
        SkillInfo si = SkillData.getSkillInfoById(GRAND_FINALE);
        int lv = slv > 0 ? slv : chr.getSkillLevel(GRAND_FINALE);
        if (si == null || lv <= 0) {
            return;
        }
        tsm.putCharacterStatValue(GrandFinale, new Option(1, GRAND_FINALE, si.getValue(time, lv)));
        tsm.sendSetStatPacket();
    }

    private void createSoulSeekerForceAtom(int castId, int atomId) {
        Field field = chr.getField();
        SkillInfo si = SkillData.getSkillInfoById(castId);
        int slv = chr.getSkillLevel(castId);
        Rect rect = chr.getPosition().getRectAround(si.getFirstRect());
        if (!chr.isLeft()) {
            rect = rect.horizontalFlipAround(chr.getPosition().getX());
        }
        List<Mob> lifes = field.getMobsInRect(rect);
        if (lifes.size() <= 0) {
            return;
        }

        List<Mob> bossLifes = field.getBossMobsInRect(rect);
        List<Mob> pool = new ArrayList<>(bossLifes.isEmpty() ? lifes : bossLifes);
        Collections.shuffle(pool);
        int atoms = si.getValue(bulletCount, slv);
        List<Integer> targetIds = new ArrayList<>();
        for (Mob mob : pool.subList(0, Math.min(atoms, pool.size()))) {
            targetIds.add(mob.getObjectId());
        }
        ForceAtomEnum fae = ForceAtomEnum.AB_ORB;
        Random rand = new Random();
        int createTime = Util.getCurrentTime();
        List<ForceAtomInfo> infos = new ArrayList<>();
        for (int i = 0; i < atoms; i++) {
            infos.add(new ForceAtomInfo(chr.getNewForceAtomKey(), fae.getInc(),
                    EXPERT_FIRST_IMPACT_MIN + rand.nextInt(EXPERT_FIRST_IMPACT_RANGE),
                    EXPERT_SECOND_IMPACT_MIN + rand.nextInt(EXPERT_SECOND_IMPACT_RANGE),
                    EXPERT_ANGLE_MIN + rand.nextInt(EXPERT_ANGLE_RANGE), SOUL_SEEKER_START_DELAY, createTime, 0, 0,
                    new Position()));
        }
        Position castPos = chr.getPosition().deepCopy();
        ForceAtom fa = new ForceAtom(false, chr.getId(), chr.getId(), fae,
                true, targetIds, atomId, infos, new Rect(), 0, 0,
                castPos, atomId, castPos, 0);
        fa.setMaxRecreationCount(si.getValue(z, slv));
        fa.setRecreationChance(si.getValue(s, slv) + chr.getSkillStatValue(prop, SOUL_SEEKER_MAKE_UP));
        chr.createForceAtom(fa);
    }

    private void trinityBuff() {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o1 = new Option();
        SkillInfo si = SkillData.getSkillInfoById(TRINITY);
        int slv = chr.getSkillLevel(TRINITY);
        int amount = 1;
        if (tsm.hasStat(Trinity)) {
            amount = tsm.getOption(Trinity).mOption;
            if (amount < si.getValue(y, slv)) {
                amount++;
            }
        }
        o1.nOption = si.getValue(x, slv) * amount;
        o1.rOption = TRINITY;
        o1.tOption = si.getValue(time, slv);
        o1.mOption = amount;
        tsm.putCharacterStatValue(Trinity, o1);
        tsm.sendSetStatPacket();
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
        Option o1 = new Option();
        Option o2 = new Option();
        Option o3 = new Option();
        Option o4 = new Option();
        switch (skillId) {
            case SOUL_SEEKER:
                createSoulSeekerForceAtom();
                break;
            case GRAND_FINALE:
                giveGrandFinale(slv);
                break;
            case HEXA_SOUL_SEEKER: {
                createSoulSeekerForceAtom(HEXA_SOUL_SEEKER, HEXA_SOUL_SEEKER_ATOM);
                break;
            }
            case STAR_GAZER:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SoulGazeCriDamR, o1);
                break;
            case SOUL_SEEKER_EXPERT:
            case HEXA_SOUL_SEEKER_EXPERT:
                o1.nOption = 1;
                o1.rOption = skillId;
                tsm.putCharacterStatValue(AngelicBursterSoulSeeker, o1);
                break;
            case PRETTY_EXALTATION:
                tsm.putCharacterStatValue(SoulExalt, new Option(1, skillId, si.getValue(time, slv)));
                o1.rOption = skillId;
                o1.nOption = si.getValue(indiePMdR, slv);
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePMdR, o1);
                break;
            case FINAL_CONTRACT:
                o1.nOption = si.getValue(x, slv);
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieCr, o1);
                o2.nOption = si.getValue(asrR, slv);
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndieAsrR, o2);
                Option oTer = new Option(si.getValue(terR, slv), skillId, si.getValue(time, slv));
                tsm.putCharacterStatValue(IndieTerR, oTer);
                tsm.putCharacterStatValue(IndieDamR, new Option(si.getValue(indieDamR, slv), skillId, si.getValue(time, slv)));
                tsm.putCharacterStatValue(IndieBDR, new Option(si.getValue(indieBDR, slv), skillId, si.getValue(time, slv)));
                tsm.putCharacterStatValue(IndieIgnoreMobpdpR, new Option(si.getValue(indieIgnoreMobpdpR, slv), skillId, si.getValue(time, slv)));
                o4.nOption = si.getValue(indiePad, slv);
                o4.rOption = skillId;
                o4.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(IndiePAD, o4);
                break;
            case SUPER_STAR_SPOTLIGHT:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SpotLight, o1);
                putSpotlightStats(1, o1.tOption);
                break;
            case SPARKLE_BURST:
                o2.nOption = 1;
                o2.rOption = skillId;
                o2.tOption = si.getValue(time, slv);
                tsm.putCharacterStatValue(SparkleBurstStage, o2);
                break;
            case MIGHTY_MASCOT:
                o1.nOption = 1;
                o1.rOption = skillId;
                o1.tOption = si.getValue(updatableTime, slv);
                o1.setInMillis(true);
                tsm.putCharacterStatValue(IndieBuffIcon, o1);
                o2.nOption = -si.getValue(s, slv);
                o2.rOption = skillId;
                o2.tOption = MIGHTY_MASCOT_GUARD_MS;
                o2.setInMillis(true);
                tsm.putCharacterStatValue(IndieHitDamageInclHPR, o2);
                Option shell = new Option(1, skillId, MIGHTY_MASCOT_GUARD_MS);
                shell.setInMillis(true);
                tsm.putCharacterStatValue(IndieAntiMagicShell, shell);
                tsm.sendSetStatPacket();
                Option keyDown = new Option(1, skillId, 0);
                keyDown.xOption = 1;
                tsm.putCharacterStatValue(KeyDownMoving, keyDown);
                break;
            case TRINITY_FUSION:
                o1.nOption = -si.getValue(w, slv);
                o1.rOption = skillId;
                o1.tOption = 1;
                tsm.putCharacterStatValue(IndieHitDamageInclHPR, o1);
                // GMS: the cast also floats and can't be knocked back
                tsm.putCharacterStatValue(IndieFloating, new Option(1, skillId, 1));
                tsm.putCharacterStatValue(IndieNoKnockBack, new Option(1, skillId, 1));
                break;
        }
        tsm.sendSetStatPacket();
    }

    @Override
    public void handleKeyDownSkill(Char chr, int skillID, InPacket inPacket) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        switch (skillID) {
            case SOUL_RESONANCE:
                o.nOption = 1;
                o.rOption = SOUL_RESONANCE_GUARD;
                o.tOption = SOUL_RESONANCE_GUARD_MS;
                o.setInMillis(true);
                tsm.putCharacterStatValue(IndieNotDamaged, o, true);
                tsm.sendSetStatPacket();
                break;
        }
        super.handleKeyDownSkill(chr, skillID, inPacket);
    }

    @Override
    public void handleSkillPrepareStop(Char chr, int skillId, SkillUseInfo sui) {
        if (skillId == SOUL_RESONANCE) {
            chr.getTemporaryStatManager().removeStatsBySkill(SOUL_RESONANCE);
            chr.getTemporaryStatManager().removeStatsBySkill(SOUL_RESONANCE_GUARD);
        }
        super.handleSkillPrepareStop(chr, skillId, sui);
    }

    private void soulResonanceStat(int slv) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Option o = new Option();
        o.nOption = SkillData.getSkillInfoById(SOUL_RESONANCE).getValue(y, slv);
        o.rOption = SOUL_RESONANCE;
        o.tOption = SOUL_RESONANCE_SEC;
        tsm.putCharacterStatValue(AngelicBursterSoulResonance, o);
        tsm.sendSetStatPacket();
    }

    // Hit related methods ---------------------------------------------------------------------------------------------

    @Override
    public void onWarp(Field oldField, Field newField) {
        super.onWarp(oldField, newField);
        chr.write(UserLocal.setDressChanged(net.swordie.ms.client.character.BeautyModule.isDressedUp(chr), true));
    }
}