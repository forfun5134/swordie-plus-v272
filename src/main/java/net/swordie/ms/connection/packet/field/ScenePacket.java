package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.InGameDirectionEvent;
import net.swordie.ms.connection.packet.UserLocal;
import net.swordie.ms.handlers.header.OutHeader;
import net.swordie.ms.world.field.fieldeffect.FieldEffect;
import net.swordie.ms.world.field.fieldeffect.IllustrationLayer;

/**
 * Story scene packets for scripts: illustrations and spine scenes (FieldEffect), the narration text and avatar face
 * of the direction player (InGameDirectionEvent), the walking speed of a scripted walk (FORCED_STAT_SET, cleared by
 * the FORCED_STAT_RESET of the next map entry), the map's floating sway (USER_SET_FIELD_FLOATING, client
 * 0x1454a1b60) and the quest guide arrow (START_NAVIGATION). Layouts match GMS; scripts send them with chr.write.
 */
public final class ScenePacket {

    /** forced-stat bit of the walking speed (client 0x1410cdf20 keeps it at +0x84) */
    private static final int FORCED_MOVE_SPEED = 1 << 16;
    /** START_NAVIGATION kind GMS uses for an NPC target */
    private static final int NAVIGATION_TO_NPC = 1;

    private ScenePacket() {
    }

    /** See FieldEffect.illustrationShow. */
    public static OutPacket illustrationShow(String key, String path, boolean flip, int x, int y, int z, int fadeInMs,
                                             boolean animate, int repeat, int alpha) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationShow(key, path, flip, x, y, z, fadeInMs, animate,
                repeat, alpha));
    }

    /** See FieldEffect.illustrationShow: an illustration with its anchor and layer named. */
    public static OutPacket illustrationShow(String key, String path, boolean flip, int x, int y, int z, int fadeInMs,
                                             String origin, boolean animate, IllustrationLayer layer, int repeat,
                                             int alpha) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationShow(key, path, flip, x, y, z, fadeInMs, origin,
                animate, layer, repeat, alpha));
    }

    /** See FieldEffect.spineScene. */
    public static OutPacket spineScene(String key, String path, String animation) {
        return FieldPacket.fieldEffect(FieldEffect.spineScene(key, path, animation));
    }

    /** a spine scene with the two ints GMS varies per scene (z, duration) */
    public static OutPacket spineScene(String key, String path, String animation, int z, int durationMs) {
        return FieldPacket.fieldEffect(FieldEffect.spineScene(key, path, animation, z, durationMs));
    }

    public static OutPacket spineSceneEnd(String key, int mode, int fadeMs) {
        return FieldPacket.fieldEffect(FieldEffect.spineSceneEnd(key, mode, fadeMs));
    }

    public static OutPacket illustrationRemove(String key, int fadeOutMs) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationRemove(key, fadeOutMs));
    }

    /** scales an illustration, in percent */
    public static OutPacket illustrationScale(String key, int scaleX, int scaleY) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationScale(key, scaleX, scaleY));
    }

    /** See FieldEffect.keyedLayerOn. */
    public static OutPacket keyedLayerOn(String key, int fadeInMs, int x, int y, int z, String path) {
        return FieldPacket.fieldEffect(FieldEffect.keyedLayerOn(key, fadeInMs, x, y, z, path));
    }

    public static OutPacket keyedLayerOff(String key, int fadeOutMs) {
        return FieldPacket.fieldEffect(FieldEffect.keyedLayerOff(key, fadeOutMs));
    }

    /** See FieldEffect.keyedLayerAlpha. */
    public static OutPacket keyedLayerAlpha(String key, int fromAlpha, int toAlpha, int durationMs, int delayMs) {
        return FieldPacket.fieldEffect(FieldEffect.keyedLayerAlpha(key, fromAlpha, toAlpha, durationMs, delayMs));
    }

    /** See InGameDirectionEvent.sceneAlpha. */
    public static OutPacket sceneAlpha(int alpha, int timeMs) {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.sceneAlpha(alpha, timeMs));
    }

    public static OutPacket cameraZoomBack() {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoomBack());
    }

    /** See FieldEffect.memoryOpen. */
    public static OutPacket memoryOpen(String key) {
        return FieldPacket.fieldEffect(FieldEffect.memoryOpen(key));
    }

    /** See FieldEffect.memoryOpen(String, int). */
    public static OutPacket memoryOpen(String key, int z) {
        return FieldPacket.fieldEffect(FieldEffect.memoryOpen(key, z));
    }

    /** See FieldEffect.illustrationShowOnMemory. */
    public static OutPacket illustrationShowOnMemory(String memoryKey, int z, String key, String path, int x, int y,
                                                     int repeat) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationShowOnMemory(memoryKey, z, key, path, x, y, repeat));
    }

    /** See FieldEffect.memoryMask. */
    public static OutPacket memoryMask(String key, String maskPath, int x, int y, int width, int height, int step,
                                       int durationMs) {
        return FieldPacket.fieldEffect(FieldEffect.memoryMask(key, maskPath, x, y, width, height, step, durationMs));
    }

    /** See FieldEffect.memoryClose. */
    public static OutPacket memoryClose(String key, int step, int durationMs) {
        return FieldPacket.fieldEffect(FieldEffect.memoryClose(key, step, durationMs));
    }

    /** See FieldEffect.layerAlpha. */
    public static OutPacket layerAlpha(String key, int durationMs, int alpha) {
        return FieldPacket.fieldEffect(FieldEffect.layerAlpha(key, durationMs, alpha));
    }

    /** See InGameDirectionEvent.narration. */
    public static OutPacket narration(String text, boolean clear, int offsetY, int fadeMs, int align, String backColor) {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.narration(text, clear, offsetY, fadeMs, align,
                backColor));
    }

    /** the avatar's face for a while (-1: until changed), e.g. "blink/1", "hit", "smile" */
    public static OutPacket face(String expression, int durationMs) {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.face(expression, durationMs));
    }

    /**
     * FORCED_STAT_SET with one byte per set bit, as GMS 272.3 sends it on entering the Town Square tour
     * (871000012, packet capture 2026-11-21, re-exported recording-02): mask 0x1400, then 55 and 55. Bits 0x400 and
     * 0x1000 are speed and max speed in older forced-stat layouts; the walk in that scene is slower than a normal
     * character's.
     */
    public static OutPacket forcedStatBytes(int mask, int... values) {
        OutPacket out = new OutPacket(OutHeader.FORCED_STAT_SET);
        out.encodeInt(mask);
        for (int value : values) {
            out.encodeByte(value);
        }
        return out;
    }

    /** the avatar's walking speed for a scripted walk (GMS scenes: 80-300) */
    public static OutPacket moveSpeed(int speed) {
        OutPacket out = new OutPacket(OutHeader.FORCED_STAT_SET);
        out.encodeInt(FORCED_MOVE_SPEED);
        out.encodeInt(speed);
        return out;
    }

    /**
     * Sways the view as if the map floats (GMS scenes: 3/5/30 for all three values, on; then 0s, off). The client
     * ignores it unless fieldId is the map it is in.
     */
    public static OutPacket fieldFloating(int fieldId, int swayX, int swayY, int speed, boolean on) {
        return fieldFloating(fieldId, swayX, swayY, speed, on, 0);
    }

    /** timeMs: the time GMS sends with a sway of 0 that settles a shaking view (Orbis Tower scene: 1500, 500) */
    public static OutPacket fieldFloating(int fieldId, int swayX, int swayY, int speed, boolean on, int timeMs) {
        OutPacket out = new OutPacket(OutHeader.USER_SET_FIELD_FLOATING);
        out.encodeInt(fieldId);
        out.encodeInt(swayX);
        out.encodeInt(swayY);
        out.encodeInt(speed);
        out.encodeByte(on);
        out.encodeInt(timeMs);
        return out;
    }

    /** the guide arrow to an NPC in a map */
    public static OutPacket navigationToNpc(int fieldId, int npcId) {
        return navigationToNpc(fieldId, npcId, 0);
    }

    /** the guide arrow to an NPC in a map for a quest (GMS sends the quest id last when a quest script starts it) */
    public static OutPacket navigationToNpc(int fieldId, int npcId, int questId) {
        OutPacket out = new OutPacket(OutHeader.START_NAVIGATION);
        out.encodeInt(fieldId);
        out.encodeInt(NAVIGATION_TO_NPC);
        out.encodeString(String.valueOf(npcId));
        out.encodeInt(questId);
        return out;
    }

    /**
     * The guide arrow to a portal of a map (GMS 272.3 packet capture 2026-11-21: kind 0 and the portal's name, e.g.
     * "goHome" in the Querencia square, "out00" in a Home).
     */
    public static OutPacket navigationToPortal(int fieldId, String portalName) {
        OutPacket out = new OutPacket(OutHeader.START_NAVIGATION);
        out.encodeInt(fieldId);
        out.encodeInt(0);
        out.encodeString(portalName);
        out.encodeInt(0);
        return out;
    }

    /**
     * An NPC partner that follows the character in this map (SET_PARTNER; GMS 272.3 packet capture 2026-11-21: Amy
     * and Alvin follow you through the Querencia square, byte 1, the NPC template, an id per partner, byte 0).
     */
    public static OutPacket partner(int npcTemplateId, int partnerId) {
        OutPacket out = new OutPacket(OutHeader.SET_PARTNER);
        out.encodeByte(1);
        out.encodeInt(npcTemplateId);
        out.encodeInt(partnerId);
        out.encodeByte(0);
        return out;
    }

    /** ends the guide arrow of the quest being navigated (sent when that quest completes) */
    public static OutPacket clearNavigation(int questId) {
        OutPacket out = new OutPacket(OutHeader.QUEST_NAVIGATION_CLEAR);
        out.encodeInt(questId);
        return out;
    }

    /** ends the avatar's forced action */
    public static OutPacket clearForcedAction() {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.clearForcedAction());
    }

    /** the avatar flag GMS sets on before a held forced action and off after it */
    public static OutPacket actionHold(boolean on) {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.actionHold(on));
    }
}
