# Port Road : Six Path Crossway (993166026), Rondo's Hat (36326). Rondo (scene NPC 1541025) stands on the ledge by the
# Pantheon portal, then the camera shows the bush (Forest 1541028) where his hat is, under the Click marker.
RONDOS_HAT = 36326
OLD_WISCONSIN = 4036848
RONDO = 1541025
CLICK = "Map/Obj/guide.img/tutorial/key/8"
CLICK_X = -820
CLICK_Y = 350
RONDO_X = -828
RONDO_Y = -926
RONDO_CAMERA_X = -771
RONDO_CAMERA_Y = -1036
BUSH_CAMERA_X = -830
BUSH_CAMERA_Y = 370
BUSH_ZOOM = 2000

if sm.hasQuest(RONDOS_HAT) and not sm.hasItem(OLD_WISCONSIN):
    sm.lockInGameUI(True, False)
    sm.removeAdditionalEffect()
    sm.blind(True, 255, 0, 0, 0, 0)
    rondo = sm.sendNpcController(RONDO, RONDO_X, RONDO_Y)
    sm.showNpcSpecialActionByObjectId(rondo, "summon", 0)
    sm.zoomCamera(0, 1000, 0, RONDO_CAMERA_X, RONDO_CAMERA_Y)
    sm.blind(True, 255, 0, 0, 0, 0, 2)
    sm.sendDelay(1200)
    sm.blind(False, 0, 0, 0, 0, 1000)
    sm.sendDelay(2000)
    sm.showFadeTransition(1500, 0, 3000)
    sm.zoomCamera(0, BUSH_ZOOM, 0, BUSH_CAMERA_X, BUSH_CAMERA_Y)
    sm.sendDelay(300)
    sm.removeOverlapScreen(1500)
    sm.sendDelay(2500)
    sm.blind(True, 255, 0, 0, 0, 800)
    sm.sendDelay(800)
    sm.sendNpcController(rondo, False)
    sm.zoomCameraBack()
    # the zooms held the camera on a point: hand it back to the player, or the map doesn't scroll after the scene
    sm.releaseCamera(0)
    sm.blind(False, 0, 0, 0, 0, 800)
    sm.sendDelay(800)
    sm.lockInGameUI(False, True)
    # the Click marker over the bush, set last: set at the start, the scene's removeAdditionalEffect and fades took it
    # off, and the bush (hidden, no name) couldn't be found
    sm.reservedEffectRepeat(CLICK, True, False, CLICK_X, CLICK_Y, 1)
sm.dispose()
