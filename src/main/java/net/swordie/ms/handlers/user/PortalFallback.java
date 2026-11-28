package net.swordie.ms.handlers.user;

import net.swordie.ms.client.character.Char;
import net.swordie.ms.constants.GameConstants;
import net.swordie.ms.ext.ServerHooks;
import net.swordie.ms.loaders.FieldData;
import net.swordie.ms.loaders.containerclasses.FieldInfo;
import net.swordie.ms.scripts.ScriptType;
import net.swordie.ms.world.field.Field;
import net.swordie.ms.world.field.Portal;
import net.swordie.ms.world.field.PortalType;

import java.util.EnumSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A portal whose script file doesn't exist (about 15,000 of them in v272 data, found by a static audit of the portal
 * scripts) would only run portal/undefined.py and do nothing. Where the data says where it leads, it
 * moves the player on instead:
 * <ul>
 * <li>the portal names a target map that exists</li>
 * <li>the script name holds a map id (pt_go993175400) that a portal without a script in the same map also leads to, so
 * no script gate is skipped</li>
 * <li>the script name reads as a way out (myHomeExit, GCP_Room_Out): the map's forced return or return map, out of the
 * instance, else back to the map the player came from</li>
 * </ul>
 * Touch (collision) portals are left alone: those are dialogue triggers, walls and team bases (returnRed), and moving
 * the player on contact would be worse than nothing. The missing script is still reported to
 * {@link ServerHooks#onScriptMissing}.
 */
public final class PortalFallback {

    private static final Pattern MAP_ID = Pattern.compile("(?<![0-9])([0-9]{9})(?![0-9])");
    private static final Pattern WAY_OUT = Pattern.compile("(?i)(out|exit|return|leave)");
    private static final Set<PortalType> TOUCH_TYPES = EnumSet.of(PortalType.PortalCollision,
            PortalType.PortalCollisionScript, PortalType.PortalCollisionJump, PortalType.PortalCollisionCustom,
            PortalType.PortalCollisionInvisibleChangable, PortalType.PortalCollisionTeleport,
            PortalType.PortalCollisionJumpPad);

    private PortalFallback() {
    }

    /**
     * Handles a portal with a missing script, if the data says where it leads.
     *
     * @return true when the player was moved on (or told why not); false to run the script as before
     */
    public static boolean handle(Char chr, Portal portal, String script) {
        if (portal == null || script == null || script.isEmpty()
                || chr.getScriptManager().hasScript(script, ScriptType.Portal)) {
            return false;
        }
        if (!moveOn(chr, portal, script)) {
            return false;
        }
        ServerHooks.onScriptMissing(chr, ScriptType.Portal, script);
        return true;
    }

    private static boolean moveOn(Char chr, Portal portal, String script) {
        Field field = chr.getField();
        if (field == null) {
            return false;
        }
        FieldInfo info = field.getInfo();
        int to = ruleTarget(info, portal, script);
        var instance = chr.getInstance();
        if (to == 0 && isWayOut(portal, script)) {
            // a way out with no return map in the data (event maps): out of the instance, else back where they came from
            if (instance != null) {
                instance.removeChar(chr, instance.exitFor(info), 0, true, true);
                return true;
            }
            int previous = chr.getPreviousFieldID();
            if (valid(previous, info.getId())) {
                to = previous;
            }
        }
        if (to == 0) {
            return false;
        }
        if (instance != null && isWayOut(portal, script) && !instance.getFields().containsKey(to)) {
            instance.removeChar(chr, to, 0, true, true);
            return true;
        }
        Field toField = chr.getOrCreateFieldByCurrentInstanceType(to);
        if (toField == null) {
            return false;
        }
        if (!chr.canWarpTo(toField)) {
            chr.chatMessage(String.format(MigrationHandler.AREA_LEVEL_LIMIT, toField.getInfo().getLvLimit()));
            chr.dispose();
            return true;
        }
        Portal toPortal = to == portal.getTargetMapId() ? toField.getInfo().getPortalByName(portal.getTargetPortalName()) : null;
        if (toPortal == null) {
            toPortal = toField.getInfo().getDefaultPortal();
        }
        chr.warp(toField, toPortal);
        return true;
    }

    /**
     * Where the data says a missing-script portal leads, without the player's own history; 0 when it doesn't say.
     * Public so a test can check every portal in the data against it.
     */
    public static int ruleTarget(FieldInfo info, Portal portal, String script) {
        if (info == null || portal == null || script == null || isTouch(portal.getType())) {
            return 0;
        }
        int here = info.getId();
        if (valid(portal.getTargetMapId(), here)) {
            return portal.getTargetMapId();
        }
        Matcher m = MAP_ID.matcher(script);
        while (m.find()) {
            int id = Integer.parseInt(m.group(1));
            if (valid(id, here) && hasPlainPortalTo(info, id)) {
                return id;
            }
        }
        if (WAY_OUT.matcher(script).find()) {
            for (int id : new int[]{info.getForcedReturn(), info.getReturnMap()}) {
                if (valid(id, here)) {
                    return id;
                }
            }
        }
        return 0;
    }

    private static boolean isWayOut(Portal portal, String script) {
        return !isTouch(portal.getType()) && WAY_OUT.matcher(script).find();
    }

    private static boolean isTouch(PortalType type) {
        return type == null || TOUCH_TYPES.contains(type);
    }

    /** Whether a portal of this map with no script leads to that map: walking there is open, no script gate decides it. */
    private static boolean hasPlainPortalTo(FieldInfo info, int mapId) {
        for (Portal p : info.getPortals()) {
            if (p.getTargetMapId() == mapId && (p.getScript() == null || p.getScript().isEmpty())) {
                return true;
            }
        }
        return false;
    }

    private static boolean valid(int id, int here) {
        return id > 0 && id != here && id != GameConstants.NO_MAP_ID && FieldData.getFieldInfoById(id) != null;
    }
}
