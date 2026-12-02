package net.swordie.ms.handlers.life;

import net.swordie.ms.client.Client;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.quest.Quest;
import net.swordie.ms.client.character.skills.temp.CharacterTemporaryStat;
import net.swordie.ms.client.jobs.cygnus.DawnWarrior;
import net.swordie.ms.client.jobs.nova.AngelicBuster;
import net.swordie.ms.client.jobs.resistance.Xenon;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.MobPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.connection.packet.UserRemote;
import net.swordie.ms.connection.packet.WvsContext;
import net.swordie.ms.connection.packet.field.DemianFieldPacket;
import net.swordie.ms.connection.packet.field.FieldPacket;
import net.swordie.ms.connection.packet.model.MessagePacket;
import net.swordie.ms.constants.BossConstants;
import net.swordie.ms.constants.FieldConstants;
import net.swordie.ms.constants.JobConstants;
import net.swordie.ms.constants.MobConstants;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.handlers.life.modules.MobModule;
import net.swordie.ms.life.AffectedArea;
import net.swordie.ms.life.AppearingFoothold;
import net.swordie.ms.life.DeathType;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.mob.EscortDest;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.life.mob.MobStat;
import net.swordie.ms.life.mob.MobTemporaryStat;
import net.swordie.ms.life.mob.boss.demian.stigma.DemianStigma;
import net.swordie.ms.life.mob.boss.demian.stigma.DemianStigmaIncinerateObject;
import net.swordie.ms.life.mob.boss.demian.stigma.StigmaDeliveryType;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSword;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSwordPath;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSwordPathIdx;
import net.swordie.ms.life.mob.boss.demian.sword.DemianFlyingSwordType;
import net.swordie.ms.life.mob.boss.will.WillModule;
import net.swordie.ms.life.mob.skill.MobSkill;
import net.swordie.ms.life.mob.skill.MobSkillID;
import net.swordie.ms.life.mob.skill.MobSkillModule;
import net.swordie.ms.life.mob.skill.MobSkillStat;
import net.swordie.ms.loaders.MobData;
import net.swordie.ms.loaders.QuestData;
import net.swordie.ms.loaders.SkillData;
import net.swordie.ms.loaders.containerclasses.MobInfo;
import net.swordie.ms.loaders.containerclasses.MobSkillInfo;
import net.swordie.ms.util.Position;
import net.swordie.ms.util.Rect;
import net.swordie.ms.util.Util;
import net.swordie.ms.util.container.Tuple;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldevents.timedfieldevents.elitechampions.IllusionFlowerEvent;
import net.swordie.ms.world.field.instance.instancehelper.boss.SerenInstanceHelper;
import net.swordie.ms.world.field.instance.instancehelper.boss.VonBonInstanceHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.List;
import java.util.concurrent.TimeUnit;

public class MobHandler {
    private static final int IFIA_ESCORT_MOB = 9300295;
    private static final int SECRET_CORRIDOR = 921140000;
    private static final int TRUE_CURSE_QUEST = 1560;
    private static final int IFIA_CORRIDOR_START_X = 1811;
    private static final int IFIA_CORRIDOR_END_X = -780;
    private static final int IFIA_CORRIDOR_Y = -139;
    private static final int WEALTHY_MERCHANTS_WAGON_MOB = 8230000;
    private static final int CHAOS_HEART_BOMB_MOB = 8920004;

    private static final Logger log = LogManager.getLogger();


    @Handler(op = InHeader.MOB_APPLY_CTRL)
    public static void handleMobApplyCtrl(Client c, InPacket inPacket) {
        // Mob controller logic is handled in char field enter/leaving, so this can be ignored for now.
        /*
        Char chr = c.getChr();
        Field field = chr.getField();
        int mobID = inPacket.decodeInt();
        Mob mob = (Mob) field.getLifeByObjectID(mobID);

        if (mob != null && field.getLifeToControllers().get(mob) == null) {
            // only update if there's no controller for the mob
            field.putLifeController(mob, chr);
            mob.notifyControllerChange(chr);
        }
        */
    }

    @Handler(op = InHeader.MOB_MOVE)
    public static void handleMobMove(Char chr, InPacket inPacket) {
        // CMob::GenerateMovePath (line 918 onwards)
        // Can be found in CMob::OnDoSkillOnHit (last sub)
        Field field = chr.getField();
        int objectID = inPacket.decodeInt();

        Life life = field.getLifeByObjectID(objectID);
        if (!(life instanceof Mob)) {
            // a mob this client still controls but the field no longer has: remove it from the client, unless it
            // just died (its leave went out with the death, and the client moves it while the death plays)
            if (!field.mobLeftRecently(objectID, System.currentTimeMillis())) {
                chr.write(MobPool.leaveField(objectID, DeathType.EXPLODE));
            }
            return;
        }

        Mob mob = (Mob) life;
        Char controller = field.getLifeToControllers().get(mob);

        MobMoveRequest request = MobMoveRequest.decode(inPacket);
        request.path().applyTo(mob);

        MobModule.processMobMove(chr, field, request.attack(), mob, controller, request.moveId(), request.path());
    }

    @Handler(op = InHeader.MOB_SKILL_DELAY_END)
    public static void handleMobSkillDelayEnd(Char chr, InPacket inPacket) {
        Life life = chr.getField().getLifeByObjectID(inPacket.decodeInt());
        if (!(life instanceof Mob)) {
            return;
        }
        Mob mob = (Mob) life;
        int skillID = inPacket.decodeInt();
        int slv = inPacket.decodeInt();
        int remainCount = 0; // only set in MobDelaySkill::UpdateSequenceMode
        if (inPacket.decodeByte() != 0) {
            remainCount = inPacket.decodeInt();
        }
        if (skillID == MobSkillID.Damage.getVal() && MobConstants.isZakumArm(mob.getTemplateId())) {
            chr.getField().broadcastPacket(FieldPacket.fieldEffect(FieldEffect.tremble(0)));
        }
        List<MobSkill> delays = mob.getSkillDelays();
        MobSkill ms = Util.findWithPred(delays, skill -> skill.getSkillID() == skillID && skill.getLevel() == slv);
        if (ms != null) {
            ms.applyEffect(mob, false);
        }

    }

    /**
     * Mob-on-mob damage is reported by the client that controls the attacking mob. The damage itself can't be checked,
     * so at least: only the controller may report it, it has to be positive (negative damage healed mobs), and bosses
     * can't be hit this way (one packet could kill a boss and get its drops).
     */
    private static boolean isValidMobOnMobHit(Char chr, Mob attacker, Mob hitMob, int damage) {
        var controllers = chr.getField().getLifeToControllers();
        return damage > 0 && attacker != hitMob && (!hitMob.isBoss() || isDamagedByMob(hitMob))
                && (controllers.get(attacker) == chr || controllers.get(hitMob) == chr);
    }

    private static boolean isDamagedByMob(Mob mob) {
        var info = mob.getMobInfo();
        return info != null && info.isDamagedByMob();
    }

    @Handler(op = InHeader.MOB_HIT_BY_MOB)
    public static void handleMobHitByMob(Char chr, InPacket inPacket) {
        Life attackerLife = chr.getField().getLifeByObjectID(inPacket.decodeInt());
        if (!(attackerLife instanceof Mob)) {
            return;
        }
        Mob attacker = (Mob) attackerLife;
        int damage = inPacket.decodeInt();

        Life hitLife = chr.getField().getLifeByObjectID(inPacket.decodeInt());
        if (!(hitLife instanceof Mob)) {
            return;
        }
        Mob hitMob = (Mob) hitLife;

        if (hitMob.getTemplateId() == IllusionFlowerEvent.ILLUSION_FLOWER) {
            damage = 10;
        }
        if (!isValidMobOnMobHit(chr, attacker, hitMob, damage)) {
            return;
        }

        hitMob.damage(chr, damage);
        chr.getField().broadcastPacket(MobPool.damaged(hitMob, damage));
    }

    @Handler(op = InHeader.MOB_ATTACK_MOB)
    public static void handleMobAttackMob(Char chr, InPacket inPacket) {
        var request = MobAttackMobRequest.decode(inPacket);
        if (!(chr.getField().getLifeByObjectID(request.attackerId()) instanceof Mob attacker)
                || !(chr.getField().getLifeByObjectID(request.targetId()) instanceof Mob hitMob)) {
            return;
        }
        int damage = (int) Math.min(request.damage(), Integer.MAX_VALUE);
        if (!isValidMobOnMobHit(chr, attacker, hitMob, damage)) {
            return;
        }
        hitMob.damage(chr, damage);
        if (isDamagedByMob(hitMob)) {
            chr.getField().broadcastPacket(MobPool.damaged(hitMob, damage));
        }
    }

    @Handler(op = InHeader.USER_BAN_MAP_BY_MOB)
    public static void handleBanMapByMob(Client c, InPacket inPacket) {
        Field field = c.getChr().getField();
        int mobID = inPacket.decodeInt();
        Life life = field.getLifeByTemplateId(mobID);
        if (!(life instanceof Mob)) {
            return;
        }
        Mob mob = (Mob) life;
        var mobInfo = mob.getMobInfo();
        Char chr = c.getChr();
        if (mobInfo.isBanMap()) {
            if (mobInfo.getBanType() == 1) {
                if (mobInfo.getBanMsgType() == 1) { // found 2 types (1(most of ban types), 2).
                    String banMsg = mobInfo.getBanMsg();
                    if (banMsg != null && !banMsg.equals("")) {
                        chr.write(WvsContext.message(MessagePacket.systemMessage(banMsg)));
                    }
                }
                Tuple<Integer, String> banMapField = mobInfo.getBanMapFields().get(0);
                if (banMapField != null) {
                    Field toField = chr.getOrCreateFieldByCurrentInstanceType(banMapField.getLeft());
                    if (toField == null) {
                        return;
                    }
                    Portal toPortal = toField.getInfo().getPortalByName(banMapField.getRight());
                    if (toPortal == null) {
                        toPortal = toField.getInfo().getPortalByName("sp");
                    }

                    chr.warp(toField, toPortal);
                }
            }
        }
    }

    @Handler(op = InHeader.MOB_EXPLOSION_START)
    public static void handleMobExplosionStart(Client c, InPacket inPacket) {
        int mobID = inPacket.decodeInt();
        int charID = inPacket.decodeInt();
        int skillID = inPacket.decodeInt(); //tick
        Char chr = c.getChr();
        if (JobConstants.isXenon(chr.getJob()) && chr.hasSkill(Xenon.TRIANGULATION)) {
            skillID = Xenon.TRIANGULATION;
        } else if (JobConstants.isDawnWarrior(chr.getJob()) && chr.hasSkill(DawnWarrior.IMPALING_RAYS)) {
            skillID = DawnWarrior.IMPALING_RAYS_EXPLOSION;
        } else if (JobConstants.isAngelicBuster(chr.getJob()) && chr.hasSkill(AngelicBuster.LOVELY_STING)) {
            skillID = AngelicBuster.LOVELY_STING_EXPLOSION;
        } else {
            return;
        }
        Mob mob = (Mob) chr.getField().getLifeByObjectID(mobID);
        if (mob != null && skillID == DawnWarrior.IMPALING_RAYS_EXPLOSION && chr.getJobHandler() instanceof DawnWarrior dawnWarrior) {
            dawnWarrior.explodeImpalingRays(mob);
        } else if (mob != null) {
            MobTemporaryStat mts = mob.getTemporaryStat();
            if (mts.hasCurrentMobStat(MobStat.Explosion) && mts.getCurrentOptionsByMobStat(MobStat.Explosion).wOption == chr.getId()) {
                chr.write(UserLocal.explosionAttack(skillID, mob.getPosition(), mobID, 1));
                mts.removeMobStat(MobStat.Explosion);
            }
        }
    }

    @Handler(op = InHeader.MOB_LIFTING_END)
    public static void handleMobLiftingEnd(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        int mobId = inPacket.decodeInt();
        Mob mob = (Mob) field.getLifeByObjectID(mobId);
        if (mob != null) {
            MobTemporaryStat mts = mob.getTemporaryStat();
            mts.removeMobStat(MobStat.Lifting);
        }
    }

    @Handler(op = InHeader.MOB_DAMAGE_SHARE_INFO)
    public static void handleMobDamageShareInfo(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int mobId = inPacket.decodeInt();
        boolean inside = inPacket.decodeByte() != 0;
        if (field == null || !(field.getLifeByObjectID(mobId) instanceof Mob mob)) {
            return;
        }
        int sharers = mob.setDamageSharer(chr.getId(), inside);
        chr.write(MobPool.damageShareInfoToLocal(mob, inside, sharers));
        field.broadcastPacket(MobPool.damageShareInfoToRemote(mob, sharers));
    }

    /** The zone a fight's helper set (Black Mage phase 3), else the mob's only Mob.wz mobZone (Guardian Angel Slime). */
    static int defaultZone(int curZone, MobInfo mobInfo) {
        if (curZone != 0 || mobInfo == null) {
            return curZone;
        }
        return mobInfo.getOnlyMobZone();
    }

    @Handler(op = InHeader.USER_REQUEST_CHANGE_MOB_ZONE_STATE)
    public static void handleUserRequestChangeMobZoneState(Client c, InPacket inPacket) {
        Char chr = c.getChr();
        var field = chr.getField();
        int mobID = inPacket.decodeInt();
        Position pos = inPacket.decodePositionInt();
        Life life = chr.getField().getLifeByObjectID(mobID);
        if (life instanceof Mob) {
            Mob mob = (Mob) life;

            var zoneId = 0;
            switch (life.getTemplateId()) {
                case BossConstants.HARD_MAGNUS_TEMPLATE: // Hard magnus
                case BossConstants.NORMAL_MAGNUS_TEMPLATE: // Normal magnus
                case BossConstants.EASY_MAGNUS_TEMPLATE: // Easy magnus
                    double perc = mob.getHp() / (double) mob.getMaxHp();
                    if (perc <= 0.25 && life.getTemplateId() != BossConstants.EASY_MAGNUS_TEMPLATE) {
                        zoneId = 4;
                    } else if (perc <= 0.5) {
                        zoneId = 3;
                    } else if (perc <= 0.75) {
                        zoneId = 2;
                    } else {
                        zoneId = 1;
                    }
                    break;

                // Damien phase 2 (GMS: zone 1, 2 at 20%, 3 at 10%)
                case BossConstants.DEMIAN_NORMAL_TEMPLATE_ID_2:
                case BossConstants.DEMIAN_HARD_TEMPLATE_ID_2:
                    double hpLeft = mob.getHp() / (double) mob.getMaxHp();
                    zoneId = hpLeft <= 0.1 ? 3 : hpLeft <= 0.2 ? 2 : 1;
                    break;

                // Gloom
                case BossConstants.GLOOM:
                case BossConstants.GLOOM_HARD:
                    zoneId = mob.getCurZoneDataType(); // the helper turns it on and off (big tentacles)
                    break;

                default:
                    zoneId = defaultZone(mob.getCurZoneDataType(), mob.getMobInfo());
                    if (zoneId == 0) {
                        log.error("Unhandled mob zone stat for mob template id " + life.getTemplateId());
                    }
            }

            if (zoneId == 0) {
                chr.getField().broadcastPacket(UserLocal.serverAckMobZoneStateChange(true));
                return;
            }

            var mobInfo = MobData.getMobInfoById(life.getTemplateId());
            if (mobInfo == null || !mobInfo.getMobZones().containsKey(zoneId)) {
                chr.getField().broadcastPacket(UserLocal.serverAckMobZoneStateChange(true));
                return;
            }

            field.checkCharsInMobZone();

            // Only changeZone
            if (mob.getCurZoneDataType() != zoneId) {
                if (MobConstants.isMagnus(mob.getTemplateId())) {
                    mob.changePhase(zoneId);
                    if (zoneId > 1) {
                        field.broadcastPacket(net.swordie.ms.connection.packet.field.FieldPacket.smartMobNotice(0,
                                mob.getTemplateId(), 5, zoneId, "Magnus can no longer suppress Guwaru. Guwaru's power grows..."));
                    }
                }
                mob.changeZoneId(zoneId);
            }
        }

        chr.getField().broadcastPacket(UserLocal.serverAckMobZoneStateChange(true));
    }

    @Handler(ops = {InHeader.E_N_D__M_O_B, InHeader.MOB_SELF_DESTRUCT, InHeader.MOB_SELF_DESTRUCT_COLLISION_GROUP})
    public static void handleMobSelfDestruct(Char chr, InPacket inPacket) {
        int mobID = inPacket.decodeInt();
        Field field = chr.getField();
        Mob mob = (Mob) field.getLifeByObjectID(mobID);
        if (mob != null && mob.getMobInfo().isSelfDestruction()) {
            if (mob.getTemplateId() == CHAOS_HEART_BOMB_MOB) { //Spirit bombs doing 45% max hp damage
                chr.damage((int) (chr.getMaxHP() * 0.45D), true);
            }
            mob.selfDestruct(DeathType.EXPLODE);
        }
    }

    @Handler(op = InHeader.MOB_AREA_ATTACK_DISEASE)
    public static void handleMobAreaAttackDisease(Char chr, InPacket inPacket) {
        int mobID = inPacket.decodeInt();
        int attackIdx = inPacket.decodeInt();
        Position areaPos = inPacket.decodePositionInt();
        int nextTickPossible = inPacket.decodeInt();
        MobSkillModule.createAreaPoison(chr, mobID, attackIdx, areaPos);
    }

    @Handler(op = InHeader.MOB_REQUEST_ESCORT_INFO)
    public static void handleMobRequestEscortInfo(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int objectID = inPacket.decodeInt();
        Life life = field.getLifeByObjectID(objectID);
        if (!(life instanceof Mob)) {
            return;
        }
        Mob mob = (Mob) life;
        if (mob.getMobInfo().isEscortMob()) {

            if (mob.getTemplateId() == IFIA_ESCORT_MOB && field.getId() == SECRET_CORRIDOR
                    && chr.getInstance() != null && chr.getInstance().hasProperty("ifiaTrueCurse")
                    && chr.getQuestManager().hasQuestInProgress(TRUE_CURSE_QUEST)) {
                if (mob.isFinishedEscort() && mob.getCurrentDestIndex() == 0) {
                    // Ifia's spawn and the far portal are on the same continuous corridor foothold.
                    mob.addEscortDest(IFIA_CORRIDOR_START_X, IFIA_CORRIDOR_Y, -1);
                    mob.addEscortDest(IFIA_CORRIDOR_END_X, IFIA_CORRIDOR_Y, 0);
                }
                if (!mob.isFinishedEscort()) {
                    mob.escortFullPath(-1);
                }
            } else if (mob.getTemplateId() == WEALTHY_MERCHANTS_WAGON_MOB) {
                mob.addEscortDest(-1616, 233, -1);
                mob.addEscortDest(1898, 233, 0);
                mob.escortFullPath(-1);
                chr.write(FieldPacket.removeBlowWeather());
                chr.write(FieldPacket.blowWeather(5120118, "I'm glad you're here, " + chr.getName() + "! Please get rid of these pesky things.")); // hardcode-ok
            }
        }
    }

    @Handler(op = InHeader.MOB_ESCORT_COLLISION)
    public static void handleMobEscortCollision(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int objectID = inPacket.decodeInt();
        Life life = field.getLifeByObjectID(objectID);
        if (!(life instanceof Mob)) {
            return;
        }
        Mob mob = (Mob) life;
        int collision = inPacket.decodeInt();

        if (collision < 1 || collision > mob.getEscortDest().size()) {
            return;
        }
        EscortDest escortDest = mob.getEscortDest().get(collision - 1);
        if (escortDest != null) {
            // mob movement don't updating mob position so I disabled it until it will.
            /*if (escortDest.getDestPos().getX() != mob.getPosition().getX() || escortDest.getDestPos().getY() != mob.getPosition().getY()) {
             return;
             }*/

            // [Grand Athenaeum] Ariant : Escort Hatsar's Servant
            if (mob.getTemplateId() == WEALTHY_MERCHANTS_WAGON_MOB) {
                if (collision == 1) {
                    chr.write(FieldPacket.removeBlowWeather());
                    chr.write(FieldPacket.blowWeather(5120118, "I'm glad you're here, " + chr.getName() + "! Please get rid of these pesky things.")); // hardcode-ok
                } else if (collision == 2) {
                    chr.write(FieldPacket.fieldEffect(FieldEffect.getFieldEffectFromWz("quest/party/clear", 0)));
                    chr.write(FieldPacket.fieldEffect(FieldEffect.playSound("Party1/Clear", 100)));
                    chr.write(FieldPacket.removeBlowWeather());
                    chr.write(FieldPacket.blowWeather(5120118, "Looks like we all arrived in one piece. Now, get out of here before those pesky things start bothering you again.")); // hardcode-ok
                    Quest quest = chr.getQuestManager().getQuestById(32628);
                    if (quest == null) {
                        quest = QuestData.createQuestFromId(32628);
                        chr.getQuestManager().addQuest(quest);
                    }
                    quest.setProperty("guard1", "1");// needed to complete quest
                    chr.write(WvsContext.message(MessagePacket.questRecordExMessage(quest)));
                }
            }
            mob.setCurrentDestIndex(collision);
            if (collision == mob.getEscortDest().size()) {
                mob.clearEscortDest();// finished escort
            }
        }
    }

    @Handler(op = InHeader.DEMIAN_OBJECT_NODE_END)
    public static void handleDemianObjectNodeEnd(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        if (!(field.getLifeByObjectID(inPacket.decodeInt()) instanceof DemianFlyingSword flyingSword)) {
            return;
        }
        short pathIdx = inPacket.decodeShort(); // pathIdx
        short nodeIdx = inPacket.decodeShort(); // nodeIdx that just ended
        Position swordPosition = inPacket.decodePositionInt(); // sword position
        Position targetChrPosition = inPacket.decodePositionInt(); // targeted character position

        DemianFlyingSwordPathIdx path = DemianFlyingSwordPathIdx.getByVal(pathIdx);
        if (path == null) {
            return;
        }
        flyingSword.setPosition(swordPosition);
        if (nodeIdx == flyingSword.getDemianFlyingSwordPath().getNodes().size() - 2 || path.equals(DemianFlyingSwordPathIdx.Creation)) {
            switch (path) {
                case Creation: // Creation -> Bouncing1 or Bouncing2
                    flyingSword.setDemianFlyingSwordPath(DemianFlyingSwordPath.flyingSwordBouncingPath(DemianFlyingSwordPath.flyingSwordPathBouncing2));
                    EventManager.addEvent(flyingSword::startPath, 1800, TimeUnit.MILLISECONDS);
                    break;
                case Bouncing1: // Bouncing -> Targeting
                case Bouncing2: // Bouncing -> Targeting
                    flyingSword.setDemianFlyingSwordPath(DemianFlyingSwordPath.flyingSwordTargetingPath(targetChrPosition));
                    flyingSword.startPath();
                    break;
                case Targeting: // Targeting -> AA and FlyingSwordTarget OutPacket
                    flyingSword.target();

                    // Create Affected Area
                    Mob mob = flyingSword.getOwner();
                    if (mob == null) {
                        return;
                    }
                    MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(131, 28);
                    AffectedArea aa = AffectedArea.getMobAA(mob, (short) 131, (short) 28, SkillData.getMobSkillInfoByIdAndLevel(131, 28));
                    Rect rect = new Rect(msi.getLt(), msi.getRb());
                    Position position = new Position(swordPosition.getX(), 16);
                    aa.setPosition(position);
                    aa.setRect(position.getRectAround(rect));
                    aa.setIdk(flyingSword.getObjectId());
                    aa.setOption(5);
                    field.spawnAffectedArea(aa);
                    break;
            }

        }
    }

    /**
     * A client's answer to DEMIAN_FLYING_SWORD_MAKE_ENTER_REQUEST: where the sword is in its flight, passed on to the
     * character who just came in.
     */
    @Handler(op = InHeader.DEMIAN_OBJECT_MAKE_ENTER_ACK)
    public static void handleDemianObjectMakeEnterAck(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        int objectId = inPacket.decodeInt();
        boolean found = inPacket.decodeByte() != 0;
        if (!(field.getLifeByObjectID(objectId) instanceof DemianFlyingSword sword)) {
            return;
        }
        if (!found) {
            // that client has no such sword: the newcomer gets it as a new one
            Char pending = field.getCharByID(sword.getPendingEnterCharId());
            if (pending != null) {
                pending.write(DemianFieldPacket.flyingSwordCreate(sword));
            }
            return;
        }
        int newCharId = inPacket.decodeInt();
        short pathIdx = inPacket.decodeShort();
        short nodeIdx = inPacket.decodeShort();
        Position pos = inPacket.decodePositionInt();
        Char newChar = field.getCharByID(newCharId);
        if (newChar == null) {
            return;
        }
        sword.setPosition(pos);
        newChar.write(DemianFieldPacket.flyingSwordMakeEnterInfo(sword, pathIdx, nodeIdx, pos));
    }

    @Handler(op = InHeader.DEMIAN_OBJECT_ERR__RECREATE)
    public static void handleDemianObjectErrRecreate(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        DemianFlyingSword sword = (DemianFlyingSword) field.getLifeByObjectID(inPacket.decodeInt());
        DemianFlyingSwordType type = DemianFlyingSwordType.getValBy(inPacket.decodeInt());

        field.removeLife(sword);

        sword.startPath();
        sword.target();
        Mob mob = field.getMobs().stream().findFirst().orElse(null);
        if (mob != null) {
            DemianFlyingSword newSword = DemianFlyingSword.createDemianFlyingSword(chr, mob);
            newSword.setSwordType(type);
            newSword.setPosition(sword.getPosition());
            newSword.setDemianFlyingSwordPath(sword.getDemianFlyingSwordPath());
            field.spawnLife(newSword, null);
            newSword.startPath();
            newSword.target();
        }

    }

    @Handler(op = InHeader.STIGMA_DELIVERY_REQUEST)
    public static void handleStigmaDeliveryRequest(Char chr, InPacket inPacket) {
        Field field = chr.getField();

        // the client times the cast itself (tCastingTime from the pillar packet) and sends Success
        // only if the key stayed held and the pillar stayed usable; no reply is needed to keep it going
        int stigmaDelivery = inPacket.decodeInt();
        int targetId = inPacket.decodeInt(); // mode 1 only
        int mode = inPacket.decodeInt(); // 1 = hand over to targetId, 2 = burn at the pillar
        StigmaDeliveryType stigmaDeliveryType = StigmaDeliveryType.getValBy(stigmaDelivery);
        if (field == null || stigmaDeliveryType == null || mode != 2) {
            return;
        }
        DemianStigmaIncinerateObject o = (DemianStigmaIncinerateObject) field.getLifes().values().stream()
                .filter(l -> l instanceof DemianStigmaIncinerateObject).findFirst().orElse(null);
        switch (stigmaDeliveryType) {
            case Start -> {
                if (o == null) {
                    return;
                }
                o.startCast(chr);
                field.broadcastPacket(UserRemote.stigmaDeliveryResponse(chr, 3, targetId, mode), chr);
            }
            case Cancel -> {
                if (o != null) {
                    o.endCast(chr);
                }
                field.broadcastPacket(UserRemote.stigmaDeliveryResponse(chr, 4, targetId, mode), chr);
            }
            case Success -> {
                field.broadcastPacket(UserRemote.stigmaDeliveryResponse(chr, 4, targetId, mode), chr);
                if (o == null) {
                    return;
                }
                synchronized (o) {
                    if (!o.endCast(chr) || field.getLifeByObjectID(o.getObjectId()) != o) {
                        return;
                    }
                    field.removeLife(o); // one use per pillar
                }
                DemianStigma.resetStigma(chr);
                field.broadcastPacket(DemianFieldPacket.stigmaEffect(chr.getId(), false));
            }
        }
    }

    @Handler(op = InHeader.LOTUS_FOOTHOLD_OBJECT_FALL_ACK)
    public static void handleLotusFootholdObjectFallAck(Char chr, InPacket inPacket) {
        Field field = chr.getField();
        AppearingFoothold afh = (AppearingFoothold) field.getLifeByObjectID(inPacket.decodeInt());
        boolean hitByUser = inPacket.decodeInt() != 0;
        if (!hitByUser && afh != null) {
            afh.show(chr);
        }
    }

    @Handler(op = InHeader.OBSTACLE_ATOM_COLLISION)
    public static void handleObstacleAtomCollision(Char chr, InPacket inPacket) {
        int count = inPacket.decodeInt();
        var field = chr.getField();
        for (int i = 0; i < count && inPacket.getUnreadAmount() >= 16; i++) {
            int key = inPacket.decodeInt();
            var hitType = inPacket.decodeInt(); // 1 = hit player, 2 = hit FH
            inPacket.decodePositionInt();
            if (hitType == 1 && FieldConstants.isWillP1Field(field.getId())) {
                WillModule.onWillFieldAtomCollision(field, key);
            } else if (hitType == 1 && chr.getInstance() != null && chr.getInstance().getInstanceHelper()
                    instanceof net.swordie.ms.world.field.instance.instancehelper.boss.GloomInstanceHelper gloom) {
                gloom.onMeteorHit(chr, key);
            } else if (hitType == 1 && chr.getInstance() != null
                    && chr.getInstance().getInstanceHelper() instanceof SerenInstanceHelper seren) {
                seren.onMeteorHit(chr, key);
            }
        }
    }

    @Handler(op = InHeader.TIMER_GAUGE_TIMEOUT)
    public static void handleTimerGaugeTimeout(Char chr, InPacket inPacket) {
        if (FieldConstants.isVonBonInstanceField(chr.getFieldID()) && chr.getInstance() != null) {
            if (chr.getInstance().getInstanceHelper() != null) {
                ((VonBonInstanceHelper) chr.getInstance().getInstanceHelper()).onTimerGaugeTimeout(chr);
            }
        }
    }

    @Handler(op = InHeader.FALLING_CATCHER_HACK_CHECK)
    public static void handleFallingCatcherHackCheck(Char chr, InPacket inPacket) {
        // sent on every falling catcher tick: byte caught (the catcher covers this user), int n, n x int other users
        // it covers (each of them reports for itself). The hit itself comes on USER_CATCH_DEBUFF_COLLISION just before.
        if (chr.isDead()) {return;}
        boolean caught = inPacket.decodeByte() != 0;
        int others = inPacket.getUnreadAmount() >= 4 ? inPacket.decodeInt() : 0;
        for (int i = 0; i < others && inPacket.getUnreadAmount() >= 4; i++) {
            inPacket.decodeInt();
        }
        if (caught) {
            if (FieldConstants.isPierreField(chr.getFieldID())) {
                if (!chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.Lapidification) && !chr.getTemporaryStatManager().hasStat(CharacterTemporaryStat.Invincible)) {
                    chr.getOffenseManager().addOffense("caught by falling catcher hack check but doesn't have cap debuff");
                }
            }
        }
    }

    @Handler(op = InHeader.MOB_UPDATE_FIXED_MOVE_DIR)
    public static void handleMobUpdateFixedMoveDir(Char chr, InPacket inPacket) {
        var objId = inPacket.decodeInt();

        var mob = chr.getField().getLifeByObjectID(Mob.class, objId);

        if (mob != null) {
            var field = mob.getField();
            var fieldId = field.getId();

            Events.onMobFixedMoveDirUpdate(mob);

            mob.die(false);
        }
    }

    @Handler(op = InHeader.MOB_CREATE_FIRE_WALK)
    public static void handleMobCreateFireWalk(Char chr, InPacket inPacket) {
        int mobID = inPacket.decodeInt();
        int idk1 = inPacket.decodeInt();
        int idk2 = inPacket.decodeInt();
        short x = inPacket.decodeShort();
        short y = inPacket.decodeShort();
        Mob mob = (Mob) chr.getField().getLifeByObjectID(mobID);
        if (mob != null) {
            Position pos = new Position(x, 551);
            if (pos.distanceTo(mob.getPosition()) > 400) {
                chr.getOffenseManager().addOffense("Distance between expected and actual value too big in MOB_CREATE_FIRE_WALK");
            }
            MobSkillInfo msi = SkillData.getMobSkillInfoByIdAndLevel(MobSkillID.AreaPoison.getVal(), 16);
            AffectedArea aa = new AffectedArea(0);
            aa.setSkillID(MobSkillID.AreaPoison.getVal());
            aa.setSlv(16);
            aa.setAaType((byte) 1);
            aa.setFh(mob.getFh());
            aa.setMobOwnerOID(mob.getObjectId());
            aa.setMobOwnerTID(mob.getTemplateId());
            aa.setRect(pos.getRectAround(msi.getRect()));
            aa.setPosition(pos);
            aa.setDuration(msi.getSkillStatIntValue(MobSkillStat.time) * 1000);
            mob.getField().spawnAffectedArea(aa);
        }
    }

    @Handler(op = InHeader.MOB_AFTER_DEAD_REQUEST)
    public static void handleMobAfterDeadRequest(Char chr, InPacket inPacket) {
        int mobID = inPacket.decodeInt();
        // only mobs whose attack ends them (Mob.wz attack/N/afterDead, e.g. Vellum's tail); a boss never leaves this way
        if (chr.getField().getLifeByObjectID(mobID) instanceof Mob mob && mob.getMobInfo() != null
                && mob.getMobInfo().getAttacks().stream().anyMatch(MobSkill::isAfterDead)) {
            mob.disappear();
        }
    }
}
