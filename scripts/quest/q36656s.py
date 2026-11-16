# [Silent Crusade] Where the Snake's Head Is Facing - start
from net.swordie.ms.ext import ServerHooks

execfile("scripts/quest/_silent_crusade.py")

THREE_DOORS = 270000000
LEAFRE_SCENE = 993217313

if ServerHooks.isAutomated(chr):
    sm.startQuest(parentID)
    sm.warp(THREE_DOORS)
    if sm.hasQuest(parentID):
        sm.completeQuest(parentID)
    sm.dispose()
sm.warp(LEAFRE_SCENE)
sm.dispose()
