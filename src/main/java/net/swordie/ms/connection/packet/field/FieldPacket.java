package net.swordie.ms.connection.packet.field;

import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.adventurer.magician.Bishop;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.CharacterStat;
import net.swordie.ms.client.character.chair.PortableChair;
import net.swordie.ms.client.character.items.*;
import net.swordie.ms.client.character.modules.ChatModule;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.client.character.runestones.RuneStoneAckType;
import net.swordie.ms.client.character.runestones.RuneStoneArrows;
import net.swordie.ms.client.character.skills.ExtraSkillInfo;
import net.swordie.ms.client.character.skills.HologramSkills;
import net.swordie.ms.client.character.skills.PsychicArea;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtomLayout;
import net.swordie.ms.client.character.skills.atom.forceatom.GuideForceAtomInfo;
import net.swordie.ms.client.character.skills.info.ForceAtomInfo;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import net.swordie.ms.client.jobs.adventurer.warrior.Paladin;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.client.jobs.anima.Lara;
import net.swordie.ms.client.jobs.anima.Ren;
import net.swordie.ms.client.jobs.legend.Mercedes;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.client.jobs.nova.Kaiser;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.trunk.TrunkDlg;
import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.QuickMoveInfo;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.ItemConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.handlers.user.MakingSkillItem;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.AppearingFoothold;
import net.swordie.ms.life.AreaStrike;
import net.swordie.ms.life.Wreckage;
import net.swordie.ms.life.pet.Pet;
import net.swordie.ms.loaders.containerclasses.MakingSkillRecipe;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Triple;
import net.swordie.ms.world.field.ClockPacket;
import net.swordie.ms.world.field.FieldLight;
import net.swordie.ms.world.field.DebuffObject;
import net.swordie.ms.world.field.MapDynamicObjects;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.SpineEffect;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldskill.FieldSkill;
import net.swordie.ms.world.field.obstacleatom.ObstacleAtomInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleInRowInfo;
import net.swordie.ms.world.field.obstacleatom.ObstacleRadianInfo;

import java.util.*;
import java.util.function.IntPredicate;
import java.util.stream.Collectors;


public class FieldPacket {

    private static final int RUNE_DISAPPEAR_DELAY = 100;
    private static final int RUNE_ACT_SUCCESS_VALUE = 3;
    /** The only FIELD_OBJECT_VIEW mode the client handles (0x1438E5700). */
    private static final int FIELD_OBJECT_VIEW_SET = 1;
    private static final byte RUNE_STONE_USE_END_VALUE = 1;

    public static OutPacket quickslotInit(List<Integer> keys) {
        OutPacket outPacket = new OutPacket(OutHeader.QUICKSLOT_INIT);

        boolean encode = keys != null && keys.size() > 0;
        outPacket.encodeByte(encode);
        if (encode) {
            for (int i = 0; i < GameConstants.QUICKSLOT_LENGTH; i++) {
                outPacket.encodeInt(i < keys.size() ? keys.get(i) : 0);
            }
        }

        return outPacket;
    }

    public static OutPacket affectedAreaCreated(AffectedArea aa) {
        OutPacket outPacket = new OutPacket(OutHeader.AFFECTED_AREA_CREATED);

        outPacket.encodeInt(aa.getObjectId());
        outPacket.encodeByte(aa.getAaType()); //bMobOwner
        if (aa.getAaType() == 1) {
            outPacket.encodeInt(aa.getMobOwnerOID()); // Mob AA
        } else {
            outPacket.encodeInt(aa.getCharID()); // chr AA
        }
        outPacket.encodeInt(aa.getSkillID());
        outPacket.encodeShort(aa.getSlv());
        outPacket.encodeShort(aa.getDelay());
        aa.getRect().encode(outPacket);
        if (SkillConstants.isWindSwing(aa.getSkillID())) {
            aa.getRect2().encode(outPacket);
        }
        outPacket.encodeInt(aa.getElemAttr());
        // v271: the int that followed here is gone (client 0x141662db0)
        outPacket.encodePosition(aa.getPosition()); // idk, it suddenly offset 50 units
        outPacket.encodeInt(aa.getForce());
        outPacket.encodeInt(aa.getOption());
        outPacket.encodeByte(aa.getIdk2());
        // v265 (89 bytes for a plain area): 3 ints, then the level (mob areas only)
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(aa.getAaType() == 1 ? aa.getMobLv() : 0);
        if (SkillConstants.isFlipAffectAreaSkill(aa.getSkillID())) {
            outPacket.encodeByte(aa.isFlip());
        }
        outPacket.encodeInt(aa.getDuration());
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(aa.isGroupLead());
        outPacket.encodeByte(true); // unknown, GMS sends 1

        outPacket.encodeByte(aa.getMultiScale() != null);
        if (aa.getMultiScale() != null) {
            aa.getMultiScale().encode(outPacket);
        }
        outPacket.encodeInt(aa.getStrikes().size());
        for (AreaStrike strike : aa.getStrikes()) {
            strike.encode(outPacket);
        }
        if (aa.getSkillID() == SkillConstants.VESTIGE_OF_DIVINITY || aa.getSkillID() == Bishop.HOLY_WATER) { // Vestige of Divinity, Holy Water
            // GMS: the Vestige repeats its remaining time here, Holy Water sends 0
            outPacket.encodeInt(aa.getSkillID() == SkillConstants.VESTIGE_OF_DIVINITY ? aa.getDuration() : 0);
        }
        return outPacket;
    }

    public static OutPacket affectedAreaRemoved(AffectedArea aa, boolean mistEruption) {
        OutPacket outPacket = new OutPacket(OutHeader.AFFECTED_AREA_REMOVED);

        outPacket.encodeInt(aa.getObjectId());
        if (aa.getSkillID() == FirePoison.POISON_MIST) {
            // v265 (reference): linked skill, int 0
            outPacket.encodeInt(mistEruption ? FirePoison.POISON_MIST : 0);
            outPacket.encodeInt(0); // unknown, GMS sends 0
        } else {
            // GMS sends 1; 0 when the Decent Holy Fountain is used up and for every monster's area
            outPacket.encodeInt(aa.getSkillID() == Job.DECENT_HOLY_FOUNTAIN || aa.isMobOwnedAA() ? 0 : 1);
        }

        return outPacket;
    }

    public static OutPacket installedAreaFire(AffectedArea aa, List<AffectedArea> toFire) {
        OutPacket outPacket = new OutPacket(OutHeader.INSTALLED_AREA_FIRE);

        outPacket.encodeInt(aa.getSkillID());
        outPacket.encodeInt(aa.getSlv());
        outPacket.encodeInt(toFire.size());
        for (AffectedArea area : toFire) {
            outPacket.encodeInt(area.getObjectId());
        }

        return outPacket;
    }

    public static OutPacket curNodeEventEnd(boolean enable) {
        OutPacket outPacket = new OutPacket(OutHeader.CUR_NODE_EVENT_END);

        outPacket.encodeByte(enable);

        return outPacket;
    }

    public static OutPacket createForceAtom(ForceAtom fa) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_FORCE_ATOM);

        int forceAtomType = fa.getForceAtomEnum().getForceAtomType();
        outPacket.encodeByte(fa.isByMob());
        if (fa.isByMob()) {
            outPacket.encodeInt(fa.getUserOwner());
        }
        outPacket.encodeInt(fa.getCharId());
        outPacket.encodeInt(forceAtomType);

        ForceAtomLayout layout = ForceAtomLayout.of(forceAtomType);
        layout.encodeHead(outPacket, fa);

        for (ForceAtomInfo fai : fa.getFaiList()) {
            outPacket.encodeByte(true); // another atom info follows
            fai.encode(outPacket);
        }
        outPacket.encodeByte(false); // end of the atom infos
        layout.encodeTail(outPacket, fa);

        var skillId = fa.getSkillId();

        if (skillId == Phantom.ACE_IN_THE_HOLE_ATOM) {
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }

        else if (fa.getSkillId() == Shade.FOX_SPIRITS_ATOM) {
            outPacket.encodeInt(0); // idk
        }

        else if (skillId == Kaiser.BLADEFALL_ATTACK_FF) {
            outPacket.encodeInt(0); // v265 reads one int for this skill
        }

        else if (fa.getSkillId() == Paladin.MIGHTY_MJOLNIR) {
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeByte(false); // unknown, GMS sends 0
        }


        return outPacket;
    }

    public static OutPacket guidedArrowCreate(int ownerId, int key, ForceAtomInfo info, Position position) {
        OutPacket outPacket = new OutPacket(OutHeader.GUIDED_ARROW_CREATE);

        outPacket.encodeInt(ownerId);
        outPacket.encodeInt(key);
        outPacket.encodeByte(true);
        outPacket.encodeInt(0);
        outPacket.encodeInt(info.getInc());
        outPacket.encodeInt(info.getFirstImpact());
        outPacket.encodeInt(info.getSecondImpact());
        outPacket.encodeInt(position.getX());
        outPacket.encodeInt(position.getY());
        outPacket.encodeInt(info.getDisappearDelay());
        outPacket.encodeRectInt(new Rect());

        return outPacket;
    }

    private static final int RUNE_STONE_REGISTER_VERSION = 2;
    private static final int ARK_FORCE_ATOMS = 4;

    public static OutPacket createArkForceAtom(int chrId, int skillId, ForceAtom abyssalFA, ForceAtom gustFA, ForceAtom scarletFA, ForceAtom basicFA) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_ARK_FORCE_ATOM);

        outPacket.encodeInt(chrId);
        outPacket.encodeInt(skillId);

        outPacket.encodeInt(ARK_FORCE_ATOMS); // the different force atoms Ark can get

        // Abyssal Force Atom
        outPacket.encodeInt(abyssalFA.getForceAtomEnum().getForceAtomType());
        outPacket.encodeInt(abyssalFA.getSkillId());
        outPacket.encodeInt(abyssalFA.getTargetIdList().size());
        for (int i = 0; i < abyssalFA.getTargetIdList().size(); i++) {
            outPacket.encodeInt(abyssalFA.getTargetIdList().get(i));
            outPacket.encodeByte(abyssalFA.getFaiList().size());
            //for (ForceAtomInfo fai : gustFA.getFaiList()) {
            abyssalFA.getFaiList().get(i).encode(outPacket);
            outPacket.encodeByte(0); // unk
            //}
        }

        // Gust Force Atom
        outPacket.encodeInt(gustFA.getForceAtomEnum().getForceAtomType());
        outPacket.encodeInt(gustFA.getSkillId());
        outPacket.encodeInt(gustFA.getTargetIdList().size());
        for (int i = 0; i < gustFA.getTargetIdList().size(); i++) {
            outPacket.encodeInt(gustFA.getTargetIdList().get(i));
            outPacket.encodeByte(gustFA.getFaiList().size());
            //for (ForceAtomInfo fai : gustFA.getFaiList()) {
            gustFA.getFaiList().get(i).encode(outPacket);
            outPacket.encodeByte(0); // unk
            //}
        }

        // Scarlet Force Atom
        outPacket.encodeInt(scarletFA.getForceAtomEnum().getForceAtomType());
        outPacket.encodeInt(scarletFA.getSkillId());
        outPacket.encodeInt(scarletFA.getTargetIdList().size());
        for (int i = 0; i < scarletFA.getTargetIdList().size(); i++) {
            outPacket.encodeInt(scarletFA.getTargetIdList().get(i));
            outPacket.encodeByte(scarletFA.getFaiList().size());
            //for (ForceAtomInfo fai : gustFA.getFaiList()) {
            scarletFA.getFaiList().get(i).encode(outPacket);
            outPacket.encodeByte(0); // unk
            //}
        }

        // Basic Force Atom
        outPacket.encodeInt(basicFA.getForceAtomEnum().getForceAtomType());
        outPacket.encodeInt(basicFA.getSkillId());
        outPacket.encodeInt(basicFA.getTargetIdList().size());
        for (int i = 0; i < basicFA.getTargetIdList().size(); i++) {
            outPacket.encodeInt(basicFA.getTargetIdList().get(i));
            outPacket.encodeByte(basicFA.getFaiList().size());
            //for (ForceAtomInfo fai : gustFA.getFaiList()) {
            basicFA.getFaiList().get(i).encode(outPacket);
            outPacket.encodeByte(0); // unk
            //}
        }

        return outPacket;
    }

    public static OutPacket guideForceAtom(int chrId, int faKey, int mobId) {
        OutPacket outPacket = new OutPacket(OutHeader.GUIDE_FORCE_ATOM);

        outPacket.encodeInt(faKey);
        outPacket.encodeInt(chrId);
        outPacket.encodeInt(1);
        outPacket.encodeInt(1);
        outPacket.encodeInt(1);
        outPacket.encodeInt(mobId);

        return outPacket;
    }

    public static OutPacket guideForceAtom(GuideForceAtomInfo gfai) {
        OutPacket outPacket = new OutPacket(OutHeader.GUIDE_FORCE_ATOM);

        outPacket.encodeInt(gfai.faKey);
        outPacket.encodeInt(gfai.chrId);
        outPacket.encodeInt(gfai.type);
        outPacket.encodeInt(gfai.interactionObjId);
        switch (GuideForceAtomType.getByVal(gfai.type)) {
            case Rect:
                outPacket.encodeRectShort(gfai.rect);
                break;
            case CountRect:
                outPacket.encodeInt(gfai.count);
                outPacket.encodeByte(gfai.flip);
                outPacket.encodeRectShort(gfai.rect);
                break;
            case Path:
                outPacket.encodeInt(gfai.path1);
                outPacket.encodeInt(gfai.path2);
                break;
            default:
                outPacket.encodeInt(gfai.count);
                outPacket.encodeInt(gfai.mobId);
                break;
        }

        return outPacket;
    }

    public static OutPacket removeForceAtom(RemoveForceAtomType type, int chrId, int faKey) {
        return removeForceAtom(type, chrId, Collections.singletonList(faKey));
    }

    public static OutPacket removeForceAtom(RemoveForceAtomType type, int chrId, List<Integer> faKeys) {
        OutPacket outPacket = new OutPacket(OutHeader.REMOVE_FORCE_ATOM);

        outPacket.encodeInt(type.getVal());
        switch (type) {
            case ByKeyAndChar:
            case ByKeyAndChar2:
                if (faKeys.size() > 0) {
                    outPacket.encodeInt(faKeys.get(0));
                    outPacket.encodeInt(chrId);
                } else {
                    outPacket.encodeInt(0); // unknown, GMS sends 0
                    outPacket.encodeInt(0); // unknown, GMS sends 0
                }
                break;
            case ByKeys:
                outPacket.encodeInt(faKeys.size());
                for (var faKey : faKeys) {
                    outPacket.encodeInt(faKey);
                }
                outPacket.encodeInt(chrId);
                break;
        }

        return outPacket;
    }

    private static final int FINAL_ATTACK_SUCCESS = 1;
    private static final int FINAL_ATTACK_MISSED = 0;
    private static final int NO_FINAL_ATTACK_SKILL = 0;
    private static final int NO_WEAPON_TYPE = 0;
    private static final int NO_MOBS_HIT = 0;

    /** A final attack that went off, or (no final attack skill) the request GMS sends when the roll missed: no weapon, no monsters. */
    public static OutPacket finalAttackRequest(Char chr, int skillID, int finalSkillID, List<Integer> mobsHit) {
        OutPacket outPacket = new OutPacket(OutHeader.FINAL_ATTACK_REQUEST);
        boolean missed = finalSkillID <= NO_FINAL_ATTACK_SKILL;

        outPacket.encodeInt(Util.getCurrentTime());
        outPacket.encodeInt(missed ? FINAL_ATTACK_MISSED : FINAL_ATTACK_SUCCESS);
        outPacket.encodeInt(skillID);
        outPacket.encodeInt(missed ? NO_FINAL_ATTACK_SKILL : finalSkillID);
        if (missed) {
            outPacket.encodeInt(NO_WEAPON_TYPE);
            outPacket.encodeInt(NO_MOBS_HIT);
            return outPacket;
        }

        WeaponType wt = ItemConstants.getWeaponType(chr.getEquippedItemByBodyPart(BodyPart.Weapon).getItemId());
        outPacket.encodeInt(wt == null ? NO_WEAPON_TYPE : wt.getVal());

        outPacket.encodeInt(mobsHit.size()); // Mob Loop
        for (var mob : mobsHit) {
            outPacket.encodeInt(mob);
        }

        return outPacket;
    }

    public static OutPacket setAmmo(int ammo) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_AMMO);

        outPacket.encodeInt(ammo);

        return outPacket;
    }

    public static OutPacket createPsychicArea(int charID, PsychicArea pa) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_PSYCHIC_AREA);

        outPacket.encodeInt(charID);

        outPacket.encodeByte(pa.success);
        outPacket.encodeInt(pa.action);
        outPacket.encodeInt(pa.actionSpeed);
        outPacket.encodeInt(pa.psychicAreaKey);
        outPacket.encodeInt(pa.skillID);
        outPacket.encodeShort(pa.slv);
        outPacket.encodeInt(pa.localPsychicAreaKey);
        outPacket.encodeInt(pa.duration);
        outPacket.encodeByte(pa.isLeft);
        outPacket.encodeShort(pa.skeletonFilePathIdx);
        outPacket.encodeShort(pa.skeletonAniIdx);
        outPacket.encodeShort(pa.skeletonLoop);
        outPacket.encodePositionInt(pa.start);

        return outPacket;
    }

    /** 272 CHARACTER_INFO's Legion int: GMS sends 0 for every character, with a Legion or without */
    static final int INFO_LEGION = 0;

    /** 272 CHARACTER_INFO: the alliance and guild names, the Mu Lung floor, a string, then the Legion int */
    static void encodeInfoNames(OutPacket outPacket, Char chr) {
        var guild = chr.getGuild();
        var alliance = guild == null ? null : guild.getAlliance();
        outPacket.encodeString(alliance != null ? alliance.getName() : "");
        outPacket.encodeString(guild != null ? guild.getName() : "");
        outPacket.encodeInt(0); // Mu Lung floor
        outPacket.encodeString("");
        outPacket.encodeInt(INFO_LEGION);
    }

    /** 272 0x1412c5040: the value width of each bit of the info window's stat override block (bit 7 has none) */
    private static final int[] INFO_STAT_OVERRIDE_WIDTHS = {2, 2, 2, 2, 2, 2, 2, 0, 2, 2, 1, 1, 1, 1, 4, 4, 4, 4};

    /** Every bit of the override block with value 0, as GMS sends it for every character. */
    private static void encodeInfoStatOverride(OutPacket outPacket) {
        outPacket.encodeInt((1 << INFO_STAT_OVERRIDE_WIDTHS.length) - 1);
        for (int width : INFO_STAT_OVERRIDE_WIDTHS) {
            outPacket.encodeArr(new byte[width]);
        }
    }

    /** The six trait levels (Ambition, Insight, Willpower, Diligence, Empathy, Charm) in CharacterStat order. */
    static int[] traitLevels(CharacterStat cs) {
        int[] exps = {cs.getCharismaExp(), cs.getInsightExp(), cs.getWillExp(), cs.getCraftExp(), cs.getSenseExp(),
                cs.getCharmExp()};
        int[] levels = new int[exps.length];
        for (int i = 0; i < exps.length; i++) {
            levels[i] = GameConstants.getTraitLevel(exps[i]);
        }
        return levels;
    }

    /**
     * 272 0x1412ce330 and 0x1412c5040: the stats another player's info window shows, the totals (gear, passives,
     * Legion) as the owner's own window has them, not the AP stats; then the override block. Inferred: buffs count, as
     * in the owner's window (no GMS reply had a STR/DEX/INT/LUK buff on: ComboCounter, MaxLevelBuff, IndieDamR only)
     */
    static void encodeInfoStats(OutPacket outPacket, Char chr) {
        CharacterStat cs = chr.getAvatarData().getCharacterStat();
        outPacket.encodeByte(cs.getGender());
        outPacket.encodeShort(cs.getLevel());
        outPacket.encodeInt(chr.getJob());
        outPacket.encodeInt(chr.getTotalStat(BaseStat.str));
        outPacket.encodeInt(chr.getTotalStat(BaseStat.dex));
        outPacket.encodeInt(chr.getTotalStat(BaseStat.inte));
        outPacket.encodeInt(chr.getTotalStat(BaseStat.luk));
        outPacket.encodeInt(cs.getPop());
        outPacket.encodeInt(chr.getMaxHP());
        outPacket.encodeInt(chr.getMaxMP());
        outPacket.encodeInt(chr.getMaxHP());
        for (int level : traitLevels(cs)) {
            outPacket.encodeInt(level);
        }
        outPacket.encodeInt(0);
        outPacket.encodeInt(0);
        outPacket.encodeLong(Double.doubleToLongBits(1.0));
        outPacket.encodeLong(Double.doubleToLongBits(1.0));
        outPacket.encodeInt(0);

        encodeInfoStatOverride(outPacket);
    }

    /** The info window for another character, in the v265 layout (the reference server's CHARACTER_INFO_REMOTE) */
    public static OutPacket characterInfo(Char chr) {
        OutPacket outPacket = new OutPacket(OutHeader.CHARACTER_INFO);

        // v271 client 0x145b151b0
        outPacket.encodeInt(0); // non-zero: the window shows an error instead
        outPacket.encodeInt(chr.getId());
        CharEncoder.encodeV271Minimal(chr, outPacket);
        outPacket.encodeInt(0); // 0x140793990: keyed records
        outPacket.encodeByte(0); // second keyed list follows when set
        outPacket.encodeInt(0); // 0x14054a300: three counted lists
        outPacket.encodeInt(0); // second list: none
        outPacket.encodeInt(0); // third list: none

        encodeInfoStats(outPacket, chr);
        var tsm = chr.getTemporaryStatManager();
        synchronized (tsm.getStatLock()) {
            net.swordie.ms.client.character.skills.temp.V271LocalStats.encodeSet(outPacket, tsm, tsm.getCurrentStats());
        }

        outPacket.encodeByte(0); // 0: pets follow
        for (Pet pet : chr.getPets()) {
            PetItem pi = pet.getItem();
            outPacket.encodeByte(true); // another pet follows
            outPacket.encodeInt(pet.getIdx());
            outPacket.encodeInt(pi.getBagIndex());
            pi.encode(outPacket);
        }
        outPacket.encodeByte(false); // end of the pets

        outPacket.encodeArr(new byte[23]);
        for (int i = 0; i < 15; i++) {
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }
        for (int i = 0; i < 40; i++) {
            outPacket.encodeByte(-1);
        }

        outPacket.encodeInt(0); // familiars
        outPacket.encodeInt(0); // unknown, GMS sends 0
        encodeInfoNames(outPacket, chr);
        outPacket.encodeLong(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeLong(chr.getShownCombatPower());
        outPacket.encodeInt(0); // unknown, GMS sends 0

        outPacket.encodeInt(chr.getNickItem());
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0

        List<net.swordie.ms.client.character.skills.Skill> guildSkills = new ArrayList<>();
        List<net.swordie.ms.client.character.skills.Skill> unionSkills = new ArrayList<>();
        for (var skill : chr.getSkills()) {
            int id = skill.getSkillId();
            if (id >= SkillConstants.GUILD_SKILL_BASE && id <= 91001050) { // hardcode-ok
                guildSkills.add(skill);
            } else if (id >= 71000000 && id <= 71010000) { // hardcode-ok
                unionSkills.add(skill);
            }
        }
        outPacket.encodeInt(guildSkills.size());
        for (var skill : guildSkills) {
            outPacket.encodeInt(skill.getSkillId());
            outPacket.encodeInt(skill.getCurrentLevel());
        }
        outPacket.encodeInt(unionSkills.size());
        for (var skill : unionSkills) {
            outPacket.encodeInt(skill.getSkillId());
            outPacket.encodeInt(skill.getCurrentLevel());
        }

        outPacket.encodeInt(5);
        for (int i = 0; i < 5; i++) {
            outPacket.encodeInt(-1);
        }
        outPacket.encodeByte(true);
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(false);
        outPacket.encodeString("");
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(0); // GMS sends one byte more than the client reads

        return outPacket;
    }

    /** Arkarium's Screen Crack: type 1 = warning timer, type 2 = crack timer with the warning text. */
    public static OutPacket arkariumScreenCrack(int type, int ms) {
        OutPacket outPacket = new OutPacket(OutHeader.ARKARIUM_SCREEN_CRACK);

        outPacket.encodeInt(type);
        outPacket.encodeInt(ms);

        return outPacket;
    }

    public static OutPacket showItemUpgradeEffect(int charID, boolean success, boolean enchantDlg, int uItemID, int eItemID, boolean boom) {
        OutPacket outPacket = new OutPacket(OutHeader.SHOW_ITEM_UPGRADE_EFFECT);

        outPacket.encodeInt(charID);

        // v265 reads byte success, int, int (the ints are read and dropped)
        outPacket.encodeByte(success && !boom);
        outPacket.encodeInt(uItemID);
        outPacket.encodeInt(eItemID);

        return outPacket;
    }

    public static OutPacket showItemReleaseEffect(int charID, short pos, boolean bonus) {
        OutPacket outPacket = new OutPacket(OutHeader.SHOW_ITEM_RELEASE_EFFECT);

        outPacket.encodeInt(charID);

        outPacket.encodeShort(pos);
        outPacket.encodeByte(bonus);

        return outPacket;
    }

    /** Every EQUIPMENT_ENCHANT starts with its window type. */
    private static OutPacket startEquipmentEnchant(EquipmentEnchantType type) {
        OutPacket outPacket = new OutPacket(OutHeader.EQUIPMENT_ENCHANT);

        outPacket.encodeByte(type.getVal());

        return outPacket;
    }

    public static OutPacket hyperUpgradeDisplay(Equip equip, boolean downgradeable, long meso, long originalMeso,
                                                int[] chances, boolean chanceTime, boolean extraCount, int mode) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.HyperUpgradeDisplay);

        // v271 layout (client 0x1407f1ff0); a running discount event shows the original cost struck out
        boolean discounted = originalMeso > meso;
        outPacket.encodeLong(meso);
        outPacket.encodeLong(originalMeso);
        outPacket.encodeLong(discounted ? originalMeso : 0);
        outPacket.encodeLong(0);
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        outPacket.encodeByte(0);
        // the window shows success x1.05 (out of 10000) and destroy as share x (10000 - that) (client 0x1421f73e0)
        outPacket.encodeInt(chances[0]); // success, out of 1000
        outPacket.encodeInt(chances[1]); // destroyed share of a failure, out of 1000
        outPacket.encodeInt(downgradeable ? 1 : 0);
        outPacket.encodeInt(0); // boosted success, shown over the above when non-zero
        outPacket.encodeInt(0); // boosted destroy share
        outPacket.encodeByte(chanceTime);
        outPacket.encodeInt(equip.getChuc() + 1); // star count after a success
        outPacket.encodeInt(mode); // the client asks again while this differs from its mode
        TreeMap<EnchantStat, Integer> vals = equip.getHyperUpgradeStats();
        int mask = 0;
        for (EnchantStat es : vals.keySet()) {
            mask |= es.getVal();
        }
        outPacket.encodeByte(0); // v271 stat block flag (0x1407f12e0)
        outPacket.encodeInt(mask);
        vals.forEach((es, val) -> outPacket.encodeInt(val));
        if (extraCount) {
            outPacket.encodeInt(0); // read only when the request's last byte was set
        }

        return outPacket;
    }

    public static OutPacket showUpgradeResult(Equip oldEquip, Equip equip, boolean succeed, boolean boom, boolean canDegrade,
                                              boolean destroyPrevented) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ShowHyperUpgradeResult);

        // v265 (client 0x141d8c2b0): no item copies, the window reads the updated equip from the inventory
        outPacket.encodeInt(boom ? 2 : succeed ? 1 : canDegrade ? 0 : 3);
        outPacket.encodeByte(destroyPrevented);
        outPacket.encodeInt(0); // item id shown in auto mode

        return outPacket;
    }

    public static OutPacket showUnknownEnchantFailResult(byte msg) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ShowUnknownFailResult); // no payload

        return outPacket;
    }

    public static OutPacket scrollUpgradeDisplay(boolean feverTime, List<ScrollUpgradeInfo> infos) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ScrollUpgradeDisplay);
        outPacket.encodeByte(feverTime);

        outPacket.encodeByte(infos.size());
        for (int i = 0; i < infos.size(); i++) {
            infos.get(i).encode(outPacket, i);
        }

        return outPacket;
    }

    public static OutPacket showScrollUpgradeResult(boolean feverAfter, int result, String desc, Equip prevEquip,
                                                    Equip newEquip) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ShowScrollUpgradeResult);

        outPacket.encodeByte(feverAfter);
        outPacket.encodeInt(result);
        outPacket.encodeString(desc);
        outPacket.encode(prevEquip);
        outPacket.encode(newEquip);

        return outPacket;
    }

    /**
     * Scroll tab result for an inventory scroll used from the window (client 0x1421fa950 case 101). The client ignores
     * it unless the window's selected scroll sits at scrollPos. Result: 0 fail, 1 success, 2 destroyed.
     */
    public static OutPacket showScrollUseResult(int scrollPos, int scrollId, int result, boolean prot) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ShowScrollUseResult);
        outPacket.encodeInt(scrollPos);
        outPacket.encodeInt(scrollId);
        outPacket.encodeByte(0); // no stat block (0x1407f12e0: byte flag, int mask, an int per mask bit)
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeByte(result);
        outPacket.encodeByte(0); // non-zero keeps the window waiting
        outPacket.encodeByte(prot); // "protected" instead of "fail"

        return outPacket;
    }

    /**
     * Trace Restoration done (272 trace tab 0x1425879f0): plays the effect, then selects the item at the position
     * (negative = equipped); mode is the request's mode byte.
     */
    public static OutPacket showTraceRestorationResult(int pos, byte mode) {
        OutPacket outPacket = startEquipmentEnchant(EquipmentEnchantType.ShowTraceRestorationResult);
        outPacket.encodeInt(pos);
        outPacket.encodeByte(mode);

        return outPacket;
    }

    /** Trace Restoration refused (272 0x1425879f0): the tab resets and shows the unknown-error notice. */
    public static OutPacket showTraceRestorationFail() {
        return startEquipmentEnchant(EquipmentEnchantType.ShowTraceRestorationFail);
    }

    public static OutPacket sitResult(int chrId, int fieldSeatId) {
        OutPacket outPacket = new OutPacket(OutHeader.SIT_RESULT);

        outPacket.encodeInt(chrId);
        outPacket.encodeByte(!(fieldSeatId == -1));
        if (!(fieldSeatId == -1)) {
            outPacket.encodeShort(fieldSeatId);
        }

        return outPacket;
    }


    public static OutPacket questClear(int qrKey) {
        OutPacket outPacket = new OutPacket(OutHeader.QUEST_CLEAR);

        outPacket.encodeInt(qrKey);

        return outPacket;
    }

    public static OutPacket setQuestTime(List<Triple<Integer, FileTime, FileTime>> questTimes) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_QUEST_TIME);

        outPacket.encodeByte(questTimes.size());
        for (Triple<Integer, FileTime, FileTime> times : questTimes) {
            outPacket.encodeInt(times.getLeft());
            outPacket.encodeFT(times.getMiddle());
            outPacket.encodeFT(times.getRight());
        }

        return outPacket;
    }

    public static OutPacket addWreckage(Wreckage wreckage, int wreckageCount) {
        OutPacket outPacket = new OutPacket(OutHeader.ADD_WRECKAGE);

        outPacket.encodeInt(wreckage.getOwnerId());  // owner Id
        outPacket.encodePositionInt(wreckage.getPosition());
        outPacket.encodeInt(0);
        outPacket.encodeInt(wreckage.getDuration());
        outPacket.encodeInt(wreckage.getObjectId());  //evanWreckage.nIDx
        outPacket.encodeInt(wreckage.getSkillId());  //nSkillID
        outPacket.encodeInt(wreckage.getType());  //nType

        outPacket.encodeInt(wreckageCount);  //Number on Skill Icon, # of Wreckages on map

        return outPacket;
    }

    public static OutPacket delWreckage(Char chr, List<Wreckage> wreckageList) {
        OutPacket outPacket = new OutPacket(OutHeader.DEL_WRECKAGE);

        outPacket.encodeInt(chr.getId()); // Owner Id
        outPacket.encodeInt(wreckageList.size()); //Count
        outPacket.encodeByte(false);
        outPacket.encodeByte(false);
        for (Wreckage wreckage : wreckageList) {
            outPacket.encodeInt(wreckage.getObjectId()); // Wreckage Id
        }

        return outPacket;
    }

    public static OutPacket whisper(WhisperType type, Char chr, String msg, boolean foundDest, Item item, String itemName) {
        OutPacket outPacket = new OutPacket(OutHeader.WHISPER);

        outPacket.encodeByte(type.getVal());
        switch (type) {
            case Find:
            case Find_2:
                outPacket.encodeString("");
                outPacket.encodeByte(false);
                outPacket.encodeInt(0); // unknown, GMS sends 0
                break;

            case SaveName:
            case SaveName_2:
                outPacket.encodeByte(0); // v265: flag byte before the name
                outPacket.encodeString(msg);
                outPacket.encodeByte(foundDest);
                break;

            case In:
                outPacket.encodeInt(0); // v265
                outPacket.encodeString(chr.getName());
                outPacket.encodeInt(chr.getId());
                outPacket.encodeByte(chr.getChannel() - 1); // channel
                outPacket.encodeByte(chr.getUser().getAccountType().isGmOrAdmin() && item == null); // gm
                outPacket.encodeInt(chr.getAccount().getWorldId()); // v265
                outPacket.encodeString(msg);

                chr.encodeChatInfo(outPacket, msg);

                ChatModule.encodeLinkedMessage(outPacket, item, ChatModule.LinkedMessageType.Item);
                outPacket.encodeByte(0); // v265
                break;

            case Unk19:
                outPacket.encodeString(chr.getName());
                outPacket.encodeInt(chr.getId());
                outPacket.encodeByte(chr.getChannel() - 1); // channel
                outPacket.encodeString(msg);

                chr.encodeChatInfo(outPacket, msg);

                ChatModule.encodeLinkedMessage(outPacket, item, ChatModule.LinkedMessageType.Item);
                break;

            case Unk34:
                outPacket.encodeString("");
                outPacket.encodeByte(false);
                break;

            case Unk146:
                outPacket.encodeString("");
                outPacket.encodeByte(false);
                outPacket.encodeString("");
                break;
        }

        return outPacket;
    }

    public static OutPacket teleport(Position pos, Char chr) {
        return teleport(pos, chr, null);
    }

    private static final int TELEPORT_CALLING_TYPE = 6;
    private static final int SCENE_TELEPORT_CALLING_TYPE = 3;
    private static final int SEAT_TELEPORT_CALLING_TYPE = 5;

    public static OutPacket teleport(Position position, Char chr, Portal portal) {
        return teleport(position, chr.getId(), portal, false);
    }

    public static OutPacket sceneTeleport(int charId, Position position) {
        return teleport(position, charId, null, true);
    }

    private static OutPacket teleport(Position position, int charId, Portal portal, boolean scene) {
        return teleport(position, charId, portal, !scene, scene ? SCENE_TELEPORT_CALLING_TYPE : TELEPORT_CALLING_TYPE);
    }

    /** A Home chair: GMS 272.3 moves the character onto the seat with calling type 5 before it sits. */
    public static OutPacket seatTeleport(int charId, Position position) {
        return teleport(position, charId, null, true, SEAT_TELEPORT_CALLING_TYPE);
    }

    private static OutPacket teleport(Position position, int charId, Portal portal, boolean exclRequest, int callingType) {
        OutPacket outPacket = new OutPacket(OutHeader.TELEPORT);
        if (portal == null) {
            outPacket.encodeByte(exclRequest);
            outPacket.encodeByte(callingType);
            outPacket.encodeInt(charId);
            outPacket.encodePosition(position);
            // v271: byte (set: hold the position while the user is busy) and an int passed to the move
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
        } else {
            outPacket.encodeByte(false); // exclRequest
            outPacket.encodeByte(0); // portal form: 4 portal, 1 (same in v271)
            outPacket.encodeInt(portal.getId());
            outPacket.encodeByte(false);
        }

        return outPacket;
    }

    public static OutPacket fieldEffect(FieldEffect fieldEffect) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_EFFECT);

        fieldEffect.encode(outPacket);

        return outPacket;
    }

    public static OutPacket removeBlowWeather() {
        return blowWeather(0, null);
    }

    public static OutPacket blowWeather(int itemID, String message) {
        return blowWeather(itemID, message, 5);
    }

    public static OutPacket blowWeather(int itemID, String message, int durationSec) {
        return blowWeather(itemID, message, durationSec, false);
    }

    public static OutPacket blowWeather(int itemID, String message, int durationSec, boolean trailingFlag) {
        OutPacket outPacket = new OutPacket(OutHeader.BLOW_WEATHER);

        outPacket.encodeInt(itemID);
        if (itemID > 0) {
            outPacket.encodeString(message);
            outPacket.encodeInt(durationSec);

            var encodePackedAL = false;
            outPacket.encodeByte(encodePackedAL);
            if (encodePackedAL) {
                // encode packed avatar look (480 bytes)
            }
        }
        outPacket.encodeByte(trailingFlag); // v271: GMS sets it for some items; 1 drops the message in stage types 4/5
        return outPacket;
    }

    public static OutPacket trunkDlg(TrunkDlg trunkDlg) {
        OutPacket outPacket = new OutPacket(OutHeader.TRUNK_DLG);

        trunkDlg.encode(outPacket);

        return outPacket;
    }

    public static final int TRANSFER_IGNORED_CHANNEL = 1;
    public static final int TRANSFER_IGNORED_CASH_SHOP = 2;

    /** Clears the client's pending channel / cash shop move and shows its notice (TRANSFER_IGNORED_*). */
    public static OutPacket transferChannelReqIgnored(int reason) {
        OutPacket outPacket = new OutPacket(OutHeader.TRANSFER_CHANNEL_REQ_IGNORED);

        outPacket.encodeByte(reason);

        return outPacket;
    }

    public static OutPacket openUIWithOption(int uiID, int option, int[] extraOptions) {
        OutPacket outPacket = new OutPacket(OutHeader.OPEN_UI_WITH_OPTION);

        outPacket.encodeInt(uiID);
        outPacket.encodeInt(option);
        outPacket.encodeInt(extraOptions.length);
        for (int extra : extraOptions) {
            outPacket.encodeInt(extra);
        }

        return outPacket;
    }

    public static OutPacket openUI(UIType uiType) {
        return openUI(uiType.getVal());
    }

    public static OutPacket openUI(int uiID) {
        OutPacket outpacket = new OutPacket(OutHeader.OPEN_UI);

        outpacket.encodeInt(uiID);

        return outpacket;
    }

    public static OutPacket closeUI(UIType uiType) {
        return closeUI(uiType.getVal());
    }

    /** Moves the open window uiId to x, y (1366x768 layout); GMS sends it right after its OPEN_UI. */
    public static OutPacket uiWindowPosition(int uiId, int x, int y) {
        OutPacket outPacket = new OutPacket(OutHeader.UI_WINDOW_POSITION);
        outPacket.encodeInt(uiId);
        outPacket.encodeInt(x);
        outPacket.encodeInt(y);
        return outPacket;
    }

    public static OutPacket eliteBossBgm(String bgm) {
        OutPacket outPacket = new OutPacket(OutHeader.ELITE_BOSS_BGM);
        outPacket.encodeString(bgm);
        return outPacket;
    }

    public static OutPacket eliteBossBgmEnd() {
        return new OutPacket(OutHeader.ELITE_BOSS_BGM_END);
    }

    public static OutPacket closeUI(int uiID) {
        OutPacket outpacket = new OutPacket(OutHeader.CLOSE_UI);
        outpacket.encodeInt(uiID);
        return outpacket;
    }

    public static OutPacket socketCreateResult(boolean success) {
        OutPacket outPacket = new OutPacket(OutHeader.SOCKET_CREATE_RESULT);

        outPacket.encodeByte(success ? 2 : 3);

        return outPacket;
    }

    public static OutPacket changeMobZone(int mobID, int zoneId) {
        OutPacket outPacket = new OutPacket(OutHeader.CHANGE_MOB_ZONE);

        outPacket.encodeInt(mobID);
        outPacket.encodeInt(zoneId);

        return outPacket;
    }

    public static OutPacket createObstacle(ObstacleAtomCreateType oact, ObstacleInRowInfo oiri, ObstacleRadianInfo ori,
                                           Set<ObstacleAtomInfo> atomInfos) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_OBSTACLE);

        outPacket.encodeInt(0); // ? gets used in 1 function, which forwards it to another, which does nothing with it
        outPacket.encodeInt(atomInfos.size());
        outPacket.encodeByte(oact.getVal());
        if (oact == ObstacleAtomCreateType.IN_ROW) {
            oiri.encode(outPacket);
        } else if (oact == ObstacleAtomCreateType.RADIAL) {
            ori.encode(outPacket);
        }
        for (ObstacleAtomInfo atomInfo : atomInfos) {
            outPacket.encodeByte(true); // false -> no encode
            atomInfo.encode(outPacket);
            if (oact == ObstacleAtomCreateType.DIAGONAL) {
                atomInfo.getObstacleDiagonalInfo().encode(outPacket);
            }
        }

        return outPacket;
    }

    public static OutPacket enableDebuffObj(List<DebuffObject> debuffObjects){
        OutPacket outPacket = new OutPacket(OutHeader.DEBUFF_OBJ_ON);
        for(DebuffObject debuffObject : debuffObjects) {
            outPacket.encodeByte(debuffObject.isEnabled());
            outPacket.encodeInt(debuffObject.getId());//id, gets returned in the return packet
            outPacket.encodeInt(debuffObject.getDebuffObjectType().getVal()); //Type
            outPacket.encodeString(debuffObject.getName());
            outPacket.encodeString(debuffObject.getEffectPath()); //Effect.wz/DebuffObjEff/ string
            outPacket.encodeByte(0);//?
        }
        outPacket.encodeByte(0);//?
        return outPacket;
    }
    
    public static OutPacket setChaseEffect(Char chr, int mobObjectID, boolean enabled){
        OutPacket outPacket = new OutPacket(OutHeader.CHASE_EFFECT_SET);
        outPacket.encodeInt(chr.getId());
        outPacket.encodeShort(enabled == true ? 1 : 0);
        outPacket.encodeInt(mobObjectID);
        return outPacket;
    }

    public static OutPacket openDimensionalMirror() {
        OutPacket outPacket = new OutPacket(OutHeader.DIMENSIONAL_MIRROR);
        // v265 entry (client 0x1411e7320): name, description, int level, int card slot (0-2; any other slot is not
        // drawn), int required quest, int id, int n, n reward items (272 0x1413a99b0 reads the same). Level and quest
        // lock the card. The window draws at most 5 reward icons per card. Slot 0 is the locked Battleground card.
        var slots = DimensionalMirrorType.SLOTS;
        outPacket.encodeInt(slots.length);
        for (int slot = 0; slot < slots.length; slot++) {
            DimensionalMirrorType dmt = slots[slot];
            boolean open = dmt.isAvailable();
            outPacket.encodeString(dmt.getName());
            outPacket.encodeString(dmt.getDesc());
            outPacket.encodeInt(dmt.getReqLv());
            outPacket.encodeInt(slot);
            outPacket.encodeInt(open ? dmt.getQuestID() : 0);
            outPacket.encodeInt(open ? dmt.getID() : 0);
            var items = open ? dmt.getItems().subList(0, Math.min(5, dmt.getItems().size())) : java.util.List.<Integer>of();
            outPacket.encodeInt(items.size());
            for (int item : items) {
                outPacket.encodeInt(item);
            }
        }
        return outPacket;
    }

    public static OutPacket runeStoneAppear(RuneStone runeStone) { //Spawn in RuneStone
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_APPEAR);

        outPacket.encodeInt(0); // object id ??
        outPacket.encodeInt(runeStone.getEventType().ordinal());
        outPacket.encodeInt(RUNE_STONE_REGISTER_VERSION); // != 2 = crash
        outPacket.encodeInt(runeStone.getRuneType().getVal()); // Rune Type

        outPacket.encodePositionInt(runeStone.getPosition()); // Position
        outPacket.encodeByte(runeStone.isFlip()); // flip

        return outPacket;
    }

    public static OutPacket runeStoneRegisterAll(RuneStone runeStone) {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_CLEAR_AND_ALL_REGISTER);

        outPacket.encodeInt(runeStone == null ? 0 : 1);
        outPacket.encodeInt(runeStone == null ? 0 : runeStone.getEventType().ordinal());
        outPacket.encodeInt(RUNE_STONE_REGISTER_VERSION);
        if (runeStone != null) {
            outPacket.encodeInt(runeStone.getRuneType().getVal());
            outPacket.encodePositionInt(runeStone.getPosition());
            outPacket.encodeByte(runeStone.isFlip());
        }

        return outPacket;
    }

    public static OutPacket completeRune(Char chr) { //RuneStone Disappears
        OutPacket outPacket = new OutPacket(OutHeader.COMPLETE_RUNE);

        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(chr.getId());

        return outPacket;
    }

    /** Every RUNE_STONE_USE_ACK starts with its type. */
    private static OutPacket startRuneStoneUseAck(RuneStoneAckType type) {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_USE_ACK);

        outPacket.encodeInt(type.getVal());

        return outPacket;
    }

    public static OutPacket runeStoneUseAck(int mapId, RuneStoneAckType type) {
        return runeStoneUseAck(mapId, type, 0, null, 0);
    }

    public static OutPacket runeStoneUseAck(int mapId, RuneStoneAckType type, int runestoneId, int[] arrows, int remainingTime) {
        OutPacket outPacket = startRuneStoneUseAck(type);

        switch (type) {
            case CantUseAnotherRuneYet:
            case CantUseAnotherRuneYet2:
                outPacket.encodeInt(remainingTime); // RemainingTime MS
                break;
        }

        outPacket.encodeLong(0); // unknown, GMS sends 0

        return outPacket;
    }

    /** Type 9: starts the arrow mini-game. The client judges the arrows and answers with RUNE_STONE_END_NOTICE. */
    public static OutPacket runeStoneShowArrows(RuneStoneArrows arrows) {
        OutPacket outPacket = startRuneStoneUseAck(RuneStoneAckType.SecureShowArrows);

        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeByte(true); // GMS sends 1; with 0 the client takes another mini-game path
        outPacket.encodeByte(false); // unknown, GMS sends 0
        outPacket.encodeArr(arrows.getBlock()); // key, length, encrypted body

        return outPacket;
    }


    /**
     * Ends the rune-liberating action the client holds after a rune. Its handler reads nothing: it clears the user's
     * rune stone action and puts the character back in its normal stance. After a Rune of Might (whose effect, the
     * Giants' Potion, isn't a buff) the client keeps that action, and with it everything else locked, until this arrives.
     */
    public static OutPacket resetRuneStoneAction() {
        return new OutPacket(OutHeader.RESET_RUNE_STONE_ACTION);
    }

    public static OutPacket runeStoneDisappear(int charID) {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_DISAPPEAR);

        outPacket.encodeInt(0);
        outPacket.encodeInt(charID);
        outPacket.encodeInt(RUNE_DISAPPEAR_DELAY);
        outPacket.encodeByte(false);
        outPacket.encodeByte(false);

        return outPacket;
    }

    public static OutPacket runeActSuccess() {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_ACT_SUCCESS);

        outPacket.encodeInt(RUNE_ACT_SUCCESS_VALUE);

        return outPacket;
    }

    public static OutPacket runeStoneUseEnd(boolean releaseLock) {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_USE_END);

        outPacket.encodeByte(RUNE_STONE_USE_END_VALUE);
        outPacket.encodeByte(releaseLock);

        return outPacket;
    }

    public static OutPacket runeStoneSkillAck(RuneType runeType) {
        OutPacket outPacket = new OutPacket(OutHeader.RUNE_STONE_SKILL_ACK);
        // 272.3 0x1459e0920 reads one int: 0 plays the Destruction effect, 2 shows the giant potion text
        outPacket.encodeInt(runeType.getVal());

        return outPacket;
    }

    /**
     * Creates a Clock on a Field.
     *
     * @param clockPacket the clock to display
     * @return packet for the client
     */
    public static OutPacket clock(ClockPacket clockPacket) {
        OutPacket outPacket = new OutPacket(OutHeader.CLOCK);

        clockPacket.encode(outPacket);

        return outPacket;
    }

    public static OutPacket fieldLight(FieldLight light) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_LIGHT);
        light.encode(outPacket);
        return outPacket;
    }

    /** The reward burst (Effect/BasicEff.img/RewardEffect/ScreenEff) where a monster of this template left a rare item. */
    public static OutPacket mobRewardEffect(int mobTemplateId, Position at) {
        OutPacket outPacket = new OutPacket(OutHeader.MOB_REWARD_EFFECT);
        outPacket.encodeInt(mobTemplateId);
        outPacket.encodeByte(true);
        outPacket.encodeInt(at.getX());
        outPacket.encodeInt(at.getY());
        return outPacket;
    }

    /**
     * Creates a packet for changing the elite state of a field.
     *
     * @param eliteState             The new elite state
     * @param notShowPopup           whether or not the popup should show up (warning message for boss spawn, countdown for bonus)
     * @param bgm                    The new bgm if the state is ELITE_BOSS
     * @param propSpecialEliteEffect special elite effect
     * @param backUOL                back uol
     * @return packet for the client
     */
    public static OutPacket eliteState(EliteState eliteState, boolean notShowPopup, String bgm, String propSpecialEliteEffect,
                                       String backUOL, boolean notHappyTime) {

        OutPacket outPacket = new OutPacket(OutHeader.ELITE_STATE);

        outPacket.encodeInt(eliteState.getVal()); // elite state
        outPacket.encodeInt(notShowPopup ? 1 : 0); // ?
        // client 0x1434b4430: state 2 reads three strings, state 5 a byte and four strings, the others nothing
        if (eliteState == EliteState.EliteBoss) {
            outPacket.encodeString(bgm);
            outPacket.encodeString("");
            outPacket.encodeString("");
        } else if (eliteState == EliteState.EliteBoss2) {
            outPacket.encodeByte(true);
            outPacket.encodeString(bgm == null ? "" : bgm);
            outPacket.encodeString("");
            outPacket.encodeString("");
            outPacket.encodeString("");
        }

        return outPacket;
    }

    public static OutPacket setQuickMoveInfo(boolean enable, List<QuickMoveInfo> quickMoveInfos) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_QUICK_MOVE_INFO);

        outPacket.encodeShort(enable ? 1 : 0);
        outPacket.encodeByte(quickMoveInfos.size());
        quickMoveInfos.forEach(qmi -> qmi.encode(outPacket));

        return outPacket;
    }

    public static OutPacket eventSwitchOff(int eventId) {
        var outPacket = new OutPacket(OutHeader.EVENT_SWITCH_STATE);

        outPacket.encodeInt(eventId);
        outPacket.encodeByte(false);

        return outPacket;
    }

    public static OutPacket unk915Off() {
        var outPacket = new OutPacket(OutHeader.UNK_915);

        outPacket.encodeByte(false);
        outPacket.encodeInt(0);

        return outPacket;
    }

    /** UNK_FLAG_2748 off: GMS sends 0 at every field entry (the client then clears its global 0x1494b7a78). */
    /** 272 0x1444fa260: 1 closes the Maple Relay windows and blocks their key in this field, 0 releases it. */
    public static OutPacket mapleRelayBlockField(boolean blocked) {
        var outPacket = new OutPacket(OutHeader.MAPLE_RELAY_BLOCK_FIELD);
        outPacket.encodeByte(blocked);
        return outPacket;
    }

    public static OutPacket fieldFlag2748Off() {
        var outPacket = new OutPacket(OutHeader.UNK_FLAG_2748);

        outPacket.encodeByte(false);

        return outPacket;
    }

    /** UNK_FIELD_INT_2723 with no records, as GMS sends it at every field entry. */
    public static OutPacket fieldRecords2723None() {
        var outPacket = new OutPacket(OutHeader.UNK_FIELD_INT_2723);

        outPacket.encodeInt(0);

        return outPacket;
    }

    /** The field's tag values (272 0x1438f7410: 4 n, n x (S tag, 4 value)), the answer to the client's field-loaded notice. */
    public static OutPacket fieldTagIntInit(Map<String, Integer> tags) {
        var outPacket = new OutPacket(OutHeader.FIELD_TAG_INT_INIT);

        outPacket.encodeInt(tags.size());
        tags.forEach((tag, value) -> {
            outPacket.encodeString(tag);
            outPacket.encodeInt(value);
        });

        return outPacket;
    }

    /** GMS v272 always sends 0. */
    private static final int LOCAL_INT_1486_VALUE = 0;

    /** GMS sends it right before the SET_FIELD of every field change. */
    public static OutPacket unkLocalInt1486() {
        var outPacket = new OutPacket(OutHeader.UNK_LOCAL_INT_1486);

        outPacket.encodeInt(LOCAL_INT_1486_VALUE);

        return outPacket;
    }

    public static OutPacket unk916(int... values) {
        var outPacket = new OutPacket(OutHeader.UNK_916);

        outPacket.encodeInt(values.length);
        for (int value : values) {
            outPacket.encodeInt(value);
        }

        return outPacket;
    }

    /** A toggle skill on the temporary bar shown as on or off (Kai's Chrono Rend while it runs). */
    public static OutPacket temporarySkillActive(int skillId, boolean on) {
        var outPacket = new OutPacket(OutHeader.TEMPORARY_SKILL_ACTIVE);

        outPacket.encodeInt(skillId);
        outPacket.encodeByte(on);

        return outPacket;
    }

    /** A temporary-bar skill's cooltime; byCast is 1 when the player's cast started it, 0 when the fight set it. */
    public static OutPacket bossFieldSkillCooltime(int skillId, int cooltimeMs, boolean byCast) {
        var outPacket = new OutPacket(OutHeader.BOSS_FIELD_SKILL_COOLTIME);

        outPacket.encodeInt(skillId);
        outPacket.encodeInt(cooltimeMs);
        outPacket.encodeInt(0);
        outPacket.encodeByte(byCast);

        return outPacket;
    }

    /** An event skill's effect (Shadow Supplies' gauge-full start); the client answers when it ends. */
    public static OutPacket eventSkillEffect(int skillId, int durationMs, String effect, String name) {
        var outPacket = new OutPacket(OutHeader.EVENT_SKILL_EFFECT);

        outPacket.encodeInt(skillId);
        outPacket.encodeInt(durationMs);
        outPacket.encodeString(effect);
        outPacket.encodeString(name);
        outPacket.encodeByte(0);

        return outPacket;
    }

    /** An event skill's timed cast. */
    public static OutPacket eventSkillStart(int skillId, int durationMs) {
        var outPacket = new OutPacket(OutHeader.EVENT_SKILL_START);

        outPacket.encodeInt(durationMs);
        outPacket.encodeInt(skillId);
        outPacket.encodeByte(0);

        return outPacket;
    }

    public static OutPacket eventSkillEnd(int skillId) {
        var outPacket = new OutPacket(OutHeader.EVENT_SKILL_END);

        outPacket.encodeInt(skillId);
        outPacket.encodeByte(0);

        return outPacket;
    }

    public static OutPacket zodiacEventOff(int eventId) {
        var outPacket = new OutPacket(OutHeader.ZODIAC_EVENT_STATE);

        outPacket.encodeInt(eventId);
        outPacket.encodeByte(false);

        return outPacket;
    }

    /** GMS v272 answers every Quick Move request with this one byte; the client uses the list it already holds. */
    public static OutPacket userOpenQuickMove() {
        OutPacket outPacket = new OutPacket(OutHeader.USER_OPEN_QUICK_MOVE);
        outPacket.encodeByte(false);
        return outPacket;
    }

    private static final int NO_SENDER = -1;

    public static OutPacket groupMessage(GroupMessageType gmt, Char from, String msg) {

        OutPacket outPacket = new OutPacket(OutHeader.GROUP_MESSAGE.getValue());

        outPacket.encodeByte(gmt.ordinal());

        outPacket.encodeInt(from.getUserId());
        outPacket.encodeInt(from.getId());
        outPacket.encodeString(from.getName());
        outPacket.encodeString(msg);
        outPacket.encodeInt(NO_SENDER); // int before the sender info
        from.encodeChatInfo(outPacket, msg);
        ChatModule.encodeLinkedMessage(outPacket, null, ChatModule.LinkedMessageType.Nothing);
        outPacket.encodeByte(0); // int list count

        return outPacket;
    }

    public static OutPacket itemLinkedGroupMessage(GroupMessageType gmt, Char from, String msg, Item item, String itemName) {
        OutPacket outPacket = new OutPacket(OutHeader.GROUP_MESSAGE.getValue());

        outPacket.encodeByte(gmt.ordinal());

        outPacket.encodeInt(from.getUserId());
        outPacket.encodeInt(from.getId());
        outPacket.encodeString(from.getName());
        outPacket.encodeString(msg);
        outPacket.encodeInt(NO_SENDER);
        from.encodeChatInfo(outPacket, msg);
        ChatModule.encodeLinkedMessage(outPacket, item, ChatModule.LinkedMessageType.Item);
        outPacket.encodeByte(0); // int list count

        return outPacket;
    }

    public static OutPacket createMirrorImage(Position position, int alpha, int red, int green, int blue, boolean left) {
        OutPacket outPacket = new OutPacket(OutHeader.CREATE_MIRROR_IMAGE);

        outPacket.encodePositionInt(position);
        outPacket.encodeInt(alpha); // nAlpha   out of 1,000 (?)
        outPacket.encodeInt(red); // R  out of 100,000 (?)

        outPacket.encodeInt(green); // G  out of 100,000 (?)
        outPacket.encodeInt(blue); // B  out of 100,000 (?)
        outPacket.encodeInt(left ? 1 : 0); // bLeft

        return outPacket;
    }

    public static OutPacket setOneTimeAction(int charID, int action, int duration) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_ONE_TIME_ACTION);

        outPacket.encodeInt(charID);
        outPacket.encodeInt(action);
        outPacket.encodeInt(duration);

        return outPacket;
    }

    public static OutPacket makingSkillResult(int charID,
                                              int recipeCode,
                                              MakingSkillType result,
                                              MakingSkillType subResult,
                                              List<MakingSkillItem> makingSkillItems,
                                              MakingSkillRecipe.TargetElem target,
                                              int incSkillProficiency
    ) {
        OutPacket outPacket = new OutPacket(OutHeader.MAKING_SKILL_RESULT);

        outPacket.encodeInt(charID);

        outPacket.encodeInt(result.getVal());

        if (result == MakingSkillType.Extraction) {
            outPacket.encodeInt(recipeCode);
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeByte(subResult.isSuccess());
            // the count is read either way; the four ints per item only on success
            outPacket.encodeInt(subResult.isSuccess() ? makingSkillItems.size() : 0);
            if (subResult.isSuccess()) {
                for (var msi : makingSkillItems) {
                    outPacket.encodeInt(msi.getItemId());
                    outPacket.encodeInt(msi.getIdk1());
                    outPacket.encodeInt(msi.getIdk2());
                    outPacket.encodeInt(msi.getIdk3());
                    outPacket.encodeInt(msi.getItemPos());
                }
            }
            outPacket.encodeInt(incSkillProficiency);
        } else {
            // success
            outPacket.encodeInt(recipeCode);
            outPacket.encodeInt(subResult.getVal()); // ?

            outPacket.encodeByte(subResult.isSuccess());
            if (subResult.isSuccess()) {
                outPacket.encodeInt(target.getItemID());
                outPacket.encodeInt(target.getCount());
            }
            outPacket.encodeInt(incSkillProficiency);
        }

        return outPacket;
    }

    public static OutPacket gatherResult(Char chr, boolean succeed) {
        OutPacket outPacket = new OutPacket(OutHeader.GATHER_RESULT);

        outPacket.encodeInt(chr.getId());
        outPacket.encodeByte(succeed);

        return outPacket;
    }

    public static OutPacket uiStatusBarSkill(UiStatusBarType type, int skillId) {
        OutPacket outPacket = new OutPacket(OutHeader.UI_STATUS_BAR_PACKET);
        outPacket.encodeInt(type.getVal());
        outPacket.encodeInt(skillId);
        return outPacket;
    }

    public static OutPacket registerExtraSkill(Char chr, int mainSkillId, List<Integer> extraSkillIds) {
        return registerExtraSkill(chr.getPosition(), mainSkillId, extraSkillIds, chr.isLeft());
    }

    public static OutPacket registerExtraSkill(Position position, int mainSkillId, List<Integer> extraSkillIds, boolean isLeft) {
        List<ExtraSkillInfo> extraSkillInfoList = extraSkillIds.stream().map(i -> new ExtraSkillInfo(i, position, isLeft, 0, 1)).collect(Collectors.toList());
        return registerExtraSkill(mainSkillId, extraSkillInfoList);
    }

    public static OutPacket registerExtraSkill(int mainSkillId, ExtraSkillInfo extraSkillInfo) {
        return registerExtraSkill(mainSkillId, Collections.singletonList(extraSkillInfo));
    }

    private static final int NO_ENTRIES = 0;

    public static OutPacket registerExtraSkill(int mainSkillId, List<ExtraSkillInfo> extraSkillInfoList) {
        OutPacket outPacket = new OutPacket(OutHeader.REGISTER_EXTRA_SKILL);

        var left = -1;
        var right = 1;

        if (mainSkillId == Phantom.PHANTOMS_MARK || mainSkillId == Lara.LANDS_CONNECTION
                || Ren.isSpiritStrike(mainSkillId) || Mercedes.isSylvidiaStrike(mainSkillId)
                || mainSkillId == HologramSkills.ACTIVATION_SKILL) {
            left = 1;
            right = 0;
        }

        outPacket.encodeInt(mainSkillId);
        outPacket.encodeShort(extraSkillInfoList.size());
        for (var extraSkill : extraSkillInfoList) {
            outPacket.encodeInt(extraSkill.wave); // GMS: 0, or 1, 2 for later waves of one skill
            outPacket.encodeInt(extraSkill.extraSkillId);
            outPacket.encodePositionInt(extraSkill.position);
            outPacket.encodeShort(mainSkillId == Kinesis.ULTIMATE_PRESSURE || mainSkillId == Kinesis.HEXA_ULTIMATE_PRESSURE
                    || mainSkillId == Ren.RAINING_BLOSSOMS || mainSkillId == Ren.HEXA_RAINING_BLOSSOMS || extraSkill.facingless ? 0 : extraSkill.left ? left : right); // GMS: no facing for Pressure and Raining Blossoms
            outPacket.encodeInt(extraSkill.delay); // ms
            outPacket.encodeInt(extraSkill.unk);
            outPacket.encodeInt(extraSkill.dataIndex);
            outPacket.encodeInt(0); // mob object ids
            outPacket.encodeInt(extraSkill.targetMobIds.size());
            for (int mobId : extraSkill.targetMobIds) {
                outPacket.encodeInt(mobId);
            }
            outPacket.encodeInt(NO_ENTRIES);
            outPacket.encodeInt(0); // v265: target object id
            outPacket.encodeInt(extraSkill.sequence);
            outPacket.encodeInt(extraSkill.summonObjectId);
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }

        return outPacket;
    }

    public static OutPacket footholdAppear(AppearingFoothold afh) {
        return footholdAppear(afh.getFootholdName(), !afh.isHide(), afh.getPosition());
    }

    public static OutPacket footholdAppear(String footholdName, boolean show, Position position) {
        OutPacket outPacket = new OutPacket(OutHeader.FOOT_HOLD_APPEAR);

        int loopSize = 1;
        outPacket.encodeInt(loopSize);
        for (int i = 0; i < loopSize; i++) {
            outPacket.encodeString(footholdName);
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeInt(show ? 1 : 0);
            outPacket.encodePositionInt(position);
        }

        return outPacket;
    }

    /** The state of each named dynamic object (GMS sends the map's list, by name, when a player enters). */
    public static OutPacket footholdAppear(List<MapDynamicObjects.DynamicObject> objects) {
        OutPacket outPacket = new OutPacket(OutHeader.FOOT_HOLD_APPEAR);
        outPacket.encodeInt(objects.size());
        for (MapDynamicObjects.DynamicObject o : objects) {
            outPacket.encodeString(o.name());
            outPacket.encodeByte(false);
            outPacket.encodeInt(o.start());
            outPacket.encodeInt(o.x());
            outPacket.encodeInt(o.y());
        }
        return outPacket;
    }

    /** The state setter's (0x1434d5ec0) fourth argument; FOOT_HOLD_APPEAR passes 0 there itself. */
    private static final int DYNAMIC_OBJ_STATE_ARG = 0;

    /** A named dynamic object's new state; the client skips it when its stamp is older than the object's last one. */
    public static OutPacket dynamicObjVisible(String name, int state, int stamp) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_DYNAMIC_OBJ_VISIBLE);
        outPacket.encodeString(name);
        outPacket.encodeInt(state);
        outPacket.encodeInt(DYNAMIC_OBJ_STATE_ARG);
        outPacket.encodeByte(true);
        outPacket.encodeInt(stamp);
        return outPacket;
    }

    public static OutPacket playSound(String dir) {
        OutPacket outPacket = new OutPacket(OutHeader.PLAY_SOUND);

        outPacket.encodeString(dir);

        return outPacket;
    }

    /** A sound for this player only (Sound.wz path). */
    public static OutPacket playEventSound(String path) {
        OutPacket outPacket = new OutPacket(OutHeader.PLAY_EVENT_SOUND);

        outPacket.encodeString(path);

        return outPacket;
    }

    public static OutPacket updateTemporarySkillBar(int skillID) {
        return skillID == 0 ? setTemporarySkillSet(0) : setTemporarySkillSet(13, skillID);
    }

    /**
     * Temporary skill bar (v271 CTemporarySkillMan 0x144218950, v265 0x143bf7010): int set index, 0 clears the bar.
     * Otherwise int, byte, int, int, int n, n skill records (v271 0x1411db340), then int, string, int.
     */
    public static OutPacket setTemporarySkillSet(int index, int... skillIDs) {
        return setTemporarySkillSet(index, 0, false, skillIDs);
    }

    /**
     * cooldown: the record's sixth int (GMS: 10000 Bifrost, 6000 Enduring Will, 30000 in sets 50/114/115);
     * keyFlag: the byte after the ints (GMS sets it in sets 114/115).
     */
    private static final int TEMPORARY_SKILL_LEVEL = 1;

    public static OutPacket setTemporarySkillSet(int index, int cooldown, boolean keyFlag, int... skillIDs) {
        OutPacket outPacket = new OutPacket(OutHeader.UPDATE_TEMPORARY_SKILL_BAR);

        outPacket.encodeInt(index);
        if (index != 0) {
            outPacket.encodeInt(index);
            outPacket.encodeByte(false); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeInt(0); // unknown, GMS sends 0
            outPacket.encodeInt(skillIDs.length);
            for (int skillID : skillIDs) {
                outPacket.encodeByte(0); // type
                outPacket.encodeInt(skillID);
                outPacket.encodeByte(TEMPORARY_SKILL_LEVEL);
                outPacket.encodeInt(0); // continuous time
                outPacket.encodeInt(0); // continuation skill
                outPacket.encodeInt(0); // link skill
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(cooldown);
                outPacket.encodeByte(keyFlag); // process key at disable
                outPacket.encodeByte(0); // 0 on GMS
                outPacket.encodeByte(0); // v271
                outPacket.encodeByte(0); // v271
                // 0x1412133b0: int, int type, int, int, int n (+ n keyed entries)
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeInt(0); // unknown, GMS sends 0
                outPacket.encodeByte(0); // v271
            }
            outPacket.encodeInt(0); // v271: int, string, int after the records
            outPacket.encodeString("");
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }

        return outPacket;
    }

    /**
     * Boss notice line. GMS: type 0 = notice, 1 = "considers X the most threatening enemy" (category 3, value 0);
     * category 5 = phase change (value = new phase, 6666 at the kill); categories 1 and 2 carry small values (1-5).
     */
    public static OutPacket smartMobNotice(int type, int mobTemplateId, int category, int value, String msg) {
        OutPacket outPacket = new OutPacket(OutHeader.SMART_MOB_NOTICE);

        outPacket.encodeInt(type);
        outPacket.encodeInt(mobTemplateId);
        outPacket.encodeInt(category);
        outPacket.encodeInt(value);
        outPacket.encodeString(msg);

        return outPacket;
    }

    private static final int ADMIN_RESULT_HIDE = 25;

    public static OutPacket adminResult(boolean hide) { // There are ton more different types. However, most we won't use
        OutPacket outPacket = new OutPacket(OutHeader.ADMIN_RESULT);

        outPacket.encodeInt(ADMIN_RESULT_HIDE);

        // if (nType == 25) {
        outPacket.encodeByte(hide); // hide
        outPacket.encodeByte(false); // unk
        // }

        return outPacket;
    }

    public static OutPacket groupChairSitResult(PortableChair chair, int changeForChrId, boolean enter, boolean show) {
        return groupChairSitResult(chair, changeForChrId, enter, false, show);
    }

    public static OutPacket groupChairSitResult(PortableChair chair, int changeForChrId, boolean enter, boolean otherEnter, boolean show) {
        OutPacket outPacket = new OutPacket(OutHeader.GROUP_CHAIR_SIT_RESULT);

        chair.encodeGroupChair(outPacket, changeForChrId, enter, otherEnter, show);

        return outPacket;
    }

    public static OutPacket groupChairInvitationResult(GroupChairInvitationResultType type) {
        return groupChairInvitationResult(type, false);
    }

    /** sitDown: the far-away text for sitting down (465) instead of accepting an invitation */
    public static OutPacket groupChairInvitationResult(GroupChairInvitationResultType type, boolean sitDown) {
        OutPacket outPacket = new OutPacket(OutHeader.GROUP_CHAIR_INVITATION_RESULT);

        outPacket.encodeInt(type.getVal());
        outPacket.encodeByte(sitDown);

        return outPacket;
    }

    /*

    CWKPQ - Makes the pillars move:

    menhir0 , 1
    menhir1 , 1
    menhir2 , 1
    menhir3 , 1
    ...

     */
    public static OutPacket setObjectState(String objName, int state) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_OBJECT_STATE);

        outPacket.encodeString(objName);
        outPacket.encodeInt(state);

        return outPacket;
    }

    public static OutPacket fieldSkill(FieldSkill fieldSkill) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SKILL);

        outPacket.encodeInt(fieldSkill.getSkillID().getId());
        outPacket.encodeInt(fieldSkill.getSlv());

        fieldSkill.encode(outPacket);

        return outPacket;
    }

    /** Ends one field skill the client is running. */
    public static OutPacket fieldSkillRemove(FieldSkill fieldSkill) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SKILL_REMOVE);

        outPacket.encodeInt(fieldSkill.getSkillID().getId());
        outPacket.encodeInt(fieldSkill.getSlv());

        return outPacket;
    }

    /** Ends the field skill of that skill and level. */
    public static OutPacket fieldSkillRemoveLevel(FieldSkill fieldSkill) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SKILL_REMOVE_LEVEL);

        outPacket.encodeInt(fieldSkill.getSkillID().getId());
        outPacket.encodeInt(fieldSkill.getSlv());

        return outPacket;
    }

    /** Ends every field skill the client is running, with what it still has drawn. */
    public static OutPacket fieldSkillClear() {
        return new OutPacket(OutHeader.FIELD_SKILL_CLEAR);
    }

    /** Obstacle atoms with this key stop hitting, and new ones with it are made inert; 0 lifts it. */
    public static OutPacket obstacleSuppressKey(int key) {
        OutPacket outPacket = new OutPacket(OutHeader.OBSTACLE_SUPPRESS_KEY);

        outPacket.encodeInt(key);

        return outPacket;
    }

    public static OutPacket setSpineBackEffect(SpineEffect effect) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_SPINE_BACK_EFFECT);

        effect.encode(outPacket);

        return outPacket;
    }

    public static OutPacket setSpineObjectEffect(SpineEffect effect) {
        OutPacket outPacket = new OutPacket(OutHeader.SET_SPINE_OBJECT_EFFECT);

        effect.encode(outPacket);

        return outPacket;
    }

    public static OutPacket momentAreaOffAll(boolean encodeAreaControl, List<String> areaControl) {
        OutPacket outPacket = new OutPacket(OutHeader.MOMENT_AREA_OFF_ALL);

        var list = new ArrayList<String>();
        var encodeUnk = false;
        outPacket.encodeByte(encodeUnk);
        if (encodeUnk) {
            outPacket.encodeInt(list.size());
            list.forEach(outPacket::encodeString);
        }

        encodeUnk = false;
        outPacket.encodeByte(encodeUnk);
        if (encodeUnk) {
            outPacket.encodeInt(list.size());
            list.forEach(outPacket::encodeString);
        }

        outPacket.encodeByte(encodeAreaControl);
        if (encodeAreaControl) {
            outPacket.encodeInt(areaControl.size());
            areaControl.forEach(outPacket::encodeString);
        }

        return outPacket;
    }

    /**
     * FIELD_SET_CONTEXT_INIT: every field context and every player's user contexts with their bounds. The boss windows
     * (Malefic Star's gauges, Kai's Chrono Gauge) read their values from it; sending it again replaces them.
     *
     * @param field name -> {min, max, value[, default]}
     * @param users character id -> (name -> {min, max, value[, default]})
     */
    public static OutPacket fieldSetContext(Map<String, int[]> field, Map<Integer, Map<String, int[]>> users) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SET_CONTEXT_INIT);
        encodeContexts(outPacket, field);
        outPacket.encodeInt(0); // running changes
        outPacket.encodeInt(users.size());
        for (var e : users.entrySet()) {
            outPacket.encodeInt(e.getKey());
            encodeContexts(outPacket, e.getValue());
            outPacket.encodeInt(0); // unknown, GMS sends 0
        }
        return outPacket;
    }

    /**
     * FIELD_SET_CONTEXT_ALIAS: role -> context name for the field and for users (e.g. DeathCountKey -> DeathCount),
     * then two name sets (empty). Send it after {@link #fieldSetContext}.
     */
    public static OutPacket fieldSetContextAlias(Map<String, String> field, Map<String, String> user) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SET_CONTEXT_ALIAS);
        for (var m : List.of(field, user)) {
            outPacket.encodeInt(m.size());
            m.forEach((k, v) -> {
                outPacket.encodeString(k);
                outPacket.encodeString(v);
            });
        }
        outPacket.encodeInt(0); // unknown, GMS sends 0
        outPacket.encodeInt(0); // unknown, GMS sends 0
        return outPacket;
    }

    public enum FieldSetContextUpdateType {
        UserTimedAdd(2),
        UserTimedStop(3),
        UserTimeScale(4),
        ;

        private final int val;

        FieldSetContextUpdateType(int val) {
            this.val = val;
        }

        public int getVal() {
            return val;
        }
    }

    /**
     * FIELD_SET_CONTEXT_UPDATE: the client adds amount to a player's context value every everyMs for forMs on its own
     * (Kai's FeverCount: 18 every 30 ms for 20 s, as on GMS); the server's resent store corrects it.
     */
    public static OutPacket fieldSetContextUserTimedAdd(int charId, String key, int amount, int everyMs, int forMs) {
        OutPacket outPacket = fieldSetContextUserUpdate(FieldSetContextUpdateType.UserTimedAdd, charId);
        outPacket.encodeString(key);
        outPacket.encodeInt(amount);
        outPacket.encodeInt(everyMs);
        outPacket.encodeInt(forMs);
        return outPacket;
    }

    /** FIELD_SET_CONTEXT_UPDATE: stops the client's timed add on a player's context value. */
    public static OutPacket fieldSetContextUserTimedStop(int charId, String key) {
        OutPacket outPacket = fieldSetContextUserUpdate(FieldSetContextUpdateType.UserTimedStop, charId);
        outPacket.encodeString(key);
        return outPacket;
    }

    /** FIELD_SET_CONTEXT_UPDATE: a player's time scale in the field-set context store, sent after the store on entry. */
    public static OutPacket fieldSetContextUserTimeScale(int charId, double scale) {
        OutPacket outPacket = fieldSetContextUserUpdate(FieldSetContextUpdateType.UserTimeScale, charId);
        outPacket.encodeDouble(scale);
        return outPacket;
    }

    /** FIELD_SET_CONTEXT_UPDATE's head for a player's entry: the update type and the character. */
    private static OutPacket fieldSetContextUserUpdate(FieldSetContextUpdateType type, int charId) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_SET_CONTEXT_UPDATE);
        outPacket.encodeInt(type.getVal());
        outPacket.encodeInt(charId);
        return outPacket;
    }

    private static void encodeContexts(OutPacket outPacket, Map<String, int[]> contexts) {
        outPacket.encodeInt(contexts.size());
        for (var e : contexts.entrySet()) {
            int[] v = e.getValue();
            outPacket.encodeString(e.getKey());
            outPacket.encodeInt(v.length > 3 ? v[3] : 0); // default (Gauge 500, DeathCount 1000, Element -1)
            outPacket.encodeInt(v[1]); // max
            outPacket.encodeInt(v[0]); // min
            outPacket.encodeInt(v[2]); // value
        }
    }

    /** FOOT_HOLD_OFF: turns the given footholds on or off. */
    public static OutPacket footholdsOnOff(int[] ids, boolean on) {
        return footholdStates(ids, id -> on);
    }

    /** FOOT_HOLD_OFF: the given footholds on, except the ones in off. */
    public static OutPacket footholdsOnExcept(int[] ids, int[] off) {
        return footholdStates(ids, id -> Arrays.stream(off).noneMatch(o -> o == id));
    }

    private static OutPacket footholdStates(int[] ids, IntPredicate on) {
        OutPacket outPacket = new OutPacket(OutHeader.FOOT_HOLD_OFF);
        outPacket.encodeInt(ids.length);
        for (int id : ids) {
            outPacket.encodeInt(id);
            outPacket.encodeByte(on.test(id));
        }
        return outPacket;
    }

    /** FIELD_OBJECT_VIEW: shows or hides a tagged map layer; the view rect is read by fields that override it. */
    public static OutPacket fieldObjectView(String tag, boolean on, Rect viewRect) {
        OutPacket outPacket = new OutPacket(OutHeader.FIELD_OBJECT_VIEW);
        outPacket.encodeInt(FIELD_OBJECT_VIEW_SET);
        outPacket.encodeString(tag);
        outPacket.encodeInt(on ? 1 : 0);
        outPacket.encodeRectInt(viewRect);
        return outPacket;
    }

    /** NPC_LOCAL_NPC_REPEAT_EFFECT with one effect path. */
    public static OutPacket localRepeatEffect(String path, int value) {
        OutPacket outPacket = new OutPacket(OutHeader.NPC_LOCAL_NPC_REPEAT_EFFECT);
        outPacket.encodeByte(true); // unknown, GMS sends 1
        outPacket.encodeString(path);
        outPacket.encodeInt(value);
        outPacket.encodeByte(false); // unknown, GMS sends 0
        return outPacket;
    }


    /** the client's field value (key=value, e.g. a mini-game's score) */
    public static OutPacket fieldValue(String key, String value) {
        OutPacket out = new OutPacket(OutHeader.FIELD_VALUE);
        out.encodeString(key);
        out.encodeString(value);
        return out;
    }

    /** Shows or hides the map objects with this tag, fading them when animated. */
    public static OutPacket fadeObjectInfo(String tag, boolean animate, boolean shown) {
        OutPacket out = new OutPacket(OutHeader.FIELD_FADE_OBJECT_INFO);
        out.encodeInt(animate ? 1 : 0);
        out.encodeString(tag);
        out.encodeInt(shown ? 1 : 0);
        return out;
    }

    /** The map's potion cooldown in seconds while above 0; 0 gives the map its own back. */
    public static OutPacket consumeItemCoolTime(int seconds) {
        OutPacket out = new OutPacket(OutHeader.FIELD_CONSUME_ITEM_COOLTIME);
        out.encodeInt(seconds);
        return out;
    }

    /** the client's session value (key=value) */
    public static OutPacket sessionValue(String key, String value) {
        OutPacket out = new OutPacket(OutHeader.SESSION_VALUE);
        out.encodeString(key);
        out.encodeString(value);
        return out;
    }


}
