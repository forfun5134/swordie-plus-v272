from net.swordie.ms.ext import ServerHooks

COLOSSAL_ROOT_DREAM = 993216239

if ServerHooks.isAutomated(chr):
    sm.completeQuest(parentID)
    sm.dispose()
sm.warp(COLOSSAL_ROOT_DREAM)
sm.dispose()
