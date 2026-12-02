package net.swordie.ms.handlers.user;

import net.swordie.ms.ServerSettings;
import net.swordie.ms.client.character.events.SpecterBlast;
import net.swordie.ms.client.character.skills.SkillCooldownStart;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.events.Events;
import net.swordie.ms.client.jobs.adventurer.BeastTamer;
import net.swordie.ms.client.jobs.resistance.Mechanic;
import net.swordie.ms.client.jobs.legend.Shade;
import net.swordie.ms.client.jobs.legend.Luminous;
import net.swordie.ms.client.jobs.flora.Adele;
import net.swordie.ms.client.jobs.flora.Illium;
import net.swordie.ms.client.jobs.cygnus.Mihile;
import net.swordie.ms.client.jobs.cygnus.BlazeWizard;
import net.swordie.ms.client.jobs.adventurer.pirate.Pirate;
import net.swordie.ms.client.jobs.adventurer.PinkBean;
import net.swordie.ms.client.jobs.adventurer.Kinesis;
import net.swordie.ms.client.jobs.Zero;
import net.swordie.ms.client.character.skills.SkillStat;
import net.swordie.ms.client.character.hexa.HexaModule;
import net.swordie.ms.client.jobs.common.SixthJobSkills;
import net.swordie.ms.client.Account;
import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.CharEncoder;
import net.swordie.ms.client.character.ProgressionLog;
import net.swordie.ms.client.character.b2body.B2Body;
import net.swordie.ms.client.character.damage.DamageSkinResult;
import net.swordie.ms.client.character.damage.DamageSkinSaveData;
import net.swordie.ms.client.character.damage.DamageSkinType;
import net.swordie.ms.client.character.modules.LinkSkillsModule;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.quest.QuestManager;
import net.swordie.ms.client.character.skills.*;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtom;
import net.swordie.ms.client.character.skills.atom.forceatom.ForceAtomCollisionInfo;
import net.swordie.ms.client.character.skills.info.AttackInfo;
import net.swordie.ms.client.character.skills.info.SkillInfo;
import net.swordie.ms.client.character.skills.info.SkillUseInfo;
import net.swordie.ms.client.character.skills.shootobject.ShootObject;
import net.swordie.ms.client.character.skills.shootobject.ShootObjectSkillInfo;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.character.skills.temp.TemporaryStatManager;
import net.swordie.ms.client.character.skills.vmatrix.MatrixRecord;
import net.swordie.ms.client.character.skills.vmatrix.MatrixSlot;
import net.swordie.ms.client.character.skills.vmatrix.NodestoneModule;
import net.swordie.ms.client.jobs.Job;
import net.swordie.ms.client.jobs.SkillBuffs;
import net.swordie.ms.client.jobs.adventurer.magician.FirePoison;
import net.swordie.ms.client.jobs.anima.HoYoung;
import net.swordie.ms.client.jobs.cygnus.NightWalker;
import net.swordie.ms.client.jobs.legend.Evan;
import net.swordie.ms.client.jobs.legend.Phantom;
import net.swordie.ms.client.jobs.resistance.BattleMage;
import net.swordie.ms.client.jobs.resistance.WildHunter;
import net.swordie.ms.client.jobs.resistance.demon.DemonAvenger;
import net.swordie.ms.client.party.PartyMember;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.*;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.*;
import net.swordie.ms.enums.*;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.world.field.instance.instancehelper.quanah.BattlesimInstanceHelper;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.npc.Npc;
import net.swordie.ms.loaders.DataTable;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.StringData;
import net.swordie.ms.loaders.VCoreData;
import net.swordie.ms.loaders.containerclasses.VCoreInfo;
import net.swordie.ms.loaders.containerclasses.VNodeInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.util.ErrorLogger;
import net.swordie.ms.util.FileTime;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.FieldSkillRules;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownAreaMoving;
import static net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat.KeyDownMoving;

public class SkillHandler {

    private static final int MAX_LOGGED_FUSION_CHARS = 512;

    private static final Logger log = LogManager.getLogger();
    private static final int MAX_MULTI_AREA_DOT_RECTS = 32;
    /** Storm Break's Shock Field length when the skill it comes from has no v (Advanced Storm Break's 3 seconds). */
    private static final int SHOCK_FIELD_DEFAULT_SEC = 3;


    @Handler(op = InHeader.USER_SKILL_CANCEL_REQUEST)
    public static void handleUserSkillCancelRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        if (inPacket.getUnreadAmount() == 0) {
            return;
        }
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        int skillId = inPacket.decodeInt();
        // v271 (sender 0x1455b7270): 4 skill, 4, 1, B160 mask of the stats to cancel, 4 -1. A mount bit removes the
        // mount whatever its reason (a GM mount's reason is no riding skill)
        if (inPacket.getUnreadAmount() >= 5 + 160) {
            inPacket.decodeInt();
            inPacket.decodeByte();
            byte[] mask = inPacket.decodeArr(160);
            for (CharacterTemporaryStat cts : new CharacterTemporaryStat[]{CharacterTemporaryStat.RideVehicle,
                    CharacterTemporaryStat.RideVehicleExpire}) {
                int i = net.swordie.ms.client.character.skills.temp.V271LocalStats.getIndex(cts);
                if (i >= 0 && (mask[i / 8] & (1 << (i % 8))) != 0 && tsm.hasStat(cts)) {
                    tsm.removeStat(cts, false);
                    log.debug(String.format("[Mount] %s dismounts (%s, cancel %d)", chr.getName(), cts, skillId));
                }
            }
        }

        CharacterTemporaryStat[] kept = new CharacterTemporaryStat[0];
        if (SkillConstants.isKeyDownSkill(skillId)) {
            kept = chr.getJobHandler().statsSetOnRelease(SkillConstants.getCorrectCooltimeSkillID(skillId));
            if (tsm.hasStat(CharacterTemporaryStat.IndieKeyDownTime)) {
                tsm.removeStat(CharacterTemporaryStat.IndieKeyDownTime);
            }

            chr.setKeyDownSkillInfo(null);
            chr.getJobHandler().handleCancelKeyDownSkill(chr, SkillConstants.getCorrectCooltimeSkillID(skillId));
            chr.startCooldownsOn(skillId, SkillCooldownStart.Trigger.release);
            chr.getField().broadcastPacket(UserRemote.skillCancel(chr.getId(), skillId), chr);
            log.debug(String.format("Stop skill keydown  |  SkillId = %d", skillId));
        } else {
            if (skillId == net.swordie.ms.client.jobs.resistance.Mechanic.HUMANOID_MECH || skillId == net.swordie.ms.client.jobs.resistance.Mechanic.TANK_MECH) {
                tsm.removeStatsBySkill(skillId + 100); // because of special use
                tsm.sendResetStatPacket(true);
            } else {
                tsm.sendResetStatPacket();
            }
        }

        var removedOptions = tsm.removeStatsBySkillExcept(skillId, kept);
        int baseSkillId = SkillConstants.getHexaBoostBaseSkill(skillId);
        if (baseSkillId != skillId) {
            removedOptions.putAll(tsm.removeStatsBySkillExcept(baseSkillId, kept));
            tsm.sendResetStatPacket();
            skillId = baseSkillId;
        }

        chr.getJobHandler().handleSkillRemove(chr, skillId, removedOptions);
    }


    @Handler(op = InHeader.USER_FORCE_ATOM_COLLISION)
    public static void handleForceAtomCollision(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        int size = inPacket.decodeInt();
        int skillId = inPacket.decodeInt();
        int size2 = inPacket.decodeInt();

        for (int i = 0; i < size2; i++) {
            int skillId2 = inPacket.decodeInt();
            int forceAtomKey = inPacket.decodeInt();
            Position position = inPacket.decodePositionInt();
            // client 0x1431f66b0: Illium's javelin atoms add a mob object id, some also one more int
            int illium = skillId - Illium.HEXA_RADIANT_JAVELIN;
            if (skillId == Illium.RADIANT_JAVELIN_II || (illium >= 0 && illium < 7 && ((0x67 >> illium) & 1) != 0)) {
                inPacket.decodeInt();
                if (skillId == Illium.RADIANT_JAVELIN_II || (illium < 6 && ((0x25 >> illium) & 1) != 0)) {
                    inPacket.decodeInt();
                }
            }
            chr.getJobHandler().handleGuidedForceAtomCollision(forceAtomKey, skillId2, position);
        }

        int collided = 0;
        for (int i = 0; i < size; i++) {
            ForceAtomCollisionInfo faci = new ForceAtomCollisionInfo();
            faci.skillId = skillId;
            faci.forceAtomKey = inPacket.decodeInt();
            inPacket.decodeByte();
            faci.mobObjId = inPacket.decodeInt();
            faci.createTime = inPacket.decodeInt();
            faci.ownerId = inPacket.decodeInt(); // sometimes also the mobId (?)
            faci.position = inPacket.decodePositionInt();
            faci.success = inPacket.decodeByte() != 0;
            faci.skillId2 = inPacket.decodeInt(); // skill Id

            ForceAtom fa = chr.getForceAtomByKey(faci.forceAtomKey);
            if (fa == null) {
                break;
            }
            collided++;
            int forceAtomType = fa.getForceAtomEnum().getForceAtomType();

            if (skillId == BattleMage.GRIM_HARVEST) {
                faci.grimHarvestDurationExtension = inPacket.decodeInt();
            }
            if (skillId == Phantom.ACE_IN_THE_HOLE_ATOM) {
                inPacket.decodeByte();
            }

            if (skillId != DemonAvenger.NETHER_SHIELD_ATOM && skillId != DemonAvenger.HEXA_NETHER_SHIELD_ATOM
                    && skillId != Phantom.LUCK_OF_THE_DRAW_ATOM) {
                if ((!NightWalker.isShadowBatFromMobAtom(skillId) || faci.success) && forceAtomType != 33) {
                    if (forceAtomType == 37 || forceAtomType == 38 || forceAtomType == 44 || forceAtomType == 45) {
                        faci.unk3 = inPacket.decodeInt();
                    } else if (forceAtomType == 32) { // BladeFall
                        faci.bladeFallSkillId = inPacket.decodeInt(); // SkillID
                        faci.bladeFallPosition = inPacket.decodePosition(); // Position
                        inPacket.decodeInt();
                        faci.bladeFallOption = inPacket.decodeInt(); // Option
                    }
                } else {
                    faci.ownerId2 = inPacket.decodeInt(); // ownerId
                    faci.position2 = inPacket.decodePositionInt(); // Position
                }
            } else {
                faci.ownerId2 = inPacket.decodeInt(); // ownerId
                // v271 adds an int here (-1 seen)
                if (inPacket.getUnreadAmount() >= 4) {
                    inPacket.decodeInt();
                }
            }

            // v271: only answer atom types whose CREATE_FORCE_ATOM reply is checked (Nether Shield 3/4, bats 15/16);
            // Demon Fury orbs (0) never recreate, they only give DF; others just end on the server.
            // Shadow Bite (42) shares its type with Erda Shower's orbs but its collision gives the buff (inferred, unconfirmed for GMS)
            if (forceAtomType == 0 || forceAtomType == 3 || forceAtomType == 4 || forceAtomType == 15
                    || forceAtomType == 16 || fa.getForceAtomEnum() == ForceAtomEnum.SHADOW_BITE) {
                chr.getJobHandler().handleForceAtomCollision(fa, faci);
            } else {
                chr.removeForceAtomByKey(faci.forceAtomKey);
                if (fa.getForceAtomEnum() == ForceAtomEnum.ERDA_SHOWER) {
                    chr.getJobHandler().onErdaShowerOrbCollected();
                }
            }
        }
        chr.getDamageCalc().onForceAtomCollision(skillId, collided);
    }


    @Handler(op = InHeader.USER_ACTIVATE_DAMAGE_SKIN)
    public static void handleUserActivateDamageSkin(Client c, InPacket inPacket) {
        // v265 (0x1421659c0): int type, int; type 0 adds int skin, int premium skin. A bare int is the old form.
        Char chr = c.getChr();
        int damageSkin;
        int premium = -1;
        if (inPacket.getUnreadAmount() >= 8) {
            int type = inPacket.decodeInt();
            inPacket.decodeInt();
            if (type != 0 || inPacket.getUnreadAmount() < 4) {
                return;
            }
            damageSkin = inPacket.decodeInt();
            if (inPacket.getUnreadAmount() >= 4) {
                premium = inPacket.decodeInt();
            }
        } else {
            damageSkin = inPacket.decodeInt();
        }
        activateDamageSkin(chr, damageSkin, false);
        if (premium > 0) {
            activateDamageSkin(chr, premium, true);
        }
        // v265 has no premium/unit/other skin packets: 969 carries the active skin to everyone in the map
        if (chr.getField() != null) {
            chr.getField().broadcastPacket(UserPacket.setDamageSkin(chr));
        }
    }

    /** Takes a skin id (or an item id); the Char setters look skins up by item id. */
    private static void activateDamageSkin(Char chr, int id, boolean premium) {
        var acc = chr.getAccount();
        var dssd = chr.getSavedDamageSkinBySkinID(id);
        if (dssd == null) {
            dssd = chr.getSavedDamageSkinByItemID(id);
        }
        if (id == 0) {
            if (premium) {
                chr.setPremiumDamageSkin((DamageSkinSaveData) null);
            } else {
                chr.setDamageSkin((DamageSkinSaveData) null);
            }
        } else if (dssd != null) {
            if (premium) {
                chr.setPremiumDamageSkin(dssd.getItemID());
            } else {
                chr.setDamageSkin(dssd.getItemID());
            }
        } else {
            chr.getOffenseManager().addOffense("Tried using not-owned damage skin " + id);
        }
    }

    /**
     * v265 286 is the Skill Ring slot window, not a damage skin (senders 0x141e70a80 / 0x141e70b30, errors
     * SID_UI_SKILLRING_NOTUNTRADABLE / NOTSKILLRING): int 0 + int slot, int value (put a ring in), or int 1 + int slot
     * (take it out). Skill ring slots aren't kept yet.
     */
    @Handler(op = InHeader.USER_ACTIVATE_DAMAGE_SKIN_PREMIUM)
    public static void handleUserActivateDamageSkinPremium(Client c, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 8) {
            return;
        }
        int type = inPacket.decodeInt();
        int slot = inPacket.decodeInt();
        int value = type == 0 && inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        log.debug(String.format("[SkillRing] %s: type %d, slot %d, value %d", c.getChr() == null ? "?"
                : c.getChr().getName(), type, slot, value));
    }


    @Handler(op = InHeader.USER_DAMAGE_SKIN_SAVE_REQUEST)
    public static void handleUserDamageSkinSaveRequest(Char chr, InPacket inPacket) {
        // v265 senders 0x1455170c0..0x145517da0: 0 save the applied skin; 1 remove / 2 apply (2 index, 2 skin id);
        // 3 applies a unit skin item (4 item); 6 move (4 from, 4 to) and 7 (no fields) aren't supported yet
        byte typeVal = inPacket.decodeByte();
        DamageSkinType dst = DamageSkinType.getByVal(typeVal);
        if (dst == DamageSkinType.Req_ActiveUnit && inPacket.getUnreadAmount() >= 4) {
            activateUnitDamageSkin(chr, inPacket.decodeInt());
            return;
        }
        if (typeVal != 0 && typeVal != 1 && typeVal != 2) {
            chr.write(UserLocal.damageSkinResult(DamageSkinResult.answer(dst == null ? DamageSkinType.Req_Reg : dst,
                    DamageSkinType.Res_Fail_ServerValueBlock)));
            return;
        }
        DamageSkinSaveData curSkin = chr.getDamageSkin();
        Account acc = chr.getAccount();
        QuestManager qm = chr.getQuestManager();
        if (dst == DamageSkinType.Req_Reg) {
            // saves the skin in use (the unit skin when one shows); the client sends no skin id
            DamageSkinSaveData showing = storableShownSkin(chr);
            if (showing == null) {
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_NotSave);
            } else if (chr.getStoredDamageSkinBySkinID(showing.getDamageSkinID()) != null) {
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_AlreadyExist);
            } else if (CharEncoder.savedDamageSkins(chr).size() >= CharEncoder.damageSkinSlots(chr)) {
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_SlotCount);
            } else {
                DamageSkinSaveData stored = new DamageSkinSaveData(showing.getDamageSkinID(), showing.getItemID(), false,
                        StringData.getItemStringById(showing.getItemID()));
                stored.setDateExpire(showing.getDateExpire());
                chr.saveDamageSkin(stored);
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Success);
            }
            return;
        }
        if (inPacket.getUnreadAmount() < 4) {
            UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_Unknown);
            return;
        }
        short index = inPacket.decodeShort();
        short skinId = inPacket.decodeShort();
        var saved = CharEncoder.savedDamageSkins(chr);
        DamageSkinSaveData dssd = index >= 0 && index < saved.size() && saved.get(index).getDamageSkinID() == skinId
                ? saved.get(index) : chr.getSavedDamageSkinBySkinID(skinId);
        if (dssd == null) {
            UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_Unknown);
            return;
        }
        switch (dst) {
            case Req_Remove:
                // several items share a skin id (the basic skin has three): drop every copy, but the Basic skin goes
                // back to the hidden copy every collection keeps, so it can still be put back on
                boolean hidOne = false;
                for (DamageSkinSaveData same : new ArrayList<>(chr.getSavedDamageSkins())) {
                    if (same.getDamageSkinID() != skinId) {
                        continue;
                    }
                    if (skinId == 0 && !hidOne) {
                        same.setDescription(DamageSkinSaveData.DEFAULT_DESCRIPTION);
                        same.setDateExpire(null);
                        hidOne = true;
                    } else {
                        chr.removeSavedDamageSkin(same);
                    }
                }
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Success);
                break;
            case Req_Active:
                // "already applied" only when it is the skin showing: a unit skin shows ahead of the regular one
                if (chr.getUnitDamageSkin() == null && curSkin != null
                        && dssd.getDamageSkinID() == curSkin.getDamageSkinID()) {
                    UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Fail_AlreadyActive);
                    return;
                }
                chr.setDamageSkin(dssd);
                chr.clearUnitDamageSkin();
                UserLocal.sendDamageSkinResult(chr, dst, DamageSkinType.Res_Success);
                if (chr.getField() != null) {
                    chr.getField().broadcastPacket(UserPacket.setDamageSkin(chr));
                } else {
                    chr.write(UserPacket.setDamageSkin(chr));
                }

                Quest q = qm.getQuestById(QuestConstants.DAMAGE_SKIN);
                if (q == null) {
                    q = QuestData.createQuestFromId(QuestConstants.DAMAGE_SKIN);
                    qm.addQuest(q);
                }
                q.setQrValue(dssd.getDamageSkinID() + "");
                chr.write(WvsContext.message(MessagePacket.questRecordMessage(q)));
                break;
        }
    }

    /**
     * The skin the Save button stores: the regular one. Nothing while an MVP skin is on in the separate slot (the
     * client refuses Save then too, sender 0x1460A2A60) or while the default skin is on; the Basic skin (id 0) is
     * stored like the rest.
     */
    static DamageSkinSaveData storableShownSkin(Char chr) {
        if (chr.getUnitDamageSkin() != null) {
            return null;
        }
        DamageSkinSaveData skin = chr.getDamageSkin();
        if (skin == null || skin.getItemID() == 0 || skin.getDamageSkinID() < 0 || skin.isNotSave()) {
            return null;
        }
        return skin;
    }

    /**
     * The separate slot's toggle (request type 3): an MVP skin item (3130000..3139999) goes on and stays in the
     * inventory; item 0 takes it off again (the client sends 0 when that skin is already on, sender 0x1460A3510).
     */
    public static void activateUnitDamageSkin(Char chr, int itemId) {
        if (itemId == 0) {
            chr.clearUnitDamageSkin();
        } else if (!DamageSkinConstants.isSeparateSlotSkinItem(itemId) || !chr.hasItem(itemId)) {
            UserLocal.sendDamageSkinResult(chr, DamageSkinType.Req_ActiveUnit, DamageSkinType.Res_Fail_ServerValueBlock);
            return;
        } else {
            chr.setUnitDamageSkin(itemId, FileTime.currentTime());
        }
        UserLocal.sendDamageSkinResult(chr, DamageSkinType.Req_ActiveUnit, DamageSkinType.Res_Success);
        if (chr.getField() != null) {
            chr.getField().broadcastPacket(UserPacket.setDamageSkin(chr));
        } else {
            chr.write(UserPacket.setDamageSkin(chr));
        }
    }

    @Handler(op = InHeader.USER_CREATE_AURA_BY_GRENADE)
    public static void handleUserCreateAuraByGrenade(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        int objID = inPacket.decodeInt();
        int skillID = inPacket.decodeInt();
        int skillID2 = SkillConstants.getActualSkillIDfromSkillID(skillID);
        // HEXA Storm Break and its field have no skill record: the Zero node only lists them
        int slv = chr.hasSkill(skillID2) ? chr.getSkill(skillID2).getCurrentLevel()
                : chr.hasSkill(skillID) ? chr.getSkill(skillID).getCurrentLevel()
                : HexaModule.listedSkillLevel(chr, skillID2);
        if (slv <= 0) {
            chr.getOffenseManager().addOffense("Tried creating an aura by grenade with unavailable skill.", 0, skillID);
            return;
        }
        Position position = inPacket.decodePosition();
        byte isLeft = inPacket.decodeByte();
        // HEXA Storm Break's field has no data of its own: it has Severe Storm Break's shape
        int shapeID = skillID == Zero.HEXA_STORM_BREAK_FIELD ? Zero.ADV_STORM_BREAK_SHOCKWAVE : skillID;
        SkillInfo fci = SkillData.getSkillInfoOrLog(shapeID, "aura by grenade");
        if (fci == null || fci.getFirstRect() == null) {
            return;
        }
        AffectedArea aa = AffectedArea.getPassiveAA(chr, skillID, slv);
        aa.setPosition(position);
        aa.setSkillID(skillID);
        aa.setSlv(slv);
        aa.setRect(aa.getPosition().getRectAround(fci.getFirstRect()));
        // Storm Break's Shock Field lasts the v seconds of the skill it comes from (Advanced 3, HEXA 4)
        SkillInfo parent = skillID2 != skillID ? SkillData.getSkillInfoById(skillID2) : null;
        int seconds = parent != null && parent.getValue(SkillStat.v, slv) > 0 ? parent.getValue(SkillStat.v, slv)
                : SHOCK_FIELD_DEFAULT_SEC;
        aa.setDuration((int) TimeUnit.SECONDS.toMillis(seconds) * (SkillChangeConstants.PRE_PORT_CUSTOMS ? SkillChangeConstants.ADVANCED_TILES_DURATION_MULTIPLIER : 1));
        chr.getField().spawnAffectedArea(aa);
    }


    // Skill refactor
/*
    public static void handleUserSkillUseRequest2(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        SkillUseInfo sui = new SkillUseInfo();

        if (GameConstants.getMaplerunnerField(field.getId()) == -1
                && ((field.getFieldLimit() & FieldOption.SkillLimit.getVal()) > 0
                || (field.getFieldLimit() & FieldOption.MoveSkillOnly.getVal()) > 0)) {
            chr.dispose();
            return;
        }
        inPacket.decodeInt(); // get_update_time
        int skillID = inPacket.decodeInt();
        if (JobConstants.isZero(chr.getJob())) {
            inPacket.decodeByte(); // COutPacket::Encode1((COutPacket *)&v74, 0); :thinking:
        }
        int slv = inPacket.decodeInt();
        new ProcessType().decode(inPacket); // Not using anything from Process type as of now
        int option = inPacket.decodeInt();
        if (((option >> 4) & 1) != 0) {
            inPacket.decodeShort();
            inPacket.decodeShort();
        }

        // DoActiveSkill_Summon
        if (SkillConstants.isSummon(skillID)) {
            if (skillID == Mechanic.ROCK_N_SHOCK) {
                sui.rockNshockSize = inPacket.decodeByte();
                if (sui.rockNshockSize == 2) {
                    for (int i = 0; i < 2; i++) {
                        sui.rockNshockLifes[i] = inPacket.decodeInt();
                    }
                }
            }
            sui.position = inPacket.decodePosition();
            sui.isLeft = inPacket.decodeByte() != 0;
            inPacket.decodeByte(); // unk
            inPacket.decodeByte(); // hardcoded 0 (?)
        }

        // DoActiveSkill_TownPortal
        else if (skillID == Bishop.MYSTIC_DOOR || skillID == Job.DECENT_MYSTIC_DOOR_V || skillID == BeastTamer.EKA_EXPRESS) {
            sui.position = inPacket.decodePosition();
            inPacket.decodeByte(); // unk

        


        // SendSkillUseRequest
        } else {
            if (SkillConstants.isAntiRepeatBuff(skillID) || SkillConstants.someUpgradeSkillCheck(skillID)) {
                sui.position = inPacket.decodePosition(); // chrPos
            }
            if (SkillConstants.isNoProjectileConsumptionSkill(skillID)) {
                sui.projectileItemId = inPacket.decodeInt();
            }
            // Affected Areas
            if (skillID == Zero.TIME_DISTORTION        // Time Distortion
                    || skillID == 80001408    // No-Name Skill; hardcode-ok
                    || skillID == Shade.SPIRIT_TRAP    // Spirit Trap
                    || skillID == BlazeWizard.BURNING_CONDUIT    // Burning Conduit
                    || skillID == Shade.SPIRIT_FRENZY_AA    // Spirit Frenzy
                    || skillID == Shade.SPIRIT_INCARNATION_AA    // Spirit Incarnation
                    || skillID == Evan.LUDICROUS_SPEED    // Ludicrous Speed
                    || skillID == BeastTamer.CHAMP_CHARGE_14    // Champ Charge
                    || skillID == PinkBean.INSTANT_GARDEN_POSIE    // Posie
                    || skillID == PinkBean.INSTANT_GARDEN_BREEZY    // Breezy
                    || skillID == Mihile.RADIANT_CROSS_SPREAD    // Radiant Cross - Spread
                    || skillID == Pirate.PIRATES_BANNER    // Pirate's Banner
                    || (skillID == Luminous.AETHER_CONDUIT_L || skillID > Kinesis.MIND_OVER_MATTER && skillID <= Luminous.AETHER_CONDUIT_EQ)) {
                sui.position = inPacket.decodePosition();
            } else {
                if (skillID != Evan.WYRMKINGS_BREATH) {
                    if (skillID == Illium.LONGINUS_ZONE) {
                        sui.position = inPacket.decodePosition();
                    }
                    // if (a4) {
                    if (skillID == Paladin.GUARDIAN || skillID == Bishop.DISPEL || skillID == BeastTamer.MEOW_CURE) {

                        if (skillID == Paladin.GUARDIAN) {   // Guardian (Pally Revive)
                            inPacket.decodeInt(); // Resurrected Character?
                        }
                        if (skillID == Bishop.DISPEL || skillID == BeastTamer.MEOW_CURE) {
                            inPacket.decodeShort();
                            inPacket.decodeByte();
                        }
                    }
                    // }

                    // if (a5) {

                    // }
                }
            }
        }
    }
*/


    @Handler(op = InHeader.USER_SKILL_USE_REQUEST)
    public static void handleUserSkillUseRequest(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        SkillUseInfo skillUseInfo = new SkillUseInfo();
        inPacket.decodeInt(); // crc
        inPacket.decodeInt(); // v271: the int after the skill id moved here (-1)
        int skillID = inPacket.decodeInt();
        if ((refusesCast(chr.getField(), skillID) && !SpecterBlast.isChampionSkill(chr, skillID))) {
            chr.dispose();
            return;
        }
        if (BattlesimInstanceHelper.useBarSkill(chr, skillID)) {
            chr.dispose();
            return;
        }
        if (SkillConstants.isZeroSkill(skillID)) {
            inPacket.decodeByte(); // unk
        }
        int slv = inPacket.decodeInt();
        if (slv == 0) {
            slv = chr.getSkillLevel(skillID);
        }
        inPacket.decodeInt();
        inPacket.decodeInt();
        skillUseInfo.skillID = skillID;
        skillUseInfo.slv = slv;
        new UserSkillUseInfo(skillUseInfo).decode(inPacket);
        // special move additional info
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeShort();
        inPacket.decodeInt();
        inPacket.decodeByte();
        inPacket.decodeByte();
        inPacket.decodeInt();
        inPacket.decodeInt();
        inPacket.decodeString(); // v271 (0x141020f30): no int after the string (v265 0x141073800 had one)
        int option = inPacket.decodeInt();
        boolean posRead = ((option >>> 4) & 1) != 0;
        decodePlacementTail(skillID, posRead, skillUseInfo, inPacket);
        if (NightWalker.isDarkOmenSummon(skillID) && inPacket.getUnreadAmount() >= (posRead ? 11 : 15)) {
            // client 0x1455c51e0: x, y, 3 bytes, then the handles of the bat animation it drew itself
            if (!posRead) {
                inPacket.decodeShort();
                inPacket.decodeShort();
            }
            inPacket.decodeByte();
            inPacket.decodeByte();
            inPacket.decodeByte();
            skillUseInfo.effectIds[0] = inPacket.decodeInt();
            skillUseInfo.effectIds[1] = inPacket.decodeInt();
        }
        skillUseInfo.byUnreliableMemory = option == 1824;
        Job jobHandler = chr.getJobHandler();
        boolean cooltimeAfterSkill = jobHandler != null && jobHandler.setsCooltimeAfterSkill(skillID) && chr.holdCooltimes();
        boolean cast;
        try {
            cast = useSkill(c, chr, inPacket, skillID, slv, skillUseInfo);
        } finally {
            if (cooltimeAfterSkill) {
                chr.releaseCooltimes();
            }
        }
        answerCast(chr, skillID, cast);
    }

    /** A refused cast is unlocked; one that went through gets GMS's unlock only where its sender locks (SkillUseUnlock). */
    static void answerCast(Char chr, int skillID, boolean cast) {
        if (SkillConstants.isNoDisposeSkill(skillID)) {
            return;
        }
        if (cast) {
            chr.finishSkillCast(SkillUseUnlock.unlocksAfterCast(skillID));
        } else {
            chr.dispose();
        }
    }

    /** @return false when the cast was refused (cost, cooldown, the job's own checks) */
    static boolean useSkill(Client c, Char chr, InPacket inPacket, int skillID, int slv, SkillUseInfo skillUseInfo) {
        if (FieldSkillRules.refusesSkill(chr.getField(), skillID)) {
            return false;
        }
        if (chr.getJobHandler() != null && chr.getJobHandler().refusesSkillUse(skillID)) {
            // the client takes the cost off its own MP bar when the key is pressed: send back what the server kept
            chr.setStatAndSendPacket(Stat.mp, chr.getStat(Stat.mp));
            return false;
        }
        if (!chr.payForSkill(skillID, slv, new AttackInfo(), skillUseInfo, SkillUseSource.SkillUseRequest)) {
            return false;
        }
        if (!SkillConstants.isNoEncodeSkillEffect(skillID)) {
            Effect effect = Effect.skillUse(skillID, chr.getLevel(), slv, 0);
            effect.setSkillUseInfo(skillUseInfo);
            chr.getField().broadcastPacket(UserRemote.effect(chr.getId(), effect), chr);
            Char copy = chr.getCopy();
            if (copy != null) {
                chr.write(UserRemote.effect(copy.getId(), effect));
            }
        }
        log.debug("SkillID: " + skillID);
        SixthJobSkills.onCast(chr, skillID, slv); // its hits come as attacks
        if (chr.isDebugMode()) {
            chr.chatMessage(ChatType.Mob, "SkillID: " + skillID);
        }
        applySkill(chr, inPacket, skillID, slv, skillUseInfo);
        return true;
    }

    private static final Supplier<Set<Integer>> MOVE_ONLY_SKILLS = DataTable.cached("move-only-skills-272",
            t -> t.rows().stream().map(r -> r.i("skill")).collect(Collectors.toUnmodifiableSet()));

    /**
     * SkillLimit refuses every cast; MoveSkillOnly refuses all but the movement skills (move-only-skills-272.tsv). The
     * v272 sender (0x14592a630) never tests MoveSkillOnly, and GMS charges the MP of the movement skills cast there
     * (Lethe Teleport and Ascend in maps 910001000, 262010001 and 693100005).
     */
    static boolean refusesCast(Field field, int skillId) {
        if (forbidsSkills(field)) {
            return true;
        }
        return checksFieldLimit(field) && (field.getInfo().getFieldLimit() & FieldOption.MoveSkillOnly.getVal()) > 0
                && !MOVE_ONLY_SKILLS.get().contains(skillId);
    }

    static boolean forbidsSkills(Field field) {
        return checksFieldLimit(field) && (field.getInfo().getFieldLimit() & FieldOption.SkillLimit.getVal()) > 0;
    }

    private static boolean checksFieldLimit(Field field) {
        return GameConstants.getMaplerunnerField(field.getId()) == -1 && !FieldConstants.isBypassFieldLimitCheckField(field.getId());
    }

    /**
     * A toggle that was on at logout, cast again at login as its key would be: the same HEXA mapping and party reach,
     * without the cost, the cooldown or the cast effect (GMS sends only the stats at login), in the mode it had.
     *
     * @return false when the field allows no skills
     */
    public static boolean castToggleAtLogin(Char chr, int skillID, int slv, int keptMode) {
        if (chr.getField() == null || (refusesCast(chr.getField(), skillID) && !SpecterBlast.isChampionSkill(chr, skillID))) {
            return false;
        }
        SkillUseInfo skillUseInfo = new SkillUseInfo();
        skillUseInfo.skillID = skillID;
        skillUseInfo.slv = slv;
        skillUseInfo.keptMode = keptMode;
        applySkill(chr, new InPacket(), skillID, slv, skillUseInfo);
        return true;
    }

    /** What a paid skill key cast changes: a HEXA boost runs as its base skill, a party skill reaches the party. */
    static void applySkill(Char chr, InPacket inPacket, int skillID, int slv, SkillUseInfo skillUseInfo) {
        Job sourceJobHandler = chr.getJobHandler();
        if (sourceJobHandler == null) {
            ErrorLogger.logAsClientError(String.format("Unknown Job Handler for character %d with jobId %d", chr.getId(), chr.getJob()));
        }
        // a HEXA-boosted 5th job skill without its own handling runs as the skill it replaces
        int handlerSkillId = SkillConstants.getHexaBoostBaseSkill(skillID);
        int handlerSlv = slv;
        int learnedSkillId = SkillConstants.getHexaBoostLearnedSkill(handlerSkillId);
        if (handlerSkillId != skillID && chr.hasSkill(learnedSkillId)) {
            handlerSlv = chr.getSkillLevel(learnedSkillId);
            skillUseInfo.skillID = handlerSkillId;
            skillUseInfo.slv = handlerSlv;
        } else {
            handlerSkillId = skillID;
        }
        SkillInfo si = SkillData.getSkillInfoById(skillID);
        if (chr.getParty() != null
                && si != null
                && (SkillConstants.isMassSpellSkill(skillID) && !sourceJobHandler.handlesOwnPartyTargets(handlerSkillId)
                && si.getRects().size() > 0)
        ) {
            Rect r = si.getFirstRect();
            if (r != null) {
                Rect rectAround = chr.getRectAround(r);
                for (PartyMember pm : chr.getParty().getOnlineMembers()) {
                    if (pm.getChr() != null
                            && chr.isInSameField(pm.getChr())
                            && rectAround.hasPositionInside(pm.getChr().getPosition())) {
                        Char ptChr = pm.getChr();
                        Effect effect = Effect.skillAffected(skillID, slv, 0);
                        if (ptChr != chr) { // Caster shouldn't get the Affected Skill Effect
                            chr.getField().broadcastPacket(
                                    UserRemote.effect(ptChr.getId(), effect), ptChr);
                            ptChr.write(UserPacket.effect(effect));
                        }
                        sourceJobHandler.handleSkill(chr, ptChr.getTemporaryStatManager(), handlerSkillId, handlerSlv, inPacket, skillUseInfo);
                    }
                }
            }
        } else {
            castOnSelf(chr, sourceJobHandler, handlerSkillId, handlerSlv, inPacket, skillUseInfo);
        }
    }

    /** The part of a cast that changes the caster: the job handler, then the WZ buff when the handler put none. */
    private static void castOnSelf(Char chr, Job jobHandler, int skillId, int slv, InPacket inPacket, SkillUseInfo skillUseInfo) {
        int puts = chr.getTemporaryStatManager().getPutCount();
        // job handlers read the skill info of learned skills only; a HEXA-boosted one counts as learned with
        // its boost node (Char.getSkill), without it the handlers are skipped
        if (!SkillConstants.isHexaBoostSkill(skillId) || chr.hasSkill(skillId)) {
            jobHandler.handleSkill(chr, chr.getTemporaryStatManager(), skillId, slv, inPacket, skillUseInfo);
        } else {
            log.warn(String.format("Character %d used unlearned skill %d; job handler skipped", chr.getId(), skillId));
        }
        if (chr.getTemporaryStatManager().getPutCount() == puts) {
            SkillBuffs.giveUnhandledIndieBuff(chr, skillId, slv);
        }
        SkillBuffs.giveSummonBuffIcon(chr, skillId, slv);
        chr.keepStacksFullOnCdBypass(skillId);
    }

    /** Lure Beacon's installed position follows the common use info, even when option bit 4 is clear. */
    static void decodePlacementTail(int skillId, boolean posRead, SkillUseInfo info, InPacket packet) {
        if (skillId == WildHunter.LURE_BEACON) {
            // 272 0x14121a100 lists it with the summons that send short x/y and facing here, offset and map-clamped
            info.targetPosition = packet.decodePosition();
            info.isLeft = packet.decodeByte() != 0;
        } else if (posRead) {
            packet.decodePosition();
        }
    }


    @Handler(op = InHeader.USER_THROW_GRENADE)
    public static void handleUserThrowGrenade(Char chr, InPacket inPacket) {
        SkillUseInfo skillUseInfo = new SkillUseInfo();

        inPacket.decodeInt(); // v271: new leading int (-1 so far)
        Position pos = inPacket.decodePositionInt();
        Position pos2 = inPacket.decodePositionInt();
        int keyDown = inPacket.decodeInt();
        int skillID = inPacket.decodeInt();
        int bySummonedID = inPacket.decodeInt(); // slv according to ida, but let's just take that server side
        boolean left = inPacket.decodeByte() != 0;
        int attackSpeed = inPacket.decodeInt();
        int grenadeID = inPacket.decodeInt();
        if (chr.isSkillOfAnotherJob(skillID)) {
            log.warn("Character {} threw a grenade of skill {}, which is not of its job", chr.getId(), skillID);
            return;
        }
        Skill skill = chr.getSkill(SkillConstants.getLinkedSkill(skillID));
        int slv = skill == null ? 0 : skill.getCurrentLevel();
        SkillInfo actualSkillIdSI = SkillData.getSkillInfoById(SkillConstants.getActualSkillIDfromSkillID(skillID));

        if (chr.payForSkill(skillID, slv, new AttackInfo(), skillUseInfo, SkillUseSource.ThrowGrenadeRequest)) {
            chr.getField().broadcastPacket(UserRemote.throwGrenade(chr.getId(), grenadeID, pos, keyDown, skillID,
                    bySummonedID, slv, left, attackSpeed), chr);
            Job jobHandler = chr.getJobHandler();
            jobHandler.handleSkill(chr, chr.getTemporaryStatManager(), skillID, (byte) slv, inPacket, skillUseInfo);
            chr.keepStacksFullOnCdBypass(skillID);
        }

        var copy = chr.getCopy();
        if (copy != null) {
            chr.write(UserRemote.throwGrenade(copy.getId(), Util.getRandom(10000), pos, keyDown, skillID,
                    bySummonedID, slv, left, attackSpeed));
        }
    }

    @Handler(op = InHeader.USER_DESTROY_GRENADE)
    public static void handleUserDestroyGrenade(Char chr, InPacket inPacket) {
        int grenadeID = inPacket.decodeInt();
        byte unk = inPacket.decodeByte();
        int skillID = inPacket.decodeInt();
        chr.getField().broadcastPacket(UserRemote.destroyGrenade(chr.getId(), grenadeID, skillID), chr);
    }

    @Handler(op = InHeader.USER_B2_BODY_REQUEST)
    public static void handleB2BodyRequest(Char chr, InPacket inPacket) { // TODO  turn the 'friction' switch off, once I find it..
        short requestType = inPacket.decodeShort();
        int chrId = inPacket.decodeInt();

        switch (requestType) {
            case 0:
                byte unk1 = inPacket.decodeByte();
                int b2BodyId = inPacket.decodeInt();
                byte type = inPacket.decodeByte();
                Position position = inPacket.decodePosition();
                short nRadius = 0;
                short fRadius = 0;
                if (type == 5) {
                    nRadius = inPacket.decodeShort();
                    fRadius = inPacket.decodeShort();
                }
                short scale = inPacket.decodeShort();
                int skillId = inPacket.decodeInt();
                int slv = inPacket.decodeShort();
                short unk2 = inPacket.decodeShort(); // 0 encoded
                int duration = inPacket.decodeInt(); // in MS
                short unk3 = inPacket.decodeShort(); // 10 encoded

                B2Body b2Body = new B2Body(chr, b2BodyId, type, position, nRadius, fRadius, scale, skillId, slv, duration);
                chr.write(UserLocal.b2BodyResult(requestType, b2Body));
                chr.write(UserLocal.b2BodyResultNew(requestType, b2Body));
                break;
            case 3:
                b2BodyId = inPacket.decodeInt();
                skillId = inPacket.decodeInt();
                slv = inPacket.decodeInt();
                int maxSpeedX = inPacket.decodeInt();
                int maxSpeedY = inPacket.decodeInt();
                b2Body = new B2Body(chr, b2BodyId, skillId, slv, maxSpeedX, maxSpeedY);
                chr.write(UserLocal.b2BodyResult(requestType, b2Body));
                break;
            case 4:
                // v265: body, pos, base pos, skill, left, byte, 4 ints, byte, 3 shorts, then a per-skill part;
                // the max speeds are the last two ints
                if (inPacket.getUnreadAmount() < 41) {
                    break;
                }
                b2BodyId = inPacket.decodeInt();
                position = inPacket.decodePosition();
                inPacket.decodePosition(); // base position
                skillId = inPacket.decodeInt();
                boolean left = inPacket.decodeByte() != 0;
                unk1 = inPacket.decodeByte(); // 0 encoded
                inPacket.decodeArr(16);
                inPacket.decodeByte();
                slv = inPacket.decodeShort();
                if (chr.getSkillLevel(skillId) > 0) {
                    slv = chr.getSkillLevel(skillId);
                }
                unk2 = inPacket.decodeShort();
                unk3 = inPacket.decodeShort();
                // a per-skill part, then the two max speeds and an int -1
                int perSkill = inPacket.getUnreadAmount() - B2BODY_SPEED_TAIL;
                inPacket.skip(perSkill);
                maxSpeedX = perSkill >= 0 ? inPacket.decodeInt() : 0;
                maxSpeedY = perSkill >= 0 ? inPacket.decodeInt() : 0;
                inPacket.skip(inPacket.getUnreadAmount());
                b2Body = new B2Body(chr, b2BodyId, skillId, slv, maxSpeedX, maxSpeedY);
                b2Body.setPosition(position);
                chr.write(UserLocal.b2BodyResultNew(requestType, b2Body));
                break;
            case 5:
                // Lotus Bouncing Ball Leaving sends  B2BodyRequest type 5
                //
                break;
            default:
                log.debug(String.format("Unhandled B2Body Request Type: %d", requestType));
                break;
        }
    }

    /** USER_B2_BODY_REQUEST type 4 ends with the two max speeds and an int -1. */
    private static final int B2BODY_SPEED_TAIL = 3 * Integer.BYTES;

    @Handler(op = InHeader.USER_SKILL_PREPARE_START)
    public static void handleUserSkillPrepareStart(Char chr, InPacket inPacket) {
        // v271 (client 0x1455c2860): 4 new, 4 skill, 4 slv, skill-use info, 1 4, 2 action|left, 1 speed, 4, 4 tick
        SkillUseInfo sui = new SkillUseInfo();
        inPacket.decodeInt();
        int skillID = inPacket.decodeInt();
        sui.skillID = skillID;
        sui.slv = inPacket.decodeInt();

        new UserSkillUseInfo(sui).decode(inPacket);
        inPacket.decodeByte();
        inPacket.decodeInt();
        short attackActionAndLeft = inPacket.decodeShort();
        sui.isLeft = ((attackActionAndLeft >>> 15) & 1) != 0;
        sui.attackAction = (short) (attackActionAndLeft & 0x7FFF);
        sui.attackSpeed = inPacket.decodeByte();
        inPacket.decodeInt();
        int curTime = inPacket.decodeInt();
        if (chr.isSkillOfAnotherJob(skillID)) {
            log.warn("Character {} started preparing skill {}, which is not of its job", chr.getId(), skillID);
            return;
        }

        if (SkillConstants.isKeyDownSkill(skillID)) {
            log.debug(String.format("Start skill prepare  |  SkillId = %d", skillID));

            TemporaryStatManager tsm = chr.getTemporaryStatManager();
            Option o1 = new Option();
            if (skillID == Evan.DRAGON_MASTER_2) {
                o1.nOption = 0;
                o1.rOption = skillID;
                tsm.putCharacterStatValue(KeyDownMoving, o1);
            } else if (SkillConstants.isKeydownAreaMovingSkill(skillID)) {
                o1.nOption = 16;
                o1.rOption = skillID;
                tsm.putCharacterStatValue(KeyDownAreaMoving, o1);
            }
            tsm.sendSetStatPacket();

            chr.getJobHandler().handleKeyDownSkill(chr, skillID, inPacket);
            KeyDownSkillInfo kdsi = KeyDownSkillInfo.getBy(sui.skillID, sui.slv, sui.isLeft, sui.attackAction, sui.attackSpeed, chr.getPosition());
            chr.setKeyDownSkillInfo(kdsi);
            chr.getField().broadcastPacket(UserRemote.skillPrepare(chr, kdsi), chr);
            if (chr.getCopy() != null) {
                chr.write(UserRemote.skillPrepare(chr.getCopy(), kdsi));
            }
        } else {
            chr.getJobHandler().handleSkillPrepareStart(chr, skillID, sui);
        }
        chr.startCooldownsOn(skillID, SkillCooldownStart.Trigger.prepare);
    }

    @Handler(ops = {InHeader.USER_SKILL_PREPARE_STOP})
    public static void handleUserSkillPrepareStop(Char chr, InPacket inPacket, InHeader header) {
        TemporaryStatManager tsm = chr.getTemporaryStatManager();
        Field field = chr.getField();
        if (!FieldConstants.isBypassFieldLimitCheckField(field.getId()) && (field.getInfo().getFieldLimit() & FieldOption.SkillLimit.getVal()) > 0
                || (field.getInfo().getFieldLimit() & FieldOption.MoveSkillOnly.getVal()) > 0) {
            chr.dispose();
            return;
        }
        int skillId = inPacket.decodeInt();
        boolean bool = inPacket.getUnreadAmount() > 0 && inPacket.decodeByte() != 0; // unk; the reference reads only the id

        if (skillId == HoYoung.DREAM_GARDEN && chr.hasSkillOnCooldown(HoYoung.DREAM_GARDEN)) {
            return;
        }

        if (SkillConstants.isKeyDownSkill(skillId)) {
            chr.setKeyDownSkillInfo(null);
            chr.getJobHandler().handleCancelKeyDownSkill(chr, SkillConstants.getCorrectCooltimeSkillID(skillId));
            chr.getField().broadcastPacket(UserRemote.skillCancel(chr.getId(), skillId), chr);
            log.debug(String.format("Stop skill keydown  |  SkillId = %d", skillId));
        }

        chr.getJobHandler().handleSkillPrepareStop(chr, skillId, new SkillUseInfo());
        chr.startCooldownsOn(skillId, SkillCooldownStart.Trigger.release);
    }

    @Handler(op = InHeader.USER_SKILL_KEYDOWN_STOP)
    public static void handleUserSkillKeydownStop(Char chr, InPacket inPacket) {
    }

    /**
     * The client's own key-down state (CUserLocal +0xb5a4), reported on start and end; no reply is expected.
     * Start: x, y. End: reason (0 from most callers, 1 and 2 from a few). Stat-driven key-downs (Phoenix Drive,
     * Dimensional Sword: index 443) start without a start packet and end when the stat is gone.
     */
    @Handler(op = InHeader.USER_KEYDOWN_SKILL_STATE)
    public static void handleUserKeyDownSkillState(Char chr, InPacket inPacket) {
        if (inPacket.getUnreadAmount() < 12) {
            return;
        }
        int mode = inPacket.decodeInt();
        int skillId = inPacket.decodeInt();
        if (mode == 0 && inPacket.getUnreadAmount() >= 8) {
            int x = inPacket.decodeInt();
            int y = inPacket.decodeInt();
            log.debug(String.format("[KeyDown] %s starts %d at (%d, %d)", chr.getName(), skillId, x, y));
        } else if (mode == 1) {
            int reason = inPacket.decodeInt();
            log.debug(String.format("[KeyDown] %s ends %d, reason %d", chr.getName(), skillId, reason));
        }
    }

    @Handler(op = InHeader.USER_KEY_DOWN_AREA_MOVING)
    public static void handleUserKeyDownAreaMoving(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        List<Byte> movePaths = new ArrayList<>();
        int length = inPacket.decodeByte();
        for (int i = 0; i < length; i++) {
            movePaths.add(inPacket.decodeByte());
        }

        field.broadcastPacket(UserRemote.keyDownAreaMovingPath(chr, movePaths), chr);
    }

    @Handler(op = InHeader.MATRIX_UPDATE_REQUEST)
    public static void handleMatrixUpdateRequest(Char chr, InPacket inPacket) {
        if (net.swordie.ms.ServerSettings.getBoolean("test.v271Matrix", true)) {
            net.swordie.ms.client.character.skills.vmatrix.V271Matrix.handleRequest(chr, inPacket);
            return;
        }
        List<MatrixRecord> mrs = chr.getSortedMatrixRecords();
        int typeVal = inPacket.decodeInt();
        MatrixUpdateRequest type = MatrixUpdateRequest.getByVal(typeVal);
        if (type == null) {
            log.error(String.format("Unknown matrix update request type %d", typeVal));
            return;
        }
        switch (type) {
            case Activate: //
                int nodeId = inPacket.decodeInt();
                int otherNodeId = inPacket.decodeInt(); // if there's a node already on the Position
                int otherNodeId_toPos = inPacket.decodeInt(); // toPosition of the nodeID that will be force moved
                int pos = inPacket.decodeInt();
                boolean byDrag = inPacket.decodeByte() != 0; // by Dragging Node with the Cursor
                if (nodeId >= mrs.size() || (pos >= 0 && !chr.isMatrixSlotOpen(pos))) {
                    return;
                }
                if (!byDrag && pos < 0) {
                    pos = chr.getFirstOpenMatrixSlot(); // Check  Locked Slots
                }
                if (pos == -1337) {
                    chr.chatMessage("You have no empty node slots.");
                    return;
                }
                MatrixRecord mr = mrs.get(nodeId);
                if (!mr.isActive()) {
                    // Check if new position is filled by another Node.
                    if (otherNodeId >= 0) {
                        MatrixRecord oldMR = mrs.get(otherNodeId);
                        if (oldMR != null) {
                            if (otherNodeId_toPos < 0) {
                                oldMR.addSkillsToChar(chr, true);
                            }
                            oldMR.setPosition(otherNodeId_toPos);
                        }
                    }

                    mr.activate(chr, pos);
                    chr.write(WvsContext.matrixUpdate(chr, true, typeVal, nodeId));
                }
                break;
            case Deactivate: //
                nodeId = inPacket.decodeInt();
                pos = inPacket.decodeInt();
                if (nodeId >= 0 && nodeId < mrs.size()) {
                    mr = mrs.get(nodeId);
                    if (mr.isActive()) {
                        mr.addSkillsToChar(chr, true);
                        mr.setPosition(pos);
                        chr.write(WvsContext.matrixUpdate(chr, true, typeVal, nodeId));
                    }
                }
                break;
            case Enhance: //
                int upgradePos = inPacket.decodeInt();
                int size = inPacket.decodeInt();
                mr = mrs.get(upgradePos);
                Set<MatrixRecord> removeMrs = new HashSet<>();
                for (int i = 0; i < size; i++) {
                    pos = inPacket.decodeInt();
                    if (pos >= 0 && pos < mrs.size()) {
                        MatrixRecord mr2 = mrs.get(pos);
                        if (!mr2.isActive() && mr2 != mr && (mr2.getIconID() == mr.getIconID()
                                || mr2.getIconID() == NodestoneModule.EXPERIENCE_NODE)) {
                            removeMrs.add(mr2);
                        }
                    }
                }
                int exp = 0;
                int oldSlv = mr.getSlv();
                removeMrs.forEach(chr::removeMatrixRecord);
                for (MatrixRecord removeMr : removeMrs) {
                    VNodeInfo used = VCoreData.getNodeInfo(removeMr);
                    exp += used == null ? 0 : used.getExpEnforce();
                }
                mr.setExp(mr.getExp() + exp);
                VNodeInfo vni = VCoreData.getNodeInfo(mr);
                if (mr.isActive()) {
                    mr.addSkillsToChar(chr, true);
                }
                while (vni != null && mr.getExp() >= vni.getNextExp() && mr.getSlv() < mr.getMaxLevel()) {
                    mr.setExp(mr.getExp() - vni.getNextExp());
                    mr.setSlv(Math.min(mr.getMaxLevel(), mr.getSlv() + 1));
                    vni = VCoreData.getNodeInfo(mr);
                }
                if (mr.isActive()) {
                    mr.addSkillsToChar(chr, false);
                }
                chr.write(WvsContext.nodeEnhanceResult(upgradePos, exp, oldSlv, mr.getSlv()));
                chr.write(WvsContext.matrixUpdate(chr, true, typeVal, -1));
                break;
            case Disassemble: //
                pos = inPacket.decodeInt();
                if (pos >= 0 && pos < mrs.size()) {
                    mr = mrs.get(pos);
                    if (!mr.isActive() || !mr.isLocked()) {
                        VNodeInfo info = VCoreData.getNodeInfo(mr);
                        int shards = info == null ? 0 : info.getExtract();
                        chr.addNodeShards(shards);
                        chr.removeMatrixRecord(mr);
                        chr.write(WvsContext.nodeDisassembleResult(shards));
                        chr.write(WvsContext.matrixUpdate(chr, true, typeVal, -1));
                    } else {
                        chr.chatMessage("Cannot disassemble a node that is inactive or locked.");
                    }
                }
                break;
            case DisassembleGroup: //
                size = inPacket.decodeInt();
                removeMrs = new HashSet<>();
                int shards = 0;
                for (int i = 0; i < size; i++) {
                    pos = inPacket.decodeInt();
                    if (pos >= 0 && pos < mrs.size()) {
                        mr = mrs.get(pos);
                        if (!mr.isActive() && !mr.isLocked()) {
                            removeMrs.add(mr);
                            VNodeInfo info = VCoreData.getNodeInfo(mr);
                            shards += info == null ? 0 : info.getExtract();
                        }
                    }
                }
                chr.addNodeShards(shards);
                removeMrs.forEach(chr::removeMatrixRecord);
                chr.write(WvsContext.nodeDisassembleResult(shards));
                chr.write(WvsContext.matrixUpdate(chr, true, typeVal, 0));
                break;
            case CraftNode: //
                int iconID = inPacket.decodeInt();
                int quantity = inPacket.decodeInt();
                if (quantity < 1 || quantity > 99) {
                    chr.boxMessage("Invalid quantity.");
                    return;
                }
                int shardCost = GameConstants.getNodeCreateShardCost(iconID) * quantity;
                List<VCoreInfo> infos = new ArrayList<>(VCoreData.getPossibilitiesByJob(chr.getJob()));
                VCoreInfo vci = Util.findWithPred(infos, v -> v.getIconID() == iconID);
                if (vci == null) {
                    chr.boxMessage("Use a node from your own job.");
                    return;
                }
                if (shardCost > chr.getNodeShards()) {
                    chr.boxMessage("You don't have enough node shards.");
                    return;
                }
                mr = null;
                for (int i = 0; i < quantity; i++) {
                    infos = new ArrayList<>(VCoreData.getPossibilitiesByJob(chr.getJob()));
                    infos.remove(Util.findWithPred(infos, v -> v.getIconID() == vci.getIconID()));

                    mr = new MatrixRecord(chr);
                    mr.setIconID(vci.getIconID());
                    mr.setMaxLevel(vci.getMaxLevel());
                    mr.setSkillID1(vci.getSkillID());
                    mr.setSlv(1);
                    if (vci.isEnforce()) {
                        for (int j = 0; j < 2; j++) {
                            VCoreInfo randVci = Util.getRandomFromCollection(infos.stream().filter(VCoreInfo::isEnforce).collect(Collectors.toList()));
                            infos.remove(randVci);
                            switch (j) {
                                case 0:
                                    mr.setSkillID2(randVci.getSkillID());
                                    break;
                                case 1:
                                    mr.setSkillID3(randVci.getSkillID());
                                    break;
                            }
                        }
                    }
                    chr.addMatrixRecord(mr);
                }
                chr.addNodeShards(-shardCost);
                chr.write(WvsContext.nodeCraftResult(mr, quantity));
                chr.write(WvsContext.matrixUpdate(chr, true, typeVal, 0));
                break;
            case Swap: //
                int switcherId = inPacket.decodeInt(); // the main node that is dragged
                int switchedId = inPacket.decodeInt(); // one that is automatically swapped as well
                int fromPos = inPacket.decodeInt();
                int toPos = inPacket.decodeInt();

                if (switcherId >= 0 && switcherId < mrs.size() && chr.isMatrixSlotOpen(toPos)
                        && (switchedId < 0 || chr.isMatrixSlotOpen(fromPos))) {
                    mr = mrs.get(switcherId);
                    mr.addSkillsToChar(chr, true); // remove Skill
                    mr.setPosition(toPos);
                    mr.addSkillsToChar(chr, false); // add Skill
                    if (switchedId >= 0 && switchedId < mrs.size()) {
                        MatrixRecord otherMr = mrs.get(switchedId);
                        otherMr.addSkillsToChar(chr, true); // remove Skill
                        otherMr.setPosition(fromPos);
                        otherMr.addSkillsToChar(chr, false); // add Skill
                    }
                    chr.write(WvsContext.matrixUpdate(chr, true, typeVal, switcherId));
                }
                break;

            case EnhanceSlot: //
                int slotPos = inPacket.decodeInt();
                inPacket.decodeInt(); // -1
                if ((slotPos >= 0 && slotPos < GameConstants.MAX_NODE_SLOTS) && (chr.getAvailableMatrixPoints() > 0)) {
                    MatrixSlot ms = chr.getMatrixSlotByPosition(slotPos);
                    mr = chr.getMatrixRecordByPosition(slotPos);
                    if (ms != null) {
                        if (mr != null) {
                            mr.addSkillsToChar(chr, true); // remove Skill
                        }
                        ms.setEnhancementLv(Math.min(ms.getEnhancementLv() + 1, 5));
                        if (mr != null) {
                            mr.addSkillsToChar(chr, false); // add Skill
                        }
                    }
                }
                chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
                break;
            case EnhanceReset: //
                int cost = 1000000; // hardcode-ok
                if (chr.getMoney() >= cost) {
                    chr.resetMatrixSlotEnhancements();
                    chr.deductMoney(cost, ProgressionLog.Sink.FEES);
                }
                chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
                break;
            case ExpandSlot:
                slotPos = inPacket.decodeInt();
                inPacket.decodeInt(); // -1

                // slotExpansionMeso: by level, 0 = a slot that opens within the next 5 levels, 1 = later
                if (slotPos < 0 || slotPos >= GameConstants.MAX_NODE_SLOTS) {
                    chr.write(WvsContext.exclRequest());
                    return;
                }
                int nReqLevel = GameConstants.REQ_LV_BY_MATRIX_SLOT_POS[slotPos];
                int nLevelGap = nReqLevel - chr.getLevel();
                MatrixSlot ms = chr.getMatrixSlotByPosition(slotPos);
                long purchased = chr.getMatrixSlots().stream().filter(MatrixSlot::isUnlockedByPurchase).count();
                Long mesoCost = VCoreData.getMesoCostOrNull(chr.getLevel(), nLevelGap <= GameConstants.MATRIX_EXTEND_LEVEL ? 0 : 1);
                if (ms == null || ms.isUnlockedByPurchase() || nLevelGap <= 0 || mesoCost == null
                        || purchased >= GameConstants.MATRIX_MAX_PURCHASED_SLOTS || chr.getMoney() < mesoCost) {
                    chr.write(WvsContext.exclRequest());
                    return;
                }
                ms.setUnlockedByPurchase(true);
                chr.deductMoney(mesoCost, ProgressionLog.Sink.FEES);
                chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
                break;

            case LockRecord:
            case UnlockRecord:
                var recordId = inPacket.decodeInt();
                if (recordId < 0 || recordId >= mrs.size()) {
                    chr.chatMessage("Could not find that node.");
                    chr.write(WvsContext.exclRequest());
                    return;
                }

                var record = mrs.get(recordId);
                record.setLocked(!record.isLocked());
                chr.write(WvsContext.matrixUpdate(chr, false, 0, 0));
                break;
            default:
                log.error(String.format("Unhandled matrix update request type %s", type));
        }
    }

    @Handler(op = InHeader.MATRIX_CRAFT_NODESTONE_REQUEST)
    public static void handleMatrixCraftNodestoneRequest(Char chr, InPacket inPacket) {
        // the V Matrix window sends this anywhere; Archelle needn't be in the map
        Npc npc = (Npc) chr.getField().getLifeByTemplateId(GameConstants.ARCHELLE_NPC); // Archelle
        chr.getScriptManager().startScript(GameConstants.ARCHELLE_NPC, npc == null ? 0 : npc.getObjectId(), "craft_nodestone", ScriptType.Npc);
    }

    @Handler(op = InHeader.NODESTONE_BULK_USE_REQUEST)
    public static void handleNodestoneBulkUseRequest(Char chr, InPacket inPacket) {
        int group = inPacket.decodeInt();
        int count = inPacket.decodeInt();
        NodestoneModule.openBulk(chr, group, count);
    }

    @Handler(op = InHeader.SHOOT_OBJECT_CREATE_REQUEST)
    public static void handleShootObjectCreateRequest(Char chr, InPacket inPacket) {
        SkillUseInfo skillUseInfo = new SkillUseInfo();

        ShootObjectSkillInfo shootObjectSkillInfo = new ShootObjectSkillInfo(chr);

        shootObjectSkillInfo.setRequestKey(inPacket.decodeInt()); // v271, GMS -1; echoed in the reply
        shootObjectSkillInfo.setSkillId(inPacket.decodeInt());
        shootObjectSkillInfo.setSlv(inPacket.decodeInt());

        skillUseInfo.skillID = shootObjectSkillInfo.getSkillId();
        skillUseInfo.slv = shootObjectSkillInfo.getSlv();
        new UserSkillUseInfo(skillUseInfo).decode(inPacket); // its varint is the byte before the action

        shootObjectSkillInfo.setAction(inPacket.decodeInt()); // action
        shootObjectSkillInfo.setActionSpeed(inPacket.decodeInt()); // action Speed
        // v265 order (client writer, reference server): byte, projectile item + position, byte, int,
        // byte, byte, position, extra block, 8 ints, then the objects
        shootObjectSkillInfo.setUnknownByte(inPacket.decodeByte());
        shootObjectSkillInfo.setProjectileItemId(inPacket.decodeInt());
        shootObjectSkillInfo.setProjectileItemPosition(inPacket.decodeInt());
        inPacket.decodeByte();
        inPacket.decodeInt();
        inPacket.decodeByte();
        inPacket.decodeByte();
        shootObjectSkillInfo.setPosition(inPacket.decodePosition());

        shootObjectSkillInfo.setEncodeExtra(inPacket.decodeByte() != 0);
        if (shootObjectSkillInfo.isEncodeExtra()) {
            ShootObjectRequest.decodeRecord(inPacket, shootObjectSkillInfo);
        }
        for (int i = 0; i < 8; i++) {
            inPacket.decodeInt();
        }

        int loopSize = inPacket.decodeInt();
        for (int i = 0; i < loopSize; i++) {
            ShootObject shootObject = new ShootObject(chr, inPacket);
            shootObjectSkillInfo.getShootObjects().add(shootObject);
        }

        if (!chr.getJobHandler().useShootObjAmmo(chr, shootObjectSkillInfo)) {
            return;
        }
        if (chr.payForSkill(skillUseInfo.skillID, skillUseInfo.slv, new AttackInfo(), skillUseInfo, SkillUseSource.ShootObjCreateRequest)) {
            Job jobHandler = chr.getJobHandler();
            jobHandler.handleShootObj(chr, shootObjectSkillInfo);
            chr.keepStacksFullOnCdBypass(skillUseInfo.skillID);
            Events.onShootObject(chr, skillUseInfo.skillID);

            chr.write(UserLocal.shootObjectCreated(shootObjectSkillInfo));
            chr.getField().broadcastPacket(UserRemote.shootObject(shootObjectSkillInfo), chr);
            if (chr.getCopy() != null) {
                shootObjectSkillInfo.setChr(chr.getCopy());
                chr.write(UserRemote.shootObject(shootObjectSkillInfo));
            }
        }
    }

    @Handler(op = InHeader.MAKING_SKILL_REQUEST)
    public static void handleMakingSkillRequest(Char chr, InPacket inPacket) {
        var typeVal = inPacket.decodeInt();
        var requestTypes = MakingSkillRequestType.values();
        if (typeVal < 0 || typeVal >= requestTypes.length) {
            chr.chatMessage("Unknown profession request.");
            return;
        }

        var type = requestTypes[typeVal];
        switch (type) {
            case MakeRecipe:
                int recipeID = inPacket.decodeInt();
                SkillHandlerModule.handleMakeRecipe(chr, recipeID);
                break;
            case Extract:
                EquipExtraction.handle(chr, inPacket);
                break;
            case Fuse:
                // Mode 2 is confirmed in the v271 client, but its pair-of-equips payload
                // has not yet been decoded. Never consume inventory items on an inferred
                // layout. Opt in locally to a bounded sample when testing the client.
                if (ServerSettings.getBoolean("test.professions.logFusion", false)) {
                    String payload = inPacket.toString();
                    log.info("[Professions] v271 fusion request ({} bytes): {}",
                            inPacket.getUnreadAmount(), payload.substring(0, Math.min(payload.length(), MAX_LOGGED_FUSION_CHARS)));
                }
                chr.chatMessage("Equipment fusion is not available yet.");
                break;
            default:
                log.error("Unhandled MakingSkillRequestType " + type);
                break;
        }
    }


    @Handler(op = InHeader.SHOOT_OBJECT_EXPLODE_REQUEST)
    public static void handleShootObjectExplodeRequest(Char chr, InPacket inPacket) {
        int size = inPacket.decodeInt();
        List<Integer> shootObjectIdList = new ArrayList<>();
        for (int i = 0; i < size && inPacket.getUnreadAmount() >= 4; i++) {
            shootObjectIdList.add(inPacket.decodeInt());
        }

        if (JobConstants.isFirePoison(chr.getJob()) && chr.hasSkill(FirePoison.POISON_NOVA)) {
            ((FirePoison) chr.getJobHandler()).setExplodeShootObjList(shootObjectIdList);
        }
    }

    @Handler(op = InHeader.LINK_SKILL_REQUEST)
    public static void handleLinkSkillRequest(Char chr, InPacket inPacket) {
        // v265 (0x141e06570..07340): int type, byte preset; 0 = save the preset (int n, n link ids), 1 = apply the
        // preset, 2 = add a link to it, 3 = remove one (int link id each)
        int type = inPacket.decodeInt();
        int preset = inPacket.decodeByte();
        List<Integer> ids = new ArrayList<>();
        if (type == 0) {
            int n = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
            for (int i = 0; i < n && i < 64 && inPacket.getUnreadAmount() >= 4; i++) {
                ids.add(inPacket.decodeInt());
            }
        } else if ((type == 2 || type == 3) && inPacket.getUnreadAmount() >= 4) {
            ids.add(inPacket.decodeInt());
        }
        LinkSkillsModule.handleRequest(chr, type, preset, ids);
    }

    @Handler(op = InHeader.USER_CREATE_AREA_DOT_REQUEST)
    public static void handleUserCreateAreaDoTRequest(Char chr, InPacket inPacket) {
        inPacket.decodeInt(); // unk
        int skillId = inPacket.decodeInt();
        int unk = inPacket.decodeInt(); // unk

        short loopSize = inPacket.decodeShort();
        for (int i = 0; i < loopSize; i++) {
            Rect rect = inPacket.decodeIntRect();
        }
        // the client's reply to CREATE_AREA_DOT_INFO (0x1454b7150), which GMS sends for Return Flame's tile only
        if (skillId != Evan.RETURN_FLAME_TILE) {
            log.warn("Character {} asked for an area DoT of skill {}, which this request is not for", chr.getId(), skillId);
            return;
        }
        int slv = chr.getSkillLevel(skillId);
        if (slv <= 0) {
            log.error(String.format("Character %d asked for area DoT of skill %d, which it has no level in.", chr.getId(), skillId));
            return;
        }
        chr.getJobHandler().handleSkill(chr, chr.getTemporaryStatManager(), skillId, slv, inPacket, new SkillUseInfo());
    }

    @Handler(op = InHeader.USER_CREATE_MULTI_AREA_DOT_REQUEST)
    public static void handleUserCreateMultiAreaDotRequest(Char chr, InPacket inPacket) {
        int skillId = inPacket.decodeInt();
        inPacket.decodeInt();
        int spots = inPacket.decodeInt();
        if (spots < 0 || spots > MAX_MULTI_AREA_DOT_RECTS) {
            log.warn("Character {} sent {} area spots for skill {}", chr.getId(), spots, skillId);
            return;
        }
        List<AreaDotRect> rects = new ArrayList<>();
        for (int i = 0; i < spots; i++) {
            int index = inPacket.decodeInt();
            int count = inPacket.decodeShort();
            if (count < 0 || rects.size() + count > MAX_MULTI_AREA_DOT_RECTS) {
                log.warn("Character {} sent {} rects for spot {} of skill {}", chr.getId(), count, index, skillId);
                return;
            }
            for (int j = 0; j < count; j++) {
                rects.add(new AreaDotRect(index, inPacket.decodeIntRect()));
                inPacket.decodeByte();
            }
        }
        if (chr.getJobHandler() instanceof Adele adele) {
            adele.createShards(skillId, rects);
        }
    }


}
