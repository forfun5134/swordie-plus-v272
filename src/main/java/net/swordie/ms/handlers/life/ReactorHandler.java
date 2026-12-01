package net.swordie.ms.handlers.life;

import net.swordie.ms.client.character.CharState;
import net.swordie.ms.client.character.Char;
import net.swordie.ms.client.character.Professions;
import net.swordie.ms.client.character.runestones.RuneStone;
import net.swordie.ms.connection.InPacket;
import net.swordie.ms.connection.packet.ContentPacket;
import net.swordie.ms.connection.packet.ReactorPool;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.constants.SkillConstants;
import net.swordie.ms.enums.HarvestResultType;
import net.swordie.ms.events.Events;
import net.swordie.ms.handlers.Handler;
import net.swordie.ms.handlers.executors.EventManager;
import net.swordie.ms.handlers.header.InHeader;
import net.swordie.ms.life.Life;
import net.swordie.ms.life.Reactor;
import net.swordie.ms.life.drop.Drop;
import net.swordie.ms.life.mob.Mob;
import net.swordie.ms.loaders.ItemData;
import net.swordie.ms.loaders.ReactorData;
import net.swordie.ms.loaders.containerclasses.ReactorInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;

public class ReactorHandler {

    private static final Logger log = LogManager.getLogger();
    private static final int ABANDONED_FARMS = 701102010;
    private static final int JIANGSHI_PORRIDGE = 62142;
    private static final int RICE_PLANT = 7492039;
    private static final int RED_BEAN_PLANT = 7492040;
    private static final int GLUTINOUS_RICE = 4034642;
    private static final int RED_BEANS = 4034641;
    private static final byte FARM_PLANT_HARVESTED = 4;
    private static final long FARM_PLANT_REGROW_MILLIS = 9000;


    @Handler(op = InHeader.REACTOR_HIT)
    public static void handleReactorHit(Char chr, InPacket inPacket) {
        var objId = inPacket.decodeInt();
        var mask = inPacket.decodeInt(); // 3 = chrLeft | 2 = chrRight
        var delay = inPacket.decodeShort();
        if (inPacket.getUnreadAmount() >= 4) {
            inPacket.decodeInt(); // always 0 (the reference server reads only up to the short)
        }

        Field field = chr.getField();
        Life life = field.getLifeByObjectID(objId);
        if (!(life instanceof Reactor reactor)) {
            return;
        }
        if (reactor.isHarvestable()) {
            return;
        }
        reactor.setHitDelay(delay);
        int templateID = reactor.getTemplateId();
        if (field.getId() == ABANDONED_FARMS && (templateID == RICE_PLANT || templateID == RED_BEAN_PLANT)) {
            hitAbandonedFarmPlant(chr, field, reactor, delay);
            return;
        }
        String action = getReactorAction(templateID);
        chr.getScriptManager().startScript(templateID, objId, action, ScriptType.Reactor);
    }

    private static void hitAbandonedFarmPlant(Char chr, Field field, Reactor plant, short delay) {
        if (!chr.getQuestManager().hasQuestInProgress(JIANGSHI_PORRIDGE)) {
            return;
        }
        synchronized (plant) {
            if (plant.getState() >= FARM_PLANT_HARVESTED) {
                return;
            }
            plant.increaseState();
            field.broadcastPacket(ReactorPool.reactorChangeState(plant, delay, 0));
            if (plant.getState() == FARM_PLANT_HARVESTED) {
                int itemId = plant.getTemplateId() == RICE_PLANT ? GLUTINOUS_RICE : RED_BEANS;
                field.drop(new Drop(-1, ItemData.getItemDeepCopy(itemId)), plant.getPosition(), true);
                EventManager.addEvent((Runnable) () -> {
                    synchronized (plant) {
                        if (field.getLifeByObjectID(plant.getObjectId()) == plant) {
                            plant.setState((byte) 0);
                            field.broadcastPacket(ReactorPool.reactorChangeState(plant, (short) 0, 0));
                        }
                    }
                }, FARM_PLANT_REGROW_MILLIS);
            }
        }
    }

    @Handler(op = InHeader.REACTOR_CLICK)
    public static void handleReactorClick(Char chr, InPacket inPacket) {
        int objID = inPacket.decodeInt();
        Life life = chr.getField().getLifeByObjectID(objID);
        if (!(life instanceof Reactor)) {
            log.debug("Could not find reactor with objID " + objID);
            var reactor = new Reactor(0);
            reactor.setObjectId(objID);
            chr.write(ReactorPool.reactorRemove(reactor));
            return;
        }
        Reactor reactor = (Reactor) life;
        int templateID = reactor.getTemplateId();
        String action = getReactorAction(templateID);
        chr.getScriptManager().startScript(templateID, objID, action, ScriptType.Reactor);
    }

    @Handler(op = InHeader.REACTOR_RECT_IN_MOB)
    public static void handleReactorRectInMob(Char chr, InPacket inPacket) {
        var objId = inPacket.decodeInt();
        var mobObjId = inPacket.decodeInt();

        var mobLife = chr.getField().getLifeByObjectID(mobObjId);
        var reactorLife = chr.getField().getLifeByObjectID(objId);
        if (mobLife instanceof Mob && reactorLife instanceof Reactor) {
            var mob = (Mob) mobLife;
            var reactor = (Reactor) reactorLife;
            Events.onReactorRectInMob(chr, mob, reactor);

            int templateID = reactor.getTemplateId();
            String action = getReactorAction(templateID);
            chr.getScriptManager().startScript(templateID, objId, action, ScriptType.Reactor);
        }
    }

    @Handler(op = InHeader.REACTOR_KEY)
    public static void handleReactorKey(Char chr, InPacket inPacket) {
        int objID = inPacket.decodeInt();
        int lifeID = inPacket.decodeInt();
        var ignored = inPacket.decodeShort();
        Mob mob = (Mob) chr.getField().getLifeByObjectID(lifeID);
        mob.die(false);
        Field field = chr.getField();
        for (Char character : field.getChars()) {
            character.getTemporaryStatManager().increaseGolluxStack();
        }
    }

    /** Reactor object id each character is gathering (set on a successful request, used by the end notice). */
    private record Gathering(Reactor reactor) {}

    private static final Map<Integer, Gathering> gathering = new ConcurrentHashMap<>();

    // GMS: the key press on a searchable reactor (Midnight Chaser furniture, quest objects): 4 object id, 2;
    // answered with REACTOR_CHANGE_STATE and the content's own packets
    @Handler(op = InHeader.REACTOR_TOUCH)
    public static void handleReactorTouch(Char chr, InPacket inPacket) {
        int objId = inPacket.decodeInt();
        inPacket.decodeShort();
        var life = chr.getField().getLifeByObjectID(objId);
        if (!(life instanceof Reactor reactor)) {
            chr.dispose();
            return;
        }
        var inst = chr.getInstance();
        if (reactor.getTemplateId() == RuneStone.GIANTS_POTION_REACTOR) {
            RuneStone.drinkGiantsPotion(chr, reactor);
        } else if (inst != null && inst.getInstanceHelper()
                instanceof net.swordie.ms.world.field.instance.instancehelper.arcane.MidnightChaserInstanceHelper mc) {
            mc.search(chr, reactor);
        } else {
            String action = getReactorAction(reactor.getTemplateId());
            if (action != null && !action.isEmpty()) {
                chr.getScriptManager().startScript(reactor.getTemplateId(), objId, action, ScriptType.Reactor);
            }
        }
        chr.dispose();
    }

    @Handler(ops = {InHeader.REACTOR_GATHER, InHeader.GATHER_REQUEST})
    public static void handleReactorGather(Char chr, InPacket inPacket) {
        int objId = inPacket.decodeInt();
        var field = chr.getField();

        var life = field.getLifeByObjectID(objId);
        if (!(life instanceof Reactor)) {
            chr.chatMessage("Could not find that reactor.");
            chr.dispose();
            return;
        }

        var reactor = (Reactor) life;
        var templateId = reactor.getTemplateId();

        if (!reactor.isHarvestable()) {
            // the harvest key on a scripted reactor (Spirit Savior's freed spirits): its script
            String action = getReactorAction(templateId);
            var inst = chr.getInstance();
            if (inst != null && inst.getInstanceHelper()
                    instanceof net.swordie.ms.world.field.instance.instancehelper.arcane.MidnightChaserInstanceHelper mc) {
                mc.search(chr, reactor); // Midnight Chaser's furniture
            } else if (action != null && !action.isEmpty()) {
                chr.getScriptManager().startScript(templateId, objId, action, ScriptType.Reactor);
            } else {
                chr.chatMessage("Invalid reactor to harvest from.");
            }
            chr.dispose();
            return;
        }
        HarvestResultType result = Professions.checkGather(chr, reactor);
        if (result == HarvestResultType.Success) {
            var attempt = new Gathering(reactor);
            gathering.put(chr.getId(), attempt);
            EventManager.addEvent(() -> {
                gathering.computeIfPresent(chr.getId(), (id, current) -> current == attempt ? null : current);
            }, 10, TimeUnit.SECONDS);
        }
        chr.write(UserLocal.gatherRequestResult(objId, result));
    }

    /** Award materials only after the harvest animation on the matching reactor. */
    @Handler(op = InHeader.GATHER_END_NOTICE)
    public static void handleGatherEndNotice(Char chr, InPacket inPacket) {
        int objId = inPacket.decodeInt();
        var attempt = gathering.remove(chr.getId());
        Reactor reactor = attempt == null ? null : attempt.reactor();
        Field field = chr.getField();
        if (field == null) {
            return;
        }
        if (reactor == null || reactor.getObjectId() != objId || !Professions.gather(chr, reactor)) {
            field.broadcastPacket(ContentPacket.gatherResult(chr.getId(), false));
            return;
        }
        net.swordie.ms.client.character.achievement.MapleAchievements.onGather(chr,
                reactor.getTemplateId() < GameConstants.HARVEST_VEIN_START
                        ? SkillConstants.HERBALISM_SKILL : SkillConstants.MINING_SKILL);
        if (Professions.isFarm(field.getId()) && !Professions.hasFatigueRoom(chr, Professions.GATHER_FATIGUE)) {
            chr.chatMessage("You're out of fatigue. Pick up your materials before leaving the farm.");
            EventManager.addEvent(() -> {
                if (chr.getField() == field && !Professions.hasFatigueRoom(chr, Professions.GATHER_FATIGUE)) {
                    chr.getScriptManager().warpInstanceOut(Professions.ARDENTMILL);
                }
            }, 5, TimeUnit.SECONDS);
        }
    }

    /**
     * @return the script of a reactor: its own action, else that of the reactor it links to, else "[id]action"
     */
    private static String getReactorAction(int templateID) {
        ReactorInfo ri = ReactorData.getReactorInfoByID(templateID);
        String action = ri == null || ri.getAction() == null ? "" : ri.getAction();
        if (action.isBlank() && ri != null && ri.getLink() > 0) {
            ReactorInfo linked = ReactorData.getReactorInfoByID(ri.getLink());
            if (linked != null && linked.getAction() != null) {
                action = linked.getAction();
            }
        }
        return action.isBlank() ? templateID + "action" : action;
    }
}
