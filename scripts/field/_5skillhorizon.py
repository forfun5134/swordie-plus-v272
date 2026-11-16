# Spiegelette's hints under a spotlight: the up-arrow guide at the three maps with a Horizon Portal (quest 1461) and at the Three Doors (quest 1466), the Memory Keeper's Room zoom
from net.swordie.ms.connection.packet.field import FieldPacket, ScenePacket
from net.swordie.ms.ext import ServerHooks
from net.swordie.ms.world.field import FieldLight
from net.swordie.ms.world.field.fieldeffect import IllustrationLayer
BLESSINGS_OF_THE_GODDESS = 1461
MAPLE_GUIDE_5TH_JOB = 102620
MAPLE_GUIDE_ARCANE = 102619
A_GREATER_POWER = 1466
SPIEGELETTE = 9063744
BOX = 37
UP_ARROW_HINT = "Map/Obj/guide.img/tutorial/key/4"
UP_ARROW_HINT_Z = -1073559824
SHORT_FADE_MS = 300
LONG_FADE_MS = 800
CAMERA_RELEASE_MS = 500
SPOTLIGHT = "light0"
SPOTLIGHT_KIND = 1
LIGHTING_ON = 1
SPOT_LAYER = 2
AMBIENT_LAYER = 3
FULL = 255
DIMMED = 50
LIGHT_TWEEN = 4
DIM_MS = 3000
SPOTLIGHT_INNER = 3000
SPOTLIGHT_OUTER = 4000
FOCUS_INNER = 120
FOCUS_OUTER = 160
FOCUS_MS = 1500


def horizonHint(visit, cameraX, cameraY, lightX, lightY, hintX, hintY, text, hintLayer=IllustrationLayer.DEFAULT, lightsOffOnArrival=False):
    if not sm.hasQuest(BLESSINGS_OF_THE_GODDESS) or sm.getQuestEx(MAPLE_GUIDE_5TH_JOB, visit) == "1":
        return
    sm.setQuestEx(MAPLE_GUIDE_5TH_JOB, visit, "1")
    if lightsOffOnArrival:
        lightsOff()
    spiegeletteHint(cameraX, cameraY, lightX, lightY, hintX, hintY, [text], SHORT_FADE_MS, hintLayer)


def light(command):
    sm.getChr().write(FieldPacket.fieldLight(command))


def spotlightOn(x, y):
    light(FieldLight.on(LIGHTING_ON))
    light(FieldLight.color(AMBIENT_LAYER, FULL, FULL, FULL))
    light(FieldLight.create(SPOTLIGHT_KIND, SPOTLIGHT))
    light(FieldLight.color(SPOTLIGHT_KIND, SPOTLIGHT, FULL, FULL, FULL, FULL))
    light(FieldLight.position(SPOTLIGHT_KIND, SPOTLIGHT, x, y))
    light(FieldLight.radius(SPOTLIGHT_KIND, SPOTLIGHT, SPOTLIGHT_INNER, SPOTLIGHT_OUTER))


def spotlightNarrow():
    light(FieldLight.fade(SPOT_LAYER, FULL, FULL, FULL, LIGHT_TWEEN, DIM_MS))
    light(FieldLight.fade(AMBIENT_LAYER, DIMMED, DIMMED, DIMMED, LIGHT_TWEEN, DIM_MS))
    light(FieldLight.radiusTween(SPOTLIGHT_KIND, SPOTLIGHT, FOCUS_INNER, FOCUS_OUTER, LIGHT_TWEEN, FOCUS_MS))


def lightsOff():
    light(FieldLight.off())


def spiegeletteHint(cameraX, cameraY, lightX, lightY, hintX, hintY, lines, openingFadeMs=SHORT_FADE_MS, hintLayer=IllustrationLayer.DEFAULT):
    if ServerHooks.isAutomated(sm.getChr()):
        return
    sm.lockInGameUI(True, False)
    lightsOff()
    sm.sendDelay(500)
    sm.showFade(openingFadeMs)
    spotlightOn(lightX, lightY)
    sm.zoomCamera(3000, 1700, 3000, cameraX, cameraY)
    sm.sendDelay(1300)
    spotlightNarrow()
    sm.sendDelay(800)
    if not sm.isSceneSkipping():
        sm.getChr().write(ScenePacket.illustrationShow("guide", UP_ARROW_HINT, False, hintX, hintY, UP_ARROW_HINT_Z, 300, "", False, hintLayer, -1, 255))
    sm.sendDelay(1000)
    sm.setSpeakerType(3)
    sm.setParam(BOX)
    sm.setColor(1)
    sm.setInnerOverrideSpeakerTemplateID(SPIEGELETTE)
    sm.sendNext(lines[0])
    for line in lines[1:]:
        sm.sendSay(line)
    sm.sendDelay(1000)
    sm.showFade(LONG_FADE_MS)
    sm.moveCamera(True, 0, 0, 0)
    lightsOff()
    sm.getChr().write(ScenePacket.illustrationRemove("guide", 300))
    sm.zoomCameraBack()
    sm.releaseCamera(CAMERA_RELEASE_MS)
    sm.lockInGameUI(False, True)
