package net.swordie.ms.world.field.fieldeffect;

import net.swordie.ms.connection.OutPacket;
import net.swordie.ms.life.mob.Mob;

/**
 * Created on 3/26/2018.
 */
public class FieldEffect {

    private static final int LETTER_BOX_TAIL = -1;

    private FieldEffectType fieldEffectType;
    private String string;
    private String string2;
    private String string3;
    private String string4;
    private int arg1;
    private int arg2;
    private int arg3;
    private int arg4;
    private int arg5;
    private int arg6;
    private long arg7;
    private long arg8;
    private int arg9;
    private int arg10;

    public void encode(OutPacket outPacket) {
        outPacket.encodeByte(getFieldEffectType().getVal());
        switch (getFieldEffectType()) {
            case Summon:
                outPacket.encodeByte(getArg1());
                outPacket.encodeInt(getArg2());
                outPacket.encodeInt(getArg3());
                break;
            case Tremble:
                outPacket.encodeByte(getArg1());
                outPacket.encodeInt(getArg2());
                outPacket.encodeShort(getArg3());
                break;
            case Screen:
            case TopScreen:
                outPacket.encodeString(getString());// Directory to the Effect
                break;
            case FloatingUI:
                outPacket.encodeString(getString());
                outPacket.encodeByte(getArg1());
                outPacket.encodeByte(getArg2());
                break;
            case TopScreenWithOrigin:
                outPacket.encodeString(getString());
                outPacket.encodeByte(getArg1());
                break;
            case Object: // CWKPQ 2pt, 3pt, 4pt, 5pt  Portals in CWKPQ
                outPacket.encodeString(getString());// String
                break;
            case ObjectDisable:
                outPacket.encodeString(getString());// String
                outPacket.encodeByte(getArg1());    // boolean: ON/OFF
                break;
            case PlaySound:
                outPacket.encodeString(getString());// Sound
                outPacket.encodeInt(getArg1());// Volume
                // v265, unknown
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                outPacket.encodeInt(getArg2()); // GMS 1 for a sound it stops later (StopSound), else 0
                break;
            case StopSound:
                outPacket.encodeString(getString());
                outPacket.encodeInt(getArg1());
                break;
            case MobHPTag:
                outPacket.encodeInt(getArg1());     // Mob Template ID
                outPacket.encodeLong(getArg7());    // Mob HP
                outPacket.encodeLong(getArg8());    // Mob max HP
                outPacket.encodeByte(getArg4());    // HP Tag Colour
                outPacket.encodeByte(getArg5());    // HP Tab BG Colour
                break;
            case ChangeBGM:
                outPacket.encodeString(getString());// sDir
                outPacket.encodeInt(getArg1());     // idk
                outPacket.encodeInt(getArg2());     // tStartTime
                outPacket.encodeInt(0); // v265, unknown
                break;
            case BGMVolumeOnly:
                outPacket.encodeByte(getArg1() != 0); // bBGMVolumeOnly
                break;
            case BGMVolume:
                outPacket.encodeInt(getArg1());     // nVolume
                outPacket.encodeInt(getArg2());     // nFadingDuration
                break;
            case RewardRoulette:
                outPacket.encodeInt(getArg1());     // Reward Job ID
                outPacket.encodeInt(getArg2());     // Reward Part ID
                outPacket.encodeInt(getArg3());     // Reward Level ID
                break;
            case ScreenDelayed:
                outPacket.encodeString(getString());// Directory to the Effect
                outPacket.encodeInt(getArg1());     // Delay in ms
                break;
            case TopScreenDelayed:                   // Goes over other effects
                outPacket.encodeString(getString());// Directory to the Effect
                outPacket.encodeInt(getArg1());     // Delay in ms
                break;
            case ScreenAutoLetterBox:
                outPacket.encodeString(getString());// Path to the Effect
                outPacket.encodeInt(getArg1());     // Delay in ms
                outPacket.encodeInt(LETTER_BOX_TAIL);
                break;
            case Blind:
                outPacket.encodeByte(getArg1());
                outPacket.encodeShort(getArg2());
                outPacket.encodeShort(getArg3());
                outPacket.encodeShort(getArg4());
                outPacket.encodeShort(getArg5());
                outPacket.encodeInt(getArg6());
                outPacket.encodeInt((int) getArg7()); // new int
                break;
            case GreyScale:
                outPacket.encodeShort(getArg1());   // GreyField Type
                outPacket.encodeByte(getArg2());    // boolean: ON/OFF
                break;
            case OnOffLayer:
                outPacket.encodeByte(getArg1());    // nType (0 = On, 1 = Move, 2 = Off)
                outPacket.encodeInt(getArg2());     // FadeIn tDuration
                outPacket.encodeString(getString());// sKey
                if (getArg1() == 0) {
                    outPacket.encodeInt(getArg3()); // nRX
                    outPacket.encodeInt(getArg4()); // nRY
                    outPacket.encodeInt(getArg5()); // nZ
                    outPacket.encodeString(getString2()); // pOrigin
                    outPacket.encodeInt(getArg6()); // nOrigin
                    outPacket.encodeByte((byte) getArg7()); // bPostRender
                    outPacket.encodeInt(getArg9()); // idk
                    outPacket.encodeByte(0); // size: nonzero resizes the layer to it and centres it (v271 0x1434c22e0); 0 = as drawn (GMS)
                    outPacket.encodeInt(0);         // new 209
                    outPacket.encodeInt(getArg10());         // duration
                    outPacket.encodeByte(0); // v265, unknown
                } else if (getArg1() == 1) {
                    outPacket.encodeInt(getArg3()); // nDX
                    outPacket.encodeInt(getArg4()); // nDY
                } else if (getArg1() == 2) {
                    outPacket.encodeByte((byte) getArg8()); // ?
                } else if (getArg1() == 3) {
                    outPacket.encodeString(getString2());
                    outPacket.encodeInt(getArg3());
                    outPacket.encodeInt(getArg4());
                } else if (getArg1() == LAYER_ALPHA) {
                    outPacket.encodeInt(getArg3());
                    outPacket.encodeInt(0);
                    outPacket.encodeShort(0);
                }
                break;
            case MemoryOpen:
                outPacket.encodeString(string);
                outPacket.encodeInt(arg1); // the layer's z, the illustrations drawn on it carry the same
                break;
            case MemoryMask:
                outPacket.encodeString(string);
                outPacket.encodeString(string2);
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                outPacket.encodeInt(arg4);
                outPacket.encodeInt(arg5);
                outPacket.encodeInt(arg6);
                outPacket.encodeInt(0);
                outPacket.encodeInt(MEMORY_MASK_FLAG);
                outPacket.encodeArr(new byte[MEMORY_MASK_ZEROES]);
                outPacket.encodeDouble(MEMORY_MASK_SCALE);
                outPacket.encodeDouble(MEMORY_MASK_SCALE);
                break;
            case MemoryClose:
                outPacket.encodeString(string);
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(0);
                break;
            case Overlap:                    // Takes a Snapshot of the Client and slowly fades away
                outPacket.encodeInt(getArg1());     // Duration of the overlap (ms)
                break;
            case OverlapDetail:
                outPacket.encodeInt(getArg1());     // Fade In
                outPacket.encodeInt(getArg2());     // wait time
                outPacket.encodeInt(getArg3());     // Fade Out
                outPacket.encodeByte(getArg4());    // some boolean
                break;
            case RemoveOverlapDetail:
                outPacket.encodeInt(getArg1());     // Fade Out duration
                break;
            case ColorChange:
                outPacket.encodeShort(getArg1());   // GreyField Type (but doesn't contain Reactor
                outPacket.encodeShort(getArg2());   // red      (255 is normal value)
                outPacket.encodeShort(getArg3());   // green    (255 is normal value)
                outPacket.encodeShort(getArg4());   // blue     (255 is normal value)
                outPacket.encodeInt(getArg5());     // time in ms, that it takes to transition from old colours to the new colours
                outPacket.encodeInt(0);          // is in queue
                if (getArg1() == 4) {// Npc
                    outPacket.encodeInt(getArg6()); // Npc Id (?)
                }
                break;
            case StageClear:
                outPacket.encodeInt(getArg1());     // Exp Number given
                break;
            case SpineScreen:
                outPacket.encodeByte(getArg1()); // bBinary
                outPacket.encodeByte(getArg2()); // bLoop
                outPacket.encodeByte(getArg3()); // bPostRender
                outPacket.encodeInt(getArg4()); // tEndDelay
                outPacket.encodeString(getString()); // sPath
                outPacket.encodeString(getString2()); // sAnimationName
                outPacket.encodeString(getString4()); // sIdk

                outPacket.encodeByte(getArg5() != 0); // bIdk
                outPacket.encodeInt(getArg6()); // nIdk1
                outPacket.encodeInt((int) getArg7()); // nIdk2
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);

                boolean hasKey = getString3() != null && !"".equals(getString3());
                outPacket.encodeByte(hasKey);
                if (hasKey) {
                    outPacket.encodeString(getString3()); // sKeyName
                }
                break;
            case OffSpineScreen:
                outPacket.encodeString(getString()); // sKeyName
                outPacket.encodeInt(getArg1()); // nType
                if (getArg1() == 1) {
                    outPacket.encodeInt(getArg2()); // tAlpha
                } else if (getArg1() == 2) {
                    outPacket.encodeString(getString2()); // sAnimationName
                }
                break;
            case BossEnterSkeleton:
                outPacket.encodeShort(0); // GMS sends 0
                outPacket.encodeString(string); // path
                outPacket.encodeInt(BOSS_ENTER_GMS_VALUE);
                outPacket.encodeByte(true);
                outPacket.encodeString(string2); // animation
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeInt(arg1); // x
                outPacket.encodeInt(arg2); // y
                outPacket.encodeInt(FULL_ALPHA);
                outPacket.encodeString("");
                break;
            case BossEnterAnimation:
                outPacket.encodeShort(0); // GMS sends 0
                outPacket.encodeString(string); // path
                outPacket.encodeInt(BOSS_ENTER_GMS_VALUE);
                outPacket.encodeArr(BOSS_ENTER_ANI_TAIL);
                break;
            case IllustrationShow:
                outPacket.encodeString(string); // key
                outPacket.encodeString(string2); // path
                outPacket.encodeByte(arg1); // flip
                outPacket.encodeInt(arg2); // x
                outPacket.encodeInt(arg3); // y
                outPacket.encodeInt(arg4); // z
                outPacket.encodeInt(arg5); // fade-in ms
                outPacket.encodeInt(ILLUSTRATION_UNTIL_REMOVED);
                outPacket.encodeString(string3);
                outPacket.encodeByte(arg6); // animate
                outPacket.encodeInt((int) arg7);
                outPacket.encodeInt(arg9); // repeat
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(arg10); // alpha
                // 0 nearly always; 1 on the Resistance intro's first escape illustration, which GMS shows shaking
                outPacket.encodeByte((int) arg8);
                outPacket.encodeString(string4 == null ? "" : string4); // the memory layer it is drawn on
                break;
            case IllustrationRemove:
                outPacket.encodeString(string); // key
                outPacket.encodeInt(arg1); // fade-out ms
                break;
            case IllustrationScale:
                outPacket.encodeString(string); // key
                outPacket.encodeInt(arg1); // x %
                outPacket.encodeInt(arg2); // y %
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeString("");
                outPacket.encodeInt(0); // GMS sends 0
                break;
            case SpineScene:
                outPacket.encodeString(string); // key
                outPacket.encodeString(string2); // path
                outPacket.encodeByte(true);
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2);
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeString(string3); // animation
                outPacket.encodeByte(0); // GMS sends 0
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeByte(0); // no second animation
                outPacket.encodeInt(0); // GMS sends 0
                outPacket.encodeInt(FULL_ALPHA);
                break;
            case ScreenOverlay:
                outPacket.encodeInt(arg1); // 1 on, 0 off
                break;
            case SpineSceneEnd:
                outPacket.encodeString(string); // key
                outPacket.encodeInt(arg1);
                outPacket.encodeInt(arg2); // ms
                break;
            case KeyedLayer:
                outPacket.encodeInt(arg1);
                outPacket.encodeString(string);
                outPacket.encodeInt(arg2);
                if (arg1 == KEYED_LAYER_OFF) {
                    outPacket.encodeByte(0);
                    break;
                }
                outPacket.encodeInt(arg3);
                if (arg1 == KEYED_LAYER_ALPHA) {
                    outPacket.encodeInt(arg4);
                    outPacket.encodeInt(arg5);
                    break;
                }
                outPacket.encodeInt(arg4);
                outPacket.encodeInt(arg5);
                outPacket.encodeString(string2);
                outPacket.encodeInt(0);
                outPacket.encodeByte(true);
                outPacket.encodeInt(KEYED_LAYER_UNTIL_REMOVED);
                outPacket.encodeByte(false);
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                outPacket.encodeString("");
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                break;
            case ImageFade:
                outPacket.encodeInt(arg1);
                outPacket.encodeString(string);
                outPacket.encodeString(string2);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(arg3);
                break;
            case WarpDrive:
                outPacket.encodeInt(arg1);
                outPacket.encodeString(string);
                outPacket.encodeInt(arg2);
                outPacket.encodeInt(0);
                outPacket.encodeInt(0);
                outPacket.encodeInt(arg3);
                outPacket.encodeInt(arg4);
                outPacket.encodeInt(arg5);
                outPacket.encodeInt(arg6);
                break;
        }
    }

    /** A full-screen image fading out (phase 0) or in (phase 1); 272 0x142e42b20 reads a second string, GMS sends it empty. */
    public static FieldEffect imageFade(int phase, String path, int arg, int arg2) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ImageFade);
        fieldEffect.setArg1(phase);
        fieldEffect.setString(path);
        fieldEffect.string2 = "";
        fieldEffect.setArg2(arg);
        fieldEffect.setArg3(arg2);
        return fieldEffect;
    }

    /** The client's named screen warp, out (phase 0) or in (phase 1), for durationMs; params as GMS sends them. */
    public static FieldEffect warpDrive(int phase, String name, int durationMs, int[] params) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.WarpDrive);
        fieldEffect.setArg1(phase);
        fieldEffect.setString(name);
        fieldEffect.setArg2(durationMs);
        fieldEffect.setArg3(params[0]);
        fieldEffect.setArg4(params[1]);
        fieldEffect.setArg5(params[2]);
        fieldEffect.setArg6(params[3]);
        return fieldEffect;
    }

    private static final int FULL_ALPHA = 255;
    private static final int KEYED_LAYER_ON = 0;
    private static final int KEYED_LAYER_OFF = 1;
    private static final int KEYED_LAYER_ALPHA = 2;
    private static final int KEYED_LAYER_UNTIL_REMOVED = -1;
    /** OnOffLayer type that fades a layer to an alpha */
    private static final int LAYER_ALPHA = 5;
    private static final int MEMORY_MASK_FLAG = 1;
    private static final int MEMORY_MASK_ZEROES = 16;
    private static final double MEMORY_MASK_SCALE = 1.0;
    /** an int GMS sends in every boss entrance animation */
    private static final int BOSS_ENTER_GMS_VALUE = 9001;
    /** the rest of a boss entrance animation as GMS sends it */
    private static final byte[] BOSS_ENTER_ANI_TAIL = {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, (byte) 0xff, 0, 0, 0};
    /** illustration values GMS sends the same every time */
    private static final int ILLUSTRATION_UNTIL_REMOVED = -1;
    private static final String ILLUSTRATION_ORIGIN_CENTER = "cc";
    private static final String ILLUSTRATION_ORIGIN_NPC = "npc";
    private static final int ILLUSTRATION_OPAQUE = 255;
    private static final int SPINE_SCENE_Z = 2;

    /** A boss's entrance skeleton animation (Mob/BossPattern/BossEnterAni.img/...skel) at x, y. */
    public static FieldEffect bossEnterSkeleton(String path, String animation, int x, int y) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.BossEnterSkeleton);
        fieldEffect.string = path;
        fieldEffect.string2 = animation;
        fieldEffect.arg1 = x;
        fieldEffect.arg2 = y;
        return fieldEffect;
    }

    /** A boss's entrance animation (Mob/BossPattern/BossEnterAni.img/...; First Adversary). */
    public static FieldEffect bossEnterAnimation(String path) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.BossEnterAnimation);
        fieldEffect.string = path;
        return fieldEffect;
    }

    /**
     * Shows an illustration (an Effect/... image path) under a key; later effects with the same key scale or remove it.
     *
     * @param z       draw layer among the scene's illustrations
     * @param animate plays the image's frames
     * @param repeat  frame loops, -1 for endless
     * @param alpha   0-255
     */
    public static FieldEffect illustrationShow(String key, String path, boolean flip, int x, int y, int z,
                                               int fadeInMs, boolean animate, int repeat, int alpha) {
        return illustrationShow(key, path, flip, x, y, z, fadeInMs, ILLUSTRATION_ORIGIN_CENTER, animate,
                IllustrationLayer.DEFAULT, repeat, alpha);
    }

    /**
     * An illustration with its anchor and layer named.
     *
     * @param origin what x and y count from: "cc" the screen centre, npcOrigin(objectId) an NPC of the scene
     */
    public static FieldEffect illustrationShow(String key, String path, boolean flip, int x, int y, int z,
                                               int fadeInMs, String origin, boolean animate, IllustrationLayer layer,
                                               int repeat, int alpha) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.IllustrationShow);
        fieldEffect.string3 = origin;
        fieldEffect.arg7 = layer.getVal();
        fieldEffect.string = key;
        fieldEffect.string2 = path;
        fieldEffect.arg1 = flip ? 1 : 0;
        fieldEffect.arg2 = x;
        fieldEffect.arg3 = y;
        fieldEffect.arg4 = z;
        fieldEffect.arg5 = fadeInMs;
        fieldEffect.arg6 = animate ? 1 : 0;
        fieldEffect.arg9 = repeat;
        fieldEffect.arg10 = alpha;
        return fieldEffect;
    }

    /**
     * An illustration with the flag byte after its alpha set: GMS sends 1 for the Resistance intro's first escape
     * illustration (Effect/Direction45.img/2025_resistance/illust/0),
     * which shows shaking there; its other illustrations, and every other one logged, send 0. What the byte means
     * beyond that isn't known.
     */
    public static FieldEffect illustrationShow(String key, String path, boolean flip, int x, int y, int z,
                                               int fadeInMs, String origin, boolean animate, IllustrationLayer layer,
                                               int repeat, int alpha, boolean flag) {
        FieldEffect fieldEffect = illustrationShow(key, path, flip, x, y, z, fadeInMs, origin, animate, layer, repeat,
                alpha);
        fieldEffect.arg8 = flag ? 1 : 0;
        return fieldEffect;
    }

    public static String npcOrigin(int npcObjectId) {
        return ILLUSTRATION_ORIGIN_NPC + npcObjectId;
    }

    public static FieldEffect illustrationRemove(String key, int fadeOutMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.IllustrationRemove);
        fieldEffect.string = key;
        fieldEffect.arg1 = fadeOutMs;
        return fieldEffect;
    }

    /** Scales an illustration, in percent. */
    public static FieldEffect illustrationScale(String key, int scaleX, int scaleY) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.IllustrationScale);
        fieldEffect.string = key;
        fieldEffect.arg1 = scaleX;
        fieldEffect.arg2 = scaleY;
        return fieldEffect;
    }

    /**
     * A full-screen spine scene under a key (boss intros, the Black Mage phase cutscenes); OffSpineScreen with the key
     * ends it. Values as GMS.
     */
    public static FieldEffect spineScene(String key, String path, String animation) {
        return spineScene(key, path, animation, SPINE_SCENE_Z, 0);
    }

    /** A spine scene with the two ints GMS varies between scenes (the Cygnus Trials send 0 and 1000). */
    public static FieldEffect spineScene(String key, String path, String animation, int z, int durationMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.SpineScene);
        fieldEffect.string = key;
        fieldEffect.string2 = path;
        fieldEffect.string3 = animation;
        fieldEffect.arg1 = z;
        fieldEffect.arg2 = durationMs;
        return fieldEffect;
    }

    /** Ends a spine scene shown under the key (client field effect 85: key, mode, ms). */
    public static FieldEffect spineSceneEnd(String key, int mode, int fadeMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.SpineSceneEnd);
        fieldEffect.string = key;
        fieldEffect.arg1 = mode;
        fieldEffect.arg2 = fadeMs;
        return fieldEffect;
    }

    /** Opens the memory flash of a key; the illustration shown under the same key is its picture. */
    public static FieldEffect memoryOpen(String key) {
        return memoryOpen(key, 0);
    }

    /** A memory layer at its z. */
    public static FieldEffect memoryOpen(String key, int z) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.MemoryOpen);
        fieldEffect.string = key;
        fieldEffect.arg1 = z;
        return fieldEffect;
    }

    /** An illustration drawn on a memory layer opened with {@link #memoryOpen(String, int)}, at the layer's z. */
    public static FieldEffect illustrationShowOnMemory(String memoryKey, int z, String key, String path, int x, int y,
                                                       int repeat) {
        FieldEffect fieldEffect = illustrationShow(key, path, false, x, y, z, 0, false, repeat, ILLUSTRATION_OPAQUE);
        fieldEffect.string4 = memoryKey;
        return fieldEffect;
    }

    /**
     * Reveals the key's illustration through a transition mask (Effect/TransitionMask.img/...) laid over x, y,
     * width x height; GMS sends -800, -500, 1600 x 850, step 50, 1200 ms.
     */
    public static FieldEffect memoryMask(String key, String maskPath, int x, int y, int width, int height, int step,
                                         int durationMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.MemoryMask);
        fieldEffect.string = key;
        fieldEffect.string2 = maskPath;
        fieldEffect.arg1 = x;
        fieldEffect.arg2 = y;
        fieldEffect.arg3 = width;
        fieldEffect.arg4 = height;
        fieldEffect.arg5 = step;
        fieldEffect.arg6 = durationMs;
        return fieldEffect;
    }

    /** Closes the memory flash of a key; GMS sends step 80, 1200 ms. */
    public static FieldEffect memoryClose(String key, int step, int durationMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.MemoryClose);
        fieldEffect.string = key;
        fieldEffect.arg1 = step;
        fieldEffect.arg2 = durationMs;
        return fieldEffect;
    }

    /** Shows an effect image under a key at x, y on draw layer z, fading in over the time; keyedLayerOff removes it. */
    public static FieldEffect keyedLayerOn(String key, int fadeInMs, int x, int y, int z, String path) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.KeyedLayer);
        fieldEffect.arg1 = KEYED_LAYER_ON;
        fieldEffect.string = key;
        fieldEffect.arg2 = fadeInMs;
        fieldEffect.arg3 = x;
        fieldEffect.arg4 = y;
        fieldEffect.arg5 = z;
        fieldEffect.string2 = path;
        return fieldEffect;
    }

    public static FieldEffect keyedLayerOff(String key, int fadeOutMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.KeyedLayer);
        fieldEffect.arg1 = KEYED_LAYER_OFF;
        fieldEffect.string = key;
        fieldEffect.arg2 = fadeOutMs;
        return fieldEffect;
    }

    /** Fades a keyed layer from one alpha (0-255) to another over the duration, after the delay (client 0x1434c5cf0). */
    public static FieldEffect keyedLayerAlpha(String key, int fromAlpha, int toAlpha, int durationMs, int delayMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.KeyedLayer);
        fieldEffect.arg1 = KEYED_LAYER_ALPHA;
        fieldEffect.string = key;
        fieldEffect.arg2 = fromAlpha;
        fieldEffect.arg3 = toAlpha;
        fieldEffect.arg4 = durationMs;
        fieldEffect.arg5 = delayMs;
        return fieldEffect;
    }

    /** Fades the layer of a key to an alpha (0-255) over the duration. */
    public static FieldEffect layerAlpha(String key, int durationMs, int alpha) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.OnOffLayer);
        fieldEffect.arg1 = LAYER_ALPHA;
        fieldEffect.arg2 = durationMs;
        fieldEffect.string = key;
        fieldEffect.arg3 = alpha;
        return fieldEffect;
    }

    private static final int TREMBLE_ON = 1;
    private static final int TREMBLE_LIGHT = 0;
    private static final int TREMBLE_STRENGTH = 30;

    /** The screen shake GMS sends when a Zakum arm lands its slam. */
    public static FieldEffect tremble(int delayMs) {
        return tremble(true, delayMs);
    }

    /** heavy: GMS's byte 1 (Zakum's slam); 0 for the Tower of Oz barrier hit */
    public static FieldEffect tremble(boolean heavy, int delayMs) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.Tremble);
        fieldEffect.arg1 = heavy ? TREMBLE_ON : TREMBLE_LIGHT;
        fieldEffect.arg2 = delayMs;
        fieldEffect.arg3 = TREMBLE_STRENGTH;
        return fieldEffect;
    }

    /** The client's built-in screen overlay on or off (GMS: on before Lotus phase 3's transition). */
    public static FieldEffect screenOverlay(boolean on) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ScreenOverlay);
        fieldEffect.arg1 = on ? 1 : 0;
        return fieldEffect;
    }

    /** GMS sends every boss bar on this scale: max HP as this, HP the same share of it. */
    private static final long HP_TAG_SCALE = 2_100_000_000L;

    public static FieldEffect mobHPTagFieldEffect(Mob mob) {
        return mobHPTagFieldEffect(mob, mob.getHpTagFace());
    }

    /** The boss bar for this mob's HP under the given mob's id and colors (the form that was hit, or the mob itself). */
    public static FieldEffect mobHPTagFieldEffect(Mob mob, Mob face) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.MobHPTag);

        long max = mob.getMaxHp(), hp = Math.max(0, Math.min(mob.getHp(), max));
        fieldEffect.setArg1(face.getTemplateId());
        fieldEffect.setArg7(max > HP_TAG_SCALE ? (long) Math.ceil(hp * (double) HP_TAG_SCALE / max) : hp);
        fieldEffect.setArg8(Math.min(max, HP_TAG_SCALE));
        fieldEffect.setArg4(face.getMobInfo().getHpTagColor());
        fieldEffect.setArg5(face.getMobInfo().getHpTagBgcolor());

        return fieldEffect;
    }

    private static final long HP_TAG_END = -1;

    /** The one HP tag GMS sends for an HPgaugeHide mob: at its death, right before it leaves, with HP -1. */
    public static FieldEffect mobHPTagEndFieldEffect(Mob mob) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.MobHPTag);
        fieldEffect.setArg1(mob.getTemplateId());
        fieldEffect.setArg7(HP_TAG_END);
        fieldEffect.setArg8(Math.min(mob.getMaxHp(), HP_TAG_SCALE));
        fieldEffect.setArg4(mob.getMobInfo().getHpTagColor());
        fieldEffect.setArg5(mob.getMobInfo().getHpTagBgcolor());
        return fieldEffect;
    }

    public static FieldEffect changeBGM(String dir, int startTime, int idk) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ChangeBGM);

        fieldEffect.setString(dir);
        fieldEffect.setArg1(startTime);
        fieldEffect.setArg2(idk);

        return fieldEffect;
    }

    public static FieldEffect bgmVolumeOnly(boolean volumeOnly) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.BGMVolumeOnly);

        fieldEffect.setArg1(volumeOnly ? 1 : 0);

        return fieldEffect;
    }

    public static FieldEffect bgmVolume(int volume, int fadingDuration) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.BGMVolume);

        fieldEffect.setArg1(volume);
        fieldEffect.setArg2(fadingDuration);

        return fieldEffect;
    }

    public static FieldEffect screen(String path) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.Screen);
        fieldEffect.setString(path);
        return fieldEffect;
    }

    /** A screen effect drawn over the others. */
    public static FieldEffect topScreen(String path) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.TopScreen);
        fieldEffect.setString(path);
        return fieldEffect;
    }

    public static FieldEffect getFieldEffectFromWz(String dir, int delay) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ScreenAutoLetterBox);

        fieldEffect.setString(dir);
        fieldEffect.setArg1(delay);

        return fieldEffect;
    }

    public static FieldEffect getFieldEffectFromObject(String dir) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.Object);
        fieldEffect.setString(dir);

        return fieldEffect;
    }

    public static FieldEffect getFieldEffectFromObjectDisable(String dir, boolean setDisabled){
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ObjectDisable);
        fieldEffect.setString(dir);
        fieldEffect.setArg1(setDisabled == true ? 1 : 0);

        return fieldEffect;

    }

    public static FieldEffect getFieldBackgroundEffectFromWz(String dir, int delay) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ScreenDelayed);

        fieldEffect.setString(dir);
        fieldEffect.setArg1(delay);

        return fieldEffect;
    }

    public static FieldEffect getOffFieldEffectFromWz(String dir, int delay) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.TopScreenDelayed);

        fieldEffect.setString(dir);
        fieldEffect.setArg1(delay);

        return fieldEffect;
    }

    public static FieldEffect setFieldGrey(GreyFieldType greyFieldType, boolean setGrey) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.GreyScale);

        fieldEffect.setArg1(greyFieldType.getVal());
        fieldEffect.setArg2(setGrey ? 1 : 0);

        return fieldEffect;
    }

    public static FieldEffect setFieldColor(GreyFieldType colorFieldType, short red, short green, short blue, int time) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.ColorChange);

        fieldEffect.setArg1(colorFieldType.getVal());
        fieldEffect.setArg2(red);
        fieldEffect.setArg3(green);
        fieldEffect.setArg4(blue);
        fieldEffect.setArg5(time);

        return fieldEffect;
    }

    public static FieldEffect showClearStageExpWindow(int expNumber) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.StageClear);

        fieldEffect.setArg1(expNumber);

        return fieldEffect;
    }

    public static FieldEffect takeSnapShotOfClient(int duration) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.Overlap);

        fieldEffect.setArg1(duration);

        return fieldEffect;
    }

    public static FieldEffect onOffLayer(int type, int duration, String key, int x, int y, int z, String origin, int org, boolean postRender, int idk, boolean repeat) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.OnOffLayer);

        fieldEffect.setArg1(type);
        fieldEffect.setArg2(duration);
        fieldEffect.setString(key);
        fieldEffect.setArg3(x);
        fieldEffect.setArg4(y);
        fieldEffect.setArg5(z);
        fieldEffect.setString2(origin);
        fieldEffect.setArg6(org);
        fieldEffect.setArg7(postRender ? 1 : 0);
        fieldEffect.setArg9(idk);
        fieldEffect.setArg8(repeat ? 1 : 0); // unsure if it's repeat
        fieldEffect.setArg10(repeat ? 1 : 0); // GMS: 1 on a looping animation (starAni), 0 on a still

        return fieldEffect;
    }

    public static FieldEffect takeSnapShotOfClient2(int transitionDurationToSnapShot, int inBetweenDuration, int transitionBack, boolean someBoolean) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.OverlapDetail);

        fieldEffect.setArg1(transitionDurationToSnapShot);
        fieldEffect.setArg2(inBetweenDuration);
        fieldEffect.setArg3(transitionBack);
        fieldEffect.setArg4(someBoolean ? 1 : 0);

        return fieldEffect;
    }

    public static FieldEffect removeOverlapScreen(int duration) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.RemoveOverlapDetail);

        fieldEffect.setArg1(duration);

        return fieldEffect;
    }

    /** A UI image from the client's effect files on a numbered slot (Tower of Oz 14F: colossus/msg1 on 7, colossus/exit on 8). */
    public static FieldEffect floatingUI(String path, int slot, boolean show) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.FloatingUI);
        fieldEffect.setString(path);
        fieldEffect.setArg1(slot);
        fieldEffect.setArg2(show ? 1 : 0);
        return fieldEffect;
    }

    public static FieldEffect playSound(String sound, int vol) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.PlaySound);

        fieldEffect.setString(sound);
        fieldEffect.setArg1(vol);

        return fieldEffect;
    }

    /**
     * A sound GMS stops later with stopSound (Resistance intro log: the helicopter sounds); its last
     * int is 1 where playSound's is 0 (likely: keep playing until stopped).
     */
    public static FieldEffect playSoundUntilStopped(String sound, int vol) {
        FieldEffect fieldEffect = playSound(sound, vol);
        fieldEffect.setArg2(1);
        return fieldEffect;
    }

    /** Stops a sound started with playSoundUntilStopped. GMS sends -1, or 400 or 1000 (likely a fade, ms). */
    public static FieldEffect stopSound(String sound, int value) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.StopSound);
        fieldEffect.setString(sound);
        fieldEffect.setArg1(value);
        return fieldEffect;
    }

    public static FieldEffect blind(int enable, int x, int color, int unk1, int unk2, int time) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.Blind);

        fieldEffect.setArg1(enable);
        fieldEffect.setArg2(x);
        fieldEffect.setArg3(color);
        fieldEffect.setArg4(unk1);
        fieldEffect.setArg5(unk2);
        fieldEffect.setArg6(time);

        return fieldEffect;
    }

    public static FieldEffect spineScreen(boolean binary, boolean loop, boolean postRender, int endDelay, String path,
                                          String animationName, String keyName) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.SpineScreen);

        fieldEffect.arg1 = binary ? 1 : 0;
        fieldEffect.arg2 = loop ? 1 : 0;
        fieldEffect.arg3 = postRender ? 1 : 0;
        fieldEffect.arg4 = endDelay;
        fieldEffect.string = path;
        fieldEffect.string2 = animationName;
        fieldEffect.string3 = keyName;

        return fieldEffect;
    }

    public static FieldEffect offSpineScreen(String keyName, int type, String aniName, int alphaDecayTime) {
        FieldEffect fieldEffect = new FieldEffect(FieldEffectType.OffSpineScreen);

        fieldEffect.string = keyName;
        fieldEffect.arg1 = type;
        fieldEffect.string2 = aniName;
        fieldEffect.arg2 = alphaDecayTime;

        return fieldEffect;
    }

    public static FieldEffect of(int fieldEffectType,
        String string,
        String string2,
        String string3,
        String string4,
        int arg1,
        int arg2,
        int arg3,
        int arg4,
        int arg5,
        int arg6,
        long arg7,
        long arg8,
        int arg9,
        int arg10
    ) {
        var fieldEffect = new FieldEffect(FieldEffectType.values()[fieldEffectType]);

        fieldEffect.string = string;
        fieldEffect.string2 = string2;
        fieldEffect.string3 = string3;
        fieldEffect.string4 = string4;
        fieldEffect.arg1 = arg1;
        fieldEffect.arg2 = arg2;
        fieldEffect.arg3 = arg3;
        fieldEffect.arg4 = arg4;
        fieldEffect.arg5 = arg5;
        fieldEffect.arg6 = arg6;
        fieldEffect.arg7 = arg7;
        fieldEffect.arg8 = arg8;
        fieldEffect.arg9 = arg9;
        fieldEffect.arg10 = arg10;

        return fieldEffect;
    }

    public FieldEffect(FieldEffectType fieldEffectType) {
        this.fieldEffectType = fieldEffectType;
    }

    public FieldEffect() {
    }

    public FieldEffectType getFieldEffectType() {
        return fieldEffectType;
    }

    public void setFieldEffectType(FieldEffectType fieldEffectType) {
        this.fieldEffectType = fieldEffectType;
    }

    public String getString() {
        return string;
    }

    public void setString(String string) {
        this.string = string;
    }

    public String getString2() {
        return string2;
    }

    public void setString2(String string2) {
        this.string2 = string2;
    }

    public String getString3() {
        return string3;
    }

    public int getArg1() {
        return arg1;
    }

    public void setArg1(int arg1) {
        this.arg1 = arg1;
    }

    public int getArg2() {
        return arg2;
    }

    public void setArg2(int arg2) {
        this.arg2 = arg2;
    }

    public int getArg3() {
        return arg3;
    }

    public void setArg3(int arg3) {
        this.arg3 = arg3;
    }

    public int getArg4() {
        return arg4;
    }

    public void setArg4(int arg4) {
        this.arg4 = arg4;
    }

    public int getArg5() {
        return arg5;
    }

    public void setArg5(int arg5) {
        this.arg5 = arg5;
    }

    public int getArg6() {
        return arg6;
    }

    public void setArg6(int arg6) {
        this.arg6 = arg6;
    }

    public long getArg7() {
        return arg7;
    }

    public void setArg7(long arg7) {
        this.arg7 = arg7;
    }

    public long getArg8() {
        return arg8;
    }

    public void setArg8(long arg8) {
        this.arg8 = arg8;
    }

    public int getArg9() {
        return arg9;
    }

    public void setArg9(int arg9) {
        this.arg9 = arg9;
    }

    public int getArg10() {
        return arg10;
    }

    public void setArg10(int arg10) {
        this.arg10 = arg10;
    }

    public String getString4() {
        return string4;
    }

    public void setString4(String string4) {
        this.string4 = string4;
    }
}
