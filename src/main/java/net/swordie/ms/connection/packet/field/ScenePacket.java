package net.swordie.ms.connection.packet.field;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.connection.packet.InGameDirectionEvent;
import net.swordie.ms.connection.packet.MapLoadable;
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

    /** See FieldEffect.illustrationShow with the flag byte. */
    public static OutPacket illustrationShow(String key, String path, boolean flip, int x, int y, int z, int fadeInMs,
                                             String origin, boolean animate, IllustrationLayer layer, int repeat,
                                             int alpha, boolean flag) {
        return FieldPacket.fieldEffect(FieldEffect.illustrationShow(key, path, flip, x, y, z, fadeInMs, origin,
                animate, layer, repeat, alpha, flag));
    }

    /** FIELD_TAG_FADE: fades the map objects and backgrounds tagged with the tag out (visible false) or in. */
    public static OutPacket fieldTagFade(String tag, boolean visible, int timeMs) {
        return MapLoadable.tagFade(tag, visible, timeMs);
    }

    /** See FieldEffect.spineScene. */
    public static OutPacket cameraZoomBack() {
        return UserLocal.inGameDirectionEvent(InGameDirectionEvent.cameraZoomBack());
    }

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


    /** the avatar's walking speed for a scripted walk (GMS scenes: 80-300) */
    public static OutPacket moveSpeed(int speed) {
        OutPacket packet = new OutPacket(OutHeader.FORCED_STAT_SET);
        packet.encodeInt(FORCED_MOVE_SPEED);
        packet.encodeInt(speed);
        return packet;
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

    /**
     * ACTION_LAYER_RELMOVE as GMS 272.3 sends it (Resistance intro log): an NPC's template id and three
     * ints (0, 30, 0 for Vita out of her vat; 0, -420, 0 for J as he jumps down). What the ints mean isn't known
     * (likely a relative move of the NPC's layer); scripts send GMS's values as they are.
     */
    public static OutPacket actionLayerRelMove(int npcTemplateId, int a, int b, int c) {
        OutPacket out = new OutPacket(OutHeader.ACTION_LAYER_RELMOVE);
        out.encodeInt(npcTemplateId);
        out.encodeInt(a);
        out.encodeInt(b);
        out.encodeInt(c);
        return out;
    }

    /** the guide arrow to an NPC in a map */
    public static OutPacket navigationToNpc(int fieldId, int npcId) {
        return navigationToNpc(fieldId, npcId, 0);
    }

    /** the guide arrow to an NPC in a map for a quest (GMS sends the quest id last when a quest script starts it) */
    public static OutPacket navigationToNpc(int fieldId, int npcId, int questId) {
        OutPacket packet = new OutPacket(OutHeader.START_NAVIGATION);
        packet.encodeInt(fieldId);
        packet.encodeInt(NAVIGATION_TO_NPC);
        packet.encodeString(String.valueOf(npcId));
        packet.encodeInt(questId);
        return packet;
    }


    private static final int PARTNER_SET = 1;
    private static final int PARTNER_FLAG_NONE = 0;

    /**
     * An NPC partner that follows the character in this map (SET_PARTNER; GMS 272.3: Amy
     * and Alvin follow you through the Querencia square, byte 1, the NPC template, an id per partner, byte 0).
     */
    public static OutPacket partner(int npcTemplateId, int partnerId) {
        OutPacket out = new OutPacket(OutHeader.SET_PARTNER);
        out.encodeByte(PARTNER_SET);
        out.encodeInt(npcTemplateId);
        out.encodeInt(partnerId);
        out.encodeByte(PARTNER_FLAG_NONE);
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
