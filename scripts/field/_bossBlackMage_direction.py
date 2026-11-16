# The Black Mage's cutscene maps (onUserEnter bossBlackMage_direction / _directionE), as GMS v271 plays the one
# before phase 2: black screen, the scene's spine with its sound, a fade to black, then the phase map. The phases
# that start after one have a scene row in resources/data/blackmage-fight.tsv (its id is this map); the next map is
# that phase's. Set by the calling script: SCENES = {map: (spine path, animation, sound, ms the spine plays)}.
from net.swordie.ms.ext import ServerHooks
from net.swordie.ms.constants import BossConstants
from net.swordie.ms.connection.packet.field import ScenePacket
from net.swordie.ms.world.field.instance.instancehelper.boss import BlackMageFightData

SCENE_KEY = "intro"
BLACK_OUT = "BlackOut"
BLACK_OUT_PATH = "Map/Effect2.img/BlackOut"
BLACK_OUT_Z, BLACK_OUT_ORIGIN = 13, 4
SILENCE = "Bgm00.img/Silence"
FIRST_DELAY_MS, FADE_MS, FADE_OFF_MS, SOUND_VOLUME = 100, 1000, 100, 200
SAFETY_MS = 60000

fieldId = sm.getFieldID()
nextField = 0
for m in range(len(BossConstants.BLACK_MAGE_MODE_KEYS)):
    for phase in range(1, len(BossConstants.BLACK_MAGE_FIELDS[m])):
        e = BlackMageFightData.first(BossConstants.BLACK_MAGE_MODE_KEYS[m], phase, BlackMageFightData.Kind.scene)
        if e is not None and e.id() == fieldId:
            nextField = BossConstants.BLACK_MAGE_FIELDS[m][phase - 1]

scene = SCENES.get(fieldId)
if nextField and scene is not None:
    path, animation, sound, spineMs = scene
    total = FIRST_DELAY_MS + spineMs + FADE_MS
    sm.lockInGameUI(True, False)
    sm.blind(1, 255, 0, 0)
    sm.changeBGM(SILENCE, 0, 0)
    if ServerHooks.isAutomated(sm.getChr()):
        sm.invokeAfterDelay(total, "lockInGameUI", False)
        sm.invokeAfterDelay(total + 20, "warp", nextField, 0)
    else:
        sm.warpLaterIfStillIn(total + SAFETY_MS, fieldId, nextField)  # backup if the client never answers the scene
        sm.sendDelay(FIRST_DELAY_MS)
        if not sm.isSceneSkipping():
            sm.getChr().write(ScenePacket.spineScene(SCENE_KEY, path, animation))
            sm.playSound(sound, SOUND_VOLUME)
            sm.sendDelay(spineMs)
        if not sm.isSceneSkipping():
            sm.onLayer(FADE_MS, BLACK_OUT, 0, 0, BLACK_OUT_Z, BLACK_OUT_PATH, BLACK_OUT_ORIGIN, True, -1, False)
            sm.sendDelay(FADE_MS)
        sm.offSpineScreen(SCENE_KEY, FADE_OFF_MS, "", 0)
        sm.offLayer(FADE_OFF_MS, BLACK_OUT, False)
        sm.lockInGameUI(False)
        sm.warp(nextField, 0)
