from net.swordie.ms.ext import ServerHooks

COLOSSAL_ROOT_FAREWELL = 993216240
EREVE_SCENE = 913080001

if ServerHooks.isAutomated(chr):
    sm.startQuest(parentID)
    sm.warpInstanceIn(EREVE_SCENE, 0)
    sm.dispose()
sm.warp(COLOSSAL_ROOT_FAREWELL)
sm.dispose()
