package net.swordie.ms.connection.packet;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.life.movement.MovementInfo;
import net.swordie.ms.life.npc.Npc;

import java.util.List;

/**
 * Created on 2/19/2018.
 */
public class NpcPool {

	public static OutPacket npcTemplateList(int[] templateIds) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_TEMPLATE_LIST);
		outPacket.encodeByte(templateIds.length);
		for (int templateId : templateIds) {
			outPacket.encodeInt(templateId);
		}
		return outPacket;
	}

	public static OutPacket npcEnterField(Npc npc) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_ENTER_FIELD);

		outPacket.encodeInt(npc.getObjectId());
		outPacket.encodeInt(npc.getTemplateId());
		npc.encode(outPacket);

		return outPacket;
	}

	public static OutPacket npcLeaveField(Npc npc) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_LEAVE_FIELD);

		outPacket.encodeInt(npc.getObjectId());

		return outPacket;
	}
        
        public static OutPacket npcChangeController(Npc npc, boolean controller) {
            return npcChangeController(npc, controller, false);
        }
        
	/** idOnly: the client already has the NPC (it reads the template and Init only for one it doesn't know) */
	public static OutPacket npcChangeController(Npc npc, boolean controller, boolean idOnly) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_CHANGE_CONTROLLER);

		outPacket.encodeByte(controller);
		outPacket.encodeInt(npc.getObjectId());
		if (!idOnly) {
			outPacket.encodeInt(npc.getTemplateId());
			npc.encode(outPacket);
		}

		return outPacket;
	}

	public static OutPacket npcMove(int objectID, byte oneTimeAction, byte chatIdx, int duration, boolean move,
									MovementInfo movementInfo, byte keyPadState) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_MOVE);

		outPacket.encodeInt(objectID);
		outPacket.encodeByte(oneTimeAction);
		outPacket.encodeByte(chatIdx);
		outPacket.encodeInt(duration);

		if (move) {
			// v272.3 NPC_MOVE ends after the last path element, including for idle reports.
			movementInfo.encodeWithoutKeyPads(outPacket);
		}

		return outPacket;
	}

	public static OutPacket npcSetForceMove(int npcObjId, boolean left, int distance, int speed) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_SET_FORCE_MOVE);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeInt(left ? -1 : 1); // 1 = right movement,  -1 = left movement
		outPacket.encodeInt(distance);
		outPacket.encodeInt(speed); //  10 < speed < 300

		return outPacket;
	}

	public static OutPacket npcSetForceFlip(int npcObjId, boolean left) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_SET_FORCE_FLIP);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeInt(left ? -1 : 1); // 1 = right movement,  -1 = left movement

		return outPacket;
	}

	public static OutPacket npcSetAlpha(int npcObjId, int alpha, int fadeMs) {

		OutPacket outPacket = new OutPacket(OutHeader.NPC_SET_ALPHA);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeInt(alpha);
		outPacket.encodeInt(fadeMs);

		return outPacket;
	}

	public static OutPacket npcViewOrHide(int npcObjId, boolean showTemplate, boolean showNameTag) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_VIEW_OR_HIDE);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeByte(showTemplate);
		outPacket.encodeByte(showNameTag);

		return outPacket;
	}

	public static OutPacket npcSetSpecialAction(int npcObjId, String effectName, int duration) {
		return npcSetSpecialAction(npcObjId, effectName, duration, false);
	}

	public static OutPacket npcSetSpecialAction(int npcObjId, String effectName, int duration, boolean showLocal) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_SET_SPECIAL_ACTION);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeString(effectName);
		outPacket.encodeInt(duration); // if  duration > 0  -> Repeat Effect lasts: duration
		outPacket.encodeByte(showLocal);
		outPacket.encodeByte(false); // v265

		return outPacket;
	}

	/** The NPC plays its actions one after another, each for its time in ms (-1: the last one stays). */
	public static OutPacket npcSetSpecialActions(int npcObjId, boolean showLocal, List<String> actions,
												 List<Integer> durationsMs) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_SET_SPECIAL_ACTIONS);

		outPacket.encodeInt(npcObjId);
		outPacket.encodeByte(showLocal);
		outPacket.encodeInt(actions.size());
		for (int i = 0; i < actions.size(); i++) {
			outPacket.encodeString(actions.get(i));
			outPacket.encodeInt(durationsMs.get(i));
		}

		return outPacket;
	}

	public static OutPacket npcResetSpecialAction(int npcObjId) {
		OutPacket outPacket = new OutPacket(OutHeader.NPC_RESET_SPECIAL_ACTION);

		outPacket.encodeInt(npcObjId);

		return outPacket;
	}
}
